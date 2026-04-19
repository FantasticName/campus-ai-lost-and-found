# 待Review代码

## 1. AI限流控制

### 1.1 AiRateLimit注解
```java
package io.github.fantasticname.campusailostandfound.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * AI限流注解
 * 
 * @author FantasticName
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AiRateLimit {
    int value() default 20; // 每天限制次数
}
```

### 1.2 AiRateLimitAspect切面
```java
package io.github.fantasticname.campusailostandfound.aspect;

import io.github.fantasticname.campusailostandfound.annotation.AiRateLimit;
import io.github.fantasticname.campusailostandfound.common.BusinessException;
import io.github.fantasticname.campusailostandfound.common.ErrorCode;
import io.github.fantasticname.campusailostandfound.context.UserContext;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.concurrent.TimeUnit;

/**
 * AI限流切面
 * 
 * @author FantasticName
 */
@Aspect
@Component
@Slf4j
@ConditionalOnProperty(name = "ai.enabled", havingValue = "true")
public class AiRateLimitAspect {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    private static final String AI_LIMIT_KEY_PREFIX = "ai:limit:";
    
    @Around("@annotation(aiRateLimit)")
    public Object checkRateLimit(ProceedingJoinPoint joinPoint, AiRateLimit aiRateLimit) throws Throwable {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            // 如果未登录，可能无法限流，或者抛出异常
            log.warn("AI 限流校验失败: 用户未登录");
            return joinPoint.proceed();
        }

        String today = LocalDate.now().toString();
        String key = AI_LIMIT_KEY_PREFIX + userId + ":" + today;

        String countStr = stringRedisTemplate.opsForValue().get(key);
        int count = countStr == null ? 0 : Integer.parseInt(countStr);

        if (count >= aiRateLimit.value()) {
            log.warn("用户 {} AI 调用次数超限: {}/{}", userId, count, aiRateLimit.value());
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "今日 AI 调用次数已达上限 (" + aiRateLimit.value() + "次)，请明天再试");
        }

        Object result = joinPoint.proceed();

        // 成功后计数加 1
        Long newCount = stringRedisTemplate.opsForValue().increment(key);
        if (newCount != null && newCount == 1) {
            // 设置过期时间为 24 小时
            stringRedisTemplate.expire(key, 24, TimeUnit.HOURS);
        }
        
        log.debug("AI 限流计数更新: userId={}, count={}", userId, newCount);
        return result;
    }
}
```

### 1.3 使用示例（ItemController）
```java
@PostMapping("/ai-describe/{id}")
@RequireAuth
@io.github.fantasticname.campusailostandfound.annotation.AiRateLimit
public Result<String> generateAiDescription(@PathVariable Long id) {
    String description = itemService.generateAiDescription(id);
    return Result.success(description);
}
```

## 2. 幂等性校验

### 2.1 Idempotent注解
```java
package io.github.fantasticname.campusailostandfound.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 幂等性校验注解 (Token机制)
 * 
 * @author FantasticName
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Idempotent {
    /**
     * 业务标识，用于构建 Redis Key
     */
    String value() default "";
}
```

### 2.2 IdempotentAspect切面
```java
package io.github.fantasticname.campusailostandfound.aspect;

import io.github.fantasticname.campusailostandfound.annotation.Idempotent;
import io.github.fantasticname.campusailostandfound.common.BusinessException;
import io.github.fantasticname.campusailostandfound.common.ErrorCode;
import io.github.fantasticname.campusailostandfound.context.UserContext;
import io.github.fantasticname.campusailostandfound.model.entity.User;
import io.github.fantasticname.campusailostandfound.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 幂等性校验切面 (Token机制)
 * 
 * @author FantasticName
 */
@Aspect
@Component
@Slf4j
public class IdempotentAspect {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private UserService userService;

    private static final String SUBMIT_TOKEN_PREFIX = "submit_token:";

    @Around("@annotation(idempotent)")
    public Object doCheck(ProceedingJoinPoint joinPoint, Idempotent idempotent) throws Throwable {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
        
        // 1. 获取请求头中的Token
        String token = request.getHeader("X-Submit-Token");
        log.debug("幂等性校验开始: businessType={}, token={}", idempotent.value(), token);

        if (StringUtils.isBlank(token)) {
            log.warn("幂等性校验失败: 缺少提交凭证 X-Submit-Token");
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "缺少提交凭证");
        }

        // 2. 构建 Redis Key (从 UserContext 获取用户)
        Long userId = UserContext.getUserId();
        if (userId == null) {
            // 如果上下文没有用户，尝试从请求中获取（兜底）
            User loginUser = userService.getLoginUser(request);
            userId = loginUser.getId();
        }
        
        String businessType = idempotent.value();
        String key = SUBMIT_TOKEN_PREFIX + userId + ":" + businessType + ":" + token;

        // 3. 尝试删除
        Boolean deleted = redisTemplate.delete(key);
        if (Boolean.FALSE.equals(deleted)) {
            log.warn("幂等性校验失败: 重复提交或凭证失效, userId={}, key={}", userId, key);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "请勿重复提交，若页面卡顿请刷新重试");
        }

        log.info("幂等性校验通过: userId={}, businessType={}", userId, businessType);
        return joinPoint.proceed();
    }
}
```

### 2.3 TokenController（获取幂等性令牌）
```java
package io.github.fantasticname.campusailostandfound.controller;

import io.github.fantasticname.campusailostandfound.annotation.RequireAuth;
import io.github.fantasticname.campusailostandfound.common.Result;
import io.github.fantasticname.campusailostandfound.context.UserContext;
import io.github.fantasticname.campusailostandfound.model.entity.User;
import io.github.fantasticname.campusailostandfound.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 幂等性凭证控制器
 * 
 * @author FantasticName
 */
@RestController
@RequestMapping("/token")
public class TokenController {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private UserService userService;

    private static final String SUBMIT_TOKEN_PREFIX = "submit_token:";

    @GetMapping("/get")
    @RequireAuth
    public Result<String> getSubmitToken(@RequestParam String businessType) {
        Long userId = UserContext.getUserId();
        String token = UUID.randomUUID().toString().replace("-", "");
        String key = SUBMIT_TOKEN_PREFIX + userId + ":" + businessType + ":" + token;
        
        // 存储到 Redis，有效期 5 分钟
        redisTemplate.opsForValue().set(key, 1, 5, TimeUnit.MINUTES);
        
        return Result.success(token);
    }
}
```

### 2.4 使用示例（ReportController）
```java
@PostMapping("/submit")
@RequireAuth
@Idempotent("report")
public Result<Long> submit(@RequestParam Long itemId, 
                           @RequestParam String reason) {
    Long userId = UserContext.getUserId();
    long reportId = reportService.submitReport(itemId, userId, reason);
    return Result.success(reportId);
}
```

## 3. 用户举报与管理员处理举报

### 3.1 ReportController
```java
package io.github.fantasticname.campusailostandfound.controller;

import io.github.fantasticname.campusailostandfound.annotation.Idempotent;
import io.github.fantasticname.campusailostandfound.annotation.RequireAuth;
import io.github.fantasticname.campusailostandfound.common.Result;
import io.github.fantasticname.campusailostandfound.context.UserContext;
import io.github.fantasticname.campusailostandfound.model.entity.User;
import io.github.fantasticname.campusailostandfound.service.ReportService;
import io.github.fantasticname.campusailostandfound.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 举报控制器
 * 
 * @author FantasticName
 */
@RestController
@RequestMapping("/report")
public class ReportController {

    @Autowired
    private ReportService reportService;

    @Autowired
    private UserService userService;

    @PostMapping("/submit")
    @RequireAuth
    @Idempotent("report")
    public Result<Long> submit(@RequestParam Long itemId, 
                               @RequestParam String reason) {
        Long userId = UserContext.getUserId();
        long reportId = reportService.submitReport(itemId, userId, reason);
        return Result.success(reportId);
    }
}
```

### 3.2 ReportServiceImpl
```java
package io.github.fantasticname.campusailostandfound.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import io.github.fantasticname.campusailostandfound.common.BusinessException;
import io.github.fantasticname.campusailostandfound.common.ErrorCode;
import io.github.fantasticname.campusailostandfound.mapper.ReportMapper;
import io.github.fantasticname.campusailostandfound.model.entity.Report;
import io.github.fantasticname.campusailostandfound.service.ReportService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
/**
 * 举报服务实现类
 * 
 * @author FantasticName
 */
@Service
@Slf4j
public class ReportServiceImpl extends ServiceImpl<ReportMapper, Report> implements ReportService {

    /**
     * 提交举报
     *
     * @param itemId 物品ID
     * @param userId 用户ID
     * @param reason 举报原因
     * @return 举报ID
     * @author FantasticName
     */
    @Override
    public long submitReport(Long itemId, Long userId, String reason) {
        log.info("提交举报开始: itemId={}, userId={}", itemId, userId);
        if (itemId == null || reason == null || reason.isEmpty()) {
            log.warn("提交举报失败: 物品ID或举报理由为空");
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "物品ID和举报理由不能为空");
        }

        Report report = new Report();
        report.setItemId(itemId);
        report.setUserId(userId);
        report.setReason(reason);
        report.setStatus(0);

        try {
            boolean saveResult = this.save(report);
            if (!saveResult) {
                log.error("提交举报失败: 数据库保存失败, itemId={}, userId={}", itemId, userId);
                throw new BusinessException(ErrorCode.OPERATION_ERROR);
            }
            log.info("提交举报成功: reportId={}, itemId={}", report.getId(), itemId);
            return report.getId();
        } catch (DuplicateKeyException e) {
            log.warn("提交举报失败: 用户重复举报, itemId={}, userId={}", itemId, userId);
            // 捕获唯一索引冲突
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "您已举报过该信息，请耐心等待管理员处理");
        }
    }

    @Override
    public com.baomidou.mybatisplus.extension.plugins.pagination.Page<Report> listReportsByPage(int current, int size) {
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Report> idQuery = new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        idQuery.select(Report::getId).orderByDesc(Report::getCreateTime);
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<Report> idPage = this.page(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(current, size), idQuery);
        
        java.util.List<Long> ids = idPage.getRecords().stream().map(Report::getId).collect(java.util.stream.Collectors.toList());
        
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<Report> resultPage = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(current, size, idPage.getTotal());
        if (!ids.isEmpty()) {
            resultPage.setRecords(this.listByIds(ids));
        }
        return resultPage;
    }

    @Override
    public boolean auditReport(Long reportId, Integer status) {
        Report report = new Report();
        report.setId(reportId);
        report.setStatus(status);
        return this.updateById(report);
    }
}
```

### 3.3 管理员处理举报（AdminController）
```java
/**
 * 举报信息列表
 */
@GetMapping("/report/page")
public Result<Page<Report>> listReports(@RequestParam(defaultValue = "1") int current, 
                                        @RequestParam(defaultValue = "10") int size) {
    return Result.success(reportService.listReportsByPage(current, size));
}

@PostMapping("/report/audit")
public Result<Boolean> auditReport(@RequestParam Long reportId, @RequestParam Integer status) {
    return Result.success(reportService.auditReport(reportId, status));
}

/**
 * 获取待处理任务数量 (消息提醒)
 */
@GetMapping("/todo/count")
public Result<Map<String, Long>> getTodoCount() {
    long pendingReports = reportService.count(new LambdaQueryWrapper<Report>().eq(Report::getStatus, 0));
    long pendingTops = itemService.count(new LambdaQueryWrapper<Item>().eq(Item::getTopApplyStatus, 1));
    
    java.util.Map<String, Long> counts = new java.util.HashMap<>();
    counts.put("pendingReports", pendingReports);
    counts.put("pendingTops", pendingTops);
    return Result.success(counts);
}
```

## 4. 用户请求置顶与管理员处理置顶

### 4.1 用户请求置顶（ItemController）
```java
@PostMapping("/apply-top")
@RequireAuth
public Result<Boolean> applyTop(@RequestParam Long id, @RequestParam String reason) {
    Long userId = UserContext.getUserId();
    return Result.success(itemService.applyTop(id, userId, reason));
}
```

### 4.2 置顶相关实现（ItemServiceImpl）
```java
@Override
@Transactional(rollbackFor = Exception.class)
public boolean applyTop(Long id, Long userId, String reason) {
    Item item = this.getById(id);
    if (item == null) {
        throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
    }
    if (!item.getUserId().equals(userId)) {
        throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
    }
    item.setTopApplyStatus(1); // 申请中
    item.setTopApplyReason(reason);
    return this.updateById(item);
}

@Override
@Transactional(rollbackFor = Exception.class)
public boolean auditTop(Long id, Integer status) {
    Item item = this.getById(id);
    if (item == null) {
        throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
    }
    item.setTopApplyStatus(status);
    if (status == 2) { // 通过
        item.setIsTop(1);
        item.setTopExpireTime(LocalDateTime.now().plusHours(24));
    } else {
        item.setIsTop(0);
    }
    boolean result = this.updateById(item);
    if (result) {
        deleteCacheAfterCommit(id);
    }
    return result;
}
```

### 4.3 管理员处理置顶（AdminController）
```java
/**
 * 置顶申请列表
 */
@GetMapping("/top/page")
public Result<Page<Item>> listTopRequests(@RequestParam(defaultValue = "1") int current, 
                                          @RequestParam(defaultValue = "10") int size) {
    LambdaQueryWrapper<Item> queryWrapper = new LambdaQueryWrapper<>();
    queryWrapper.eq(Item::getTopApplyStatus, 1).orderByDesc(Item::getCreateTime);
    return Result.success(itemService.page(new Page<>(current, size), queryWrapper));
}

/**
 * 审核置顶申请
 */
@PostMapping("/top/audit")
public Result<Boolean> auditTop(@RequestParam Long id, @RequestParam Integer status) {
    return Result.success(itemService.auditTop(id, status));
}

/**
 * 获取待处理任务数量 (消息提醒)
 */
@GetMapping("/todo/count")
public Result<Map<String, Long>> getTodoCount() {
    long pendingReports = reportService.count(new LambdaQueryWrapper<Report>().eq(Report::getStatus, 0));
    long pendingTops = itemService.count(new LambdaQueryWrapper<Item>().eq(Item::getTopApplyStatus, 1));
    
    java.util.Map<String, Long> counts = new java.util.HashMap<>();
    counts.put("pendingReports", pendingReports);
    counts.put("pendingTops", pendingTops);
    return Result.success(counts);
}
```

## 5. 管理员平台统计功能

### 5.1 StatisticsServiceImpl
```java
package io.github.fantasticname.campusailostandfound.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.github.fantasticname.campusailostandfound.model.entity.Item;
import io.github.fantasticname.campusailostandfound.service.ItemService;
import io.github.fantasticname.campusailostandfound.service.StatisticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.RedisStringCommands;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.extern.slf4j.Slf4j;
/**
 * 统计服务实现类
 * 
 * @author FantasticName
 */
@Service
@Slf4j
public class StatisticsServiceImpl implements StatisticsService {

    @Autowired
    private ItemService itemService;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private static final String USER_ACTIVITY_KEY = "user:activity:";

    /**
     * 获取平台概览数据
     *
     * @return 统计数据Map
     * @author FantasticName
     */
    @Override
    public Map<String, Object> getOverview() {
        log.info("获取系统概览统计开始");
        Map<String, Object> result = new HashMap<>();
        
        // 发布信息总数
        long totalCount = itemService.count();
        result.put("totalItems", totalCount);
        
        // 找回物品数量 (status = 1)
        long recoveredCount = itemService.count(new LambdaQueryWrapper<Item>().eq(Item::getStatus, 1));
        result.put("recoveredItems", recoveredCount);
        
        // 今日活跃用户 (Bitmap)
        long todayActiveUsers = getActiveUserCount(1);
        result.put("todayActiveUsers", todayActiveUsers);
        
        log.info("获取系统概览统计成功: totalItems={}, recoveredItems={}, todayActiveUsers={}", 
                totalCount, recoveredCount, todayActiveUsers);
        return result;
    }

    /**
     * 记录用户活跃
     *
     * @param userId 用户ID
     * @author FantasticName
     */
    @Override
    public void recordUserActivity(Long userId) {
        if (userId == null) return;
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String key = USER_ACTIVITY_KEY + today;
        log.debug("记录用户活跃状态: userId={}, key={}", userId, key);
        // 使用 Bitmap 记录活跃用户
        redisTemplate.execute((RedisCallback<Object>) connection -> {
            connection.stringCommands().setBit(key.getBytes(), userId, true);
            return null;
        });
    }

    /**
     * 获取活跃用户数
     *
     * @param days 最近多少天
     * @return 活跃用户数量
     * @author FantasticName
     */
    @Override
    public long getActiveUserCount(int days) {
        log.info("查询活跃用户数开始: days={}", days);
        if (days <= 0) return 0;
        
        LocalDate today = LocalDate.now();
        List<byte[]> keys = IntStream.range(0, days)
                .mapToObj(i -> (USER_ACTIVITY_KEY + today.minusDays(i).format(DateTimeFormatter.ofPattern("yyyyMMdd"))).getBytes())
                .collect(Collectors.toList());

        // 计算多个 Bitmap 的 并集 (OR)
        long count = redisTemplate.execute((RedisCallback<Long>) connection -> {
            byte[] destKey = "user:activity:temp".getBytes();
            connection.stringCommands().bitOp(RedisStringCommands.BitOperation.OR, destKey, keys.toArray(new byte[0][0]));
            return connection.stringCommands().bitCount(destKey);
        });
        log.info("查询活跃用户数成功: days={}, count={}", days, count);
        return count;
    }
}
```

### 5.2 管理员统计接口（AdminController）
```java
/**
 * 平台统计数据
 */
@GetMapping("/statistics")
public Result<Map<String, Object>> getStatistics() {
    return Result.success(statisticsService.getOverview());
}
```

## 6. 管理员的其他功能

### 6.1 AdminController
```java
package io.github.fantasticname.campusailostandfound.controller;

import io.github.fantasticname.campusailostandfound.annotation.RequireAuth;
import io.github.fantasticname.campusailostandfound.common.Result;
import io.github.fantasticname.campusailostandfound.constant.UserConstant;
import io.github.fantasticname.campusailostandfound.model.entity.Item;
import io.github.fantasticname.campusailostandfound.model.entity.Report;
import io.github.fantasticname.campusailostandfound.model.entity.User;
import io.github.fantasticname.campusailostandfound.model.vo.UserVO;
import io.github.fantasticname.campusailostandfound.service.*;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 管理员控制器
 * 
 * @author FantasticName
 */
@RestController
@RequestMapping("/admin")
@RequireAuth("admin")
public class AdminController {

    @Autowired
    private UserService userService;

    @Autowired
    private ItemService itemService;

    @Autowired
    private ReportService reportService;

    @Autowired
    private StatisticsService statisticsService;

    @Autowired
    private CommentService commentService;

    /**
     * 用户列表 (子查询延迟关联思想实现)
     */
    @GetMapping("/user/page")
    public Result<Page<UserVO>> listUsers(@RequestParam(defaultValue = "1") int current, 
                                          @RequestParam(defaultValue = "10") int size) {
        return Result.success(userService.listUsersByPage(current, size));
    }

    @PostMapping("/user/ban")
    public Result<Boolean> banUser(@RequestParam Long userId, @RequestParam Integer status) {
        return Result.success(userService.banUser(userId, status));
    }

    /**
     * 失物招领信息列表 (子查询延迟关联思想实现)
     */
    @GetMapping("/item/page")
    public Result<Page<Item>> listItems(@RequestParam(defaultValue = "1") int current, 
                                        @RequestParam(defaultValue = "10") int size) {
        return Result.success(itemService.listItemsByPage(current, size));
    }

    @DeleteMapping("/item/{id}")
    public Result<Boolean> deleteItem(@PathVariable Long id) {
        return Result.success(itemService.removeById(id));
    }

    /**
     * 删除评论 (管理员)
     */
    @DeleteMapping("/comment/{id}")
    public Result<Boolean> deleteComment(@PathVariable Long id) {
        return Result.success(commentService.removeById(id));
    }

    /**
     * 获取用户详情 (管理员)
     */
    @GetMapping("/user/{id}")
    public Result<UserVO> getUserDetail(@PathVariable Long id) {
        User user = userService.getById(id);
        return Result.success(userService.getUserVO(user));
    }

    /**
     * 获取我封禁的用户列表
     */
    @GetMapping("/user/banned")
    public Result<Page<UserVO>> listBannedUsers(@RequestParam(defaultValue = "1") int current, 
                                                @RequestParam(defaultValue = "10") int size) {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getStatus, UserConstant.STATUS_BAN).orderByDesc(User::getUpdateTime);
        Page<User> userPage = userService.page(new Page<>(current, size), queryWrapper);
        
        Page<UserVO> resultPage = new Page<>(current, size, userPage.getTotal());
        resultPage.setRecords(userPage.getRecords().stream().map(userService::getUserVO).collect(Collectors.toList()));
        return Result.success(resultPage);
    }
}
```

### 6.2 CommentServiceImpl
```java
package io.github.fantasticname.campusailostandfound.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import io.github.fantasticname.campusailostandfound.common.BusinessException;
import io.github.fantasticname.campusailostandfound.common.ErrorCode;
import io.github.fantasticname.campusailostandfound.mapper.CommentMapper;
import io.github.fantasticname.campusailostandfound.model.entity.Comment;
import io.github.fantasticname.campusailostandfound.model.entity.User;
import io.github.fantasticname.campusailostandfound.model.vo.CommentVO;
import io.github.fantasticname.campusailostandfound.service.CommentService;
import io.github.fantasticname.campusailostandfound.service.UserService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 评论服务实现类
 * 
 * @author FantasticName
 */
@Service
@Slf4j
public class CommentServiceImpl extends ServiceImpl<CommentMapper, Comment> implements CommentService {

    @Autowired
    private UserService userService;

    /**
     * 发表评论
     *
     * @param itemId   物品ID
     * @param userId   用户ID
     * @param content  评论内容
     * @param parentId 父评论ID（可选）
     * @return 评论ID
     * @author FantasticName
     */
    @Override
    public long publishComment(Long itemId, Long userId, String content, Long parentId) {
        log.info("发布评论开始: itemId={}, userId={}, parentId={}", itemId, userId, parentId);
        if (itemId == null || StringUtils.isBlank(content)) {
            log.warn("发布评论失败: 物品ID或内容为空");
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "物品ID和评论内容不能为空");
        }
        
        Comment comment = new Comment();
        comment.setItemId(itemId);
        comment.setUserId(userId);
        comment.setContent(content);
        comment.setParentId(parentId);
        
        boolean saveResult = this.save(comment);
        if (!saveResult) {
            log.error("发布评论失败: 数据库保存失败, itemId={}, userId={}", itemId, userId);
            throw new BusinessException(ErrorCode.OPERATION_ERROR);
        }
        log.info("发布评论成功: commentId={}, itemId={}", comment.getId(), itemId);
        return comment.getId();
    }

    /**
     * 获取物品下的所有评论
     *
     * @param itemId 物品ID
     * @return 评论列表视图
     * @author FantasticName
     */
    @Override
    public List<CommentVO> listCommentsByItemId(Long itemId) {
        log.info("查询评论列表开始: itemId={}", itemId);
        LambdaQueryWrapper<Comment> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Comment::getItemId, itemId)
                .orderByAsc(Comment::getCreateTime);
        
        List<Comment> comments = this.list(queryWrapper);
        if (comments.isEmpty()) {
            log.info("查询评论列表结束: itemId={}, 评论为空", itemId);
            return new ArrayList<>();
        }
        log.debug("查询到 {} 条原始评论数据, itemId={}", comments.size(), itemId);

        // 1. 转换为VO并填充用户信息
        List<CommentVO> allVOs = comments.stream().map(comment -> {
            CommentVO vo = new CommentVO();
            BeanUtils.copyProperties(comment, vo);
            User user = userService.getById(comment.getUserId());
            if (user != null) {
                vo.setUserNickname(user.getNickname());
                vo.setUserAvatar(user.getAvatar());
            }
            return vo;
        }).collect(Collectors.toList());

        // 2. 构建嵌套结构 (无限嵌套)
        Map<Long, CommentVO> voMap = allVOs.stream().collect(Collectors.toMap(CommentVO::getId, vo -> vo));
        List<CommentVO> rootComments = new ArrayList<>();
        
        for (CommentVO vo : allVOs) {
            if (vo.getParentId() == null || vo.getParentId() == 0) {
                rootComments.add(vo);
            } else {
                CommentVO parent = voMap.get(vo.getParentId());
                if (parent != null) {
                    if (parent.getChildren() == null) {
                        parent.setChildren(new ArrayList<>());
                    }
                    parent.getChildren().add(vo);
                }
            }
        }
        
        log.info("查询评论列表成功: itemId={}, 根评论数量={}", itemId, rootComments.size());
        return rootComments;
    }
}
```

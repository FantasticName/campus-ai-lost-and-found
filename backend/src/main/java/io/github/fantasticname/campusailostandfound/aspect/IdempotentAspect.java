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

        // 2. 重新拼出 Redis 的 Key (和存的时候一样)
        String key = SUBMIT_TOKEN_PREFIX + userId + ":" + businessType + ":" + token;

        // 3. 【最关键的一步：一票否决】尝试删除 Redis 里的这个 Key
        Boolean deleted = redisTemplate.delete(key);
        if (Boolean.FALSE.equals(deleted)) {
            // // 删不掉？说明要么token是假的，要么已经被人用过了（重复点击）！
            log.warn("幂等性校验失败: 重复提交或凭证失效, userId={}, key={}", userId, key);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "请勿重复提交，若页面卡顿请刷新重试");
        }

        log.info("幂等性校验通过: userId={}, businessType={}", userId, businessType);
        return joinPoint.proceed();
    }
}


/*
**核心逻辑分析：`redisTemplate.delete(key)`**
这是这个功能最精妙的地方。Redis 的 `delete` 操作是**原子性**的。
如果 10 个线程同时拿着**同一张票**来验票，Redis 只会让**其中一个**线程删除成功（返回 true），
其他 9 个线程删除时发现 Key 已经没了（返回 false）。这就从根本上保证了**只有一个请求能进入业务逻辑**。

### 2.3 本课难点总结

- **为什么不用数据库防重？** 数据库的 `insert` 虽然可以用唯一索引防重，但那是事后发现。用 Redis + Token 可以在**业务执行前**就拦截掉，节省数据库连接资源。
*/
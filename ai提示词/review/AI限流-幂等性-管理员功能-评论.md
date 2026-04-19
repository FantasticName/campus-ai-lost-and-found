好的，同学，我们完全从头开始，把这 60 多页的代码当成一堂完整的课来上。我会把每一个 `@` 符号、每一行关键代码都解释给你听。你现在脑子里只需要记住一个公式：

> **好的后端代码 = 处理请求 + 读写数据库 + 防御性编程（防止恶意请求/高并发）**

我们按文档顺序，从第一课开始。

------

## 第一课：AI 限流控制（防止恶意刷 AI 接口）

### 1.1 背景：为什么要做这个？

你的项目接了大模型 API（比如 DeepSeek）。这种 API 调用通常**按次收费**，或者有**每分钟调用上限**。如果有人写个脚本疯狂点你的“AI 生成描述”按钮，一晚上能刷掉你几百块钱。
**目标**：限制**每个用户**每天只能调用 AI 功能 **20 次**（默认）。

### 1.2 技术方案：自定义注解 + AOP 切面 + Redis

这是一种非常高级的写法，核心思想是 **AOP（面向切面编程）**。简单说就是：**在不改动原本业务代码的情况下，偷偷给它加上额外的检查逻辑**。

#### 1.2.1 第一步：造一个“印章”——`@AiRateLimit` 注解

java

```java
package io.github.fantasticname.campusailostandfound.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)      // 1. 这个印章只能盖在“方法”上
@Retention(RetentionPolicy.RUNTIME) // 2. 这个印章在程序运行时依然有效（不会被擦除）
public @interface AiRateLimit {
    int value() default 20;      // 3. 印章的内容：每天限制次数，不写默认 20
}
```



**老师讲解：**

- `@interface`：这不是 `interface`，这是定义**注解**的关键字。你可以把它理解为自定义了一个“印章”。
- `@Target`：告诉 Java，我这个印章只能往**方法**上盖，不能往类上盖。
- `@Retention`：保证印章在运行时还能被读到（有些印章只在源码里有效，编译后就没了）。

#### 1.2.2 第二步：造一个“监控探头”——`AiRateLimitAspect` 切面

java

```java
@Aspect      // 告诉 Spring：我是一个切面类，专门负责拦截
@Component   // 让 Spring 扫描到我，把我管理起来
@Slf4j
@ConditionalOnProperty(name = "ai.enabled", havingValue = "true") // 4. 只有配置文件中 ai.enabled=true 才生效
public class AiRateLimitAspect {
    // ...
}
```



**老师讲解：**

- `@Aspect`：这就是 AOP 的核心。它意味着这个类里的方法会在特定的时机被自动调用。
- `@ConditionalOnProperty`：这是一个**开关**。如果你在 `application.yml` 里写了 `ai.enabled: false`，这个探头就**直接断电不工作了**。这在开发调试不想接 AI 的时候非常有用。

#### 1.2.3 第三步：核心拦截逻辑（请集中注意力）

java

```java
@Around("@annotation(aiRateLimit)")  // 拦截所有盖了 @AiRateLimit 印章的方法
public Object checkRateLimit(ProceedingJoinPoint joinPoint, AiRateLimit aiRateLimit) throws Throwable {
    // 1. 获取当前是哪个用户
    Long userId = UserContext.getUserId();
    if (userId == null) {
        return joinPoint.proceed(); // 未登录不管，直接放行（或者你可以改成抛异常）
    }

    // 2. 组装 Redis 的 Key: "ai:limit:1:2026-04-19"
    String today = LocalDate.now().toString();
    String key = AI_LIMIT_KEY_PREFIX + userId + ":" + today;

    // 3. 查 Redis，看今天已经调用了多少次
    String countStr = stringRedisTemplate.opsForValue().get(key);
    int count = countStr == null ? 0 : Integer.parseInt(countStr);

    // 4. 判断是否超额
    if (count >= aiRateLimit.value()) {
        // 超了！直接扔出异常，后面的代码（真正的 AI 业务）根本执行不到
        throw new BusinessException(ErrorCode.OPERATION_ERROR, "今日 AI 调用次数已达上限...");
    }

    // 5. 没超？那先放你过去执行业务逻辑（去调用 AI）
    Object result = joinPoint.proceed();  // 【核心】proceed() 就是让路，让被拦截的方法正常执行

    // 6. 业务执行成功回来了！把次数 +1
    Long newCount = stringRedisTemplate.opsForValue().increment(key);
    if (newCount != null && newCount == 1) {
        // 如果是今天第一次调用，设置这个 Key 24小时后自动过期（自动清零）
        stringRedisTemplate.expire(key, 24, TimeUnit.HOURS);
    }
    
    return result;
}
```



**代码执行流程图解（必看）：**

1. 请求进来 -> 切面拦下。
2. 查 Redis：`count < 20` ? **否** -> 直接踢出去（抛异常）。
3. **是** -> 执行 `proceed()` -> 进 Controller -> 调 AI -> 返回结果。
4. 切面拿到结果 -> Redis 计数 +1 -> 把结果返回给前端。

### 1.3 本课难点与高级技巧总结

1. **原子性操作 `increment`( Redis是单线程处理命令的!!! )**：
   想象一下，如果不用 Redis 的 `increment`，而是：
   `int count = get(key); count++; set(key, count);`
   如果 100 个人同时请求，这 3 步之间会有并发问题，最后计数可能是错的。`increment` 是 Redis 的**原子操作**，保证绝对准确。
2. **Key 的设计**：`ai:limit:1:2026-04-19`。
   **优点**：利用 Redis 的过期时间，到了第二天 Key 自动变了，次数自动归零。**不需要写定时任务**去数据库清表，非常优雅。
3. **注解驱动开发**：
   你看那个 `@AiRateLimit`，想给哪个接口加限流，只需要在方法上贴一下就行，完全不用写 `if...else` 判断。这就是 **AOP 的魅力**。

------

## 第二课：防止重复提交（幂等性校验 + Token 机制）

### 2.1 背景：什么叫幂等性？

**场景还原**：你在抢选修课，网络卡了，你狂点“提交”按钮。结果系统给你选了 **3 次** 同一门课？或者扣了你 **3 次** 学分？这就是因为后端没有做**幂等性校验**。
**定义**：同一个操作，无论执行 1 次还是 100 次，结果都一样，副作用只产生一次。

### 2.2 实现原理：电影院买票模式

这个代码实现了一套经典的 **“先拿号，后买票”** 机制。

#### 2.2.1 第一步：拿号（TokenController）

当你刚进入“举报页面”或者“发布页面”时，页面加载完会立刻偷偷调用这个接口：

java

```java
@GetMapping("/get")
public Result<String> getSubmitToken(@RequestParam String businessType) {
    Long userId = UserContext.getUserId();
    // 1. 生成一个全世界唯一的随机字符串 (UUID)，去掉横线
    String token = UUID.randomUUID().toString().replace("-", ""); 
    
    // 2. 存入 Redis，Key 格式：submit_token:1:report:abc123def
    String key = SUBMIT_TOKEN_PREFIX + userId + ":" + businessType + ":" + token;
    redisTemplate.opsForValue().set(key, 1, 5, TimeUnit.MINUTES); // 5分钟有效
    
    // 3. 把这个 Token 发给前端
    return Result.success(token);
}
```



**老师比喻**：
这就好比你去医院挂号，护士给了你一张**有编号的小票**（Token），这个小票 5 分钟内有效。

#### 2.2.2 第二步：真正的提交（带上小票）

前端拿到 `abc123def` 后，真正点“提交举报”时，请求头里必须带上 `X-Submit-Token: abc123def`。

#### 2.2.3 第三步：验票（IdempotentAspect 切面）

java

```java
@Around("@annotation(idempotent)")
public Object doCheck(ProceedingJoinPoint joinPoint, Idempotent idempotent) throws Throwable {
    // 1. 从请求头里把 Token 拿出来
    String token = request.getHeader("X-Submit-Token");
    
    // 2. 重新拼出 Redis 的 Key (和存的时候一样)
    String key = SUBMIT_TOKEN_PREFIX + userId + ":" + businessType + ":" + token;

    // 3. 【最关键的一步：一票否决】尝试删除 Redis 里的这个 Key
    Boolean deleted = redisTemplate.delete(key);
    
    if (Boolean.FALSE.equals(deleted)) {
        // 删不掉？说明这张票要么是假的，要么已经被人用过了（重复点击）！
        throw new BusinessException(ErrorCode.OPERATION_ERROR, "请勿重复提交...");
    }

    // 4. 能删掉！说明这是第一次使用，票是真的！放行执行业务！
    return joinPoint.proceed();
}
```



**核心逻辑分析：`redisTemplate.delete(key)`**
这是这个功能最精妙的地方。Redis 的 `delete` 操作是**原子性**的。如果 10 个线程同时拿着**同一张票**来验票，Redis 只会让**其中一个**线程删除成功（返回 true），其他 9 个线程删除时发现 Key 已经没了（返回 false）。这就从根本上保证了**只有一个请求能进入业务逻辑**。

### 2.3 本课难点总结

- **为什么不用数据库防重？** 数据库的 `insert` 虽然可以用唯一索引防重，但那是事后发现。用 Redis + Token 可以在**业务执行前**就拦截掉，节省数据库连接资源。
- **Token 泄漏怎么办？** 没关系，Token 绑定了 `userId`，而且 5 分钟过期。别人拿到你的 Token 只能在 5 分钟内冒用你的身份提交**这一个类型的业务**（比如只能帮你举报，不能帮你改密码）。

------

好的，第一课和第二课讲完了。这两个功能是后端进阶的**分水岭**，很多工作两三年的程序员都不一定能写出这么规范的 AOP 限流和 Token 幂等校验。
接下来是第三课：举报业务的具体实现，要接着听吗？





## 第三课：用户举报与管理员处理举报

### 3.1 功能流程梳理

1. 用户在前端物品详情页点击“举报”，弹窗填写理由。
2. 前端先调用 `/token/get?businessType=report` 拿 Token（第二课内容）。
3. 前端带着 Token 调用 `/report/submit`。
4. 管理员在后台看到举报列表，点击“通过/驳回”。

### 3.2 ReportServiceImpl.submitReport —— 提交举报

java

```java
public long submitReport(Long itemId, Long userId, String reason) {
    log.info("提交举报开始: itemId={}, userId={}", itemId, userId);
    // 1. 基础参数校验
    if (itemId == null || reason == null || reason.isEmpty()) {
        throw new BusinessException(ErrorCode.PARAMS_ERROR, "物品ID和举报理由不能为空");
    }

    Report report = new Report();
    report.setItemId(itemId);
    report.setUserId(userId);
    report.setReason(reason);
    report.setStatus(0);  // 0 = 待处理

    try {
        boolean saveResult = this.save(report);
        if (!saveResult) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR);
        }
        log.info("提交举报成功: reportId={}, itemId={}", report.getId(), itemId);
        return report.getId();
    } catch (DuplicateKeyException e) {
        // 【重点】捕获数据库唯一索引冲突
        // 这意味着数据库里已经有一条 (item_id, user_id) 相同的记录了
        log.warn("提交举报失败: 用户重复举报, itemId={}, userId={}", itemId, userId);
        throw new BusinessException(ErrorCode.PARAMS_ERROR, "您已举报过该信息，请耐心等待管理员处理");
    }
}
```



**老师解读：**

- 第 15 行的 `try...catch` 是非常经典的**数据库层面防重**。
- **前提**：你的 `report` 表必须建有**联合唯一索引** `UNIQUE KEY (item_id, user_id)`。
- **原理**：第一次插入成功，第二次插入时 MySQL 检测到唯一索引冲突，会抛出 `DuplicateKeyException`。我们捕获它，然后转化为友好的中文提示。这比在插入前先 `select count(*)` 要**安全得多**（避免了并发情况下的误判）。

### 3.3 listReportsByPage —— 延迟关联分页

java

```java
public Page<Report> listReportsByPage(int current, int size) {
    // 第一步：只查 ID 列表 (轻量级查询)
    LambdaQueryWrapper<Report> idQuery = new LambdaQueryWrapper<>();
    idQuery.select(Report::getId).orderByDesc(Report::getCreateTime);
    Page<Report> idPage = this.page(new Page<>(current, size), idQuery);
    
    // 第二步：提取 ID 集合
    List<Long> ids = idPage.getRecords().stream().map(Report::getId).collect(Collectors.toList());
    
    // 第三步：根据 ID 批量查询完整信息
    Page<Report> resultPage = new Page<>(current, size, idPage.getTotal());
    if (!ids.isEmpty()) {
        resultPage.setRecords(this.listByIds(ids));
    }
    return resultPage;
}
```



**老师解读（这是面试常考点）：**

- **问题**：`SELECT * FROM report ORDER BY create_time LIMIT 100000, 20` 这种深度分页为什么慢？
  MySQL 需要先捞出 100020 条数据，然后扔掉前 100000 条。IO 开销巨大。
- **解决方案（延迟关联）**：
  1. 先只查 **ID**：`SELECT id FROM report ... LIMIT 100000, 20`。因为 ID 有索引，且数据量小，速度快很多。
  2. 拿到 20 个 ID 后，再 `SELECT * FROM report WHERE id IN (1,2,3...)`。这个查询走主键索引，极快。
- 这就是 `select(Report::getId)` 这行代码的精髓。

------

## 第四课：用户请求置顶与管理员审核置顶

### 4.1 ItemServiceImpl.applyTop —— 申请置顶

java

```java
@Override
@Transactional(rollbackFor = Exception.class)
public boolean applyTop(Long id, Long userId, String reason) {
    Item item = this.getById(id);
    if (item == null) throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
    if (!item.getUserId().equals(userId)) throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
    
    item.setTopApplyStatus(1); // 1 = 申请中
    item.setTopApplyReason(reason);
    return this.updateById(item);
}
```



**逻辑**：校验权限 -> 更新状态字段。这里没有立即设置 `isTop=1`，而是需要管理员审核。

### 4.2 ItemServiceImpl.auditTop —— 管理员审核

java

```java
@Override
@Transactional(rollbackFor = Exception.class)
public boolean auditTop(Long id, Integer status) {
    Item item = this.getById(id);
    if (item == null) throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
    
    item.setTopApplyStatus(status);
    if (status == 2) { // 2 = 审核通过
        item.setIsTop(1);
        item.setTopExpireTime(LocalDateTime.now().plusHours(24)); // 置顶24小时
    } else {
        item.setIsTop(0);
    }
    boolean result = this.updateById(item);
    if (result) {
        deleteCacheAfterCommit(id); // 清理缓存（之前讲过的缓存一致性）
    }
    return result;
}
```



**高级细节**：

- **状态机设计**：`top_apply_status` 有 `0-无申请`、`1-申请中`、`2-已通过`、`3-已拒绝`。这是标准的企业级字段设计，避免了用多个布尔值字段（`is_applying`, `is_approved`）导致的状态混乱。
- **缓存删除**：修改了置顶状态后，Feed 流和详情页的数据都变了，所以必须删缓存。

------

## 第五课：管理员平台统计（Bitmap 高级数据结构）

### 5.1 背景

管理员需要看“今日活跃用户数”。怎么统计？难道每次登录都去数据库 `update user set last_login_time = now()`？这样数据库压力太大了。

### 5.2 代码解读：StatisticsServiceImpl

**记录用户活跃（超级精妙的写法）：**

java

```java
public void recordUserActivity(Long userId) {
    if (userId == null) return;
    String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
    String key = USER_ACTIVITY_KEY + today; // user:activity:20260419
    
    redisTemplate.execute((RedisCallback<Object>) connection -> {
        // 【核心】利用 Redis 的 Bitmap（位图）
        connection.stringCommands().setBit(key.getBytes(), userId, true);
        return null;
    });
}
```



**什么是 Bitmap？**
Redis 里的 Bitmap 不是一个特殊类型，它就是用 String 的二进制位来存东西。

- Key: `user:activity:20260419`
- 假设你的用户 ID 是 `1001`，Redis 会在内存中第 1001 个 bit 位上写一个 `1`。
- 占用空间：哪怕你有 10 万用户，也只是 10 万个 bit ≈ **12 KB**。如果用数据库表存，10 万行数据要好几 MB。

**统计活跃用户数（BitOp 位运算）：**

java

```java
public long getActiveUserCount(int days) {
    List<byte[]> keys = ... // 拿到最近 N 天的 Key
    
    long count = redisTemplate.execute((RedisCallback<Long>) connection -> {
        byte[] destKey = "user:activity:temp".getBytes();
        // 【亮点】BitOp OR 运算：把多个 Bitmap 做“或”操作（只要有一天登录过就算活跃）
        connection.stringCommands().bitOp(RedisStringCommands.BitOperation.OR, destKey, keys.toArray(new byte[0][0]));
        // 统计结果 Bitmap 中有多少个 1
        return connection.stringCommands().bitCount(destKey);
    });
    return count;
}
```



**老师点评**：这个统计功能是**非常亮眼的加分项**。它展示了候选人对 Redis 高阶数据结构的理解。相比于建一张 `user_login_log` 表然后 `select count(distinct user_id)`，性能高出几个数量级。

------

## 第六课：管理员其他功能（代码组织与规范）

### 6.1 AdminController 整体设计

java

```
@RestController
@RequestMapping("/admin")
@RequireAuth("admin")  // 【核心】整个 Controller 下的接口都要求 admin 角色
public class AdminController {
    // ...
}
```



- `@RequireAuth("admin")` 是自定义注解，配合拦截器使用。如果不带这个角色，请求直接返回 403。这是**类级别的权限控制**，防止了在每个方法里写 `if(!"admin".equals(user.getRole()))` 的重复代码。

### 6.2 CommentServiceImpl —— 构建评论树（递归查询的优化替代）

java

```java
// 1. 一次性查出一篇文章下的所有评论（包括子评论）
List<Comment> comments = this.list(queryWrapper);

// 2. 在 Java 内存中构建父子关系
Map<Long, CommentVO> voMap = ...;
for (CommentVO vo : allVOs) {
    if (vo.getParentId() == null) {
        rootComments.add(vo);
    } else {
        CommentVO parent = voMap.get(vo.getParentId());
        if (parent != null) {
            parent.getChildren().add(vo);
        }
    }
}
```



**为什么要这么写？**

- **传统写法**：先查根评论，再循环遍历去查每个根评论的子评论（**1+N 次查询**）。
- **高级写法**：一次性 `where item_id = ?` 查出所有评论，然后在 **Java 内存**里用 Map 做映射组装。**只查 1 次数据库**，性能天差地别。

------

## 总结：这套代码值得写在简历上的“高阶亮点”

1. **AI 限流**：自定义注解 + Redis 原子计数 + AOP 切面。
2. **幂等性提交**：Token 机制 + Redis 原子删除。
3. **缓存穿透/击穿/雪崩**：布隆过滤器 + 互斥锁 + 随机过期 + 空值缓存（之前的 `ItemServiceImpl`）。
4. **深分页优化**：延迟关联查询。
5. **高并发统计**：Redis Bitmap + BitOp 位运算。
6. **数据库防重**：唯一索引 + DuplicateKeyException 捕获。
7. **树形结构组装**：内存 Map 组装（避免 1+N 查询）。

同学，把这几节课的内容理解了，你不仅能看懂代码，还能清楚地知道**为什么这么写**，以及**面试的时候怎么跟面试官吹牛**。有任何具体的一行代码不理解，随时打断我提问。
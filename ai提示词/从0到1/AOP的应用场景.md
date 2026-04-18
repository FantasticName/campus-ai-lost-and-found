### 场景一：基于AOP + 自定义注解实现接口级别鉴权（推荐指数：⭐⭐⭐⭐⭐）

**为什么推荐：** 项目进阶功能 3.2.8 明确写了“基于自定义注解和AOP实现接口级别鉴权”，你做了就多一个加分点，且整个框架代码约30行，理解难度最低。

**思路：** 定义一个 `@RequireAuth` 注解，标记在需要登录或需要管理员权限的方法上，AOP切面在方法执行前检查用户的Token，不通过则抛出异常或返回错误。

**创建注解：**

java

```
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireAuth {
    String value() default "user";  // 默认普通用户
}
```



**创建切面类：**

java

```
@Aspect
@Component
public class AuthAspect {
    @Around("@annotation(requireAuth)")
    public Object checkAuth(ProceedingJoinPoint joinPoint, RequireAuth requireAuth) throws Throwable {
        // 1. 从RequestContextHolder获取当前请求的Token
        HttpServletRequest request = ((ServletRequestAttributes) 
            RequestContextHolder.getRequestAttributes()).getRequest();
        String token = request.getHeader("Authorization");
        
        // 2. 解析Token获取用户信息（你自己的TokenUtil）
        User user = TokenUtil.parseToken(token);
        if (user == null) {
            throw new RuntimeException("请先登录");
        }
        
        // 3. 如果需要管理员权限，检查用户角色
        if ("admin".equals(requireAuth.value()) && !"admin".equals(user.getRole())) {
            throw new RuntimeException("需要管理员权限");
        }
        
        // 4. 放行
        return joinPoint.proceed();
    }
}
```



**使用方式：**

java

```
@RestController
public class LostItemController {
    @RequireAuth               // 普通用户即可
    @PostMapping("/lost")
    public Result publishLost(@RequestBody LostItem item) { ... }

    @RequireAuth("admin")      // 需要管理员
    @DeleteMapping("/lost/{id}")
    public Result deleteLost(@PathVariable Long id) { ... }
}
```



你在报告里可以写：通过AOP + 自定义注解实现了声明式鉴权，将权限校验逻辑与业务代码完全解耦，提高了代码的可维护性。

### 场景二：统一异常拦截（推荐指数：⭐⭐⭐⭐⭐）

**为什么推荐：** 需求 3.1.6 要求“后端报错不能暴露在用户页面上”，这是项目的刚性需求，且 AOP 只需要 15 行代码就能搞定，代价极小，收益极大。

**代码：**

java

```
@Aspect
@Component
@Slf4j
public class GlobalExceptionAspect {
    @Around("execution(* com.yourpackage.controller..*.*(..))")
    public Object handleException(ProceedingJoinPoint joinPoint) {
        try {
            return joinPoint.proceed();
        } catch (Exception e) {
            log.error("接口异常: {}", e.getMessage(), e);
            // 返回统一的错误格式，不暴露堆栈信息
            return Result.error("系统繁忙，请稍后重试");
        }
    }
}
```



这段代码的意义是：Controller 层所有接口的任何异常都会被捕获，记录日志但不暴露给前端，完美符合需求中的“后端报错不能暴露在用户页面上”。

### 场景三：接口日志 + 耗时统计（推荐指数：⭐⭐⭐⭐）

**为什么推荐：** 需求 3.1.6 要求“使用日志框架记录关键日志”，用 AOP 统一记录所有接口的请求参数、执行耗时、返回结果，一方面满足日志要求，另一方面可以作为调优依据，报告里能多写很多内容。AOP的使用场景中，日志记录和性能统计是最常见的应用。

**创建注解：**

java

```
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ApiLog {
    String value() default "";
}
```



**切面类：**

java

```
@Aspect
@Component
@Slf4j
public class ApiLogAspect {
    @Around("@annotation(apiLog)")
    public Object logAround(ProceedingJoinPoint joinPoint, ApiLog apiLog) throws Throwable {
        long start = System.currentTimeMillis();
        String methodName = joinPoint.getSignature().getName();
        Object[] args = joinPoint.getArgs();
        
        log.info("调用方法: {}, 参数: {}", methodName, JSON.toJSONString(args));
        
        try {
            Object result = joinPoint.proceed();
            long elapsed = System.currentTimeMillis() - start;
            log.info("方法: {} 执行成功, 耗时: {}ms", methodName, elapsed);
            return result;
        } catch (Exception e) {
            long elapsed = System.currentTimeMillis() - start;
            log.error("方法: {} 执行失败, 耗时: {}ms, 错误: {}", methodName, elapsed, e.getMessage());
            throw e;
        }
    }
}
```



**使用：** 在 Controller 方法上直接加 `@ApiLog` 即可。

这样既满足日志需求，又实现了性能监控，体现了你“代码分层清晰、符合可维护性要求”的设计意识。

### 哪些不推荐用AOP（节省你时间）

- **事务管理**：Spring 的 `@Transactional` 本身就是基于 AOP 实现的，直接用即可，不需要自己再写切面，写了反而容易出事务失效的问题。
- **缓存处理**：虽然可以用AOP实现“先去缓存查，查不到再查数据库”，但 Spring Cache 的 `@Cacheable` 已经帮你做好了，直接用它更省事，且跟 AOP 没关系。
- **SQL注入防御**：MyBatis-Plus 的 `#{}` 已经做了预处理，不需要额外用 AOP。
- **参数校验**：直接用 `@Valid` + Validation 注解即可，不推荐用 AOP 实现，因为 Validation 框架更成熟、更全面。
- **限流**：需求中 AI 的 20 次/天调用限制，本质是业务逻辑，建议直接在 Service 层用 Redis 计数器实现，AOP 在这里性价比不高。
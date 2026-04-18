# Campus AI Lost and Found Platform - Backend Overview

## 🚀 技术栈
- **核心框架**: Spring Boot 3.5.13
- **持久层**: MyBatis-Plus 3.5.10.1 (MySQL 5.7/8.0)
- **缓存与限流**: Redis (Spring Data Redis + RedisTemplate)
- **安全鉴权**: JWT (jjwt) + BCrypt (Spring Security Crypto)
- **日志**: SLF4J + Logback (按天滚动，保留30天，记录TraceId)
- **工具库**: Lombok, FastJSON2, Apache Commons Lang3
- **环境配置**: me.paulschwarz:spring-dotenv (从 .env 加载环境变量)

## 📁 包职责说明
- `annotation`: 自定义注解 (鉴权、幂等、AI限流)
- `aspect`: AOP切面 (日志记录、权限校验、幂等性检查、AI限流)
- `common`: 通用基础类 (返回结果、错误码、业务异常、TraceId上下文)
- `config`: 项目配置类 (MyBatis-Plus、Redis、Security、WebMvc、线程池)
- `controller`: 接口层 (RESTful 风格)
- `interceptor`: 拦截器 (TraceId 生成与清理)
- `mapper`: 数据库访问层 (MyBatis Mapper 接口)
- `model`: 领域模型
  - `entity`: 数据库实体类 (与表结构一一对应)
  - `dto`: 数据传输对象 (接收前端输入)
  - `vo`: 视图对象 (返回给前端的数据)
- `service`: 业务逻辑层 (接口 + Impl)
  - `ai`: AI 相关功能接口预留
- `util`: 通用工具类 (JWT、正则、文件上传、密码加密)

## 🏗️ 架构设计与协作
1. **请求流转**: 请求进入后，`TraceIdInterceptor` 生成 TraceId 放入 MDC。`LogAspect` 记录请求参数。
2. **鉴权校验**: `@RequireAuth` 注解通过 `AuthAspect` 在方法执行前校验 JWT 并在 ThreadLocal 中绑定用户信息。
3. **业务处理**: Service 层处理核心逻辑，使用 MyBatis-Plus 进行持久化，涉及写操作使用 `@Transactional` 保证原子性。
4. **分页优化**: 
   - 首页信息流采用 **游标分页 (Cursor Pagination)** 解决深分页性能问题并防止重复数据。
   - 管理后台采用 **子查询延迟关联 (Delayed Association)** 优化跳页查询性能。
5. **幂等性保障**: 采用 **Token 机制** 防止重复提交，并在数据库层设置 **联合唯一索引** (举报功能) 作为兜底。
6. **缓存策略**: 
   - 使用 Spring Cache 缓存热点搜索和首页信息流。
   - 使用 Redis Bitmap 统计每日活跃用户。
7. **AI 扩展性**: 定义了 `AiService`、`AiImageService` 接口，预留了 `ai.enabled` 配置开关和异步处理线程池，方便后期接入 DeepSeek/GPT 等模型。

## 🛠️ 启动说明
1. 确保 MySQL 和 Redis 已启动。
2. 根目录下创建 `.env` 文件并配置数据库及 Redis 连接信息 (参考 `.env.example`)。
3. 执行 `mvn clean install` 安装依赖。
4. 运行 `CampusAiLostAndFoundApplication`。
5. API 文档访问: (建议配套使用 ApiFox 导入 Swagger 文档)。

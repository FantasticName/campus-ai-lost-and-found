# 校园 AI 失物招领平台 (Campus AI Lost and Found)

## 🌟 项目简介
本项目是一个基于 **Spring Boot 3.5 + Vue 3** 开发的校园失物招领平台。
通过引入 **AI 辅助功能** (预留扩展)，提升物品描述补全、自动分类及匹配效率。
系统具备完善的用户体系、信息流展示、评论互动、举报审核及管理员看板，并针对高并发场景进行了 **Redis 缓存、游标分页、AOP 幂等性** 等性能与安全优化。

## 📂 项目结构
- `backend/`: 后端工程 (Maven, JDK 17+)
- `frontend/`: 前端工程 (Vite, Vue 3, Element Plus)
- `sql/`: 数据库初始化脚本

## 🚀 快速启动

### 1. 后端启动
1. 确保 MySQL (5.7/8.0) 和 Redis 已启动。
2. 导入 `backend/sql/schema.sql` 到 MySQL。
3. 在 `backend/` 目录下创建 `.env` 文件，配置数据库和 Redis 连接：
   ```env
   DB_URL=jdbc:mysql://localhost:3306/campus_lost_found
   DB_USERNAME=root
   DB_PASSWORD=your_password
   REDIS_HOST=localhost
   REDIS_PORT=6379
   JWT_SECRET=your_jwt_secret_key
   ```
4. 执行 `mvn spring-boot:run` 或运行 `CampusAiLostAndFoundApplication.java`。

### 2. 前端启动
1. 进入 `frontend/` 目录。
2. 执行 `npm install` 安装依赖。
3. 执行 `npm run dev` 启动。
4. 访问 `http://localhost:5173`。

### 3. Nginx 配置 (动静分离)
建议配置 Nginx 代理静态图片资源：
```nginx
location /uploads/ {
    alias /path/to/your/backend/uploads/;
    expires 30d;
}
```

## 🛡️ 核心特性
- **性能优化**: 瀑布流游标分页、MyBatis-Plus 延迟关联查询、Redis 缓存热点数据。
- **安全性**: BCrypt 密码加密、JWT 鉴权、AOP 幂等性 Token 校验、SQL 注入防护、XSS 防御。
- **高可用**: 全局异常处理、AOP 详细日志记录、TraceId 全链路追踪。
- **统计分析**: 基于 Redis Bitmap 的日活跃用户统计。
- **AI 扩展**: 预留 AI 描述生成、多模态图片识别、周报总结接口及限流切面。

## 📝 开发者
- **Author**: FantasticName
- **Date**: 2026-04-15

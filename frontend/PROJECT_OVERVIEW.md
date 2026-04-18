# Campus AI Lost and Found Platform - Frontend Overview

## 🚀 技术栈
- **核心框架**: Vue 3.5.13 (Composition API)
- **构建工具**: Vite 6.0.5
- **状态管理**: Pinia (用于用户状态存储)
- **路由管理**: Vue Router 4.5.0
- **UI 组件库**: Element Plus (响应式设计，适配 PC/移动端)
- **网络请求**: Axios (配置请求/响应拦截器，统一错误处理)
- **图标库**: @element-plus/icons-vue

## 📁 目录结构说明
- `api/`: 接口模块化管理
  - `axios.js`: 基础配置、Token 拦截、错误统一提示
  - `user.js/item.js/admin.js...`: 按业务模块划分的 API
- `components/`: 复用组件
- `router/`: 路由配置 (包含登录拦截、权限校验)
- `store/`: 状态中心 (用户基础信息、权限状态)
- `views/`: 页面组件
  - `Home.vue`: 首页，瀑布流信息流，游标分页加载
  - `Login.vue/Register.vue`: 登录注册，包含表单正则校验
  - `Publish.vue`: 发布信息，集成图片上传与幂等性 Token
  - `ItemDetail.vue`: 详情页，集成无限嵌套评论与举报功能
  - `Profile.vue`: 个人中心，修改资料与密码
  - `Admin.vue`: 管理员看板，统计数据展示、用户/信息/举报管理

## 🏗️ 架构设计与协作
1. **认证流程**: 登录成功后将 JWT 存入 `localStorage`，后续所有 API 请求在 `axios` 拦截器中自动注入 `Authorization` 头。
2. **表单安全**:
   - **正则校验**: 前端同步后端规则 (手机、邮箱、密码长度)，减少无效请求。
   - **防重复提交**: 在发布和举报页面，提交前先向后端申请一次性 `X-Submit-Token`，随请求发送，由后端切面进行校验。
3. **分页优化**:
   - **首页**: 监听滚动或手动点击“加载更多”，传递 `cursor` (最后一条记录的时间戳) 实现游标分页，保证数据流动的平滑性。
   - **管理端**: 使用 Element Plus 的分页组件，配合后端的分页接口进行传统分页。
4. **动静分离**: 图片上传接口返回相对路径，前端拼接 `/uploads/` 前缀通过 Nginx 代理访问静态资源。
5. **权限控制**: 路由元信息 `meta` 定义 `requiresAuth` 和 `requiresAdmin`，在导航守卫中进行跳转拦截。

## 🛠️ 启动说明
1. 确保已安装 Node.js (推荐 v18+)。
2. 进入 `frontend` 目录。
3. 执行 `npm install` 安装依赖。
4. 修改 `vite.config.js` 中的 `proxy` 目标为后端 API 地址 (默认 http://localhost:8080)。
5. 执行 `npm run dev` 启动开发服务器。
6. 执行 `npm run build` 进行生产环境打包。

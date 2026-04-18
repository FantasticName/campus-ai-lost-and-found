# 校园 AI 失物招领平台 - API 接口文档

## 1. 说明

- **基础路径**: `http://localhost:8080` (默认)
- **统一返回格式**:
  ```json
  {
    "code": 0,
    "data": {},
    "message": "ok"
  }
  ```
- **鉴权方式**: 请求头携带 `Authorization: <token>`

***

## 2. 用户接口 (UserController)

基础路径: `/user`

### 2.1 用户注册
- **URL**: `/register`
- **Method**: `POST`
- **参数**: `UserRegisterDTO` (JSON)
  - `username`: String (必填，4-16位字母数字下划线)
  - `email`: String (必填)
  - `phone`: String (必填)
  - `password`: String (必填，6-12位)
  - `checkPassword`: String (必填)
- **返回**: `Result<Long>` (用户 ID)

### 2.2 用户登录

- **URL**: `/login`
- **Method**: `POST`
- **参数**: `UserLoginDTO` (JSON)
  - `account`: String (必填，邮箱或手机号)
  - `password`: String (必填)
- **返回**: `Result<UserVO>`
  - `id`: Long
  - `username`: String
  - `nickname`: String
  - `avatar`: String
  - `role`: String
  - `token`: String (登录凭证)

### 2.3 获取当前登录用户

- **URL**: `/current`
- **Method**: `GET`
- **鉴权**: 需要登录
- **返回**: `Result<UserVO>`

### 2.4 更新个人信息
- **URL**: `/update`
- **Method**: `POST`
- **鉴权**: 需要登录
- **参数**: `UserUpdateDTO` (JSON)
  - `nickname`: String (可选，2-20位)
  - `avatar`: String (可选)
  - `phone`: String (可选)
  - `email`: String (可选)
- **返回**: `Result<UserVO>` (返回更新后的最新信息)

### 2.5 上传头像并更新

- **URL**: `/avatar`
- **Method**: `POST`
- **鉴权**: 需要登录
- **参数**: `file` (MultipartFile)
- **返回**: `Result<String>` (返回头像 URL 并直接更新到用户信息)

### 2.6 修改密码

- **URL**: `/password/update`
- **Method**: `POST`
- **鉴权**: 需要登录
- **参数**: `UserPasswordUpdateDTO` (JSON)
  - `oldPassword`: String (必填)
  - `newPassword`: String (必填)
  - `checkPassword`: String (必填)
- **返回**: `Result<Boolean>`

***

## 3. 失物招领信息接口 (ItemController)

基础路径: `/item`

### 3.1 发布信息

- **URL**: `/publish`
- **Method**: `POST`
- **鉴权**: 需要登录
- **参数**: `ItemCreateDTO` (JSON)
  - `itemName`: String (必填)
  - `description`: String
  - `location`: String (必填)
  - `type`: Integer (0-丢失, 1-捡到)
  - `images`: List<String>
- **返回**: `Result<Long>` (物品 ID)

### 3.2 列表查询 (Feed)

- **URL**: `/feed`
- **Method**: `GET`
- **参数**: `ItemQueryDTO` (Query)
  - `type`: Integer
  - `location`: String
  - `itemName`: String
  - `cursor`: Long (游标，上一条数据的时间戳)
  - `size`: Integer (每页数量)
- **返回**: `Result<List<ItemVO>>`

### 3.3 获取详情

- **URL**: `/{id}`
- **Method**: `GET`
- **参数**: `id` (路径参数)
- **返回**: `Result<ItemVO>`

***

## 4. 评论接口 (CommentController)

基础路径: `/comment`

### 4.1 发布评论

- **URL**: `/publish`
- **Method**: `POST`
- **鉴权**: 需要登录
- **参数**: (Query/Form)
  - `itemId`: Long (必填)
  - `content`: String (必填)
  - `parentId`: Long (可选)
- **返回**: `Result<Long>` (评论 ID)

### 4.2 获取评论列表

- **URL**: `/list/{itemId}`
- **Method**: `GET`
- **参数**: `itemId` (路径参数)
- **返回**: `Result<List<CommentVO>>` (包含嵌套回复)

***

## 5. 文件接口 (FileController)

基础路径: `/file`

### 5.1 上传文件

- **URL**: `/upload`
- **Method**: `POST`
- **鉴权**: 需要登录
- **参数**: `file` (MultipartFile)
- **返回**: `Result<String>` (文件相对路径)

***

## 6. 举报接口 (ReportController)

基础路径: `/report`

### 6.1 提交举报

- **URL**: `/submit`
- **Method**: `POST`
- **鉴权**: 需要登录
- **参数**: (Query/Form)
  - `itemId`: Long (必填)
  - `reason`: String (必填)
- **注意**: 接口已开启幂等性校验，防止重复提交
- **返回**: `Result<Long>` (举报 ID)

***

## 7. 管理员接口 (AdminController)

基础路径: `/admin`
鉴权: 需要管理员权限 (`RequireAuth("admin")`)

### 7.1 分页获取用户列表

- **URL**: `/user/page`
- **Method**: `GET`
- **参数**: `current`, `size`
- **返回**: `Result<Page<UserVO>>`

### 7.2 封禁/解封用户

- **URL**: `/user/ban`
- **Method**: `POST`
- **参数**: `userId`, `status` (0-正常, 1-封禁)
- **返回**: `Result<Boolean>`

### 7.3 分页获取物品列表

- **URL**: `/item/page`
- **Method**: `GET`
- **参数**: `current`, `size`
- **返回**: `Result<Page<Item>>`

### 7.4 删除物品

- **URL**: `/item/{id}`
- **Method**: `DELETE`
- **返回**: `Result<Boolean>`

### 7.5 分页获取举报列表

- **URL**: `/report/page`
- **Method**: `GET`
- **参数**: `current`, `size`
- **返回**: `Result<Page<Report>>`

### 7.6 审核举报

- **URL**: `/report/audit`
- **Method**: `POST`
- **参数**: `reportId`, `status` (1-通过, 2-驳回)
- **返回**: `Result<Boolean>`

### 7.7 获取平台统计数据

- **URL**: `/statistics`
- **Method**: `GET`
- **返回**: `Result<Map<String, Object>>`

***

## 8. 幂等性 Token 接口 (TokenController)

基础路径: `/token`

### 8.1 获取业务凭证

- **URL**: `/get`
- **Method**: `GET`
- **鉴权**: 需要登录
- **参数**: `businessType` (业务类型，如 "report")
- **返回**: `Result<String>` (Token 字符串，有效期 5 分钟)


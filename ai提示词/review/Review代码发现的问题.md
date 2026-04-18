# Review代码发现的问题



## 1. 建表语句



### 1.1用户表

- [ ] 

````SQL
`email` VARCHAR(128) NOT NULL COMMENT '邮箱',

 `phone` VARCHAR(16) DEFAULT NULL COMMENT '手机号',
````



- [ ] admin还能被封号的?

  ````sql
  `role` VARCHAR(16) DEFAULT 'user' COMMENT '角色：user/admin',
      `status` TINYINT DEFAULT 0 COMMENT '状态：0-正常，1-封禁',
  ````

  

- [ ] 逻辑删除 ? **( 失物表也有 )**

  ````SQL
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '是否删除：0-否，1-是',
  ````

- [ ] 为啥手机号不设置唯一key约束?

  ````sql
  PRIMARY KEY (`id`),
      UNIQUE KEY `uk_username` (`username`),
      UNIQUE KEY `uk_email` (`email`),
      KEY `idx_phone` (`phone`)
  ````

  

- [ ] 许多状态, 分类是否使用常量类 ? 



### 1.2 评论表 

- [ ] 嗯哼 ? 在为无限评论做准备  ?

  ````sql 
  `parent_id` BIGINT DEFAULT NULL COMMENT '父评论ID',
  ````

- [ ] -- 联合唯一索引：一个人对同一个帖子只能举报一次

  ````sql
     UNIQUE KEY `uk_item_user` (`item_id`, `user_id`),
  ````

  

## 2. 按功能Review

### 2.1 注册

- [ ] 目前是一定手机邮箱都得写吗 ? 可不可以只写一个
- [ ] 用户名没有长度校验

- [ ] username 和 nickname一样(service层)

- [ ] 默认是注册为普通用户, 管理员怎么注册


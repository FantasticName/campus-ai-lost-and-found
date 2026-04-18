# AI相关功能保留扩展空间



## 一、包结构预留（推荐）

在现有基础上新增以下包，今天先建好空接口或骨架类：

text

```
com.yourproject
├── controller
├── service
│   ├── impl
│   └── ai              // 新增AI服务包，今天放接口定义
│       ├── AiService.java
│       ├── AiImageService.java
│       ├── AiSummaryService.java
│       └── impl        // 明天实现
├── config
│   └── AiConfig.java   // 预留AI配置类
├── model
│   └── dto
│       └── ai          // AI相关DTO
│           ├── AiChatRequest.java
│           ├── AiChatResponse.java
│           └── AiImageAnalysisResult.java
├── util
│   └── ai              // AI工具类（HTTP客户端、流式处理）
│       ├── AiHttpClient.java
│       └── SseEmitterUtil.java
└── aspect
    └── AiRateLimitAspect.java  // 限流切面（今天建空壳）
```



------

## 二、配置隔离（关键）

在 `application.yml` 中预留配置块，**今天不填真实值，用占位符**，明天只需填入API Key即可启用。

yaml

```
# application.yml
ai:
  enabled: false                    # 今天设为false，明天改为true
  provider: deepseek                # deepseek / zhipu / openai
  api-key: ${AI_API_KEY:}           # 从环境变量读取，不硬编码
  base-url: https://api.deepseek.com/v1
  model:
    chat: deepseek-chat
    vision: glm-4v-flash            # 多模态模型
  timeout: 30000                    # 30秒超时
  retry:
    max-attempts: 2
  rate-limit:
    daily-calls: 20                 # 每人每天限制
```



创建对应的配置属性类（今天写好）：

java

```
@Data
@ConfigurationProperties(prefix = "ai")
@Component
public class AiProperties {
    private boolean enabled = false;
    private String provider = "deepseek";
    private String apiKey;
    private String baseUrl;
    private ModelConfig model = new ModelConfig();
    private int timeout = 30000;
    private RateLimit rateLimit = new RateLimit();
    
    @Data
    public static class ModelConfig {
        private String chat;
        private String vision;
    }
    
    @Data
    public static class RateLimit {
        private int dailyCalls = 20;
    }
}
```



------

## 三、核心服务接口定义（今天写好，明天实现）

### 3.1 主AI服务接口

java

```
package com.yourproject.service.ai;

public interface AiService {
    
    /**
     * 生成物品描述（异步）
     * @param itemName 物品名称
     * @return 生成的描述文本
     */
    CompletableFuture<String> generateDescription(String itemName);
    
    /**
     * 流式对话（用于聊天模块）
     * @param sessionId 会话ID（用于上下文隔离）
     * @param userMessage 用户消息
     * @return SSE流
     */
    Flux<String> streamChat(String sessionId, String userMessage);
    
    /**
     * 根据描述搜索最匹配的失物（AI匹配功能）
     * @param description 用户输入的丢失描述
     * @return 匹配的物品ID列表，按相关性排序
     */
    List<Long> searchMatchItems(String description);
}
```



### 3.2 图片识别接口（多模态）

java

```
package com.yourproject.service.ai;

public interface AiImageService {
    
    /**
     * 分析图片，识别物品类别和特征
     * @param imageBase64 图片Base64编码
     * @return 识别结果（类别、颜色、描述等）
     */
    AiImageAnalysisResult analyzeImage(String imageBase64);
}
```



### 3.3 定时总结接口

java

```
package com.yourproject.service.ai;

public interface AiSummaryService {
    
    /**
     * 生成本周失物招领总结报告
     * 由定时任务调用
     */
    void generateWeeklySummary();
}
```



------

## 四、在现有业务代码中埋入“钩子”

在今天的业务代码中，调用AI的地方先写一个**空实现或条件判断**，明天替换为真实调用。

### 示例1：发布物品时自动生成描述

java

```
@Service
public class LostItemServiceImpl implements LostItemService {
    
    @Autowired
    private AiService aiService;  // 今天注入的是空实现
    
    @Autowired
    private AiProperties aiProperties;
    
    @Override
    public void publishLostItem(LostItemDTO dto) {
        // 1. 保存物品信息到数据库
        LostItem item = new LostItem();
        BeanUtils.copyProperties(dto, item);
        
        // 2. 如果描述为空或过短，且AI功能已启用，异步生成描述
        if (StringUtils.isEmpty(dto.getDescription()) || dto.getDescription().length() < 10) {
            if (aiProperties.isEnabled()) {
                // 明天实现：调用AI生成描述，并更新item
                aiService.generateDescription(dto.getItemName())
                    .thenAccept(desc -> {
                        item.setDescription(desc);
                        lostItemMapper.updateById(item);
                    });
            } else {
                // 今天：设置默认占位描述，保证业务跑通
                item.setDescription("该物品待补充描述");
            }
        }
        
        lostItemMapper.insert(item);
    }
}
```



### 示例2：管理端定时总结的定时任务骨架

java

```
@Component
@EnableScheduling
public class ScheduledTasks {
    
    @Autowired
    private AiProperties aiProperties;
    
    @Autowired(required = false)  // 今天为空，不强制注入
    private AiSummaryService aiSummaryService;
    
    @Scheduled(cron = "0 0 3 * * SUN")  // 每周日凌晨3点
    public void weeklyAiSummary() {
        if (aiProperties.isEnabled() && aiSummaryService != null) {
            aiSummaryService.generateWeeklySummary();
        }
    }
}
```



------

## 五、为异步和流式输出预留基础设施

### 5.1 启用异步支持

在启动类或配置类上添加 `@EnableAsync`：

java

```
@SpringBootApplication
@EnableAsync
@EnableScheduling
public class Application {
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
```



### 5.2 配置异步线程池（今天写好，明天复用）

java

```
@Configuration
@EnableAsync
public class AsyncConfig implements AsyncConfigurer {
    
    @Override
    public Executor getAsyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);
        executor.setMaxPoolSize(10);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("ai-async-");
        executor.initialize();
        return executor;
    }
}
```



### 5.3 预留会话存储接口

为了明天的“上下文功能”和“会话隔离”，今天定义一个 `ChatMemoryService` 接口：

java

```
package com.yourproject.service.ai;

public interface ChatMemoryService {
    
    /**
     * 保存对话消息
     * @param sessionId 会话ID（用户ID或物品ID+用户ID组合）
     * @param role user/assistant
     * @param content 消息内容
     */
    void saveMessage(String sessionId, String role, String content);
    
    /**
     * 获取会话历史（最近N条）
     */
    List<ChatMessage> getHistory(String sessionId, int limit);
    
    /**
     * 清除会话历史
     */
    void clearHistory(String sessionId);
}
```



明天你可以用 `Redis` 实现该接口，今天只需定义。

------

## 六、为限流AOP留好注解和切面骨架

今天创建注解和空切面，明天填入Redis计数逻辑：

java

```
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AiRateLimit {
    int value() default 20;  // 每天限制次数
}
```



java

```
@Aspect
@Component
@ConditionalOnProperty(name = "ai.enabled", havingValue = "true")  // 只在启用AI时生效
public class AiRateLimitAspect {
    
    @Around("@annotation(aiRateLimit)")
    public Object checkRateLimit(ProceedingJoinPoint joinPoint, AiRateLimit aiRateLimit) throws Throwable {
        // 明天实现：从Redis获取用户今日调用次数，超限抛异常
        return joinPoint.proceed();
    }
}
```



------

## 七、异常处理预留

在今天的全局异常处理器中，预留AI相关的异常类型：

java

```
@RestControllerAdvice
public class GlobalExceptionHandler {
    
    // AI调用超时异常
    @ExceptionHandler(AiTimeoutException.class)
    public Result handleAiTimeout(AiTimeoutException e) {
        return Result.error("AI服务响应超时，请稍后重试");
    }
    
    // AI限流异常
    @ExceptionHandler(AiRateLimitExceededException.class)
    public Result handleRateLimit(AiRateLimitExceededException e) {
        return Result.error("今日AI调用次数已达上限，请明天再试");
    }
    
    // 通用AI异常
    @ExceptionHandler(AiException.class)
    public Result handleAiException(AiException e) {
        log.error("AI服务异常", e);
        return Result.error("AI服务暂时不可用");
    }
}
```



------

## 八、数据库表预留字段

如果今天建表，在物品表、用户表预留AI相关字段：

sql

```
CREATE TABLE lost_item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    item_name VARCHAR(100),
    description TEXT,
    ai_generated_description TEXT,          -- AI生成的描述
    ai_category VARCHAR(50),                 -- AI分类（日用品/证件/电子）
    ai_features JSON,                        -- AI识别的特征（颜色、标记等）
    ...
);

CREATE TABLE ai_chat_history (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    session_id VARCHAR(64),                  -- 会话ID
    user_id BIGINT,
    role VARCHAR(20),                        -- user/assistant
    content TEXT,
    create_time DATETIME
);
```



------

## 九、总结：今天的开发节奏

| 步骤 | 具体操作                             | 耗时     |
| :--- | :----------------------------------- | :------- |
| 1    | 按上述结构建包，复制接口和配置类代码 | 20分钟   |
| 2    | 在业务代码中添加AI条件判断钩子       | 30分钟   |
| 3    | 配置异步线程池和`@EnableAsync`       | 5分钟    |
| 4    | 数据库建表时预留AI字段               | 10分钟   |
| 5    | 正常开发其他基础功能，完全不碰AI实现 | 剩余时间 |

明天你只需要：

1. 将 `application.yml` 中 `ai.enabled` 改为 `true` 并填入真实 API Key
2. 实现 `AiService`、`AiImageService` 等接口
3. 在限流切面中补充 Redis 计数逻辑
4. 前端对接流式接口

就能无缝接入所有AI功能，且不会影响今天已完成的基础业务。
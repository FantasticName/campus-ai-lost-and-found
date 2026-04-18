# Redis



### 1. 基础

#### 1.1 如何在java代码中操作Redis , 用哪种方法

> ### 一、Spring Cache 与 RedisTemplate 的职责划分
>
> | 场景类型                    | 具体功能                                                     | 推荐工具                         | 核心理由                                                     |
> | :-------------------------- | :----------------------------------------------------------- | :------------------------------- | :----------------------------------------------------------- |
> | **简单、统一 TTL 的查询**   | 失物详情、物品分类列表、用户个人信息                         | **Spring Cache (`@Cacheable`)**  | 代码量极小，一个注解搞定。这些数据对 TTL 不敏感，用统一的 30 分钟过期足够。 |
> | **需要短 TTL 的空值缓存**   | 防止缓存穿透的空值占位符                                     | **RedisTemplate**                | Spring Cache 无法单独为空值设置 1 分钟的 TTL，必须手动控制。 |
> | **写操作后的缓存清理**      | 更新/删除物品后使缓存失效                                    | **Spring Cache (`@CacheEvict`)** | 语义清晰，自动根据 Key 删除。配合 `beforeInvocation` 等属性灵活控制。 |
> | **复杂数据结构操作**        | AI 调用次数限流（计数器）、置顶排序（ZSET）、布隆过滤器初始化 | **RedisTemplate**                | Spring Cache 只支持简单的 `ValueOps`，无法操作 ZSET、Bitmap 或执行 `INCR`。 |
> | **需要精确控制 TTL 的缓存** | 平台统计数据（1 小时过期）、热点列表（10 分钟过期）          | **RedisTemplate**                | Spring Cache 的 TTL 是全局统一的，无法按 Key 区分，手动写更灵活。 |



> ### 二、整合的关键细节（避坑指南）
>
> 1. **Key 的命名空间不要冲突**
>
>    - Spring Cache 生成的 Key 默认格式是 `value::key`，例如 `lostItem::1`。
>    - 你用 `RedisTemplate` 手动存的 Key 应该设计成 `project:module:business:id`，例如 `lost:hot:item:1`，避免互相覆盖。
>
> 2. **统一序列化方式**
>
>    - Spring Cache 默认用 **JDK 序列化**，存到 Redis 里是一堆乱码，**RedisTemplate 读不出来**。
>    - **解决方案**：配置 `RedisCacheManager` 使用 `Jackson2JsonRedisSerializer` 或 `StringRedisSerializer`，确保两者都用 JSON 字符串存储。
>
>    java
>
>    ```
>    @Bean
>    public RedisCacheManager cacheManager(RedisConnectionFactory factory) {
>        RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
>                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
>                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(new GenericJackson2JsonRedisSerializer()));
>        return RedisCacheManager.builder(factory).cacheDefaults(config).build();
>    }
>    ```
>
>    
>
> 3. **`@CacheEvict` 与手动删除的配合**
>
>    - 如果你的某个方法里既用了 `@Cacheable` 存数据，又手动用 `RedisTemplate` 存了同一份数据（比如不同 TTL 的副本），记得在更新时**同时清除两边的缓存**。
>    - `@CacheEvict` 只清除 Spring Cache 管理的 Key，你手动存的 Key 需要用 `redisTemplate.delete()` 再删一次。
>
> ------
>
> ### 四、实战操作顺序建议
>
> 1. **先跑通 Spring Cache**：把失物详情、列表等简单接口用 `@Cacheable` 实现，感受缓存生效的快感。
> 2. **再引入 RedisTemplate**：单独写一个 `RedisUtil` 类，封装你需要的 `set/get/increment/zset` 方法。
> 3. **逐个替换高级场景**：先做**限流计数器**，再做**置顶 ZSET**，最后用 RedisTemplate 重写**空值缓存防穿透**的逻辑。
> 4. **统一 Key 前缀和序列化**：最后花 10 分钟调整配置，确保 `redis-cli` 里看到的是可读的 JSON。





#### 1.2 不同业务的TTL如何设计





### 2. 缓存穿透

- 用**Guava方案**实现一个布隆过滤器 . **定期（比如每天凌晨）在后台重建一次布隆过滤器**。

>  布隆过滤器有一个特点：往里面加东西容易，但**没法直接删除**，也就是不支持反向操作。比如你的项目里删除了一个失物信息，但布隆过滤器并不知道，依然会判断这个ID“可能存在”。



- 数据库查到空值也加载到缓存中





### 3. 缓存雪崩

1. **过期时间随机化**：针对所有缓存 Key 设置基础 TTL外加随机扰动值（0-300秒），防止大量 Key 在同一时刻失效造成缓存雪崩。

2. **连接池熔断**：在 Lettuce 客户端配置 `block-when-exhausted: false` 与连接超时 2s 参数。当 Redis 服务不可用时，连接池立即抛出异常而非阻塞等待，实现**快速失败**。

   > ````yml
   > spring:
   >   data:
   >     redis:
   >       host: localhost
   >       port: 6379
   >       timeout: 2000ms          # 【关键1】连接超时：2秒连不上就报错
   >       lettuce:
   >         pool:
   >           max-active: 8
   >           max-idle: 8
   >           min-idle: 0
   >           max-wait: 1000ms      # 【关键2】等待连接池：1秒拿不到连接就报错
   >           # 【关键3】连接池耗尽策略：直接抛异常，不阻塞等待（快速失败）
   >           block-when-exhausted: false 
   > ````

3. ( 可选 ) ( 可能用到 AOP ) **业务降级**：在核心查询逻辑中，通过 `ping` 命令探活机制判断 Redis 健康状态。若 Redis 宕机，直接返回友好错误提示，**严格禁止请求穿透至 MySQL**，保障数据库在极端情况下的存活性。





### 4. 缓存击穿 - 互斥锁

`synchornized`包裹代码块解决. 

> 综合解决缓存穿透和缓存击穿的伪代码

````java
// 解决穿透的伪代码
public Item getItem(String id) {
    if (!bloomFilter.mightContain(id)) {
        return null; 
    }

    
    Item item = redis.get(id);
    if (item == null) {
        // 注意！这里也是用 synchronized 锁住 ID 对应的字符串！
        synchronized (("lock_" + id).intern()) {
            // 双重检查：排队进来后，再看一次缓存有没有（万一前面排队的人已经查完数据库存好了）
            item = redis.get(id);
            if (item == null) {
                item = db.query(id);
                if (item == null) {
                    redis.setex(id, 60, "空值占位符"); // 防止穿透
                } else {
                    redis.set(id, item);
                }
            }
        }
    }
    return item;
}
````

> 细节 : 
>
> 1.  .intern()要求去字符串常量池找
> 2. ("lock_" + id).intern() 作为`锁`,减少synchornized的粒度





### 5. 缓存更新策略(更新数据库+删除缓存)

#### 5.1 原子性

java

```java
// 极其简单但有效的本地重试（完全满足课设要求）
public void deleteCacheWithRetry(String key) {
    int retryCount = 3;  // 实际开发用常量替代,不要写魔法值!!
    while (retryCount > 0) {
        try {
            redisTemplate.delete(key);
            break; // 删除成功，退出循环
        } catch (Exception e) {
            retryCount--;
            if (retryCount == 0) {
                log.error("缓存删除最终失败，Key: {}，请检查 Redis 状态", key);
                
            }
        }
    }
}
```



> “考虑到本项目为单体架构，引入消息队列会增加不必要的系统复杂度。因此我采用了**带有限次重试的本地删除策略**，并配合 **TTL 过期机制**作为最终一致性兜底。这种方案在保证数据最终一致性的同时，控制了架构的复杂度。”

#### 5.2 线程安全

- 先修改数据库, 再删缓存

- `synchornized`包裹代码块解决. ( 单体只有一个JVM )





### 6. 限流计数器（对应项目进阶需求中的AI 调用限制）

**通俗理解：** 就是一个**带自动清零功能的计数器**。

**场景还原：**
项目需求文档 **3.2.7 AI进阶** 里明确要求：

> *“每个用户每天只能调用 AI 分析 20 次，防止恶意刷接口导致费用超支”*

**用 Redis 怎么做？**
你不需要自己去写“每天凌晨清零”的定时任务。Redis 的 `INCR` 命令配合 `EXPIRE` 命令，天然支持这种需求。

**核心逻辑（伪代码）：**

java

```
// 用户 ID 为 1001 的用户今天调用 AI
public boolean canUseAI(Long userId) {
    String key = "ai:limit:" + userId + ":" + LocalDate.now(); // Key: ai:limit:1001:2026-04-14
    Long count = redisTemplate.opsForValue().increment(key);    // 每调用一次，数字 +1
    
    if (count == 1) {
        // 第一次调用时，设置这个 Key 在今天晚上 23:59:59 过期（自动清零）
        redisTemplate.expireAt(key, getEndOfDay()); 
    }
    
    return count <= 20; // 返回 true 表示还可以调用，false 表示次数用完了
}
```



**为什么叫“限流”？** 因为它限制了流量（Limit Flow）。**为什么叫“计数器”？** 因为本质就是记录 `count++`。

------

### 7. ZSET 实现 置顶功能 (**3.1.2 信息置顶功能** 里要求：*“置顶信息显示在列表最上方，置顶时间限制（如 24 小时）”*)

**通俗理解：** ZSET 就是一个**自带排名的 Set 集合**。

- 普通 Set：`{"张三", "李四", "王五"}` —— 没有顺序。
- ZSET：`{"张三": 100分, "李四": 90分, "王五": 80分}` —— 每个元素绑定一个**分数**，Redis 自动按分数从低到高排序。

**场景还原：**
项目需求文档 **3.1.2 信息置顶功能** 里要求：

> *“置顶信息显示在列表最上方，置顶时间限制（如 24 小时）”*

**用 ZSET 怎么做？**

- **分数 = 置顶结束时间的时间戳**（毫秒数）。
- 分数越大，表示置顶越晚结束。
- 查询时，Redis 可以直接返回分数最大（即最晚结束）的前 N 条数据。

**核心逻辑（伪代码）：**

java

```
// 1. 管理员同意置顶物品 ID=888
public void topItem(Long itemId) {
    String key = "top:lost:items";
    long expireTime = System.currentTimeMillis() + 24 * 60 * 60 * 1000; // 24小时后
    redisTemplate.opsForZSet().add(key, itemId.toString(), expireTime);
}

// 2. 获取当前所有还在置顶有效期内的物品 ID
public Set<String> getTopItemIds() {
    String key = "top:lost:items";
    long now = System.currentTimeMillis();
    // 查出分数 >= 当前时间 的所有 ID（即还没过期的），按分数从高到低排序（倒序）
    return redisTemplate.opsForZSet().rangeByScore(key, now, Double.MAX_VALUE);
}
```



**为什么用 ZSET？** 因为它帮你自动完成了**排序 + 过期判断**两件事，比你从数据库 `SELECT ... WHERE expire_time > NOW() ORDER BY expire_time DESC` 要**快得多**。





### 8. 缓存热点数据的分页

Redis缓存热门地点/关键词的分页结果：

java

```
@Cacheable(value = "itemPage", key = "#queryDTO.toString()")
public Page<ItemVO> queryPage(ItemQueryDTO queryDTO) { ... }
```



并设置较短过期时间（如5分钟）。







1. **失物/拾物信息列表（最常见）**：这是项目的首页，被频繁访问。将这些数据存入Redis，可以极大提升加载速度，并降低数据库压力。
2. **管理员平台统计数据**：统计信息（如信息总数、活跃用户数）计算可能较耗时。将结果缓存在Redis中，设置例如1小时过期，期间所有管理员查看报表都从缓存读取，无需重复计算。
3. **高频搜索关键词**：用户可以缓存或统计用户最常搜索的物品名称（如“校园卡”），直接在Redis中快速返回，优化搜索体验。
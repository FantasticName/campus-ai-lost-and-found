我们来逐块详细解释这份代码。我会先介绍背景知识，再结合具体代码片段说明它是如何解决缓存穿透、击穿、雪崩以及保证数据一致性的，最后讲解游标分页的逻辑。

## 一、代码整体背景

这个 `ItemServiceImpl` 类负责校园失物招领平台中“物品”相关的业务逻辑，比如发布、查询列表、查询详情、修改、删除。为了提高性能和应对高并发访问，代码引入了 **Redis 缓存** 和 **布隆过滤器**，并针对缓存可能遇到的问题（穿透、击穿、雪崩）做了防御。

------

## 二、类变量和初始化

java

```java
private static final String NULL_ITEM_PLACEHOLDER = "NULL_ITEM";
private static final String ITEM_DETAIL_CACHE_PREFIX = "itemDetail::";
private static final String ITEM_FEED_CACHE_VALUE = "itemFeed";

private volatile BloomFilter<Long> itemIdBloomFilter;
```



- `NULL_ITEM_PLACEHOLDER`：用于空值缓存的特殊标记，防止缓存穿透。
- `ITEM_DETAIL_CACHE_PREFIX`：详情缓存的 key 前缀，比如 `itemDetail::1`。
- `ITEM_FEED_CACHE_VALUE`：Feed 列表缓存的名称（对应 `@Cacheable` 的 `value`）。
- `itemIdBloomFilter`：Guava 的布隆过滤器，存储所有有效物品 ID，用于快速拦截不存在的 ID。

java

```java
@PostConstruct
public void init() {
    rebuildBloomFilter();
}
```



`@PostConstruct` 表示这个 `init()` 方法会在 Spring 创建完 Bean 后自动执行一次，用来初始化布隆过滤器。

java

```java
public synchronized void rebuildBloomFilter() {
    // 从数据库查出所有物品的 ID（注意：因为用了软删除，查出的都是有效物品）
    List<Item> items = this.list(new LambdaQueryWrapper<Item>().select(Item::getId));
    // 创建一个布隆过滤器，预计插入 10000 条数据，误判率 0.01
    BloomFilter<Long> filter = BloomFilter.create(Funnels.longFunnel(), 10000, 0.01);
    for (Item item : items) {
        filter.put(item.getId());
    }
    this.itemIdBloomFilter = filter;
}
```



这个方法从数据库加载所有物品 ID，放入布隆过滤器。`synchronized` 保证线程安全。**注意**：布隆过滤器只能判断“一定不存在”或“可能存在”，删除物品后布隆过滤器不会立即更新，需要依赖定时任务重建（代码中未展示定时任务，但预留了方法）。

------

## 三、发布物品与缓存删除策略

java

```java
@Override
@Transactional
public long publishItem(ItemCreateDTO itemCreateDTO, Long userId) {
    // ... 参数校验、转换实体、保存数据库
    this.save(item);
    // 更新布隆过滤器，新 ID 加入
    if (itemIdBloomFilter != null) {
        itemIdBloomFilter.put(item.getId());
    }
    // 事务提交后删除缓存
    // 传null不删除具体某个物品详情的缓存,只删除Feed缓存.
    // 传了id,既删除这个物品id的详情缓存,又删除Feed缓存.
    deleteCacheAfterCommit(null);
    return item.getId();
}
```



**核心缓存处理**：`deleteCacheAfterCommit(null)`。它做了什么？

java

```java
private void deleteCacheAfterCommit(Long id) {
    if (TransactionSynchronizationManager.isActualTransactionActive()) {
        // 如果当前有事务，注册一个事务提交后的回调
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                if (id != null) {
                    deleteCacheWithRetry(ITEM_DETAIL_CACHE_PREFIX + id);
                }
                clearFeedCache(); // 清除所有 Feed 缓存
            }
        });
    } else {
        // 没有事务则直接删除
        if (id != null) {
            deleteCacheWithRetry(ITEM_DETAIL_CACHE_PREFIX + id);
        }
        clearFeedCache();
    }
}
```



**为什么要在事务提交后删除缓存？**
因为“先更新数据库，后删除缓存”是保证一致性的常见模式。如果缓存删除失败，数据库却已经提交成功，就会导致缓存中是旧数据。这里通过 `TransactionSynchronization` 确保 **数据库事务成功提交后才执行缓存删除**，避免了因缓存删除失败而数据库回滚的不一致。

**`deleteCacheWithRetry` 方法**：

java

```java
private void deleteCacheWithRetry(String key) {
    int retryCount = 3;
    while (retryCount > 0) {
        try {
            if (Boolean.TRUE.equals(redisTemplate.delete(key))) {
                return; // 删除成功
            }
        } catch (Exception e) { /* 记录日志 */ }
        retryCount--;
        TimeUnit.MILLISECONDS.sleep(100); // 短暂等待后重试
    }
    log.error("缓存删除重试耗尽，仍未成功: key={}", key);
}
```



通过本地重试 3 次来提高删除成功率，如果最终失败则记录错误日志，但数据最终一致性由缓存的 TTL（过期时间）兜底。

**清除 Feed 缓存**：

java

```java
private void clearFeedCache() {
    redisTemplate.delete(redisTemplate.keys(ITEM_FEED_CACHE_VALUE + "::*"));
}
```



Feed 列表是分条件查询的，不同条件对应不同的缓存 key。简单起见，当有新增、修改、删除时，直接清空所有以 `itemFeed::` 开头的 key，保证下次查询时重新从数据库加载最新数据。

------

## 四、查询 Feed 列表与游标分页

java

```java
@Override
@Cacheable(value = "itemFeed", key = "#queryDTO.toString()")
public List<ItemVO> queryFeed(ItemQueryDTO queryDTO) {
    // 降级探活：如果 Redis 不可用，直接抛异常，防止请求穿透到数据库
    if (!isRedisAvailable()) {
        throw new BusinessException(ErrorCode.SYSTEM_ERROR, "系统繁忙，请稍后重试");
    }
    // ... 构建查询条件
}
```



**`@Cacheable`**：Spring Cache 注解，表示方法结果会被缓存。`key` 是 `queryDTO.toString()`，即不同查询条件会生成不同的缓存 key。

**游标分页逻辑**：

java

```java
// 2. 游标分页
if (queryDTO.getCursor() != null) {
    queryWrapper.lt(Item::getCreateTime, queryDTO.getCursor());
}
// 3. 排序
queryWrapper.orderByDesc(Item::getIsTop)
            .orderByDesc(Item::getCreateTime);
// 4. 安全 LIMIT
int limitSize = queryDTO.getSize() == null ? 10 : Math.min(queryDTO.getSize(), 50);
queryWrapper.last("LIMIT " + limitSize);
```



- **游标**：前端每次请求会带上上一次返回的最后一条数据的 `createTime`（即 `cursor`）。
- `lt` 表示小于（`<`），即查询创建时间早于游标值的记录，实现“下拉加载更多”。
- 排序：先按 `isTop`（置顶）降序，再按 `createTime` 降序，保证置顶物品在最前面，并且最新的物品靠前。
- `LIMIT` 限制每次返回的数量，防止一次加载太多数据。

**优点**：游标分页避免了传统 `OFFSET` 分页在数据量大时的性能问题，因为游标分页始终可以利用索引进行范围查询。

**降级探活**：

java

```java
private boolean isRedisAvailable() {
    try {
        String ping = redisTemplate.getConnectionFactory().getConnection().ping();
        return "PONG".equalsIgnoreCase(ping);
    } catch (Exception e) {
        return false;
    }
}
```



在查询 Feed 前检查 Redis 是否存活。如果 Redis 挂了，直接返回错误提示，而不会让请求直接打到数据库，避免数据库被瞬间流量压垮（缓存雪崩的预防措施之一）。

------

## 五、获取物品详情 —— 缓存穿透与击穿的解决方案

java

```java
@Override
public ItemVO getItemVO(Long id) {
    // 1. 布隆过滤器拦截（防穿透）
    if (itemIdBloomFilter != null && !itemIdBloomFilter.mightContain(id)) {
        throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
    }

    
    // 先查缓存，缓存有就直接用（无论是真实数据还是空值标记），缓存没有才继续执行后面的互斥锁和数据库查询。
    String cacheKey = ITEM_DETAIL_CACHE_PREFIX + id;
    Object cachedObj = redisTemplate.opsForValue().get(cacheKey);
    if (cachedObj != null) {
        if (NULL_ITEM_PLACEHOLDER.equals(cachedObj)) {
            return null; // 空值缓存，表示数据库中也没有
        }
        return (ItemVO) cachedObj;
    }

    // 2. 互斥锁（防击穿）可以保证同一个 ID 的请求共用同一把锁，不同 ID 的请求互不影响。
    synchronized (("lock_item_" + id).intern()) {
        // 锁内再次检查缓存（双重检查），避免第一个请求查完数据库并写入缓存后，后续等待的请求仍然重复查库。
        cachedObj = redisTemplate.opsForValue().get(cacheKey);
        if (cachedObj != null) {
            if (NULL_ITEM_PLACEHOLDER.equals(cachedObj)) {
                return null;
            }
            return (ItemVO) cachedObj;
        }

        // 查数据库
        Item item = this.getById(id);
        if (item == null) {
            // 3. 写入空值缓存，过期时间 60 秒
            redisTemplate.opsForValue().set(cacheKey, NULL_ITEM_PLACEHOLDER, Duration.ofSeconds(60));
            return null;
        }

        ItemVO itemVO = convertToVO(item);
        redisTemplate.opsForValue().set(cacheKey, itemVO);
        return itemVO;
    }
}
```



**解决缓存穿透**：

- 步骤 1：用布隆过滤器快速判断 ID 是否存在。如果布隆过滤器说“一定不存在”，则直接返回，不查缓存也不查数据库。
- 步骤 3：当数据库也查不到时，向 Redis 写入一个特殊标记（`NULL_ITEM_PLACEHOLDER`），下次相同 ID 再来就能直接从缓存拿到这个标记，不再穿透到数据库。

**解决缓存击穿**：

- 步骤 2：使用 `synchronized` 对 ID 进行加锁。`("lock_item_" + id).intern()` 可以保证同一个 ID 的请求共用同一把锁，不同 ID 的请求互不影响。
- 锁内再次检查缓存（双重检查），避免第一个请求查完数据库并写入缓存后，后续等待的请求仍然重复查库。

------

## 六、修改和删除物品

java

```java
@Override
@Transactional
public boolean updateItem(Long id, ItemUpdateDTO itemUpdateDTO, Long userId) {
    // 权限校验...
    boolean result = this.updateById(item);
    if (result) {
        deleteCacheAfterCommit(id); // 同上，事务提交后删除详情缓存和 Feed 缓存
    }
    return result;
}
```



修改和删除操作同样调用 `deleteCacheAfterCommit`，保证数据一致性。

------

## 七、日期格式处理

在 `ItemQueryDTO` 中：

java

```java
@DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
private LocalDateTime startTime;

@DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
private LocalDateTime endTime;

@DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
private LocalDateTime cursor;
```



前端传递的日期字符串（如 `2026-04-01 00:00:00`）会自动转换为 `LocalDateTime` 类型，因为 Spring 默认不支持这种格式，所以必须用 `@DateTimeFormat` 指定格式。

------

## 八、总结：缓存三大问题的解决方案

| 问题           | 解决方案                                                     | 代码体现                                                     |
| :------------- | :----------------------------------------------------------- | :----------------------------------------------------------- |
| **缓存穿透**   | 1. 布隆过滤器拦截不存在 ID 2. 空值缓存（TTL 60s）            | `getItemVO` 中 `itemIdBloomFilter.mightContain(id)` 和 `NULL_ITEM_PLACEHOLDER` |
| **缓存击穿**   | 互斥锁 + 双重检查                                            | `getItemVO` 中 `synchronized` 块                             |
| **缓存雪崩**   | 1. 过期时间随机化（在 `RedisConfig` 中配置） 2. 连接池快速失败（`block-when-exhausted: false`） 3. 业务降级探活（`isRedisAvailable`） | `queryFeed` 开头检查 Redis 状态，不可用则直接报错            |
| **数据一致性** | 先更新数据库，事务提交后删除缓存，带重试机制                 | `deleteCacheAfterCommit` 和 `deleteCacheWithRetry`           |

这套实现已经是一个较为完善的缓存方案，既考虑了性能，又兼顾了数据一致性和异常情况的容错处理。希望这个解释能帮助你理解代码的设计思路。
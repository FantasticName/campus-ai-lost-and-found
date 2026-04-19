package io.github.fantasticname.campusailostandfound.service.impl;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.hash.BloomFilter;
import java.time.LocalDateTime;
import com.google.common.hash.Funnels;
import io.github.fantasticname.campusailostandfound.common.BusinessException;
import io.github.fantasticname.campusailostandfound.common.ErrorCode;
import io.github.fantasticname.campusailostandfound.mapper.ItemMapper;
import io.github.fantasticname.campusailostandfound.model.dto.ItemCreateDTO;
import io.github.fantasticname.campusailostandfound.model.dto.ItemQueryDTO;
import io.github.fantasticname.campusailostandfound.model.dto.ItemUpdateDTO;
import io.github.fantasticname.campusailostandfound.model.entity.Item;
import io.github.fantasticname.campusailostandfound.model.entity.User;
import io.github.fantasticname.campusailostandfound.model.vo.ItemVO;
import io.github.fantasticname.campusailostandfound.service.ItemService;
import io.github.fantasticname.campusailostandfound.service.UserService;
import io.github.fantasticname.campusailostandfound.service.ai.AiService;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 失物招领信息服务实现类
 * 
 * @author FantasticName
 */
@Service
@Slf4j
public class ItemServiceImpl extends ServiceImpl<ItemMapper, Item> implements ItemService {

    @Autowired
    private UserService userService;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private AiService aiService;

    // 用于空值缓存的特殊标记，防止缓存穿透。
    private static final String NULL_ITEM_PLACEHOLDER = "NULL_ITEM";

    // 物品详情缓存的 key 前缀，比如 itemDetail::1
    private static final String ITEM_DETAIL_CACHE_PREFIX = "itemDetail::";

    //  Feed 列表（即用户在主页看到或者搜索后看到的物品列表）缓存的名称（对应 @Cacheable 的 value）。
    private static final String ITEM_FEED_CACHE_VALUE = "itemFeed";

    // Guava 的布隆过滤器，存储所有有效物品 ID，用于快速拦截不存在的 ID。
    private volatile BloomFilter<Long> itemIdBloomFilter;



    @PostConstruct
    public void init() {
        rebuildBloomFilter();
    }

    public synchronized void rebuildBloomFilter() {
        log.info("开始构建物品ID布隆过滤器...");
        // 从数据库查出所有物品的 ID（注意：因为用了软删除，查出的都是有效物品）
        List<Item> items = this.list(new LambdaQueryWrapper<Item>().select(Item::getId));
        
        // 创建一个布隆过滤器，预计插入 10000 条数据，误判率 0.01
        BloomFilter<Long> filter = BloomFilter.create(Funnels.longFunnel(), 10000, 0.01);
        for (Item item : items) {
            filter.put(item.getId());
        }
        this.itemIdBloomFilter = filter;
        log.info("物品ID布隆过滤器构建完成，共载入 {} 条数据", items.size());
    }

    /**
     * 发布物品信息
     *
     * @param itemCreateDTO 发布信息
     * @param userId       用户ID
     * @return 物品ID
     * @author FantasticName
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public long publishItem(ItemCreateDTO itemCreateDTO, Long userId) {
        log.info("发布物品信息开始: userId={}, itemName={}", userId, itemCreateDTO != null ? itemCreateDTO.getItemName() : "null");
        // 1. 参数校验
        if (itemCreateDTO == null) {
            log.warn("发布物品信息失败: itemCreateDTO 为空");
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        if (StringUtils.isBlank(itemCreateDTO.getItemName()) || StringUtils.isBlank(itemCreateDTO.getLocation())) {
            log.warn("发布物品信息失败: 物品名称或地点为空");
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "物品名称和地点不能为空");
        }

        // 2. 转换实体
        Item item = new Item();
        BeanUtils.copyProperties(itemCreateDTO, item);
        item.setUserId(userId);
        if (itemCreateDTO.getImages() != null && !itemCreateDTO.getImages().isEmpty()) {
            item.setImages(JSON.toJSONString(itemCreateDTO.getImages()));
        }

        // 3. 保存
        boolean saveResult = this.save(item);
        if (!saveResult) {
            log.error("发布物品信息失败: 数据库保存失败, userId={}", userId);
            throw new BusinessException(ErrorCode.OPERATION_ERROR);
        }

        // 4. 更新布隆过滤器, 新 ID 加入
        if (itemIdBloomFilter != null) {
            itemIdBloomFilter.put(item.getId());
        }

        // 5. 事务提交后删除缓存
        // 传null不删除具体某个物品详情的缓存,只删除Feed缓存.
        // 传了id,既删除这个物品id的详情缓存,又删除Feed缓存.
        deleteCacheAfterCommit(null);

        log.info("发布物品信息成功: itemId={}, itemName={}", item.getId(), item.getItemName());
        return item.getId();
    }



    @Override
    public List<ItemVO> getMyItems(Long userId) {
        log.info("获取我发布的物品开始: userId={}", userId);
        LambdaQueryWrapper<Item> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Item::getUserId, userId)
                    .orderByDesc(Item::getCreateTime);
        List<Item> items = this.list(queryWrapper);
        return items.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateItem(Long id, ItemUpdateDTO itemUpdateDTO, Long userId) {
        log.info("修改物品信息开始: itemId={}, userId={}", id, userId);
        Item oldItem = this.getById(id);
        if (oldItem == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        if (!oldItem.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }

        Item item = new Item();
        BeanUtils.copyProperties(itemUpdateDTO, item);
        item.setId(id);
        if (itemUpdateDTO.getImages() != null) {
            item.setImages(JSON.toJSONString(itemUpdateDTO.getImages()));
        }

        boolean result = this.updateById(item);
        if (result) {
            deleteCacheAfterCommit(id);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteItem(Long id, Long userId) {
        log.info("删除物品开始: itemId={}, userId={}", id, userId);
        Item oldItem = this.getById(id);
        if (oldItem == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        if (!oldItem.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }

        boolean result = this.removeById(id);
        if (result) {
            deleteCacheAfterCommit(id);
        }
        return result;
    }



    // 新物品发布/物品信息被修改或删除后，删除缓存
    // 传null不删除具体某个物品详情的缓存,只删除Feed缓存.
    // 传了id,既删除这个物品id的详情缓存,又删除Feed缓存.
    private void deleteCacheAfterCommit(Long id) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            // 如果当前有事务，注册一个事务提交后的回调
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    if (id != null) {
                        // 如果传了id,则删除这个物品id的详情缓存, 否则不删除
                        deleteCacheWithRetry(ITEM_DETAIL_CACHE_PREFIX + id);
                    }
                    // 清除所有Feed缓存
                    clearFeedCache();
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

    private void clearFeedCache() {
        try {
            // Spring Cache 的分区清除
            redisTemplate.delete(redisTemplate.keys(ITEM_FEED_CACHE_VALUE + "::*"));
        } catch (Exception e) {
            log.error("清空 Feed 缓存失败", e);
        }
    }

    private void deleteCacheWithRetry(String key) {
        int retryCount = 3;
        while (retryCount > 0) {
            try {
                Boolean result = redisTemplate.delete(key);
                if (Boolean.TRUE.equals(result)) {
                    log.info("缓存删除成功: key={}", key);
                    return;
                }
            } catch (Exception e) {
                log.error("缓存删除异常, 准备重试: key={}, remainingRetries={}", key, retryCount - 1, e);
            }
            retryCount--;
            try {
                TimeUnit.MILLISECONDS.sleep(100);
            } catch (InterruptedException ignored) {}
        }
        log.error("缓存删除重试耗尽，仍未成功: key={}", key);
    }

    /**
     * 查询物品 Feed (游标分页)
     *
     * @param queryDTO 查询条件
     * @return 物品列表视图
     * @author FantasticName
     */
    @Override
    @Cacheable(value = ITEM_FEED_CACHE_VALUE, key = "#queryDTO.toString()")
    public List<ItemVO> queryFeed(ItemQueryDTO queryDTO) {
        // 降级探活，如果Redis不可用，直接抛出异常。快速失败。
        if (!isRedisAvailable()) {
            log.warn("Redis不可用，Feed查询降级（禁止查库）");
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "系统繁忙，请稍后重试");
        }
        log.info("查询物品 Feed 开始: queryDTO={}", queryDTO);
        LambdaQueryWrapper<Item> queryWrapper = new LambdaQueryWrapper<>();
        
        // 1. 过滤条件
        if (queryDTO.getType() != null) {
            queryWrapper.eq(Item::getType, queryDTO.getType());
        }
        if (StringUtils.isNotBlank(queryDTO.getLocation())) {
            queryWrapper.like(Item::getLocation, queryDTO.getLocation());
        }
        if (StringUtils.isNotBlank(queryDTO.getItemName())) {
            queryWrapper.like(Item::getItemName, queryDTO.getItemName());
        }
        if (queryDTO.getStartTime() != null) {
            queryWrapper.ge(Item::getTime, queryDTO.getStartTime());
        }
        if (queryDTO.getEndTime() != null) {
            queryWrapper.le(Item::getTime, queryDTO.getEndTime());
        }

        // 2. 游标分页。前端每次请求会带上上一次返回的最后一条数据的 `createTime`（即 `cursor`）。
        if (queryDTO.getCursor() != null) {
            // `lt` 表示小于（`<`），即查询创建时间早于游标值的记录，实现“下拉加载更多”。
            queryWrapper.lt(Item::getCreateTime, queryDTO.getCursor());
        }

        // 3. 排序 (置顶优先，然后按时间倒序)
        queryWrapper.orderByDesc(Item::getIsTop)
                    .orderByDesc(Item::getCreateTime);

        // 4. 安全 LIMIT .限制每次返回的数量，防止一次加载太多数据。
        int limitSize = queryDTO.getSize() == null ? 10 : Math.min(queryDTO.getSize(), 50);
        queryWrapper.last("LIMIT " + limitSize);

        List<Item> items = this.list(queryWrapper);
        log.info("查询物品 Feed 成功: 返回 {} 条记录", items.size());
        return items.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    /**
     * 获取物品详情的方法
     *
     * @param id 物品ID
     * @return 物品视图
     * @author FantasticName
     */
    @Override
    public ItemVO getItemVO(Long id) {
        // 1. 布隆过滤器拦截 (解决缓存穿透)
        if (itemIdBloomFilter != null && !itemIdBloomFilter.mightContain(id)) {
            log.warn("布隆过滤器拦截到不存在的物品ID: {}", id);
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }

        // 2. 先查缓存，缓存有就直接用（无论是真实数据还是空值标记），缓存没有才继续执行后面的互斥锁和数据库查询。
        String cacheKey = ITEM_DETAIL_CACHE_PREFIX + id;
        Object cachedObj = redisTemplate.opsForValue().get(cacheKey);
        if (cachedObj != null) {
            if (NULL_ITEM_PLACEHOLDER.equals(cachedObj)) {
                // 缓存里有，但是空值缓存，反正直接返回，表示数据库中也没有
                return null;
            }
            return (ItemVO) cachedObj;
        }

        // 2. 互斥锁（防击穿）可以保证同一个 ID 的请求共用同一把锁，不同 ID 的请求互不影响。
        synchronized (("lock_item_" + id).intern()) {
            // 锁内再次检查缓存（双重检查），避免第一个请求查完数据库并写入缓存后，后续等待的请求仍然重复查库
            cachedObj = redisTemplate.opsForValue().get(cacheKey);
            if (cachedObj != null) {
                if (NULL_ITEM_PLACEHOLDER.equals(cachedObj)) {
                    return null;
                }
                return (ItemVO) cachedObj;
            }

            // 4. 查库
            log.info("缓存未命中，开始查库: id={}", id);
            Item item = this.getById(id);
            if (item == null) {
                // 5. 写入空值缓存 (解决缓存穿透)
                redisTemplate.opsForValue().set(cacheKey, NULL_ITEM_PLACEHOLDER, Duration.ofSeconds(60));
                return null;
            }

            ItemVO itemVO = convertToVO(item);
            // 写入缓存 (带随机偏移在RedisConfig已统一处理，此处直接存即可)
            redisTemplate.opsForValue().set(cacheKey, itemVO);
            return itemVO;
        }
    }

    private boolean isRedisAvailable() {
        try {
            String ping = redisTemplate.getConnectionFactory().getConnection().ping();
            return "PONG".equalsIgnoreCase(ping);
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String generateAiDescription(Long id) {
        log.info("开始生成 AI 物品描述: id={}", id);
        Item item = this.getById(id);
        if (item == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }

        // 构建 Prompt 文本
        String userDescription = StringUtils.isNotBlank(item.getDescription()) ? item.getDescription() : "无详细描述";
        
        // 获取第一张图片路径 (如果有)
        String imagePath = null;
        if (StringUtils.isNotBlank(item.getImages())) {
            List<String> images = JSON.parseArray(item.getImages(), String.class);
            if (images != null && !images.isEmpty()) {
                imagePath = images.get(0);
            }
        }

        try {
            // 调用 AI 服务
            String aiResult = aiService.generateDescription(
                item.getItemName(), 
                item.getLocation(), 
                userDescription, 
                imagePath
            );
            
            // 更新数据库
            item.setAiDescription(aiResult);
            this.updateById(item);
            
            // 清除缓存
            deleteCacheAfterCommit(id);
            
            log.info("AI 物品描述生成成功: id={}", id);
            return aiResult;
        } catch (Exception e) {
            log.error("AI 物品描述生成失败: id={}", id, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "AI 服务暂不可用，请稍后重试");
        }
    }

    /**
     * 将实体转换为VO
     *
     * @param item 物品实体
     * @return 物品视图
     * @author FantasticName
     */
    @Override
    public ItemVO convertToVO(Item item) {
        if (item == null) {
            return null;
        }
        ItemVO itemVO = new ItemVO();
        BeanUtils.copyProperties(item, itemVO);
        
        // 解析图片
        if (StringUtils.isNotBlank(item.getImages())) {
            itemVO.setImages(JSON.parseArray(item.getImages(), String.class));
        }
        
        // 查询用户信息
        User user = userService.getById(item.getUserId());
        if (user != null) {
            itemVO.setUserNickname(user.getNickname());
            itemVO.setUserAvatar(user.getAvatar());
        }
        
        return itemVO;
    }

    @Override
    public com.baomidou.mybatisplus.extension.plugins.pagination.Page<Item> listItemsByPage(int current, int size) {
        LambdaQueryWrapper<Item> idQuery = new LambdaQueryWrapper<>();
        idQuery.select(Item::getId).orderByDesc(Item::getCreateTime);
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<Item> idPage = this.page(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(current, size), idQuery);
        
        java.util.List<Long> ids = idPage.getRecords().stream().map(Item::getId).collect(java.util.stream.Collectors.toList());
        
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<Item> resultPage = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(current, size, idPage.getTotal());
        if (!ids.isEmpty()) {
            resultPage.setRecords(this.listByIds(ids));
        }
        return resultPage;
    }


    /**
     * 申请置顶物品
     *
     * @param id 物品 ID
     * @param userId 用户 ID
     * @param reason 申请原因
     * @return 是否申请成功
     * @author FantasticName
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean applyTop(Long id, Long userId, String reason) {
        Item item = this.getById(id);
        if (item == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        if (!item.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        item.setTopApplyStatus(1); // 1 = 申请中
        item.setTopApplyReason(reason);
        return this.updateById(item);
    }


    /**
     * 管理员审核置顶物品
     *
     * @param id 物品 ID
     * @param status 审核状态 (1:通过, 2:拒绝)
     * @return 是否审核成功
     * @author FantasticName
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean auditTop(Long id, Integer status) {
        Item item = this.getById(id);
        if (item == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        item.setTopApplyStatus(status);
        if (status == 2) { // 通过
            item.setIsTop(1);
            item.setTopExpireTime(LocalDateTime.now().plusHours(24));
        } else {
            item.setIsTop(0);
        }
        boolean result = this.updateById(item);
        if (result) {
            // 清除缓存，确保缓存的一致性
            deleteCacheAfterCommit(id);
        }
        return result;
    }
}

package io.github.fantasticname.campusailostandfound.service.impl;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import io.github.fantasticname.campusailostandfound.common.BusinessException;
import io.github.fantasticname.campusailostandfound.common.ErrorCode;
import io.github.fantasticname.campusailostandfound.mapper.ItemMapper;
import io.github.fantasticname.campusailostandfound.model.dto.ItemCreateDTO;
import io.github.fantasticname.campusailostandfound.model.dto.ItemQueryDTO;
import io.github.fantasticname.campusailostandfound.model.entity.Item;
import io.github.fantasticname.campusailostandfound.model.entity.User;
import io.github.fantasticname.campusailostandfound.model.vo.ItemVO;
import io.github.fantasticname.campusailostandfound.service.ItemService;
import io.github.fantasticname.campusailostandfound.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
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
    @CacheEvict(value = "itemFeed", allEntries = true)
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

        log.info("发布物品信息成功: itemId={}, itemName={}", item.getId(), item.getItemName());

        // 4. TODO: 异步触发AI生成描述 (Placeholder)
        
        return item.getId();
    }

    /**
     * 查询物品 Feed (游标分页)
     *
     * @param queryDTO 查询条件
     * @return 物品列表视图
     * @author FantasticName
     */
    @Override
    @Cacheable(value = "itemFeed", key = "#queryDTO.toString()")
    public List<ItemVO> queryFeed(ItemQueryDTO queryDTO) {
        log.info("查询物品 Feed 开始: queryDTO={}", queryDTO);
        LambdaQueryWrapper<Item> queryWrapper = new LambdaQueryWrapper<>();
        
        // 1. 过滤条件
        if (queryDTO.getType() != null) {
            queryWrapper.eq(Item::getType, queryDTO.getType());
        }
        if (StringUtils.isNotBlank(queryDTO.getLocation())) {
            queryWrapper.eq(Item::getLocation, queryDTO.getLocation());
        }
        if (StringUtils.isNotBlank(queryDTO.getItemName())) {
            queryWrapper.like(Item::getItemName, queryDTO.getItemName());
        }

        // 2. 游标分页
        if (queryDTO.getCursor() != null) {
            queryWrapper.lt(Item::getCreateTime, queryDTO.getCursor());
        }

        // 3. 排序 (置顶优先，然后按时间倒序)
        queryWrapper.orderByDesc(Item::getIsTop)
                    .orderByDesc(Item::getCreateTime)
                    .last("LIMIT " + queryDTO.getSize());

        List<Item> items = this.list(queryWrapper);
        log.info("查询物品 Feed 成功: 返回 {} 条记录", items.size());
        return items.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    /**
     * 获取物品详情
     *
     * @param id 物品ID
     * @return 物品视图
     * @author FantasticName
     */
    @Override
    public ItemVO getItemVO(Long id) {
        log.info("获取物品详情开始: id={}", id);
        Item item = this.getById(id);
        if (item == null) {
            log.warn("获取物品详情失败: 物品不存在, id={}", id);
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        log.info("获取物品详情成功: id={}, itemName={}", id, item.getItemName());
        return convertToVO(item);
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
}

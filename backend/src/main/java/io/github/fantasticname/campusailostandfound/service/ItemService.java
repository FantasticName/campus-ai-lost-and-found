package io.github.fantasticname.campusailostandfound.service;

import com.baomidou.mybatisplus.extension.service.IService;
import io.github.fantasticname.campusailostandfound.model.entity.Item;
import io.github.fantasticname.campusailostandfound.model.dto.ItemQueryDTO;
import io.github.fantasticname.campusailostandfound.model.vo.ItemVO;
import io.github.fantasticname.campusailostandfound.model.dto.ItemCreateDTO;

import io.github.fantasticname.campusailostandfound.model.dto.ItemUpdateDTO;

import java.util.List;

/**
 * 失物招领信息服务接口
 * 
 * @author FantasticName
 */
public interface ItemService extends IService<Item> {

    /**
     * 发布信息
     *
     * @param itemCreateDTO 发布信息
     * @param userId       用户ID
     * @return 物品ID
     * @author FantasticName
     */
    long publishItem(ItemCreateDTO itemCreateDTO, Long userId);

    /**
     * 瀑布流查询 (游标分页)
     *
     * @param queryDTO 查询条件
     * @return 物品列表视图
     * @author FantasticName
     */
    List<ItemVO> queryFeed(ItemQueryDTO queryDTO);

    /**
     * 获取物品详情
     *
     * @param id 物品ID
     * @return 物品视图
     * @author FantasticName
     */
    ItemVO getItemVO(Long id);

    /**
     * 获取我发布的物品
     *
     * @param userId 用户ID
     * @return 物品列表
     */
    List<ItemVO> getMyItems(Long userId);

    /**
     * 修改物品信息
     *
     * @param id            物品ID
     * @param itemUpdateDTO 修改信息
     * @param userId        当前用户ID
     * @return 是否成功
     */
    boolean updateItem(Long id, ItemUpdateDTO itemUpdateDTO, Long userId);

    /**
     * 删除物品 (软删除)
     *
     * @param id     物品ID
     * @param userId 当前用户ID
     * @return 是否成功
     */
    boolean deleteItem(Long id, Long userId);
    
    /**
     * 生成 AI 物品描述
     *
     * @param id 物品ID
     * @return AI 生成的描述
     */
    String generateAiDescription(Long id);

    /**
     * 将实体转换为VO
     *
     * @param item 物品实体
     * @return 物品视图
     * @author FantasticName
     */
    ItemVO convertToVO(Item item);

    /**
     * 管理员分页查询物品 (子查询延迟关联)
     *
     * @param current 当前页
     * @param size    每页大小
     * @return 物品分页结果
     */
    com.baomidou.mybatisplus.extension.plugins.pagination.Page<Item> listItemsByPage(int current, int size);

    /**
     * 用户申请置顶
     *
     * @param id     物品ID
     * @param userId 用户ID
     * @param reason 理由
     * @return 是否成功
     */
    boolean applyTop(Long id, Long userId, String reason);

    /**
     * 管理员审核置顶
     *
     * @param id     物品ID
     * @param status 状态 (2-通过, 3-驳回)
     * @return 是否成功
     */
    boolean auditTop(Long id, Integer status);
}

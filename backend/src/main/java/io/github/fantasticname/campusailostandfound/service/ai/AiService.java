package io.github.fantasticname.campusailostandfound.service.ai;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * AI服务接口
 * 
 * @author FantasticName
 */
public interface AiService {
    
    /**
     * 生成物品描述
     *
     * @param itemName 物品名称
     * @param location 地点
     * @param userDescription 用户填写的描述
     * @param imagePath 图片路径 (可选)
     * @return 生成的描述文本
     */
    String generateDescription(String itemName, String location, String userDescription, String imagePath);
    
    /**
     * 生成物品描述 (异步)
     *
     * @param itemName 物品名称
     * @return 生成的描述文本的可阶段性结果
     * @author FantasticName
     */
    CompletableFuture<String> generateDescriptionAsync(String itemName);
    
    /**
     * 根据描述搜索最匹配的失物
     *
     * @param description 用户输入的丢失描述
     * @return 匹配的物品ID列表
     * @author FantasticName
     */
    List<Long> searchMatchItems(String description);
}

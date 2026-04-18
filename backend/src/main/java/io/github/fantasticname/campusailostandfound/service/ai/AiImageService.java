package io.github.fantasticname.campusailostandfound.service.ai;

import java.util.Map;

/**
 * AI图片识别接口
 * 
 * @author FantasticName
 */
public interface AiImageService {
    
    /**
     * 分析图片，识别物品类别和特征
     *
     * @param imageBase64 图片Base64编码
     * @return 识别结果（类别、颜色、描述等）
     * @author FantasticName
     */
    Map<String, Object> analyzeImage(String imageBase64);
}

package io.github.fantasticname.campusailostandfound.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * AI配置属性类
 * 
 * @author FantasticName
 */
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

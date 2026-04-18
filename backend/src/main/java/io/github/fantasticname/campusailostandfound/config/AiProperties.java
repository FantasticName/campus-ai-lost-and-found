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
    private String provider = "volcengine";
    private String apiKey;
    private String modelId;
    private int timeout = 30000;
    private RateLimit rateLimit = new RateLimit();
    
    @Data
    public static class RateLimit {
        private int dailyCalls = 20;
    }
}

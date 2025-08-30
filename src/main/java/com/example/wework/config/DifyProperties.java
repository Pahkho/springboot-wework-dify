package com.example.wework.config;

import io.github.imfangs.dify.client.model.DifyConfig;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Dify AI配置属性
 */
@Data
@Component
@ConfigurationProperties(prefix = "dify")
public class DifyProperties {
    
    /**
     * Dify API基础URL
     */
    private String baseUrl = "https://api.dify.ai/v1";
    
    /**
     * Dify API密钥
     */
    private String apiKey;
    
    /**
     * 连接超时时间（毫秒）
     */
    private int connectTimeout = 5000;
    
    /**
     * 读取超时时间（毫秒）
     */
    private int readTimeout = 60000;
    
    /**
     * 写入超时时间（毫秒）
     */
    private int writeTimeout = 30000;
    
    /**
     * HTTP请求超时时间（毫秒）- 兼容旧配置
     */
    private int timeout = 30000;
    
    /**
     * 重试配置
     */
    private Retry retry = new Retry();
    
    /**
     * 转换为DifyConfig对象
     * @return DifyConfig配置对象
     */
    public DifyConfig toDifyConfig() {
        return DifyConfig.builder()
                .baseUrl(this.baseUrl)
                .apiKey(this.apiKey)
                .connectTimeout(this.connectTimeout)
                .readTimeout(this.readTimeout)
                .writeTimeout(this.writeTimeout)
                .build();
    }
    
    @Data
    public static class Retry {
        /**
         * 最大重试次数
         */
        private int maxAttempts = 3;
        
        /**
         * 重试延迟（毫秒）
         */
        private long delay = 1000;
    }
}
package com.example.wework.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 企业微信配置属性
 */
@Data
@Component
@ConfigurationProperties(prefix = "wework")
public class WeWorkProperties {
    
    /**
     * 企业微信Token
     */
    private String token;
    
    /**
     * 企业微信CorpID
     */
    private String corpId;
    
    /**
     * 企业微信AES加密密钥
     */
    private String encodingAesKey;
    
    /**
     * URL验证配置
     */
    private UrlVerification urlVerification = new UrlVerification();
    

    
    @Data
    public static class UrlVerification {
        /**
         * 是否启用URL验证
         */
        private boolean enabled = true;
        
        /**
         * 验证结果缓存时长（秒）
         */
        private long cacheDuration = 3600;
    }
}
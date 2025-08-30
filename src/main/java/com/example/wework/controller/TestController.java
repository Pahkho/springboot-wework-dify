package com.example.wework.controller;

import com.example.wework.config.DifyProperties;
import com.example.wework.config.WeWorkProperties;
import com.example.wework.service.IDifyService;
import com.example.wework.service.WeWorkCryptService;
import com.example.wework.message.WeWorkMessageBuilder;
import com.example.wework.exception.WeWorkException;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 测试控制器
 * 提供各种API测试接口
 */
@Slf4j
@RestController
@RequestMapping("/test")
public class TestController {
    

    
    @Autowired
    private IDifyService difyService;
    
    @Autowired
    private WeWorkCryptService cryptService;
    
    @Autowired
    private WeWorkMessageBuilder messageBuilder;
    
    @Autowired
    private WeWorkProperties weWorkProperties;
    
    @Autowired
    private DifyProperties difyProperties;
    
    /**
     * 测试Dify AI服务
     */
    @PostMapping("/dify")
    public ResponseEntity<Map<String, Object>> testDify(@RequestBody Map<String, String> request) {
        String message = request.getOrDefault("message", "Hello, AI!");
        String user = request.getOrDefault("user", "test_user");
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            long startTime = System.currentTimeMillis();
            String aiResponse = difyService.sendChatMessage(message, user);
            long endTime = System.currentTimeMillis();
            
            response.put("success", true);
            response.put("user_message", message);
            response.put("ai_response", aiResponse);
            response.put("response_time_ms", endTime - startTime);
            response.put("timestamp", System.currentTimeMillis());
            
            log.info("Dify测试成功 - 用户: {}, 消息: {}, 回复: {}, 耗时: {}ms", 
                    user, message, aiResponse, endTime - startTime);
            
        } catch (Exception e) {
            log.error("[测试接口] Dify测试失败 - 用户: {}, 消息: {}, 异常类型: {}, 错误信息: {}", 
                    user, message, e.getClass().getSimpleName(), e.getMessage(), e);
            response.put("success", false);
            response.put("error", e.getMessage());
            response.put("exception_type", e.getClass().getSimpleName());
        }
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * 测试企业微信加密解密
     */
    @PostMapping("/wework-crypt")
    public ResponseEntity<Map<String, Object>> testWeWorkCrypt(@RequestBody Map<String, String> request) {
        String message = request.containsKey("message") ? request.get("message") : "测试消息";
        String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
        String nonce = "test_nonce_" + System.currentTimeMillis();
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            if (!cryptService.isInitialized()) {
                response.put("success", false);
                response.put("error", "企业微信加密服务未初始化");
                return ResponseEntity.ok(response);
            }
            
            // 使用消息构建器构建测试消息（符合企业微信智能机器人规范）
            String testMessage = messageBuilder.buildTextMessage(message);
            
            // 加密消息
            String encrypted = cryptService.encryptMsg(testMessage, timestamp, nonce);
            
            if (encrypted != null) {
                response.put("success", true);
                response.put("original_message", message);
                response.put("encrypted_data", encrypted);
                response.put("timestamp", timestamp);
                response.put("nonce", nonce);
                
                log.info("企业微信加密测试成功 - 原始消息: {}", message);
            } else {
                response.put("success", false);
                response.put("error", "消息加密失败");
            }
            
        } catch (WeWorkException e) {
            log.error("[测试接口] 企业微信加密测试失败 - 消息: {}, 时间戳: {}, 随机数: {}, 错误类型: {}, 错误信息: {}", 
                    message, timestamp, nonce, e.getErrorType(), e.getMessage(), e);
            response.put("success", false);
            response.put("error", e.getUserFriendlyMessage());
            response.put("error_type", e.getErrorType().name());
            response.put("error_code", e.getErrorCode());
        } catch (Exception e) {
            log.error("[测试接口] 企业微信加密测试失败 - 消息: {}, 时间戳: {}, 随机数: {}, 异常类型: {}, 错误信息: {}", 
                    message, timestamp, nonce, e.getClass().getSimpleName(), e.getMessage(), e);
            response.put("success", false);
            response.put("error", e.getMessage());
            response.put("exception_type", e.getClass().getSimpleName());
        }
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * 获取配置信息（脱敏）
     */
    @GetMapping("/config")
    public ResponseEntity<Map<String, Object>> getConfig() {
        Map<String, Object> config = new HashMap<>();
        
        // WeWork配置
        Map<String, Object> weWorkConfig = new HashMap<>();
        weWorkConfig.put("token", maskSensitive(weWorkProperties.getToken()));
        weWorkConfig.put("corp_id", maskSensitive(weWorkProperties.getCorpId()));
        weWorkConfig.put("encoding_aes_key", maskSensitive(weWorkProperties.getEncodingAesKey()));
        weWorkConfig.put("url_verification_enabled", weWorkProperties.getUrlVerification().isEnabled());
        weWorkConfig.put("url_verification_cache_duration", weWorkProperties.getUrlVerification().getCacheDuration());
        
        // Dify配置
        Map<String, Object> difyConfig = new HashMap<>();
        difyConfig.put("base_url", difyProperties.getBaseUrl());
        difyConfig.put("api_key", maskSensitive(difyProperties.getApiKey()));
        difyConfig.put("timeout", difyProperties.getTimeout());
        difyConfig.put("retry_max_attempts", difyProperties.getRetry().getMaxAttempts());
        difyConfig.put("retry_delay", difyProperties.getRetry().getDelay());
        
        config.put("wework", weWorkConfig);
        config.put("dify", difyConfig);
        config.put("services_status", getServicesStatus());
        
        return ResponseEntity.ok(config);
    }
    
    /**
     * 模拟完整的消息处理流程
     */
    @PostMapping("/full-flow")
    public ResponseEntity<Map<String, Object>> testFullFlow(@RequestBody Map<String, String> request) {
        String userMessage = request.containsKey("message") ? request.get("message") : "你好，AI助手！";
        String fromUser = request.containsKey("from_user") ? request.get("from_user") : "test_user_001";
        String toUser = request.containsKey("to_user") ? request.get("to_user") : "wework_bot";
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            long startTime = System.currentTimeMillis();
            
            // 1. 模拟构建企业微信消息（使用消息构建器）
            String incomingMessage = messageBuilder.buildTextMessage(userMessage);
            
            // 2. 调用Dify AI
            String aiResponse = difyService.sendChatMessage(userMessage, fromUser);
            
            // 3. 构建回复消息（使用消息构建器）
            String replyMessage = messageBuilder.buildTextMessage(aiResponse);
            
            long endTime = System.currentTimeMillis();
            
            response.put("success", true);
            response.put("incoming_message", new JSONObject(incomingMessage).toMap());
            response.put("ai_response", aiResponse);
            response.put("reply_message", new JSONObject(replyMessage).toMap());
            response.put("processing_time_ms", endTime - startTime);
            response.put("timestamp", System.currentTimeMillis());
            
            log.info("完整流程测试成功 - 用户: {}, 消息: {}, AI回复: {}, 耗时: {}ms", 
                    fromUser, userMessage, aiResponse, endTime - startTime);
            
        } catch (WeWorkException e) {
            log.error("[测试接口] 完整流程测试失败 - 用户: {}, 发送者: {}, 接收者: {}, 消息: {}, 错误类型: {}, 错误信息: {}", 
                    fromUser, fromUser, toUser, userMessage, e.getErrorType(), e.getMessage(), e);
            response.put("success", false);
            response.put("error", e.getUserFriendlyMessage());
            response.put("error_type", e.getErrorType().name());
            response.put("error_code", e.getErrorCode());
            response.put("failed_step", determineFailedStepFromWeWorkException(e));
        } catch (Exception e) {
            log.error("[测试接口] 完整流程测试失败 - 用户: {}, 发送者: {}, 接收者: {}, 消息: {}, 异常类型: {}, 错误信息: {}", 
                    fromUser, fromUser, toUser, userMessage, e.getClass().getSimpleName(), e.getMessage(), e);
            response.put("success", false);
            response.put("error", e.getMessage());
            response.put("exception_type", e.getClass().getSimpleName());
            response.put("failed_step", determineFailedStep(e));
        }
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * 获取服务状态
     */
    private Map<String, String> getServicesStatus() {
        Map<String, String> status = new HashMap<>();
        status.put("wework_crypt", cryptService.isInitialized() ? "OK" : "ERROR");
        status.put("dify_service", difyService.testConnection() ? "OK" : "ERROR");
        return status;
    }
    
    /**
     * 脱敏敏感信息
     */
    private String maskSensitive(String info) {
        if (info == null || info.length() <= 8) {
            return "***";
        }
        return info.substring(0, 4) + "***" + info.substring(info.length() - 4);
    }
    
    /**
     * 根据WeWorkException判断失败的步骤
     */
    private String determineFailedStepFromWeWorkException(WeWorkException e) {
        log.debug("[测试接口] 分析WeWork异常失败步骤 - 错误类型: {}, 错误信息: {}", e.getErrorType(), e.getMessage());
        
        switch (e.getErrorType()) {
            case VALIDATION_ERROR:
                return "参数验证阶段";
            case MESSAGE_ERROR:
                return "消息构建阶段";
            case AI_SERVICE_ERROR:
                return "AI调用阶段";
            case CRYPTO_ERROR:
                return "加密解密阶段";
            case NETWORK_ERROR:
                return "网络连接阶段";
            case CONFIG_ERROR:
                return "配置检查阶段";
            case SYSTEM_ERROR:
            default:
                return "系统处理阶段";
        }
    }
    
    /**
     * 根据异常信息判断失败的步骤
     */
    private String determineFailedStep(Exception e) {
        String message = e.getMessage();
        String className = e.getClass().getSimpleName();
        
        log.debug("[测试接口] 分析失败步骤 - 异常类型: {}, 错误信息: {}", className, message);
        
        if (message != null) {
            if (message.contains("构建输入消息失败") || message.contains("buildTextMessage")) {
                return "消息构建阶段";
            } else if (message.contains("Dify") || message.contains("AI") || message.contains("sendChatMessage")) {
                return "AI调用阶段";
            } else if (message.contains("构建回复消息失败") || message.contains("reply")) {
                return "回复构建阶段";
            } else if (message.contains("加密") || message.contains("decrypt") || message.contains("encrypt")) {
                return "加密解密阶段";
            }
        }
        
        // 根据异常类型判断
        if (className.contains("Json") || className.contains("Parse")) {
            return "JSON解析阶段";
        } else if (className.contains("Timeout") || className.contains("Connect")) {
            return "网络连接阶段";
        } else if (className.contains("NullPointer")) {
            return "空指针检查阶段";
        } else if (className.contains("IllegalArgument")) {
            return "参数验证阶段";
        }
        
        return "未知阶段";
    }
}
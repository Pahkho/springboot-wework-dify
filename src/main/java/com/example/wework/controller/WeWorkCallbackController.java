package com.example.wework.controller;

import com.example.wework.config.WeWorkProperties;
import com.example.wework.service.IDifyService;
import com.example.wework.service.WeWorkCryptService;
import com.example.wework.message.WeWorkMessageBuilder;
import com.example.wework.exception.WeWorkException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.annotation.PostConstruct;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 企业微信回调处理Controller
 * 
 * 优化点：
 * 1. URL验证和消息处理分离
 * 2. URL验证结果缓存，避免重复验证
 * 3. 异步处理消息，提高响应速度
 */
@Slf4j
@RestController
@RequestMapping("/wework")
public class WeWorkCallbackController {

    
    @Autowired
    private WeWorkCryptService cryptService;
    
    @Autowired
    private IDifyService difyService;
    
    @Autowired
    private WeWorkProperties weWorkProperties;
    
    @Autowired
    private WeWorkMessageBuilder messageBuilder;
    
    // URL验证结果缓存
    private final ConcurrentMap<String, UrlVerificationCache> verificationCache = new ConcurrentHashMap<>();
    
    @PostConstruct
    public void init() {
        log.info("企业微信回调Controller初始化完成");
        
        // 启动时测试Dify连接
        if (difyService.testConnection()) {
            log.info("Dify AI服务连接正常");
        } else {
            log.warn("Dify AI服务连接异常，请检查配置");
        }
    }
    
    /**
     * 处理企业微信URL验证（GET请求）
     * 这个方法只在企业微信配置回调URL时调用，不是每次消息都调用
     */
    @GetMapping("/callback")
    public String verifyUrl(
            @RequestParam("msg_signature") String msgSignature,
            @RequestParam("timestamp") String timestamp,
            @RequestParam("nonce") String nonce,
            @RequestParam("echostr") String echoStr) {
        
        log.info("[URL验证] 收到验证请求 - msgSignature: {}, timestamp: {}, nonce: {}, echoStr长度: {}", 
                msgSignature, timestamp, nonce, echoStr != null ? echoStr.length() : 0);
        
        if (!cryptService.isInitialized()) {
            log.error("[URL验证] 企业微信加密服务未初始化，请检查配置");
            return "加密服务未初始化";
        }
        
        // 检查缓存
        String cacheKey = generateCacheKey(msgSignature, timestamp, nonce, echoStr);
        UrlVerificationCache cached = verificationCache.get(cacheKey);
        
        if (cached != null && !cached.isExpired()) {
            log.info("[URL验证] 使用缓存的验证结果 - cacheKey: {}", cacheKey);
            return cached.getResult();
        }
        
        // 执行验证
        log.info("[URL验证] 开始执行验证逻辑");
        String result = cryptService.verifyUrl(msgSignature, timestamp, nonce, echoStr);
        log.info(result);
        
        if (result != null) {
            // 缓存验证结果
            if (weWorkProperties.getUrlVerification().getCacheDuration() > 0) {
                verificationCache.put(cacheKey, new UrlVerificationCache(
                        result, 
                        System.currentTimeMillis() + weWorkProperties.getUrlVerification().getCacheDuration() * 1000
                ));
                log.info("[URL验证] 验证结果已缓存，缓存时长: {}秒", weWorkProperties.getUrlVerification().getCacheDuration());
            }
            
            log.info("[URL验证] 验证成功，返回结果长度: {}", result.length());
            return result;
        } else {
            log.error("[URL验证] 验证失败，请检查token、encodingAesKey和corpId配置");
            return "验证失败";
        }
    }
    
    /**
     * 处理企业微信消息回调（POST请求）
     * 这里只处理消息，不进行URL验证
     */
    @PostMapping("/callback")
    public String handleMessage(
            @RequestParam("msg_signature") String msgSignature,
            @RequestParam("timestamp") String timestamp,
            @RequestParam("nonce") String nonce,
            @RequestBody String encryptedData) {
        
        log.info("[消息处理] 收到企业微信消息 - msgSignature: {}, timestamp: {}, nonce: {}, 加密数据长度: {}, 加密数据内容: {}",
                msgSignature, timestamp, nonce, encryptedData != null ? encryptedData.length() : 0, encryptedData);

        
        if (!cryptService.isInitialized()) {
            log.error("[消息处理] 企业微信加密服务未初始化，请检查配置");
            return "加密服务未初始化";
        }
        
        try {
            // 1. 解密消息
            log.info("[消息处理] 开始解密消息");
            // String encrypt = encryptedData.get("encrypt").toString();
            // String decryptedMsg = cryptService.decryptMsg(msgSignature, timestamp, nonce, encrypt);
            ObjectMapper objectMapper = new ObjectMapper();
            // Map<String, String> jsonMap = objectMapper.readValue(encryptedData, Map.class);

            // 4. 通过键名 "encrypt" 提取对应值
            // String encryptValue = jsonMap.get("encrypt");
            String decryptedMsg = cryptService.decryptMsg(msgSignature, timestamp, nonce, encryptedData);
            if (decryptedMsg == null) {
                log.error("[消息处理] 消息解密失败，请检查签名和加密参数");
                return "消息解密失败";
            }
            
            log.info("[消息处理] 消息解密成功，解密后长度: {}, 解密后的消息内容: {}", decryptedMsg.length(), decryptedMsg);

            
            // 2. 解析JSON消息内容（企业微信智能机器人接收消息为JSON格式）
            log.info("[消息处理] 开始解析JSON消息");
            JSONObject messageJson = new JSONObject(decryptedMsg);
            String msgType = messageJson.optString("msgtype");
            log.info("[消息处理] 消息类型: {}", msgType);
            
            // 处理事件类型消息（如进入会话事件）
            // if ("event".equals(msgType)) {
            //     log.info("[消息处理] 处理事件类型消息");
            //     return handleEventMessage(messageJson, timestamp, nonce);
            // }
            
            // 处理事件类型消息（如进入会话事件）
            // if ("event".equals(msgType)) {
            //     log.info("[消息处理] 处理事件类型消息");
            //     return handleEventMessage(messageJson, timestamp, nonce);
            // }
            
            // 只处理文本消息
            if (!"text".equals(msgType)) {
                log.info("[消息处理] 忽略非文本消息，类型: {}", msgType);
                return "";
            }
            
            // 解析文本消息内容
            log.info("[消息处理] 开始解析文本消息内容");
            String content = "";
            String fromUser = "";
            String toUser = "";
            
            JSONObject textObj = messageJson.optJSONObject("text");
            if (textObj != null) {
                content = textObj.optString("content");
                log.debug("[消息处理] 提取到文本内容: {}", content);
            } else {
                log.warn("[消息处理] 文本消息中缺少text字段");
            }
            
            JSONObject fromObj = messageJson.optJSONObject("from");
            if (fromObj != null) {
                fromUser = fromObj.optString("userid");
                log.debug("[消息处理] 发送用户: {}", fromUser);
            } else {
                log.warn("[消息处理] 消息中缺少from字段");
            }
            
            if (!StringUtils.hasText(content)) {
                log.warn("[消息处理] 收到空消息内容，忽略处理");
                return "";
            }
            
            log.info("[消息处理] 处理用户消息 - 用户: {}, 内容长度: {}, 内容: {}", fromUser, content.length(), content);
            
            // 3. 调用Dify AI获取回复
            log.info("[消息处理] 开始调用Dify AI服务");
            long startTime = System.currentTimeMillis();
            String aiResponse = difyService.sendChatMessage(content, fromUser);
            long aiCallTime = System.currentTimeMillis() - startTime;
            
            if (aiResponse == null || aiResponse.trim().isEmpty()) {
                log.error("[消息处理] Dify AI返回空响应");
                aiResponse = "抱歉，我暂时无法处理您的请求，请稍后再试。";
            }
            
            log.info("[消息处理] Dify AI调用完成 - 耗时: {}ms, 响应长度: {}, 响应内容: {}", 
                    aiCallTime, aiResponse.length(), aiResponse);
            
            // 4. 使用消息构建器构建回复消息（符合企业微信智能机器人规范）
            log.info("[消息处理] 开始构建回复消息");
            String replyMessage = messageBuilder.buildTextMessage(aiResponse);
            // String replyMessage = messageBuilder.buildStreamMessage(aiResponse);
            log.info("[消息处理] 构建的回复消息: {}", replyMessage);
            
            // 5. 加密回复消息
            log.info("[消息处理] 开始加密回复消息");
            String encryptedReply = cryptService.encryptMsg(replyMessage, timestamp, nonce);
            
            log.info("[消息处理] 消息处理完成 - 用户: {}, 总耗时: {}ms, AI回复: {}", 
                    fromUser, System.currentTimeMillis() - startTime + aiCallTime, aiResponse);
            return encryptedReply;
            
        } catch (WeWorkException e) {
            log.error("[消息处理] 处理企业微信消息时发生WeWork异常 - 错误类型: {}, 错误信息: {}", 
                    e.getErrorType(), e.getMessage(), e);
            return "处理消息时发生异常";
        } catch (Exception e) {
            log.error("[消息处理] 处理企业微信消息时发生异常 - 错误类型: {}, 错误信息: {}", 
                    e.getClass().getSimpleName(), e.getMessage(), e);
            return "处理消息时发生异常";
        }
    }
    
    /**
     * 健康检查接口
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        boolean cryptOk = cryptService.isInitialized();
        boolean difyOk = difyService.testConnection();
        
        JSONObject status = new JSONObject();
        status.put("wework_crypt", cryptOk ? "OK" : "ERROR");
        status.put("dify_service", difyOk ? "OK" : "ERROR");
        status.put("overall", (cryptOk && difyOk) ? "OK" : "ERROR");
        
        return ResponseEntity.ok(status.toString());
    }
    
    /**
     * 清除URL验证缓存
     */
    @PostMapping("/admin/clear-cache")
    public ResponseEntity<String> clearCache() {
        verificationCache.clear();
        log.info("URL验证缓存已清除");
        return ResponseEntity.ok("缓存已清除");
    }
    
    /**
     * 处理企业微信事件消息
     * 参考：https://developer.work.weixin.qq.com/document/path/101027
     *
     * @param messageJson 解密后的JSON事件消息
     * @param timestamp    时间戳
     * @param nonce        随机数
     * @return 响应结果
     */
    private ResponseEntity<String> handleEventMessage(JSONObject messageJson, String timestamp, String nonce) {
        try {
            log.info("[事件处理] 开始处理事件消息");
            log.debug("[事件处理] 事件消息JSON: {}", messageJson.toString());
            
             // 解析JSON格式的事件消息
             JSONObject eventObj = messageJson.optJSONObject("event");
             if (eventObj == null) {
                 log.warn("[事件处理] 事件消息中缺少event字段");
                 return ResponseEntity.ok("success");
             }
             
             String eventType = eventObj.optString("eventtype");
             JSONObject fromObj = messageJson.optJSONObject("from");
             String fromUser = fromObj != null ? fromObj.optString("userid") : "";
             String toUser = messageJson.optString("aibotid");
            
            if (!StringUtils.hasText(eventType)) {
                log.warn("[事件处理] 事件消息格式错误，缺少eventtype字段");
                return ResponseEntity.ok("");
            }
            
            log.info("[事件处理] 收到事件消息 - 类型: {}, 用户: {}, 机器人ID: {}", eventType, fromUser, toUser);
            
            // 处理进入会话事件
            if ("enter_chat".equals(eventType)) {
                log.info("[事件处理] 处理进入会话事件");
                return handleEnterChatEvent(fromUser, toUser, timestamp, nonce);
            }
            
            // 处理模板卡片事件
             if ("template_card_event".equals(eventType)) {
                 log.info("[事件处理] 处理模板卡片事件");
                 return handleTemplateCardEvent(eventObj, fromUser, toUser, timestamp, nonce);
             }
            
            log.info("[事件处理] 暂不支持的事件类型: {}", eventType);
            return ResponseEntity.ok("");
            
        } catch (WeWorkException e) {
            log.error("[事件处理] 处理事件消息时发生WeWork异常 - 错误类型: {}, 错误信息: {}", 
                    e.getErrorType(), e.getMessage(), e);
            return ResponseEntity.status(500).build();
        } catch (Exception e) {
            log.error("[事件处理] 处理事件消息时发生异常 - 错误类型: {}, 错误信息: {}", 
                    e.getClass().getSimpleName(), e.getMessage(), e);
            return ResponseEntity.status(500).build();
        }
    }
    
    /**
     * 处理进入会话事件
     * 当用户当天首次进入智能机器人单聊会话时触发
     *
     * @param fromUser  用户ID
     * @param toUser    机器人ID
     * @param timestamp 时间戳
     * @param nonce     随机数
     * @return 响应结果
     */
    private ResponseEntity<String> handleEnterChatEvent(String fromUser, String toUser, String timestamp, String nonce) {
        try {
            log.info("[进入会话] 处理进入会话事件 - 用户: {}, 机器人: {}", fromUser, toUser);
            
            // 构建欢迎消息
            String welcomeText = "您好！欢迎使用AI智能助手！\n\n" +
                    "我可以帮助您：\n" +
                    "• 回答各种问题\n" +
                    "• 提供信息查询\n" +
                    "• 协助解决问题\n\n" +
                    "请直接发送消息与我对话。";
            
            String welcomeMessage = messageBuilder.buildWelcomeMessage(welcomeText);
            
            // 加密并返回欢迎消息
            String encryptedReply = cryptService.encryptMsg(welcomeMessage, timestamp, nonce);
            
            log.info("成功发送欢迎消息给用户: {}", fromUser);
            return ResponseEntity.ok(encryptedReply);
            
        } catch (WeWorkException e) {
            log.error("[进入会话] 处理进入会话事件时发生WeWork异常 - 错误类型: {}, 错误信息: {}", 
                    e.getErrorType(), e.getMessage(), e);
            return ResponseEntity.ok("");
        } catch (Exception e) {
            log.error("[进入会话] 处理进入会话事件时发生异常 - 错误类型: {}, 错误信息: {}", 
                    e.getClass().getSimpleName(), e.getMessage(), e);
            return ResponseEntity.ok("");
        }
    }
    
    /**
     * 处理模板卡片事件
     * 当用户点击模板卡片按钮时触发
     * 参考：https://developer.work.weixin.qq.com/document/path/101033
     *
     * @param eventObj JSON格式的事件详情
     * @param fromUser     用户ID
     * @param toUser       机器人ID
     * @param timestamp    时间戳
     * @param nonce        随机数
     * @return 响应结果
     */
    private ResponseEntity<String> handleTemplateCardEvent(JSONObject eventObj, String fromUser, String toUser, 
                                                           String timestamp, String nonce) {
         try {
             // 解析JSON格式的模板卡片事件
             JSONObject templateCardEvent = eventObj.optJSONObject("template_card_event");
             if (templateCardEvent == null) {
                 log.warn("模板卡片事件中缺少template_card_event字段");
                 return ResponseEntity.ok("success");
             }
             
             String cardType = templateCardEvent.optString("card_type");
             String eventKey = templateCardEvent.optString("event_key");
             String taskId = templateCardEvent.optString("task_id");
            
            if (!StringUtils.hasText(eventKey)) {
                log.warn("模板卡片事件格式错误，缺少EventKey");
                return ResponseEntity.ok("");
            }
            
            log.info("处理模板卡片事件 - 用户: {}, 卡片类型: {}, 事件键: {}, 任务ID: {}", 
                    fromUser, cardType, eventKey, taskId);
            
            // 根据事件键处理不同的按钮点击
             String responseText = handleCardButtonClick(eventKey, templateCardEvent);
            
            if (responseText != null) {
                String replyMessage = messageBuilder.buildTextMessage(responseText);
                if (replyMessage != null) {
                    String encryptedReply = cryptService.encryptMsg(replyMessage, timestamp, nonce);
                    if (encryptedReply != null) {
                        return ResponseEntity.ok(encryptedReply);
                    }
                }
            }
            
            return ResponseEntity.ok("");
            
        } catch (WeWorkException e) {
            log.error("[模板卡片] 处理模板卡片事件时发生WeWork异常 - 错误类型: {}, 错误信息: {}", 
                    e.getErrorType(), e.getMessage(), e);
            return ResponseEntity.ok("");
        } catch (Exception e) {
            log.error("[模板卡片] 处理模板卡片事件时发生异常 - 错误类型: {}, 错误信息: {}", 
                    e.getClass().getSimpleName(), e.getMessage(), e);
            return ResponseEntity.ok("");
        }
    }
    
    /**
      * 处理模板卡片按钮点击事件
      *
      * @param eventKey     事件键
      * @param templateCardEvent JSON格式的模板卡片事件详情
      * @return 回复文本
      */
     private String handleCardButtonClick(String eventKey, JSONObject templateCardEvent) {
        switch (eventKey) {
            case "help":
                return "这里是帮助信息：\n" +
                        "1. 直接发送文本消息进行对话\n" +
                        "2. 我会使用AI技术为您提供回答\n" +
                        "3. 如有问题请联系管理员";
            
            case "about":
                return "关于AI助手：\n" +
                        "• 基于先进的AI技术\n" +
                        "• 支持多轮对话\n" +
                        "• 7x24小时在线服务";
            
            default:
                log.info("未知的按钮事件: {}", eventKey);
                return "感谢您的操作！";
        }
    }
    

    
    /**
     * 生成缓存键
     */
    private String generateCacheKey(String msgSignature, String timestamp, String nonce, String echoStr) {
        return String.format("%s_%s_%s_%s", msgSignature, timestamp, nonce, echoStr);
    }
    
    /**
     * URL验证缓存类
     */
    private static class UrlVerificationCache {
        private final String result;
        private final long expireTime;
        
        public UrlVerificationCache(String result, long expireTime) {
            this.result = result;
            this.expireTime = expireTime;
        }
        
        public String getResult() {
            return result;
        }
        
        public boolean isExpired() {
            return System.currentTimeMillis() > expireTime;
        }
    }
}
package com.example.wework.service.impl;

import com.example.wework.config.DifyProperties;
import com.example.wework.exception.WeWorkException;
import com.example.wework.service.IDifyService;
import io.github.imfangs.dify.client.DifyChatClient;
import io.github.imfangs.dify.client.DifyClientFactory;
import io.github.imfangs.dify.client.exception.DifyApiException;
import io.github.imfangs.dify.client.model.chat.ChatMessage;
import io.github.imfangs.dify.client.model.chat.ChatMessageResponse;
import io.github.imfangs.dify.client.enums.ResponseMode;
import io.github.imfangs.dify.client.callback.ChatStreamCallback;
import io.github.imfangs.dify.client.event.*;
import java.util.concurrent.CompletableFuture;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.io.IOException;
import java.util.HashMap;

/**
 * Dify AI服务实现类
 * 使用官方dify-java-client进行API调用
 */
@Slf4j
@Service
public class DifyServiceImpl implements IDifyService {
    
    @Autowired
    private DifyProperties difyProperties;
    
    private DifyChatClient difyClient;
    
    @PostConstruct
    public void init() {
        try {
            log.info("[Dify初始化] 开始初始化DifyService - baseUrl: {}, apiKey长度: {}", 
                    difyProperties.getBaseUrl(), 
                    difyProperties.getApiKey() != null ? difyProperties.getApiKey().length() : 0);
            
            // 使用DifyClientFactory创建客户端
            this.difyClient = DifyClientFactory.createChatClient(difyProperties.toDifyConfig());
            
            log.info("[Dify初始化] DifyService初始化完成 - baseUrl: {}, connectTimeout: {}ms, readTimeout: {}ms, maxAttempts: {}", 
                    difyProperties.getBaseUrl(), 
                    difyProperties.getConnectTimeout(),
                    difyProperties.getReadTimeout(),
                    difyProperties.getRetry().getMaxAttempts());
        } catch (Exception e) {
            log.error("[Dify初始化] DifyService初始化失败 - baseUrl: {}, 错误信息: {}", 
                    difyProperties.getBaseUrl(), e.getMessage(), e);
            throw WeWorkException.configError("DifyService初始化失败: " + e.getMessage(), e);
        }
    }
    
    @PreDestroy
    public void destroy() {
        if (difyClient != null) {
            try {
                log.info("[Dify销毁] 开始释放DifyService资源");
                difyClient.close();
                log.info("[Dify销毁] DifyService资源已成功释放");
            } catch (Exception e) {
                log.warn("[Dify销毁] 释放DifyService资源时出现异常: {}", e.getMessage(), e);
            }
        } else {
            log.debug("[Dify销毁] DifyClient为null，无需释放资源");
        }
    }
    
    /**
     * 发送聊天消息到Dify AI（阻塞模式）
     *
     * @param message 用户消息
     * @param user    用户ID
     * @return AI回复
     */
    public String sendChatMessage(String message, String user) {
        return sendChatMessage(message, user, false);
    }
    
    /**
     * 发送聊天消息到Dify AI
     *
     * @param message 用户消息
     * @param user    用户ID
     * @param streaming 是否使用流式模式
     * @return AI回复
     */
    public String sendChatMessage(String message, String user, boolean streaming) {
        long startTime = System.currentTimeMillis();
        log.info("[Dify API] 开始处理聊天消息 - 用户: {}, 消息长度: {}, 流式模式: {}", 
                user, message != null ? message.length() : 0, streaming);
        log.debug("[Dify API] 消息内容: {}", message);
        
        // 参数验证
        if (message == null || message.trim().isEmpty()) {
            log.warn("[Dify API] 消息内容为空 - 用户: {}", user);
            throw WeWorkException.validationError("消息内容不能为空");
        }
        
        if (user == null || user.trim().isEmpty()) {
            log.warn("[Dify API] 用户ID为空或无效");
            throw WeWorkException.validationError("用户标识不能为空");
        }
        
        if (difyProperties.getApiKey() == null || difyProperties.getApiKey().trim().isEmpty()) {
            log.warn("[Dify API] API密钥未配置 - 用户: {}", user);
            throw WeWorkException.configError("Dify API密钥未配置");
        }
        
        if (difyClient == null) {
            log.error("[Dify API] DifyClient未初始化 - 用户: {}", user);
            throw WeWorkException.systemError("AI服务初始化失败");
        }
        
        try {
            String result;
            if (streaming) {
                log.info("[Dify API] 使用流式模式处理消息 - 用户: {}", user);
                result = sendChatMessageStream(message, user);
            } else {
                log.info("[Dify API] 使用阻塞模式处理消息 - 用户: {}, 最大重试次数: {}", 
                        user, difyProperties.getRetry().getMaxAttempts());
                result = sendChatMessageWithRetry(message, user, difyProperties.getRetry().getMaxAttempts());
            }
            
            long duration = System.currentTimeMillis() - startTime;
            log.info("[Dify API] 消息处理成功 - 用户: {}, 耗时: {}ms, 回复长度: {}", 
                    user, duration, result != null ? result.length() : 0);
            log.debug("[Dify API] AI回复内容: {}", result);
            return result;
            
        } catch (DifyApiException e) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("[Dify API] API调用失败 - 用户: {}, 耗时: {}ms, 错误码: {}, 错误信息: {}", 
                    user, duration, e.getErrorCode(), e.getErrorMessage(), e);
            throw WeWorkException.aiServiceError("Dify API调用失败: " + e.getErrorMessage(), e);
        } catch (IOException e) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("[Dify API] 网络连接异常 - 用户: {}, 耗时: {}ms, 错误信息: {}", 
                    user, duration, e.getMessage(), e);
            throw WeWorkException.networkError("网络连接异常: " + e.getMessage(), e);
        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("[Dify API] 未知异常 - 用户: {}, 耗时: {}ms, 错误信息: {}", 
                    user, duration, e.getMessage(), e);
            throw WeWorkException.systemError("AI服务异常: " + e.getMessage(), e);
        }
    }
    
    /**
     * 处理Dify API异常
     */
    private String handleDifyApiException(DifyApiException e) {
        String errorCode = e.getErrorCode();
        log.debug("[Dify异常] 处理API异常 - 错误码: {}, 错误信息: {}", errorCode, e.getErrorMessage());
        
        if (errorCode != null) {
            switch (errorCode) {
                case "unauthorized":
                    log.warn("[Dify异常] API密钥无效 - 错误码: {}", errorCode);
                    return "API密钥无效，请检查配置。";
                case "rate_limit_exceeded":
                    log.warn("[Dify异常] 请求频率超限 - 错误码: {}", errorCode);
                    return "请求过于频繁，请稍后再试。";
                case "insufficient_quota":
                    log.warn("[Dify异常] API配额不足 - 错误码: {}", errorCode);
                    return "API配额不足，请联系管理员。";
                case "model_not_found":
                    log.warn("[Dify异常] AI模型不可用 - 错误码: {}", errorCode);
                    return "AI模型不可用，请联系管理员。";
                default:
                    log.warn("[Dify异常] 未知API错误 - 错误码: {}, 错误信息: {}", errorCode, e.getErrorMessage());
                    return "AI服务异常（" + errorCode + "），请稍后再试。";
            }
        }
        log.warn("[Dify异常] API异常但无错误码 - 错误信息: {}", e.getErrorMessage());
        return "AI服务异常，请稍后再试。";
    }
    
    /**
     * 流式发送聊天消息
     */
    private String sendChatMessageStream(String message, String user) throws IOException, DifyApiException {
        log.info("[Dify流式] 开始流式消息处理 - 用户: {}, 消息长度: {}", user, message.length());
        
        StringBuilder responseBuilder = new StringBuilder();
        CompletableFuture<String> future = new CompletableFuture<>();
        long streamStartTime = System.currentTimeMillis();
        
        ChatMessage request = ChatMessage.builder()
                .inputs(new HashMap<>())
                .query(message)
                .responseMode(ResponseMode.STREAMING)
                .conversationId("")
                .user(user)
                .autoGenerateName(true)
                .build();
        
        log.debug("[Dify流式] 构建流式请求 - 用户: {}, 会话ID: 自动生成", user);
        
        ChatStreamCallback callback = new ChatStreamCallback() {
            private int messageCount = 0;
            
            @Override
            public void onMessage(MessageEvent event) {
                if (event.getAnswer() != null) {
                    messageCount++;
                    responseBuilder.append(event.getAnswer());
                    log.debug("[Dify流式] 接收消息片段 - 用户: {}, 片段#{}, 当前长度: {}", 
                            user, messageCount, responseBuilder.length());
                }
            }
            
            @Override
            public void onMessageEnd(MessageEndEvent event) {
                long streamDuration = System.currentTimeMillis() - streamStartTime;
                log.info("[Dify流式] 流式响应结束 - 用户: {}, 耗时: {}ms, 消息片段数: {}, 完整回复长度: {}", 
                        user, streamDuration, messageCount, responseBuilder.length());
                log.debug("[Dify流式] 完整回复内容: {}", responseBuilder.toString());
                future.complete(responseBuilder.toString());
            }
            
            @Override
            public void onError(ErrorEvent event) {
                long streamDuration = System.currentTimeMillis() - streamStartTime;
                log.error("[Dify流式] 流式响应错误 - 用户: {}, 耗时: {}ms, 错误信息: {}", 
                        user, streamDuration, event.getMessage());
                future.completeExceptionally(new RuntimeException("流式响应错误: " + event.getMessage()));
            }
            
            @Override
            public void onMessageReplace(MessageReplaceEvent event) {
                // 处理消息替换事件
                if (event.getAnswer() != null) {
                    int oldLength = responseBuilder.length();
                    responseBuilder.setLength(0);
                    responseBuilder.append(event.getAnswer());
                    log.debug("[Dify流式] 消息替换 - 用户: {}, 原长度: {}, 新长度: {}", 
                            user, oldLength, responseBuilder.length());
                }
            }
        };
        
        try {
            log.debug("[Dify流式] 发送流式请求 - 用户: {}", user);
            difyClient.sendChatMessageStream(request, callback);
            String result = future.get(30, java.util.concurrent.TimeUnit.SECONDS); // 30秒超时
            log.info("[Dify流式] 流式处理完成 - 用户: {}, 总耗时: {}ms", 
                    user, System.currentTimeMillis() - streamStartTime);
            return result;
        } catch (Exception e) {
            long streamDuration = System.currentTimeMillis() - streamStartTime;
            log.error("[Dify流式] 流式响应处理失败 - 用户: {}, 耗时: {}ms, 错误信息: {}", 
                    user, streamDuration, e.getMessage(), e);
            throw new RuntimeException("流式响应处理失败", e);
        }
    }
    
    /**
     * 带重试机制的消息发送
     */
    private String sendChatMessageWithRetry(String message, String user, int maxAttempts) throws Exception {
        Exception lastException = null;
        long retryStartTime = System.currentTimeMillis();
        
        log.info("[Dify重试] 开始重试机制 - 用户: {}, 最大重试次数: {}, 重试间隔: {}ms", 
                user, maxAttempts, difyProperties.getRetry().getDelay());
        
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            long attemptStartTime = System.currentTimeMillis();
            try {
                log.debug("[Dify重试] 第{}次尝试 - 用户: {}", attempt, user);
                
                String result = doSendChatMessage(message, user);
                
                long attemptDuration = System.currentTimeMillis() - attemptStartTime;
                long totalDuration = System.currentTimeMillis() - retryStartTime;
                
                if (attempt == 1) {
                    log.info("[Dify重试] 首次调用成功 - 用户: {}, 耗时: {}ms", user, attemptDuration);
                } else {
                    log.info("[Dify重试] 第{}次重试成功 - 用户: {}, 本次耗时: {}ms, 总耗时: {}ms", 
                            attempt, user, attemptDuration, totalDuration);
                }
                
                return result;
                
            } catch (Exception e) {
                lastException = e;
                long attemptDuration = System.currentTimeMillis() - attemptStartTime;
                
                if (attempt < maxAttempts) {
                    log.warn("[Dify重试] 第{}次调用失败，准备重试 - 用户: {}, 耗时: {}ms, 错误: {}", 
                            attempt, user, attemptDuration, e.getMessage());
                    
                    try {
                        log.debug("[Dify重试] 等待{}ms后进行第{}次重试 - 用户: {}", 
                                difyProperties.getRetry().getDelay(), attempt + 1, user);
                        Thread.sleep(difyProperties.getRetry().getDelay());
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        log.error("[Dify重试] 重试等待被中断 - 用户: {}", user);
                        throw new RuntimeException("重试被中断", ie);
                    }
                } else {
                    log.error("[Dify重试] 第{}次调用失败，已达最大重试次数 - 用户: {}, 耗时: {}ms, 错误: {}", 
                            attempt, user, attemptDuration, e.getMessage());
                }
            }
        }
        
        long totalDuration = System.currentTimeMillis() - retryStartTime;
        log.error("[Dify重试] 重试{}次后仍然失败 - 用户: {}, 总耗时: {}ms", maxAttempts, user, totalDuration);
        throw new RuntimeException("重试" + maxAttempts + "次后仍然失败", lastException);
    }
    
    /**
     * 实际发送消息到Dify API
     */
    private String doSendChatMessage(String message, String user) throws IOException, DifyApiException {
        long apiStartTime = System.currentTimeMillis();
        
        // 构建聊天消息请求
        ChatMessage request = ChatMessage.builder()
                .inputs(new HashMap<>()) // 空的inputs
                .query(message)
                .responseMode(ResponseMode.BLOCKING) // 阻塞模式
                .conversationId("") // 空的会话ID，让Dify自动创建新会话
                .user(user)
                .autoGenerateName(true) // 自动生成会话名称
                .build();
        
        log.debug("[Dify API调用] 构建请求 - 用户: {}, 响应模式: BLOCKING, 会话ID: 自动生成", user);
        log.debug("[Dify API调用] 请求参数 - 消息长度: {}, 自动生成名称: true", message.length());
        
        // 调用Dify API
        log.debug("[Dify API调用] 发送请求到Dify服务器 - 用户: {}", user);
        ChatMessageResponse response = difyClient.sendChatMessage(request);
        
        long apiDuration = System.currentTimeMillis() - apiStartTime;
        
        if (response != null && response.getAnswer() != null) {
            String answer = response.getAnswer();
            log.info("[Dify API调用] API调用成功 - 用户: {}, 耗时: {}ms, 回复长度: {}", 
                    user, apiDuration, answer.length());
            log.debug("[Dify API调用] 请求消息: {}", message);
            log.debug("[Dify API调用] AI回复: {}", answer);
            
            // 记录响应的其他信息
            if (response.getConversationId() != null) {
                log.debug("[Dify API调用] 会话ID: {}", response.getConversationId());
            }
            if (response.getMessageId() != null) {
                log.debug("[Dify API调用] 消息ID: {}", response.getMessageId());
            }
            
            return answer;
        } else {
            log.error("[Dify API调用] API响应异常 - 用户: {}, 耗时: {}ms, 响应为空或格式异常", user, apiDuration);
            log.debug("[Dify API调用] 响应对象: {}", response);
            return "抱歉，AI服务返回了异常响应。";
        }
    }
    
    /**
     * 测试Dify API连接
     *
     * @return 连接是否成功
     */
    public boolean testConnection() {
        log.info("[Dify连接测试] 开始测试Dify API连接 - baseUrl: {}", difyProperties.getBaseUrl());
        
        if (difyProperties.getApiKey() == null || difyProperties.getApiKey().trim().isEmpty()) {
            log.warn("[Dify连接测试] API密钥未配置，跳过连接测试");
            return false;
        }
        
        if (difyClient == null) {
            log.warn("[Dify连接测试] DifyClient未初始化，跳过连接测试");
            return false;
        }
        
        long testStartTime = System.currentTimeMillis();
        try {
            log.debug("[Dify连接测试] 调用getAppInfo接口测试连接");
            
            // 使用官方客户端获取应用信息来测试连接
            io.github.imfangs.dify.client.model.chat.AppInfoResponse appInfo = difyClient.getAppInfo();
            
            long testDuration = System.currentTimeMillis() - testStartTime;
            
            if (appInfo != null) {
                log.info("[Dify连接测试] 连接测试成功 - 耗时: {}ms, 应用名称: {}, 应用模式: {}", 
                        testDuration, appInfo.getName(), appInfo.getMode());
                log.debug("[Dify连接测试] 应用详细信息 - 描述: {}", 
                        appInfo.getDescription());
                return true;
            } else {
                log.error("[Dify连接测试] 连接测试失败 - 耗时: {}ms, 应用信息为空", testDuration);
                return false;
            }
            
        } catch (Exception e) {
            long testDuration = System.currentTimeMillis() - testStartTime;
            log.error("[Dify连接测试] 连接测试失败 - 耗时: {}ms, 错误信息: {}", testDuration, e.getMessage(), e);
            
            // 根据异常类型提供更详细的错误信息
            if (e instanceof DifyApiException) {
                DifyApiException difyException = (DifyApiException) e;
                log.error("[Dify连接测试] Dify API异常 - 错误码: {}, 错误信息: {}", 
                        difyException.getErrorCode(), difyException.getErrorMessage());
            } else if (e instanceof IOException) {
                log.error("[Dify连接测试] 网络连接异常，请检查网络设置和baseUrl配置");
            }
            
            return false;
        }
    }
}
package com.example.wework.service;

/**
 * Dify AI服务接口
 * 定义与Dify AI平台交互的服务层方法
 */
public interface IDifyService {
    
    /**
     * 发送聊天消息到Dify AI（阻塞模式）
     *
     * @param message 用户消息
     * @param user    用户ID
     * @return AI回复
     */
    String sendChatMessage(String message, String user);
    
    /**
     * 发送聊天消息到Dify AI
     *
     * @param message 用户消息
     * @param user    用户ID
     * @param streaming 是否使用流式模式
     * @return AI回复
     */
    String sendChatMessage(String message, String user, boolean streaming);
    
    /**
     * 测试Dify API连接
     *
     * @return 连接是否成功
     */
    boolean testConnection();
}
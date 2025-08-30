package com.example.wework.exception;

/**
 * 企业微信相关异常
 * 用于封装企业微信业务逻辑中的各种异常情况
 */
public class WeWorkException extends RuntimeException {
    
    /**
     * 错误码
     */
    private final String errorCode;
    
    /**
     * 错误类型
     */
    private final ErrorType errorType;
    
    /**
     * 错误类型枚举
     */
    public enum ErrorType {
        /**
         * 配置错误
         */
        CONFIG_ERROR("配置错误"),
        
        /**
         * 加密解密错误
         */
        CRYPTO_ERROR("加密解密错误"),
        
        /**
         * 消息处理错误
         */
        MESSAGE_ERROR("消息处理错误"),
        
        /**
         * AI服务错误
         */
        AI_SERVICE_ERROR("AI服务错误"),
        
        /**
         * 网络连接错误
         */
        NETWORK_ERROR("网络连接错误"),
        
        /**
         * 参数验证错误
         */
        VALIDATION_ERROR("参数验证错误"),
        
        /**
         * 系统内部错误
         */
        SYSTEM_ERROR("系统内部错误");
        
        private final String description;
        
        ErrorType(String description) {
            this.description = description;
        }
        
        public String getDescription() {
            return description;
        }
    }
    
    /**
     * 构造函数
     *
     * @param errorType 错误类型
     * @param errorCode 错误码
     * @param message 错误消息
     */
    public WeWorkException(ErrorType errorType, String errorCode, String message) {
        super(message);
        this.errorType = errorType;
        this.errorCode = errorCode;
    }
    
    /**
     * 构造函数
     *
     * @param errorType 错误类型
     * @param errorCode 错误码
     * @param message 错误消息
     * @param cause 原因异常
     */
    public WeWorkException(ErrorType errorType, String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorType = errorType;
        this.errorCode = errorCode;
    }
    
    /**
     * 构造函数（简化版）
     *
     * @param errorType 错误类型
     * @param message 错误消息
     */
    public WeWorkException(ErrorType errorType, String message) {
        this(errorType, errorType.name(), message);
    }
    
    /**
     * 构造函数（简化版）
     *
     * @param errorType 错误类型
     * @param message 错误消息
     * @param cause 原因异常
     */
    public WeWorkException(ErrorType errorType, String message, Throwable cause) {
        this(errorType, errorType.name(), message, cause);
    }
    
    /**
     * 获取错误码
     */
    public String getErrorCode() {
        return errorCode;
    }
    
    /**
     * 获取错误类型
     */
    public ErrorType getErrorType() {
        return errorType;
    }
    
    /**
     * 获取用户友好的错误消息
     */
    public String getUserFriendlyMessage() {
        switch (errorType) {
            case CONFIG_ERROR:
                return "系统配置异常，请联系管理员检查配置";
            case CRYPTO_ERROR:
                return "消息加密解密失败，请稍后重试";
            case MESSAGE_ERROR:
                return "消息处理失败，请检查消息格式";
            case AI_SERVICE_ERROR:
                return "AI服务暂时不可用，请稍后重试";
            case NETWORK_ERROR:
                return "网络连接异常，请检查网络设置";
            case VALIDATION_ERROR:
                return "请求参数无效，请检查输入内容";
            case SYSTEM_ERROR:
            default:
                return "系统异常，请稍后重试";
        }
    }
    
    /**
     * 创建配置错误异常
     */
    public static WeWorkException configError(String message) {
        return new WeWorkException(ErrorType.CONFIG_ERROR, message);
    }
    
    /**
     * 创建配置错误异常
     */
    public static WeWorkException configError(String message, Throwable cause) {
        return new WeWorkException(ErrorType.CONFIG_ERROR, message, cause);
    }
    
    /**
     * 创建加密解密错误异常
     */
    public static WeWorkException cryptoError(String message) {
        return new WeWorkException(ErrorType.CRYPTO_ERROR, message);
    }
    
    /**
     * 创建加密解密错误异常
     */
    public static WeWorkException cryptoError(String message, Throwable cause) {
        return new WeWorkException(ErrorType.CRYPTO_ERROR, message, cause);
    }
    
    /**
     * 创建消息处理错误异常
     */
    public static WeWorkException messageError(String message) {
        return new WeWorkException(ErrorType.MESSAGE_ERROR, message);
    }
    
    /**
     * 创建消息处理错误异常
     */
    public static WeWorkException messageError(String message, Throwable cause) {
        return new WeWorkException(ErrorType.MESSAGE_ERROR, message, cause);
    }
    
    /**
     * 创建AI服务错误异常
     */
    public static WeWorkException aiServiceError(String message) {
        return new WeWorkException(ErrorType.AI_SERVICE_ERROR, message);
    }
    
    /**
     * 创建AI服务错误异常
     */
    public static WeWorkException aiServiceError(String message, Throwable cause) {
        return new WeWorkException(ErrorType.AI_SERVICE_ERROR, message, cause);
    }
    
    /**
     * 创建网络连接错误异常
     */
    public static WeWorkException networkError(String message) {
        return new WeWorkException(ErrorType.NETWORK_ERROR, message);
    }
    
    /**
     * 创建网络连接错误异常
     */
    public static WeWorkException networkError(String message, Throwable cause) {
        return new WeWorkException(ErrorType.NETWORK_ERROR, message, cause);
    }
    
    /**
     * 创建参数验证错误异常
     */
    public static WeWorkException validationError(String message) {
        return new WeWorkException(ErrorType.VALIDATION_ERROR, message);
    }
    
    /**
     * 创建系统内部错误异常
     */
    public static WeWorkException systemError(String message) {
        return new WeWorkException(ErrorType.SYSTEM_ERROR, message);
    }
    
    /**
     * 创建系统内部错误异常
     */
    public static WeWorkException systemError(String message, Throwable cause) {
        return new WeWorkException(ErrorType.SYSTEM_ERROR, message, cause);
    }
    
    @Override
    public String toString() {
        return String.format("WeWorkException{errorType=%s, errorCode='%s', message='%s'}", 
                errorType, errorCode, getMessage());
    }
}
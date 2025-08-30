package com.example.wework.service;

import com.example.wework.config.WeWorkProperties;
import com.example.wework.aes.AesException;
import com.example.wework.aes.WXBizJsonMsgCrypt;
import com.example.wework.exception.WeWorkException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;

/**
 * 企业微信加密解密服务
 */
@Slf4j
@Service
public class WeWorkCryptService {

    @Autowired
    private WeWorkProperties weWorkProperties;
    
    private WXBizJsonMsgCrypt wxcpt;
    
    @PostConstruct
    public void init() {
        try {
            log.info("[加密服务] 开始初始化企业微信加密解密服务");
            
            // 检查配置是否完整
            if (weWorkProperties.getToken() == null || weWorkProperties.getToken().trim().isEmpty() ||
                weWorkProperties.getEncodingAesKey() == null || weWorkProperties.getEncodingAesKey().trim().isEmpty() ||
                weWorkProperties.getCorpId() == null
            ) {
                log.warn("[加密服务] 企业微信配置不完整，跳过加密解密服务初始化");
                log.warn("[加密服务] 缺失配置项 - Token: {}, EncodingAesKey: {}, CorpId: {}", 
                        weWorkProperties.getToken() != null && !weWorkProperties.getToken().trim().isEmpty() ? "已配置" : "未配置",
                        weWorkProperties.getEncodingAesKey() != null && !weWorkProperties.getEncodingAesKey().trim().isEmpty() ? "已配置" : "未配置",
                        weWorkProperties.getCorpId() != null ? "已配置" : "未配置");
                return;
            }
            
            log.info("[加密服务] 配置验证通过，开始创建WXBizJsonMsgCrypt实例");
            log.debug("[加密服务] 配置参数 - Token: {}, EncodingAesKey长度: {}, CorpId: {}", 
                    weWorkProperties.getToken(), 
                    weWorkProperties.getEncodingAesKey().length(), 
                    weWorkProperties.getCorpId());
            
            this.wxcpt = new WXBizJsonMsgCrypt(
                    weWorkProperties.getToken(),
                    weWorkProperties.getEncodingAesKey(),
                    weWorkProperties.getCorpId()
            );
            
            log.info("[加密服务] 企业微信加密解密服务初始化完成，CorpId: {}", weWorkProperties.getCorpId());
        } catch (Exception e) {
            log.error("[加密服务] 企业微信加密解密服务初始化失败 - 错误类型: {}, 错误信息: {}", 
                    e.getClass().getSimpleName(), e.getMessage(), e);
            log.warn("[加密服务] 服务将继续启动，但WeWork功能将不可用。请检查application.yml中的WeWork配置");
        }
    }
    
    /**
     * 验证URL（仅在启动时或需要时调用）
     *
     * @param msgSignature 消息签名
     * @param timeStamp    时间戳
     * @param nonce        随机数
     * @param echoStr      回显字符串
     * @return 验证结果
     */
    public String verifyUrl(String msgSignature, String timeStamp, String nonce, String echoStr) {
        if (wxcpt == null) {
            log.error("[URL验证] 企业微信加密服务未初始化，无法进行URL验证");
            return null;
        }
        
        try {
            log.info("[URL验证] 开始验证URL - msgSignature: {}, timeStamp: {}, nonce: {}, echoStr长度: {}", 
                    msgSignature, timeStamp, nonce, echoStr != null ? echoStr.length() : 0);
            
            long startTime = System.currentTimeMillis();
            String result = wxcpt.VerifyURL(msgSignature, timeStamp, nonce, echoStr);
            long duration = System.currentTimeMillis() - startTime;
            
            log.info("[URL验证] URL验证成功 - 耗时: {}ms, 结果长度: {}", duration, result != null ? result.length() : 0);
            log.debug("[URL验证] 验证结果: {}", result);
            return result;
        } catch (AesException e) {
            log.error("[URL验证] URL验证失败 - 错误码: {}, 错误信息: {}", e.getCode(), e.getMessage(), e);
            logAesExceptionDetails("URL验证", e, msgSignature, timeStamp, nonce);
            throw WeWorkException.cryptoError("URL验证失败: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("[URL验证] URL验证发生未知异常 - 异常类型: {}, 错误信息: {}", 
                    e.getClass().getSimpleName(), e.getMessage(), e);
            throw WeWorkException.systemError("URL验证系统异常: " + e.getMessage(), e);
        }
    }
    
    /**
     * 解密消息
     *
     * @param msgSignature 消息签名
     * @param timeStamp    时间戳
     * @param nonce        随机数
     * @param postData     加密的消息数据
     * @return 解密后的消息
     */
    public String decryptMsg(String msgSignature, String timeStamp, String nonce, String postData) {
        if (wxcpt == null) {
            log.error("[消息解密] 企业微信加密服务未初始化，无法解密消息");
            return null;
        }
        
        try {
            log.info("[消息解密] 开始解密消息 - msgSignature: {}, timeStamp: {}, nonce: {}, 加密数据长度: {}", 
                    msgSignature, timeStamp, nonce, postData != null ? postData.length() : 0);
            log.debug("[消息解密] 加密数据内容: {}", postData);
            
            long startTime = System.currentTimeMillis();
            String result = wxcpt.DecryptMsgByBot(msgSignature, timeStamp, nonce, postData);
            long duration = System.currentTimeMillis() - startTime;
            
            log.info("[消息解密] 消息解密成功 - 耗时: {}ms, 解密后长度: {}", duration, result != null ? result.length() : 0);
            log.debug("[消息解密] 解密后内容: {}", result);
            return result;
        } catch (AesException e) {
            log.error("[消息解密] 消息解密失败 - 错误码: {}, 错误信息: {}", e.getCode(), e.getMessage(), e);
            logAesExceptionDetails("消息解密", e, msgSignature, timeStamp, nonce);
            throw WeWorkException.cryptoError("消息解密失败: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("[消息解密] 消息解密发生未知异常 - 异常类型: {}, 错误信息: {}", 
                    e.getClass().getSimpleName(), e.getMessage(), e);
            throw WeWorkException.systemError("消息解密系统异常: " + e.getMessage(), e);
        }
    }
    
    /**
     * 加密消息
     *
     * @param replyMsg  要加密的回复消息
     * @param timeStamp 时间戳
     * @param nonce     随机数
     * @return 加密后的消息
     */
    public String encryptMsg(String replyMsg, String timeStamp, String nonce) {
        if (wxcpt == null) {
            log.error("[消息加密] 企业微信加密服务未初始化，无法加密消息");
            return null;
        }
        
        try {
            log.info("[消息加密] 开始加密消息 - timeStamp: {}, nonce: {}, 消息长度: {}", 
                    timeStamp, nonce, replyMsg != null ? replyMsg.length() : 0);
            log.debug("[消息加密] 待加密消息内容: {}", replyMsg);
            
            long startTime = System.currentTimeMillis();
            String result = wxcpt.EncryptMsg(replyMsg, timeStamp, nonce);
            long duration = System.currentTimeMillis() - startTime;
            
            log.info("[消息加密] 消息加密成功 - 耗时: {}ms, 加密后长度: {}", duration, result != null ? result.length() : 0);
            log.debug("[消息加密] 加密后内容: {}", result);
            return result;
        } catch (AesException e) {
            log.error("[消息加密] 消息加密失败 - 错误码: {}, 错误信息: {}", e.getCode(), e.getMessage(), e);
            logAesExceptionDetails("消息加密", e, null, timeStamp, nonce);
            throw WeWorkException.cryptoError("消息加密失败: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("[消息加密] 消息加密发生未知异常 - 异常类型: {}, 错误信息: {}", 
                    e.getClass().getSimpleName(), e.getMessage(), e);
            throw WeWorkException.systemError("消息加密系统异常: " + e.getMessage(), e);
        }
    }
    
    /**
     * 检查服务是否已初始化
     *
     * @return 是否已初始化
     */
    public boolean isInitialized() {
        boolean initialized = wxcpt != null;
        log.debug("[加密服务] 服务初始化状态检查: {}", initialized ? "已初始化" : "未初始化");
        return initialized;
    }
    
    /**
     * 记录AES异常的详细信息
     *
     * @param operation 操作类型
     * @param e AES异常
     * @param msgSignature 消息签名
     * @param timeStamp 时间戳
     * @param nonce 随机数
     */
    private void logAesExceptionDetails(String operation, AesException e, String msgSignature, String timeStamp, String nonce) {
        int errorCode = e.getCode();
        log.debug("[{}] AES异常详情 - 错误码: {}, 消息签名: {}, 时间戳: {}, 随机数: {}", 
                operation, errorCode, msgSignature, timeStamp, nonce);
        
        // 根据错误码提供具体的错误说明
        switch (errorCode) {
            case -40001:
                log.warn("[{}] 签名验证错误 - 请检查Token配置是否正确", operation);
                break;
            case -40002:
                log.warn("[{}] XML解析失败 - 请检查消息格式是否正确", operation);
                break;
            case -40003:
                log.warn("[{}] SHA加密生成签名失败 - 系统加密算法异常", operation);
                break;
            case -40004:
                log.warn("[{}] AES解密失败 - 请检查EncodingAESKey配置是否正确", operation);
                break;
            case -40005:
                log.warn("[{}] AES加密失败 - 系统加密算法异常", operation);
                break;
            case -40006:
                log.warn("[{}] AES解密后得到的buffer非法 - 消息格式错误", operation);
                break;
            case -40007:
                log.warn("[{}] Base64解码失败 - 消息编码格式错误", operation);
                break;
            case -40008:
                log.warn("[{}] Base64编码失败 - 系统编码算法异常", operation);
                break;
            case -40009:
                log.warn("[{}] AES解密后得到的XML格式错误 - 消息内容格式异常", operation);
                break;
            case -40010:
                log.warn("[{}] AES解密后corpid校验失败 - 请检查CorpId配置是否正确", operation);
                break;
            default:
                log.warn("[{}] 未知AES错误码: {} - 请查阅企业微信官方文档", operation, errorCode);
                break;
        }
        
        // 记录可能的解决方案
        if (errorCode == -40001 || errorCode == -40003) {
            log.info("[{}] 建议检查: 1) Token配置是否正确 2) 时间戳和随机数是否有效 3) 消息签名计算是否正确", operation);
        } else if (errorCode == -40004 || errorCode == -40005) {
            log.info("[{}] 建议检查: 1) EncodingAESKey配置是否正确 2) 密钥长度是否为43位 3) 密钥是否包含非法字符", operation);
        } else if (errorCode == -40010) {
            log.info("[{}] 建议检查: 1) CorpId配置是否正确 2) 是否与企业微信后台配置一致", operation);
        }
    }
}
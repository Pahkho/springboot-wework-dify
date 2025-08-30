package com.example.wework.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

/**
 * 全局异常处理器
 * 统一处理应用中的异常，提供详细的错误日志记录和用户友好的错误响应
 */
@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理企业微信业务异常
     */
    @ExceptionHandler(WeWorkException.class)
    public ResponseEntity<Map<String, Object>> handleWeWorkException(WeWorkException e) {
        String requestInfo = getRequestInfo();
        log.error("[全局异常] 企业微信业务异常 - {} - 错误类型: {}, 错误码: {}, 错误信息: {}", 
                requestInfo, e.getErrorType().getDescription(), e.getErrorCode(), e.getMessage(), e);
        
        Map<String, Object> errorResponse = createErrorResponse(
                e.getErrorCode(), 
                e.getUserFriendlyMessage(), 
                e.getClass().getSimpleName()
        );
        
        // 添加业务异常特有的字段
        errorResponse.put("errorType", e.getErrorType().name());
        errorResponse.put("errorTypeDescription", e.getErrorType().getDescription());
        errorResponse.put("technicalMessage", e.getMessage());
        
        // 根据错误类型返回不同的HTTP状态码
        HttpStatus status = getHttpStatusForErrorType(e.getErrorType());
        
        return ResponseEntity.status(status).body(errorResponse);
    }

    /**
     * 处理运行时异常
     */
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, Object>> handleRuntimeException(RuntimeException e) {
        String requestInfo = getRequestInfo();
        log.error("[全局异常] 运行时异常 - {} - 异常类型: {}, 错误信息: {}", 
                requestInfo, e.getClass().getSimpleName(), e.getMessage(), e);
        
        Map<String, Object> errorResponse = createErrorResponse(
                "RUNTIME_ERROR", 
                "系统运行异常，请稍后重试", 
                e.getClass().getSimpleName()
        );
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
    }

    /**
     * 处理非法参数异常
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgumentException(IllegalArgumentException e) {
        String requestInfo = getRequestInfo();
        log.warn("[全局异常] 参数异常 - {} - 错误信息: {}", requestInfo, e.getMessage(), e);
        
        Map<String, Object> errorResponse = createErrorResponse(
                "INVALID_PARAMETER", 
                "请求参数无效: " + e.getMessage(), 
                "IllegalArgumentException"
        );
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
    }

    /**
     * 处理空指针异常
     */
    @ExceptionHandler(NullPointerException.class)
    public ResponseEntity<Map<String, Object>> handleNullPointerException(NullPointerException e) {
        String requestInfo = getRequestInfo();
        log.error("[全局异常] 空指针异常 - {} - 堆栈信息: {}", 
                requestInfo, getStackTraceString(e), e);
        
        Map<String, Object> errorResponse = createErrorResponse(
                "NULL_POINTER_ERROR", 
                "系统内部错误，请联系管理员", 
                "NullPointerException"
        );
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
    }

    /**
     * 处理所有其他异常
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericException(Exception e) {
        String requestInfo = getRequestInfo();
        log.error("[全局异常] 未处理异常 - {} - 异常类型: {}, 错误信息: {}", 
                requestInfo, e.getClass().getSimpleName(), e.getMessage(), e);
        
        Map<String, Object> errorResponse = createErrorResponse(
                "UNKNOWN_ERROR", 
                "系统异常，请稍后重试", 
                e.getClass().getSimpleName()
        );
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
    }

    /**
     * 获取请求信息
     */
    private String getRequestInfo() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                String method = request.getMethod();
                String uri = request.getRequestURI();
                String queryString = request.getQueryString();
                String remoteAddr = getClientIpAddress(request);
                
                StringBuilder info = new StringBuilder();
                info.append("请求方法: ").append(method);
                info.append(", URI: ").append(uri);
                if (queryString != null) {
                    info.append("?").append(queryString);
                }
                info.append(", 客户端IP: ").append(remoteAddr);
                
                return info.toString();
            }
        } catch (Exception e) {
            log.debug("[全局异常] 获取请求信息失败: {}", e.getMessage());
        }
        return "请求信息获取失败";
    }

    /**
     * 根据错误类型获取对应的HTTP状态码
     */
    private HttpStatus getHttpStatusForErrorType(WeWorkException.ErrorType errorType) {
        switch (errorType) {
            case VALIDATION_ERROR:
                return HttpStatus.BAD_REQUEST;
            case CONFIG_ERROR:
                return HttpStatus.INTERNAL_SERVER_ERROR;
            case CRYPTO_ERROR:
                return HttpStatus.INTERNAL_SERVER_ERROR;
            case MESSAGE_ERROR:
                return HttpStatus.BAD_REQUEST;
            case AI_SERVICE_ERROR:
                return HttpStatus.SERVICE_UNAVAILABLE;
            case NETWORK_ERROR:
                return HttpStatus.SERVICE_UNAVAILABLE;
            case SYSTEM_ERROR:
            default:
                return HttpStatus.INTERNAL_SERVER_ERROR;
        }
    }

    /**
     * 获取客户端真实IP地址
     */
    private String getClientIpAddress(HttpServletRequest request) {
        String[] headerNames = {
                "X-Forwarded-For",
                "X-Real-IP",
                "Proxy-Client-IP",
                "WL-Proxy-Client-IP",
                "HTTP_CLIENT_IP",
                "HTTP_X_FORWARDED_FOR"
        };
        
        for (String headerName : headerNames) {
            String ip = request.getHeader(headerName);
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                // 多级代理的情况，取第一个IP
                if (ip.contains(",")) {
                    ip = ip.split(",")[0].trim();
                }
                return ip;
            }
        }
        
        return request.getRemoteAddr();
    }

    /**
     * 创建错误响应
     */
    private Map<String, Object> createErrorResponse(String errorCode, String message, String exceptionType) {
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("success", false);
        errorResponse.put("errorCode", errorCode);
        errorResponse.put("message", message);
        errorResponse.put("exceptionType", exceptionType);
        errorResponse.put("timestamp", System.currentTimeMillis());
        
        log.debug("[全局异常] 创建错误响应 - 错误码: {}, 消息: {}, 异常类型: {}", 
                errorCode, message, exceptionType);
        
        return errorResponse;
    }

    /**
     * 获取异常堆栈信息的前几行
     */
    private String getStackTraceString(Throwable e) {
        StackTraceElement[] stackTrace = e.getStackTrace();
        if (stackTrace.length == 0) {
            return "无堆栈信息";
        }
        
        StringBuilder sb = new StringBuilder();
        // 只取前3行堆栈信息，避免日志过长
        int maxLines = Math.min(3, stackTrace.length);
        for (int i = 0; i < maxLines; i++) {
            if (i > 0) {
                sb.append(" -> ");
            }
            StackTraceElement element = stackTrace[i];
            sb.append(element.getClassName())
              .append(".")
              .append(element.getMethodName())
              .append("(")
              .append(element.getFileName())
              .append(":")
              .append(element.getLineNumber())
              .append(")");
        }
        
        return sb.toString();
    }
}
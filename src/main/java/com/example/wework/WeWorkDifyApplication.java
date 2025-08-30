package com.example.wework;

import com.example.wework.config.DifyProperties;
import com.example.wework.config.WeWorkProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;

/**
 * Spring Boot启动类
 */
@Slf4j
@SpringBootApplication
@EnableConfigurationProperties({WeWorkProperties.class, DifyProperties.class})
public class WeWorkDifyApplication implements CommandLineRunner {
    

    
    @Autowired
    private Environment environment;
    
    public static void main(String[] args) {
        try {
            ConfigurableApplicationContext context = SpringApplication.run(WeWorkDifyApplication.class, args);
            
            String serverPort = context.getEnvironment().getProperty("server.port", "8080");
            String contextPath = context.getEnvironment().getProperty("server.servlet.context-path", "");

            // log.info("=".repeat(60));
            log.info("🚀 企业微信 Dify AI 集成服务启动成功！");
            log.info("服务地址: http://localhost:{}{}", serverPort, contextPath);
            // log.info("=".repeat(50));
            
        } catch (Exception e) {
            log.error("应用启动失败", e);
            System.exit(1);
        }
    }
    
    @Override
    public void run(String... args) throws Exception {
        log.info("WeWork Dify Application 运行中...");
    }
    
    /**
     * 脱敏敏感信息
     */
    private static String maskSensitiveInfo(String info) {
        if (info == null || info.length() <= 8) {
            return "***";
        }
        return info.substring(0, 4) + "***" + info.substring(info.length() - 4);
    }
}
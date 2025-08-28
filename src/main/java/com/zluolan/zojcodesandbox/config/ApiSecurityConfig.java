package com.zluolan.zojcodesandbox.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import java.util.List;
import java.util.Map;

/**
 * API安全配置类
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "api.security")
public class ApiSecurityConfig {
    
    /**
     * 受信任的访问密钥列表
     */
    private List<String> trustedKeys;
    
    /**
     * 密钥映射表
     */
    private Map<String, String> secretKeys;
    
    /**
     * 简单鉴权方式使用的授权密钥
     */
    private String authorizationKey;
    
    /**
     * 签名验证的时间窗口（单位：毫秒）
     * 默认值：10分钟
     */
    private long signatureTimeWindow = 10 * 60 * 1000; // 10 minutes
    
    public List<String> getTrustedKeys() {
        return trustedKeys;
    }

    public void setTrustedKeys(List<String> trustedKeys) {
        this.trustedKeys = trustedKeys;
    }

    public Map<String, String> getSecretKeys() {
        return secretKeys;
    }

    public void setSecretKeys(Map<String, String> secretKeys) {
        this.secretKeys = secretKeys;
    }

    public String getAuthorizationKey() {
        return authorizationKey;
    }

    public void setAuthorizationKey(String authorizationKey) {
        this.authorizationKey = authorizationKey;
    }

    public long getSignatureTimeWindow() {
        return signatureTimeWindow;
    }

    public void setSignatureTimeWindow(long signatureTimeWindow) {
        this.signatureTimeWindow = signatureTimeWindow;
    }
}
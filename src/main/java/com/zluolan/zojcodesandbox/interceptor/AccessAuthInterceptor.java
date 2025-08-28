package com.zluolan.zojcodesandbox.interceptor;

import com.zluolan.zojcodesandbox.annotation.AccessAuth;
import com.zluolan.zojcodesandbox.config.ApiSecurityConfig;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.List;

/**
 * API访问鉴权拦截器
 */
@Component
public class AccessAuthInterceptor implements HandlerInterceptor {
    private static final Logger log = LoggerFactory.getLogger(AccessAuthInterceptor.class);

    @Autowired
    private ApiSecurityConfig apiSecurityConfig;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }

        AccessAuth accessAuth = ((HandlerMethod) handler).getMethodAnnotation(AccessAuth.class);
        if (accessAuth == null) {
            return true;
        }

        switch (accessAuth.value()) {
            case SIMPLE:
                return handleApiKeyAuth(request, response);
            case SIGNATURE:
                return handleSignatureAuth(request, response);
            case NONE:
            default:
                return true;
        }
    }

    private boolean handleApiKeyAuth(HttpServletRequest request, HttpServletResponse response) throws Exception {
        String authKey = request.getHeader("Authorization");
        if (authKey == null || authKey.isEmpty()) {
            log.error("Missing authorization key");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("Missing authorization key");
            return false;
        }

        if (!apiSecurityConfig.getAuthorizationKey().equals(authKey)) {
            log.error("Invalid authorization key: {}", authKey);
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("Invalid authorization key");
            return false;
        }

        return true;
    }

    private boolean handleSignatureAuth(HttpServletRequest request, HttpServletResponse response) throws Exception {
        String accessKey = request.getHeader("accessKey");
        String sign = request.getHeader("sign");
        String body = request.getHeader("body");
        String nonce = request.getHeader("nonce");
        String timestamp = request.getHeader("timestamp");

        // 校验参数是否完整
        if (accessKey == null || sign == null || body == null || nonce == null || timestamp == null) {
            log.error("请求参数不完整");
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write("请求参数不完整");
            return false;
        }

        // 校验时间戳是否过期（5分钟内有效）
        long currentTime = System.currentTimeMillis() / 1000;
        long requestTime = Long.parseLong(timestamp);
        if (Math.abs(currentTime - requestTime) > 300) {
            log.error("请求时间戳已过期");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("请求时间戳已过期");
            return false;
        }

        // 校验accessKey是否正确
        if (!accessKey.equals(apiSecurityConfig.getAuthorizationKey())) {
            log.error("accessKey不正确");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("accessKey不正确");
            return false;
        }

        // 校验签名是否正确
        // TODO: 实现签名验证逻辑
        // String serverSign = SignUtils.genSign(body, apiSecurityConfig.getSecretKey());
        // if (!sign.equals(serverSign)) {
        //     log.error("签名不正确");
        //     response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        //     response.getWriter().write("签名不正确");
        //     return false;
        // }

        log.info("请求认证通过，accessKey: {}", accessKey);
        return true;
    }
}
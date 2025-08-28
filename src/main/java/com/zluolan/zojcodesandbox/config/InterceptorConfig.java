package com.zluolan.zojcodesandbox.config;

import com.zluolan.zojcodesandbox.interceptor.AccessAuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import org.springframework.beans.factory.annotation.Autowired;

/**
 * 拦截器配置
 */
@Configuration
public class InterceptorConfig implements WebMvcConfigurer {
    
    @Autowired
    private AccessAuthInterceptor accessAuthInterceptor;
    
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 注册API访问鉴权拦截器，拦截所有/api/开头的请求
        registry.addInterceptor(accessAuthInterceptor)
                .addPathPatterns("/api/**");
    }
}
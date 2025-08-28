package com.zluolan.zojcodesandbox.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * API访问鉴权注解
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AccessAuth {
    
    /**
     * 鉴权方式
     * @return 鉴权方式
     */
    AuthType value() default AuthType.SIGNATURE;
    
    enum AuthType {
        /**
         * 简单的密钥验证
         */
        SIMPLE,
        
        /**
         * 签名验证（推荐）
         */
        SIGNATURE,
        
        /**
         * 无需验证（仅用于测试）
         */
        NONE
    }
}
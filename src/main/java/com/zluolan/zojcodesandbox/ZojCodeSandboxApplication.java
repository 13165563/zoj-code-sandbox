package com.zluolan.zojcodesandbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

/**
 * 代码沙箱主启动类
 */
@SpringBootApplication
@ComponentScan("com.zluolan")
public class ZojCodeSandboxApplication {
    private static final Logger log = LoggerFactory.getLogger(ZojCodeSandboxApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(ZojCodeSandboxApplication.class, args);
        log.info("代码沙箱服务启动成功");
    }
}
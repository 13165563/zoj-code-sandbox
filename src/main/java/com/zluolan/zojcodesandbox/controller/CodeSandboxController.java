package com.zluolan.zojcodesandbox.controller;

import com.zluolan.zojcodesandbox.JavaDockerSandbox;
import com.zluolan.zojcodesandbox.JavaNativeCodeSandbox;
import com.zluolan.zojcodesandbox.annotation.AccessAuth;
import com.zluolan.zojcodesandbox.model.ExecuteCodeRequest;
import com.zluolan.zojcodesandbox.model.ExecuteCodeResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 代码沙箱控制器
 */
@RestController
@RequestMapping("/")
public class CodeSandboxController {
    private static final Logger log = LoggerFactory.getLogger(CodeSandboxController.class);
    
    @Resource
    private JavaNativeCodeSandbox javaNativeSandbox;
    
    @Resource
    private JavaDockerSandbox javaDockerSandbox;
    
    /**
     * 执行代码
     * @param executeCodeRequest 执行代码请求
     * @return 执行代码响应
     */
    @PostMapping(value = "/executeCode", 
                produces = MediaType.APPLICATION_JSON_VALUE,
                consumes = MediaType.APPLICATION_JSON_VALUE)
    @AccessAuth(AccessAuth.AuthType.SIGNATURE) // 使用签名验证
    public ExecuteCodeResponse executeCode(@RequestBody ExecuteCodeRequest executeCodeRequest, HttpServletRequest request, HttpServletResponse response) {
        log.info("收到代码执行请求，类型: {}, 语言: {}", request.getHeader("Sandbox-Type"), executeCodeRequest.getLanguage());
        
        // 根据请求头中的Sandbox-Type决定使用哪种沙箱实现
        String sandboxType = request.getHeader("Sandbox-Type");
        if ("native".equalsIgnoreCase(sandboxType)) {
            log.info("使用原生代码沙箱实现");
            return javaNativeSandbox.executeCode(executeCodeRequest);
        } else {
            // 默认使用Docker沙箱
            log.info("使用Docker代码沙箱实现（默认）");
            return javaDockerSandbox.executeCode(executeCodeRequest);
        }
    }
    
    /**
     * 健康检查接口
     * @return 健康检查结果
     */
    @GetMapping("/health")
    @AccessAuth(AccessAuth.AuthType.NONE) // 健康检查接口无需验证
    public String healthCheck() {
        return "OK";
    }
}
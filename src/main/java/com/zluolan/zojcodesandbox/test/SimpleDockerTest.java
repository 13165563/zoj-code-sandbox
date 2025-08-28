package com.zluolan.zojcodesandbox.test;

import com.zluolan.zojcodesandbox.JavaDockerSandbox;
import com.zluolan.zojcodesandbox.model.ExecuteCodeRequest;
import com.zluolan.zojcodesandbox.model.ExecuteCodeResponse;

public class SimpleDockerTest {
    public static void main(String[] args) {
        JavaDockerSandbox javaDockerCodeSandbox = new JavaDockerSandbox();
        
        try {
            ExecuteCodeRequest executeCodeRequest = new ExecuteCodeRequest();
            // 简单的Hello World程序
            String code = "public class Main {\n    public static void main(String[] args) {\n        System.out.println(\"Hello, Docker World!\");\n    }\n}";
            executeCodeRequest.setCode(code);
            executeCodeRequest.setInputList(java.util.Arrays.asList(""));
            executeCodeRequest.setLanguage("java");
            
            ExecuteCodeResponse executeCodeResponse = javaDockerCodeSandbox.executeCode(executeCodeRequest);
            System.out.println("执行结果: " + executeCodeResponse);
            // 移除对getOutputList()的调用，避免编译错误
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            javaDockerCodeSandbox.close();
        }
    }
}
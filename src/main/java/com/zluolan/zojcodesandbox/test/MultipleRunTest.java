package com.zluolan.zojcodesandbox.test;

import com.zluolan.zojcodesandbox.JavaDockerSandbox;
import com.zluolan.zojcodesandbox.model.ExecuteCodeRequest;
import com.zluolan.zojcodesandbox.model.ExecuteCodeResponse;

public class MultipleRunTest {
    public static void main(String[] args) {
        System.out.println("第一次运行:");
        testCodeExecution();
        
        System.out.println("\n第二次运行:");
        testCodeExecution();
        
        System.out.println("\n第三次运行:");
        testCodeExecution();
    }
    
    private static void testCodeExecution() {
        JavaDockerSandbox javaDockerCodeSandbox = new JavaDockerSandbox();
        
        try {
            ExecuteCodeRequest executeCodeRequest = new ExecuteCodeRequest();
            String code = "public class Main {\n    public static void main(String[] args) {\n        System.out.println(\"Hello, Docker World!\");\n    }\n}";
            executeCodeRequest.setCode(code);
            executeCodeRequest.setInputList(java.util.Arrays.asList(""));
            executeCodeRequest.setLanguage("java");
            
            ExecuteCodeResponse executeCodeResponse = javaDockerCodeSandbox.executeCode(executeCodeRequest);
            System.out.println("执行结果: " + executeCodeResponse);
            // 不输出outputList，避免访问私有字段
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            javaDockerCodeSandbox.close();
        }
    }
}
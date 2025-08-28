package com.zluolan.zojcodesandbox.test;

import com.zluolan.zojcodesandbox.JavaDockerSandbox;
import com.zluolan.zojcodesandbox.model.ExecuteCodeRequest;
import com.zluolan.zojcodesandbox.model.ExecuteCodeResponse;

public class SimpleComputeArgs {
    public static void main(String[] args) {
//        JavaNativeCodeSandbox javaNativeCodeSandbox = new JavaNativeCodeSandbox();
        JavaDockerSandbox javaDockerCodeSandbox = new JavaDockerSandbox();
        ExecuteCodeRequest executeCodeRequest = new ExecuteCodeRequest();
        // 使用命令行参数方式的用户代码
        executeCodeRequest.setCode("public class Main {\n    public static void main(String[] args) {\n        int a = Integer.parseInt(args[0]);\n        int b = Integer.parseInt(args[1]);\n        System.out.println(\"结果:\" + (a + b));\n    }\n}");
        executeCodeRequest.setInputList(java.util.Arrays.asList("1 2", "3 4"));
        executeCodeRequest.setLanguage("java");
//        ExecuteCodeResponse executeCodeResponse = javaNativeCodeSandbox.executeCode(executeCodeRequest);
        ExecuteCodeResponse executeCodeResponse = javaDockerCodeSandbox.executeCode(executeCodeRequest);
        System.out.println(executeCodeResponse);
    }
}
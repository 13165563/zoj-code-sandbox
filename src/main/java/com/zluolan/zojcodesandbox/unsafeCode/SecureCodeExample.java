package com.zluolan.zojcodesandbox.unsafeCode;

import com.zluolan.zojcodesandbox.JavaNativeCodeSandboxSecure;
import com.zluolan.zojcodesandbox.model.ExecuteCodeRequest;
import com.zluolan.zojcodesandbox.model.ExecuteCodeResponse;

public class SecureCodeExample {
    public static void main(String[] args) {
        JavaNativeCodeSandboxSecure javaNativeCodeSandbox = new JavaNativeCodeSandboxSecure();
        ExecuteCodeRequest executeCodeRequest = new ExecuteCodeRequest();
        
        // 测试1: 尝试执行系统命令（应该被拦截）
        System.out.println("=== 测试1: 执行系统命令（安全版本） ===");
        executeCodeRequest.setCode("public class Main {\n" +
                "    public static void main(String[] args) throws Exception {\n" +
                "        Runtime.getRuntime().exec(\"ls\");\n" +
                "        System.out.println(\"命令执行完成\");\n" +
                "    }\n" +
                "}");
        executeCodeRequest.setInputList(java.util.Arrays.asList(""));
        executeCodeRequest.setLanguage("java");
        ExecuteCodeResponse response1 = javaNativeCodeSandbox.executeCode(executeCodeRequest);
        System.out.println("执行结果: " + response1);
        
        // 测试2: 正常代码执行
        System.out.println("\n=== 测试2: 正常代码执行 ===");
        executeCodeRequest.setCode("public class Main {\n" +
                "    public static void main(String[] args) {\n" +
                "        System.out.println(\"Hello World\");\n" +
                "    }\n" +
                "}");
        ExecuteCodeResponse response2 = javaNativeCodeSandbox.executeCode(executeCodeRequest);
        System.out.println("执行结果: " + response2);
        
        // 测试3: 正常计算程序
        System.out.println("\n=== 测试3: 正常计算程序 ===");
        executeCodeRequest.setCode("import java.util.Scanner;\n" +
                "public class Main {\n" +
                "    public static void main(String[] args) {\n" +
                "        Scanner scanner = new Scanner(System.in);\n" +
                "        int a = scanner.nextInt();\n" +
                "        int b = scanner.nextInt();\n" +
                "        System.out.println(\"结果:\" + (a + b));\n" +
                "    }\n" +
                "}");
        executeCodeRequest.setInputList(java.util.Arrays.asList("1 2"));
        ExecuteCodeResponse response3 = javaNativeCodeSandbox.executeCode(executeCodeRequest);
        System.out.println("执行结果: " + response3);
    }
}
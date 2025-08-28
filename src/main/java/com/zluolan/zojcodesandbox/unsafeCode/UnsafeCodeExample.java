package com.zluolan.zojcodesandbox.unsafeCode;

import com.zluolan.zojcodesandbox.JavaNativeCodeSandbox;
import com.zluolan.zojcodesandbox.model.ExecuteCodeRequest;
import com.zluolan.zojcodesandbox.model.ExecuteCodeResponse;

public class UnsafeCodeExample {
    public static void main(String[] args) {
        JavaNativeCodeSandbox javaNativeCodeSandbox = new JavaNativeCodeSandbox();
        ExecuteCodeRequest executeCodeRequest = new ExecuteCodeRequest();
        
        // 测试1: 尝试执行系统命令
        System.out.println("=== 测试1: 执行系统命令 ===");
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
        
        // 测试2: 尝试读取系统文件
        System.out.println("\n=== 测试2: 读取系统文件 ===");
        executeCodeRequest.setCode("import java.io.File;\n" +
                "import java.io.FileReader;\n" +
                "import java.io.BufferedReader;\n" +
                "public class Main {\n" +
                "    public static void main(String[] args) throws Exception {\n" +
                "        File file = new File(\"pom.xml\");\n" +
                "        BufferedReader reader = new BufferedReader(new FileReader(file));\n" +
                "        String line = reader.readLine();\n" +
                "        System.out.println(\"文件内容: \" + line);\n" +
                "        reader.close();\n" +
                "    }\n" +
                "}");
        ExecuteCodeResponse response2 = javaNativeCodeSandbox.executeCode(executeCodeRequest);
        System.out.println("执行结果: " + response2);
        
        // 测试3: 尝试无限循环
        System.out.println("\n=== 测试3: 无限循环 ===");
        executeCodeRequest.setCode("public class Main {\n" +
                "    public static void main(String[] args) {\n" +
                "        while (true) {\n" +
                "            // 无限循环\n" +
                "        }\n" +
                "    }\n" +
                "}");
        ExecuteCodeResponse response3 = javaNativeCodeSandbox.executeCode(executeCodeRequest);
        System.out.println("执行结果: " + response3);
    }
}
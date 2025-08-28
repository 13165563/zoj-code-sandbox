package com.zluolan.zojcodesandbox.test;


import com.zluolan.zojcodesandbox.JavaDockerSandbox;
import com.zluolan.zojcodesandbox.model.ExecuteCodeRequest;
import com.zluolan.zojcodesandbox.model.ExecuteCodeResponse;

public class DockerTest {
    public static void main(String[] args) {
        JavaDockerSandbox javaDockerCodeSandbox = new JavaDockerSandbox();
        
        try {
            ExecuteCodeRequest executeCodeRequest = new ExecuteCodeRequest();
            String code = "import java.util.Scanner;\npublic class Main {\n    public static void main(String[] args) {\n        Scanner scanner = new Scanner(System.in);\n        int a = scanner.nextInt();\n        int b = scanner.nextInt();\n        System.out.println(\"结果:\" + (a + b));\n    }\n}";
            executeCodeRequest.setCode(code);
            executeCodeRequest.setInputList(java.util.Arrays.asList("1 2", "3 4"));
            executeCodeRequest.setLanguage("java");
            
            ExecuteCodeResponse executeCodeResponse = javaDockerCodeSandbox.executeCode(executeCodeRequest);
            System.out.println("执行结果: " + executeCodeResponse);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            javaDockerCodeSandbox.close();
        }
    }
}
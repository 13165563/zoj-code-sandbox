package com.zluolan.zojcodesandbox.test;

import com.zluolan.zojcodesandbox.utils.JavaEnvironmentChecker;

public class JavaEnvironmentTest {
    public static void main(String[] args) {
        System.out.println("检查Java环境是否可用...");
        
        boolean isAvailable = JavaEnvironmentChecker.isJavaEnvironmentAvailable();
        System.out.println("Java环境是否可用: " + isAvailable);
        
        if (isAvailable) {
            String javacPath = JavaEnvironmentChecker.getJavaCommandPath("javac");
            String javaPath = JavaEnvironmentChecker.getJavaCommandPath("java");
            
            System.out.println("javac路径: " + (javacPath != null ? javacPath : "未找到"));
            System.out.println("java路径: " + (javaPath != null ? javaPath : "未找到"));
        } else {
            System.out.println("请确保已安装JDK并正确配置环境变量");
        }
    }
}
package com.zluolan.zojcodesandbox.security;

/**
 * 安全管理器工具类
 * 注意：Java 17开始SecurityManager已被弃用，这里仅作为示例
 * 实际项目中应使用其他安全机制如Docker容器隔离等
 */
public class MySecurityManager {
    
    /**
     * 生成安全管理策略参数
     * @return 安全管理器相关参数
     */
    public static String[] getSecurityManagerParams() {
        // 返回安全管理器相关参数
        // 在实际应用中，可以使用其他安全机制替代
        return new String[] {
            "-Djava.security.manager",
            "-Djava.security.policy==security/java.policy"
        };
    }
    
    /**
     * 检查代码是否包含危险操作
     * @param code 代码内容
     * @return 是否安全
     */
    public static boolean isCodeSafe(String code) {
        // 禁止的操作列表
        String[] dangerousKeywords = {
            "Runtime.getRuntime().exec",
            "System.exit",
            "FileWriter",
            "FileOutputStream",
            "Files.write",
            "Socket",
            "URL",
            "ClassLoader"
        };
        
        for (String keyword : dangerousKeywords) {
            if (code.contains(keyword)) {
                return false;
            }
        }
        
        return true;
    }
}
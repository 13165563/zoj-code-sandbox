package com.zluolan.zojcodesandbox.utils;

import com.zluolan.zojcodesandbox.model.ProcessInteractionInfo;

import java.io.File;

/**
 * Java环境检查工具类
 */
public class JavaEnvironmentChecker {
    
    /**
     * 检查Java环境是否可用
     *
     * @return 如果Java环境可用返回true，否则返回false
     */
    public static boolean isJavaEnvironmentAvailable() {
        try {
            Process versionProcess = Runtime.getRuntime().exec("javac -version");
            ProcessInteractionInfo versionInfo = ProcessUtil.runProcessAndgetMessage(versionProcess);
            return versionInfo.getExitValue() == 0;
        } catch (Exception e) {
            return false;
        }
    }
    
    /**
     * 获取Java可执行文件的完整路径
     *
     * @param command 命令名称，如"javac"或"java"
     * @return 可执行文件的完整路径，如果找不到则返回null
     */
    public static String getJavaCommandPath(String command) {
        // 首先尝试直接执行
        try {
            Process process = Runtime.getRuntime().exec(command + " -version");
            ProcessInteractionInfo info = ProcessUtil.runProcessAndgetMessage(process);
            if (info.getExitValue() == 0) {
                return command;
            }
        } catch (Exception e) {
            // 如果直接执行失败，尝试通过which命令查找（Linux/Mac）
            try {
                Process whichProcess = Runtime.getRuntime().exec("which " + command);
                ProcessInteractionInfo whichInfo = ProcessUtil.runProcessAndgetMessage(whichProcess);
                if (whichInfo.getExitValue() == 0 && !whichInfo.getSuccessMessage().trim().isEmpty()) {
                    return whichInfo.getSuccessMessage().trim();
                }
            } catch (Exception whichException) {
                // 忽略which命令执行异常
            }
            
            // 尝试通过where命令查找（Windows）
            try {
                Process whereProcess = Runtime.getRuntime().exec("where " + command);
                ProcessInteractionInfo whereInfo = ProcessUtil.runProcessAndgetMessage(whereProcess);
                if (whereInfo.getExitValue() == 0 && !whereInfo.getSuccessMessage().trim().isEmpty()) {
                    String[] paths = whereInfo.getSuccessMessage().split("\n");
                    return paths[0].trim(); // 返回第一个找到的路径
                }
            } catch (Exception whereException) {
                // 忽略where命令执行异常
            }
            
            // 尝试通过JAVA_HOME环境变量查找
            String javaHome = System.getenv("JAVA_HOME");
            if (javaHome != null && !javaHome.isEmpty()) {
                String javaBinPath = javaHome + File.separator + "bin" + File.separator + command;
                // 检查文件是否存在
                if (new File(javaBinPath).exists()) {
                    return javaBinPath;
                }
                // Windows系统下检查.exe扩展名
                if (System.getProperty("os.name").toLowerCase().contains("windows")) {
                    javaBinPath += ".exe";
                    if (new File(javaBinPath).exists()) {
                        return javaBinPath;
                    }
                }
            }
        }
        
        return null;
    }
}
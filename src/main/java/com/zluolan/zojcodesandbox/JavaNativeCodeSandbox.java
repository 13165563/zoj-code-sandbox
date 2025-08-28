package com.zluolan.zojcodesandbox;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.zluolan.zojcodesandbox.model.ProcessInteractionInfo;
import com.zluolan.zojcodesandbox.utils.JavaEnvironmentChecker;
import com.zluolan.zojcodesandbox.utils.ProcessUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StopWatch;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Java原生代码沙箱实现
 */
@Component
public class JavaNativeCodeSandbox extends JavaCodeSandboxTemplate {
    private static final Logger log = LoggerFactory.getLogger(JavaNativeCodeSandbox.class);
    private static final String GLOBAL_CODE_DIR_PATH = "tmpCode";
    private static final String GLOBAL_JAVA_CLASS_NAME = "Main.java";
    
    @Override
    protected String saveCodeToFile(String code) {
        // 获取用户代码存放的目录
        String userDir = System.getProperty("user.dir");
        String globalCodePathName = userDir + File.separator + GLOBAL_CODE_DIR_PATH;
        
        // 判断用户代码存放目录是否存在
        if (!FileUtil.exist(globalCodePathName)) {
            FileUtil.mkdir(globalCodePathName);
        }
        
        // 用户代码隔离存放目录
        String userCodeParentPath = globalCodePathName + File.separator + System.currentTimeMillis() + "_" + Thread.currentThread().getId();
        String userCodePath = userCodeParentPath + File.separator + GLOBAL_JAVA_CLASS_NAME;
        FileUtil.writeString(code, userCodePath, StandardCharsets.UTF_8);
        return userCodePath;
    }
    
    @Override
    protected String compileCode(String codePath) {
        try {
            // 检查Java环境是否可用
            if (!JavaEnvironmentChecker.isJavaEnvironmentAvailable()) {
                throw new RuntimeException("Java环境不可用，请确保已安装JDK并配置了环境变量");
            }
            
            // 获取javac命令路径
            String javacPath = JavaEnvironmentChecker.getJavaCommandPath("javac");
            if (javacPath == null) {
                throw new RuntimeException("找不到javac命令，请确保已安装JDK并配置了环境变量");
            }
            
            // 构建编译命令
            String compileCmd = String.format("%s -encoding UTF-8 %s", javacPath, codePath);
            Process compileProcess = Runtime.getRuntime().exec(compileCmd);
            
            // 执行进程并获取信息
            ProcessInteractionInfo processInteractionInfo = ProcessUtil.runProcessAndgetMessage(compileProcess);
            if (processInteractionInfo.getExitValue() != 0) {
                throw new RuntimeException("编译错误: " + processInteractionInfo.getErrorMessage());
            }
            return processInteractionInfo.getSuccessMessage();
        } catch (Exception e) {
            throw new RuntimeException("编译失败: " + e.getMessage(), e);
        }
    }
    
    @Override
    protected List<String> runCode(String codePath, List<String> inputList) {
        List<String> outputList = new ArrayList<>();
        String userCodeParentPath = new File(codePath).getParent();
        String className = GLOBAL_JAVA_CLASS_NAME.replace(".java", "");
        
        // 获取java命令路径
        String javaPath = JavaEnvironmentChecker.getJavaCommandPath("java");
        if (javaPath == null) {
            throw new RuntimeException("找不到java命令，请确保已安装JDK并配置了环境变量");
        }
        
        for (String inputArgs : inputList) {
            try {
                // 检查输入是否为空，如果为空则不传递任何输入
                if (inputArgs == null || inputArgs.trim().isEmpty()) {
                    // 构建执行命令，不传递命令行参数
                    String runCmd = String.format("%s -Dfile.encoding=utf-8 -cp %s %s", javaPath, userCodeParentPath, className);
                    Process runProcess = Runtime.getRuntime().exec(runCmd);
                    
                    // 执行进程并获取信息（不传递标准输入）
                    ProcessInteractionInfo processInteractionInfo = ProcessUtil.runProcessAndgetMessage(runProcess);
                    
                    if (processInteractionInfo.getExitValue() != 0) {
                        throw new RuntimeException("程序执行异常: " + processInteractionInfo.getErrorMessage());
                    }
                    
                    outputList.add(processInteractionInfo.getSuccessMessage());
                } else {
                    // 检查代码是否需要命令行参数（简单判断是否包含args）
                    String code = FileUtil.readUtf8String(codePath);
                    if (code.contains("args[")) {
                        // 将输入参数拆分为命令行参数
                        String[] inputArgsArray = inputArgs.split(" ");
                        
                        // 构建执行命令，包含命令行参数
                        StringBuilder cmdBuilder = new StringBuilder();
                        cmdBuilder.append(javaPath).append(" -Dfile.encoding=utf-8 -cp ").append(userCodeParentPath).append(" ").append(className);
                        for (String arg : inputArgsArray) {
                            cmdBuilder.append(" ").append(arg);
                        }
                        
                        Process runProcess = Runtime.getRuntime().exec(cmdBuilder.toString());
                        
                        // 执行进程并获取信息（不传递标准输入，因为参数已经通过命令行传递）
                        ProcessInteractionInfo processInteractionInfo = ProcessUtil.runProcessAndgetMessage(runProcess);
                        
                        if (processInteractionInfo.getExitValue() != 0) {
                            throw new RuntimeException("程序执行异常: " + processInteractionInfo.getErrorMessage());
                        }
                        
                        outputList.add(processInteractionInfo.getSuccessMessage());
                    } else {
                        // 构建执行命令
                        String runCmd = String.format("%s -Dfile.encoding=utf-8 -cp %s %s", javaPath, userCodeParentPath, className);
                        Process runProcess = Runtime.getRuntime().exec(runCmd);
                        
                        // 执行进程并获取信息（通过标准输入传递参数）
                        ProcessInteractionInfo processInteractionInfo = ProcessUtil.runProcessAndgetMessage(runProcess, inputArgs);
                        
                        if (processInteractionInfo.getExitValue() != 0) {
                            throw new RuntimeException("程序执行异常: " + processInteractionInfo.getErrorMessage());
                        }
                        
                        outputList.add(processInteractionInfo.getSuccessMessage());
                    }
                }
            } catch (Exception e) {
                throw new RuntimeException("程序执行失败: " + e.getMessage(), e);
            }
        }
        
        return outputList;
    }
    
    @Override
    protected void cleanUp(String codePath) {
        if (codePath != null) {
            String userCodeParentPath = new File(codePath).getParent();
            if (userCodeParentPath != null) {
                boolean deleted = FileUtil.del(userCodeParentPath);
                log.info("删除用户代码文件: {} {}", userCodeParentPath, deleted ? "成功" : "失败");
            }
        }
    }
}
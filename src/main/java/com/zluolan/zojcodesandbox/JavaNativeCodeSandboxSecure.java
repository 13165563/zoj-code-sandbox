package com.zluolan.zojcodesandbox;

import cn.hutool.core.io.FileUtil;
import com.zluolan.zojcodesandbox.model.ExecuteCodeRequest;
import com.zluolan.zojcodesandbox.model.ExecuteCodeResponse;
import com.zluolan.zojcodesandbox.model.JudgeInfo;
import com.zluolan.zojcodesandbox.model.ProcessInteractionInfo;
import com.zluolan.zojcodesandbox.security.MySecurityManager;
import com.zluolan.zojcodesandbox.utils.ProcessUtil;
import org.springframework.util.StopWatch;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class JavaNativeCodeSandboxSecure implements CodeSandbox {
    private static final String GLOBAL_CODE_DIR_PATH = "tmpCode";
    private static final String GLOBAL_JAVA_CLASS_NAME = "Main.java";
    
    // 代码黑名单，禁止用户使用这些关键字
    private static final List<String> BLACK_LIST = List.of(
            "Runtime.getRuntime().exec", "System.exit", "FileWriter", 
            "FileOutputStream", "Files.write", "Socket", "URL", "ClassLoader"
    );

    @Override
    public ExecuteCodeResponse executeCode(ExecuteCodeRequest request) {
        // 1. 代码安全检查
        String code = request.getCode();
        String message = checkCodeSecurity(code);
        if (message != null) {
            return getErrorResponse("代码存在安全隐患: " + message, "代码存在安全隐患: " + message, 2);
        }
        
        // 2. 把用户的代码保存为文件
        List<String> inputList = request.getInputList();
        String language = request.getLanguage();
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
        File userCodeFile = FileUtil.writeString(code, userCodePath, StandardCharsets.UTF_8);

        // 3. 编译代码，得到 class 文件
        String compileCmd = String.format("javac -encoding UTF-8 %s", userCodeFile.getAbsolutePath());
        try {
            Process compileProcess = Runtime.getRuntime().exec(compileCmd);
            ProcessInteractionInfo compileProcessInteractionInfo = ProcessUtil.runProcessAndgetMessage(compileProcess);
            int compileExitCode = compileProcessInteractionInfo.getExitValue();
            String compileOutputMessage = compileProcessInteractionInfo.getSuccessMessage();
            String compileErrorMessage = compileProcessInteractionInfo.getErrorMessage();
            System.out.println("编译信息：Exit Code " + compileExitCode + ", Output: " + compileOutputMessage + ", Error: " + compileErrorMessage);
            if (compileExitCode != 0) {
                // 编译错误
                return getErrorResponse(compileErrorMessage, compileErrorMessage, 3);
            }

            // 4. 执行代码，得到输出结果
            List<String> outputList = new ArrayList<>();
            long maxTime = 0;
            for (String inputArgs : inputList) {
                // 使用安全管理策略和资源限制执行代码
                String runCmd = String.format("java -Xmx256m -Dfile.encoding=UTF-8 -cp %s Main", userCodeParentPath);
                Process runProcess = Runtime.getRuntime().exec(runCmd);
                
                // 超时控制 (5秒超时)
                Thread timeoutThread = new Thread(() -> {
                    try {
                        Thread.sleep(5000);
                        runProcess.destroyForcibly(); // 强制终止进程
                    } catch (InterruptedException e) {
                        // 线程被中断，正常退出
                    }
                });
                timeoutThread.start();
                
                ProcessInteractionInfo runProcessInteractionInfo = ProcessUtil.runProcessAndgetMessage(runProcess, inputArgs);
                timeoutThread.interrupt(); // 取消超时线程
                
                int runExitCode = runProcessInteractionInfo.getExitValue();
                String runOutputMessage = runProcessInteractionInfo.getSuccessMessage();
                String runErrorMessage = runProcessInteractionInfo.getErrorMessage();
                long time = runProcessInteractionInfo.getTime();
                maxTime = Math.max(maxTime, time);
                
                System.out.println("执行信息：Exit Code " + runExitCode + ", Output: " + runOutputMessage + ", Error: " + runErrorMessage);
                if (runExitCode != 0) {
                    // 执行错误，可能是安全异常
                    if (runErrorMessage.contains("SecurityException")) {
                        return getErrorResponse("代码违反安全策略: " + runErrorMessage, "代码违反安全策略", 4);
                    }
                    return getErrorResponse(runErrorMessage, runErrorMessage, 4);
                }
                outputList.add(runOutputMessage);
            }

            // 5. 收集整理输出结果
            ExecuteCodeResponse executeCodeResponse = new ExecuteCodeResponse();
            executeCodeResponse.setOutputList(outputList);
            executeCodeResponse.setMessage("执行成功");
            executeCodeResponse.setStatus(1);
            JudgeInfo judgeInfo = JudgeInfo.builder()
                    .time(maxTime)
                    .build();
            // todo 设置内存信息
            executeCodeResponse.setJudgeInfo(judgeInfo);

            // 6. 文件清理
            if (userCodeFile.getParentFile() != null) {
                boolean del = FileUtil.del(userCodeParentPath);
                System.out.println("删除" + (del ? "成功" : "失败"));
            }
            return executeCodeResponse;
        } catch (Exception e) {
            // 7. 错误处理，提升程序健壮性
            String errorMessage = e.getMessage();
            System.out.println("沙箱错误信息：" + errorMessage);
            return getErrorResponse(errorMessage, errorMessage, 5);
        }
    }
    
    /**
     * 检查代码安全性
     * @param code 用户提交的代码
     * @return 如果安全返回null，否则返回错误信息
     */
    private String checkCodeSecurity(String code) {
        // 检查黑名单
        for (String blackItem : BLACK_LIST) {
            if (code.contains(blackItem)) {
                return "包含禁止使用的关键词: " + blackItem;
            }
        }
        
        // 使用安全管理器工具类检查
        if (!MySecurityManager.isCodeSafe(code)) {
            return "代码包含危险操作";
        }
        
        // 可以添加更多安全检查逻辑
        // 例如：检查代码长度、循环嵌套深度等
        
        return null; // 代码安全
    }

    /**
     * 获取错误响应
     *
     * @param errorMessage
     * @return
     */
    private ExecuteCodeResponse getErrorResponse(String errorMessage, String message, Integer status) {
        ExecuteCodeResponse executeCodeResponse = new ExecuteCodeResponse();
        executeCodeResponse.setOutputList(new ArrayList<>());
        executeCodeResponse.setMessage(errorMessage);
        executeCodeResponse.setStatus(status);
        executeCodeResponse.setJudgeInfo(JudgeInfo.builder().message(message).build());
        return executeCodeResponse;
    }
}
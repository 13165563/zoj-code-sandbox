package com.zluolan.zojcodesandbox;

import cn.hutool.core.io.FileUtil;
import com.zluolan.zojcodesandbox.model.ExecuteCodeRequest;
import com.zluolan.zojcodesandbox.model.ExecuteCodeResponse;
import com.zluolan.zojcodesandbox.model.JudgeInfo;
import com.zluolan.zojcodesandbox.model.ProcessInteractionInfo;
import com.zluolan.zojcodesandbox.utils.ProcessUtil;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class JavaNativeCodeSandboxOld implements CodeSandbox {
    private static final String GLOBAL_CODE_DIR_PATH = "tmpCode";
    private static final String GLOBAL_JAVA_CLASS_NAME = "Main.java";

    @Override
    public ExecuteCodeResponse executeCode(ExecuteCodeRequest request) {
        // 准备代码文件
        CodeFileInfo codeFileInfo = prepareCodeFile(request);
        if (codeFileInfo == null) {
            return getErrorResponse("代码文件准备失败", "代码文件准备失败", 2);
        }

        // 编译代码
        ProcessInteractionInfo compileResult = compileCode(codeFileInfo.userCodeFile);
        if (compileResult == null) {
            return getErrorResponse("编译过程异常", "编译过程异常", 3);
        }
        
        if (compileResult.getExitValue() != 0) {
            // 编译错误
            return getErrorResponse(compileResult.getErrorMessage(), compileResult.getErrorMessage(), 3);
        }

        // 执行代码
        ExecutionResult executionResult = runCodeWithInput(codeFileInfo.userCodeParentPath, request.getInputList(), false);
        if (executionResult == null) {
            return getErrorResponse("执行过程异常", "执行过程异常", 4);
        }
        
        if (executionResult.hasError) {
            // 执行错误
            return getErrorResponse(executionResult.errorMessage, executionResult.errorMessage, 4);
        }

        // 清理并返回结果
        return buildResponseAndCleanup(codeFileInfo.userCodeParentPath, codeFileInfo.userCodeFile, executionResult.outputList, executionResult.maxTime);
    }

    /**
     * 以非交互式方式执行代码（通过命令行参数传递输入）
     * @param request
     * @return
     */
    public ExecuteCodeResponse executeCodeWithArgs(ExecuteCodeRequest request) {
        // 准备代码文件
        CodeFileInfo codeFileInfo = prepareCodeFile(request);
        if (codeFileInfo == null) {
            return getErrorResponse("代码文件准备失败", "代码文件准备失败", 2);
        }

        // 编译代码
        ProcessInteractionInfo compileResult = compileCode(codeFileInfo.userCodeFile);
        if (compileResult == null) {
            return getErrorResponse("编译过程异常", "编译过程异常", 3);
        }
        
        if (compileResult.getExitValue() != 0) {
            // 编译错误
            return getErrorResponse(compileResult.getErrorMessage(), compileResult.getErrorMessage(), 3);
        }

        // 执行代码
        ExecutionResult executionResult = runCodeWithInput(codeFileInfo.userCodeParentPath, request.getInputList(), true);
        if (executionResult == null) {
            return getErrorResponse("执行过程异常", "执行过程异常", 4);
        }
        
        if (executionResult.hasError) {
            // 执行错误
            return getErrorResponse(executionResult.errorMessage, executionResult.errorMessage, 4);
        }

        // 清理并返回结果
        return buildResponseAndCleanup(codeFileInfo.userCodeParentPath, codeFileInfo.userCodeFile, executionResult.outputList, executionResult.maxTime);
    }

    /**
     * 准备代码文件
     * @param request
     * @return
     */
    private CodeFileInfo prepareCodeFile(ExecuteCodeRequest request) {
        try {
            String code = request.getCode();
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
            
            return new CodeFileInfo(userCodeParentPath, userCodeFile);
        } catch (Exception e) {
            return null;
        }
    }
    
    /**
     * 编译代码
     * @param userCodeFile
     * @return
     */
    private ProcessInteractionInfo compileCode(File userCodeFile) {
        try {
            String compileCmd = String.format("javac -encoding UTF-8 %s", userCodeFile.getAbsolutePath());
            Process compileProcess = Runtime.getRuntime().exec(compileCmd);
            // 调用工具方法，获取编译结果
            return ProcessUtil.runProcessAndgetMessage(compileProcess);
        } catch (Exception e) {
            return null;
        }
    }
    
    /**
     * 执行代码并处理输入
     * @param userCodeParentPath
     * @param inputList
     * @param useArgs 是否使用命令行参数方式
     * @return
     */
    private ExecutionResult runCodeWithInput(String userCodeParentPath, List<String> inputList, boolean useArgs) {
        try {
            List<String> outputList = new ArrayList<>();
            long maxTime = 0;
            boolean hasError = false;
            String errorMessage = "";
            
            for (String inputArgs : inputList) {
                Process runProcess;
                if (useArgs) {
                    // 将输入参数作为命令行参数传递
                    String[] inputArgsArray = inputArgs.split(" ");
                    StringBuilder argsBuilder = new StringBuilder();
                    for (String arg : inputArgsArray) {
                        argsBuilder.append(" ").append(arg);
                    }
                    
                    String runCmd = String.format("java -Xmx256m -Dfile.encoding=UTF-8 -cp %s Main%s", 
                        userCodeParentPath, argsBuilder.toString());
                    runProcess = Runtime.getRuntime().exec(runCmd);
                } else {
                    String runCmd = String.format("java -Xmx256m -Dfile.encoding=UTF-8 -cp %s Main", userCodeParentPath);
                    runProcess = Runtime.getRuntime().exec(runCmd);
                }
                
                // 超时控制
                new Thread(() -> {
                    try {
                        Thread.sleep(5000);
                        runProcess.destroy();
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                }).start();
                
                ProcessInteractionInfo runProcessInteractionInfo;
                if (useArgs) {
                    runProcessInteractionInfo = ProcessUtil.runProcessAndgetMessage(runProcess);
                } else {
                    runProcessInteractionInfo = ProcessUtil.runProcessAndgetMessage(runProcess, inputArgs);
                }
                // 运行后的信息
                int runExitCode = runProcessInteractionInfo.getExitValue();
                String runOutputMessage = runProcessInteractionInfo.getSuccessMessage();
                String runErrorMessage = runProcessInteractionInfo.getErrorMessage();
                long time = runProcessInteractionInfo.getTime();
                maxTime = Math.max(maxTime, time);
                
                System.out.println("=== 代码执行结果 ===");
                System.out.println("退出码: " + runExitCode);
                System.out.println("执行耗时: " + time + "ms");
                System.out.println("输出结果: " + (runOutputMessage.isEmpty() ? "无" : runOutputMessage));
                System.out.println("错误信息: " + (runErrorMessage.isEmpty() ? "无" : runErrorMessage));
                System.out.println("==================");
                if (runExitCode != 0) {
                    // 执行错误
                    hasError = true;
                    errorMessage = runErrorMessage;
                    break;
                }
                outputList.add(runOutputMessage);
            }
            // 运行结果封装
            return new ExecutionResult(outputList, maxTime, hasError, errorMessage);
        } catch (Exception e) {
            return null;
        }
    }
    
    /**
     * 构建响应并清理临时文件
     * @param userCodeParentPath
     * @param userCodeFile
     * @param outputList
     * @param maxTime
     * @return
     */
    private ExecuteCodeResponse buildResponseAndCleanup(String userCodeParentPath, File userCodeFile, List<String> outputList, long maxTime) {
        try {
            // 收集整理输出结果
            ExecuteCodeResponse executeCodeResponse = new ExecuteCodeResponse();
            executeCodeResponse.setOutputList(outputList);
            executeCodeResponse.setMessage("执行成功");
            executeCodeResponse.setStatus(1);
            JudgeInfo judgeInfo = JudgeInfo.builder()
                    .time(maxTime)
                    .build();
            // todo 设置内存信息
            executeCodeResponse.setJudgeInfo(judgeInfo);

            // 文件清理
            if (userCodeFile.getParentFile() != null) {
                boolean del = FileUtil.del(userCodeParentPath);
                System.out.println("删除" + (del ? "成功" : "失败"));
            }
            return executeCodeResponse;
        } catch (Exception e) {
            // 错误处理，提升程序健壮性
            String errorMessage = e.getMessage();
            System.out.println("沙箱错误信息：" + errorMessage);
            return getErrorResponse(errorMessage, errorMessage, 5);
        }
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
    
    /**
     * 代码文件信息
     */
    private static class CodeFileInfo {
        // 用户代码的父目录
        private final String userCodeParentPath;
        // 代码文件
        private final File userCodeFile;
        
        public CodeFileInfo(String userCodeParentPath, File userCodeFile) {
            this.userCodeParentPath = userCodeParentPath;
            this.userCodeFile = userCodeFile;
        }
    }
    
    /**
     * 执行结果信息
     */
    private static class ExecutionResult {
        private final List<String> outputList;
        private final long maxTime;
        private final boolean hasError;
        private final String errorMessage;
        
        public ExecutionResult(List<String> outputList, long maxTime, boolean hasError, String errorMessage) {
            this.outputList = outputList;
            this.maxTime = maxTime;
            this.hasError = hasError;
            this.errorMessage = errorMessage;
        }
    }
}
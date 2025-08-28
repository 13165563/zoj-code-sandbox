package com.zluolan.zojcodesandbox.utils;

import com.zluolan.zojcodesandbox.model.ProcessInteractionInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.StopWatch;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * 进程工具类
 */
public class ProcessUtil {
    /**
     * 执行进程并获取信息
     *
     * @param process
     * @return
     */
    private static final Logger log = LoggerFactory.getLogger(ProcessUtil.class);
    private static final long TIME_OUT = 5000L;

    /**
     * 执行进程并获取信息（无输入）
     * @param process 进程
     * @return 进程交互信息
     */
    public static ProcessInteractionInfo runProcessAndgetMessage(Process process) throws InterruptedException, ExecutionException {
        return runProcessAndgetMessage(process, null);
    }

    /**
     * 执行进程并获取信息（有输入）
     * @param process 进程
     * @param input 输入
     * @return 进程交互信息
     */
    public static ProcessInteractionInfo runProcessAndgetMessage(Process process, String input) throws InterruptedException, ExecutionException {
        ProcessInteractionInfo processInteractionInfo = new ProcessInteractionInfo();
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            // 向进程写入输入（如果有）
            if (input != null) {
                OutputStreamWriter outputStreamWriter = new OutputStreamWriter(process.getOutputStream());
                outputStreamWriter.write(input);
                outputStreamWriter.flush();
                outputStreamWriter.close();
            }

            // 异步读取标准输出
            Future<String> stdOutFuture = executor.submit(() -> {
                BufferedReader stdOutReader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                StringBuilder stdOutBuffer = new StringBuilder();
                String line;
                while ((line = stdOutReader.readLine()) != null) {
                    stdOutBuffer.append(line).append("\n");
                }
                return stdOutBuffer.toString();
            });

            // 异步读取错误输出
            Future<String> stdErrFuture = executor.submit(() -> {
                BufferedReader stdErrReader = new BufferedReader(new InputStreamReader(process.getErrorStream()));
                StringBuilder stdErrBuffer = new StringBuilder();
                String line;
                while ((line = stdErrReader.readLine()) != null) {
                    stdErrBuffer.append(line).append("\n");
                }
                return stdErrBuffer.toString();
            });

            // 等待进程执行完成
            boolean completed = process.waitFor(TIME_OUT, java.util.concurrent.TimeUnit.MILLISECONDS);
            if (!completed) {
                process.destroyForcibly(); // 超时则强制终止进程
                processInteractionInfo.setExitValue(-1);
                processInteractionInfo.setErrorMessage("执行超时");
                return processInteractionInfo;
            }

            // 获取执行结果
            int exitCode = process.exitValue();
            String stdOut = stdOutFuture.get();
            String stdErr = stdErrFuture.get();

            processInteractionInfo.setExitValue(exitCode);
            processInteractionInfo.setSuccessMessage(stdOut);
            processInteractionInfo.setErrorMessage(stdErr);
        } catch (IOException e) {
            log.error("进程执行异常: {}", e.getMessage(), e);
            throw new RuntimeException(e);
        } finally {
            executor.shutdown();
        }

        return processInteractionInfo;
    }
}
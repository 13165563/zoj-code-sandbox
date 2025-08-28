package com.zluolan.zojcodesandbox;

import cn.hutool.core.io.FileUtil;
import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.async.ResultCallback;
import com.github.dockerjava.api.command.CreateContainerCmd;
import com.github.dockerjava.api.command.CreateContainerResponse;
import com.github.dockerjava.api.command.ExecCreateCmdResponse;
import com.github.dockerjava.api.command.PullImageResultCallback;
import com.github.dockerjava.api.model.Bind;
import com.github.dockerjava.api.model.Frame;
import com.github.dockerjava.api.model.HostConfig;
import com.github.dockerjava.api.model.Image;
import com.github.dockerjava.core.DefaultDockerClientConfig;
import com.github.dockerjava.core.DockerClientBuilder;
import com.github.dockerjava.okhttp.OkHttpDockerCmdExecFactory;
import com.zluolan.zojcodesandbox.model.ExecuteCodeRequest;
import com.zluolan.zojcodesandbox.model.ExecuteCodeResponse;
import com.zluolan.zojcodesandbox.model.JudgeInfo;
import com.zluolan.zojcodesandbox.model.ProcessInteractionInfo;
import org.springframework.util.StopWatch;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class JavaDockerCodeSandboxOld implements CodeSandbox {
    private static final String GLOBAL_CODE_DIR_PATH = "tmpCode";
    private static final String GLOBAL_JAVA_CLASS_NAME = "Main.java";
    private static final String IMAGE_NAME = "openjdk:17-alpine";
    private static final long TIME_OUT = 5000L;
    private static final String CODE_DIR_IN_CONTAINER = "/app";
    private static final String SECCOMP_PROFILE_PATH = "/app/src/main/resources/seccomp/zoj-seccomp.json";

    private final DockerClient dockerClient;
    private String containerId;
    private final Lock containerLock = new ReentrantLock();
    private static boolean imagePulled = false; // 静态变量确保镜像只拉取一次

    public JavaDockerCodeSandboxOld() {
        // 初始化Docker客户端
        var config = DefaultDockerClientConfig.createDefaultConfigBuilder()
                .withDockerHost("unix:///var/run/docker.sock")
                .build();

        OkHttpDockerCmdExecFactory dockerCmdExecFactory = new OkHttpDockerCmdExecFactory();
        this.dockerClient = DockerClientBuilder.getInstance(config)
                .withDockerCmdExecFactory(dockerCmdExecFactory)
                .build();
        
        // 拉取镜像（只拉取一次）
        pullImageIfNeeded();
        
        // 创建并启动容器（复用容器）
        createAndStartContainer();
    }
    
    /**
     * 拉取Docker镜像（如果需要）
     */
    private void pullImageIfNeeded() {
        // 只拉取一次镜像
        if (imagePulled) {
            System.out.println("Docker镜像已存在: " + IMAGE_NAME);
            return;
        }
        
        try {
            // 先检查镜像是否已存在
            List<Image> images = dockerClient.listImagesCmd().withImageNameFilter(IMAGE_NAME).exec();
            if (!images.isEmpty()) {
                System.out.println("Docker镜像已存在: " + IMAGE_NAME);
                imagePulled = true;
                return;
            }
            
            System.out.println("正在拉取Docker镜像: " + IMAGE_NAME);
            dockerClient.pullImageCmd(IMAGE_NAME)
                    .exec(new PullImageResultCallback())
                    .awaitCompletion(5, TimeUnit.MINUTES);
            imagePulled = true;
            System.out.println("Docker镜像拉取完成: " + IMAGE_NAME);
        } catch (Exception e) {
            System.err.println("拉取Docker镜像失败: " + e.getMessage());
        }
    }
    
    /**
     * 创建并启动容器
     */
    private void createAndStartContainer() {
        try {
            // 创建容器
            CreateContainerCmd containerCmd = dockerClient.createContainerCmd(IMAGE_NAME)
                    .withHostConfig(HostConfig.newHostConfig()
                            .withMemory(256 * 1024 * 1024L) // 限制内存256MB
                            .withCpuCount(1L) // 限制CPU核心数
                            .withNetworkMode("none")) // 禁用网络
                    .withWorkingDir(CODE_DIR_IN_CONTAINER) // 设置工作目录
                    .withAttachStdin(true)
                    .withAttachStderr(true)
                    .withAttachStdout(true)
                    .withTty(false)
                    .withCmd("sleep", "3600"); // 保持容器运行

            CreateContainerResponse containerResponse = containerCmd.exec();
            containerId = containerResponse.getId();
            
            // 启动容器
            dockerClient.startContainerCmd(containerId).exec();
            System.out.println("容器已创建并启动: " + containerId);
        } catch (Exception e) {
            System.err.println("创建或启动容器失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Override
    public ExecuteCodeResponse executeCode(ExecuteCodeRequest request) {
        containerLock.lock();
        try {
            // 1. 把用户的代码保存为文件
            String code = request.getCode();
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

            // 2. 将代码目录挂载到容器中并编译
            // 重新创建容器以挂载新的代码目录
            String newContainerId = createContainerWithCode(userCodeParentPath);
            
            try {
                ProcessInteractionInfo compileProcessInteractionInfo = compileCodeInContainer(newContainerId);
                int compileExitCode = compileProcessInteractionInfo.getExitValue();
                String compileOutputMessage = compileProcessInteractionInfo.getSuccessMessage();
                String compileErrorMessage = compileProcessInteractionInfo.getErrorMessage();
                
                System.out.println("编译信息：Exit Code " + compileExitCode + ", Output: " + compileOutputMessage + ", Error: " + compileErrorMessage);
                
                if (compileExitCode != 0) {
                    // 编译错误
                    return getErrorResponse(compileErrorMessage, compileErrorMessage, 3);
                }

                // 3. 在容器中执行代码
                List<String> outputList = new ArrayList<>();
                long maxTime = 0;
                long maxMemory = 0;
                
                for (String inputArgs : inputList) {
                    // 执行代码
                    ProcessInteractionInfo runProcessInteractionInfo = runCodeInContainer(newContainerId, inputArgs);
                    
                    int runExitCode = runProcessInteractionInfo.getExitValue();
                    String runOutputMessage = runProcessInteractionInfo.getSuccessMessage();
                    String runErrorMessage = runProcessInteractionInfo.getErrorMessage();
                    long time = runProcessInteractionInfo.getTime();
                    maxTime = Math.max(maxTime, time);
                    
                    System.out.println("执行信息：Exit Code " + runExitCode + ", Output: " + runOutputMessage + ", Error: " + runErrorMessage);
                    
                    if (runExitCode != 0) {
                        // 执行错误
                        return getErrorResponse(runErrorMessage, runErrorMessage, 4);
                    }
                    
                    outputList.add(runOutputMessage);
                }

                // 4. 收集整理输出结果
                ExecuteCodeResponse executeCodeResponse = new ExecuteCodeResponse();
                executeCodeResponse.setOutputList(outputList);
                executeCodeResponse.setMessage("执行成功");
                executeCodeResponse.setStatus(1);
                
                JudgeInfo judgeInfo = JudgeInfo.builder()
                        .time(maxTime)
                        .memory(maxMemory)
                        .build();
                executeCodeResponse.setJudgeInfo(judgeInfo);

                // 5. 文件清理
                if (userCodeFile.getParentFile() != null) {
                    boolean del = FileUtil.del(userCodeParentPath);
                    System.out.println("删除" + (del ? "成功" : "失败"));
                }
                
                return executeCodeResponse;
            } finally {
                // 删除临时容器
                try {
                    dockerClient.removeContainerCmd(newContainerId).withForce(true).exec();
                } catch (Exception e) {
                    System.err.println("删除临时容器失败: " + e.getMessage());
                }
            }
        } catch (Exception e) {
            // 6. 错误处理，提升程序健壮性
            String errorMessage = e.getMessage();
            System.out.println("沙箱错误信息：" + errorMessage);
            e.printStackTrace();
            return getErrorResponse(errorMessage, errorMessage, 5);
        } finally {
            containerLock.unlock();
        }
    }
    
    /**
     * 创建挂载代码目录的容器
     *
     * @param codePath 代码路径
     * @return 容器ID
     */
    private String createContainerWithCode(String codePath) {
        try {
            // 创建容器并挂载代码目录
            CreateContainerCmd containerCmd = dockerClient.createContainerCmd(IMAGE_NAME)
                    .withHostConfig(HostConfig.newHostConfig()
                            .withMemory(256 * 1024 * 1024L) // 限制内存256MB
                            .withCpuCount(1L) // 限制CPU核心数
                            .withNetworkMode("none") // 禁用网络
                            .withBinds(Bind.parse(codePath + ":" + CODE_DIR_IN_CONTAINER)) // 挂载代码目录
                            // 注意：在实际部署时需要正确配置seccomp配置文件路径
                            // .withSecurityOpts(List.of("seccomp:" + SECCOMP_PROFILE_PATH)) 
                            )
                    .withWorkingDir(CODE_DIR_IN_CONTAINER) // 设置工作目录
                    .withAttachStdin(true)
                    .withAttachStderr(true)
                    .withAttachStdout(true)
                    .withTty(false)
                    .withCmd("sleep", "3600"); // 保持容器运行

            CreateContainerResponse containerResponse = containerCmd.exec();
            String newContainerId = containerResponse.getId();
            
            // 启动容器
            dockerClient.startContainerCmd(newContainerId).exec();
            System.out.println("临时容器已创建并启动: " + newContainerId);
            
            return newContainerId;
        } catch (Exception e) {
            System.err.println("创建挂载代码目录的容器失败: " + e.getMessage());
            throw new RuntimeException(e);
        }
    }
    
    /**
     * 在容器中编译代码
     *
     * @param containerId 容器ID
     * @return 编译结果
     */
    private ProcessInteractionInfo compileCodeInContainer(String containerId) throws InterruptedException {
        // 创建编译命令
        List<String> cmdList = new ArrayList<>();
        cmdList.add("javac");
        cmdList.add("-encoding");
        cmdList.add("UTF-8");
        cmdList.add(GLOBAL_JAVA_CLASS_NAME);

        ExecCreateCmdResponse execCreateCmdResponse = dockerClient.execCreateCmd(containerId)
                .withCmd(cmdList.toArray(new String[0]))
                .withWorkingDir(CODE_DIR_IN_CONTAINER) // 在挂载的目录中执行
                .withAttachStdin(true)
                .withAttachStderr(true)
                .withAttachStdout(true)
                .exec();

        // 执行命令并获取结果
        ProcessInteractionInfo processInteractionInfo = new ProcessInteractionInfo();
        final StringBuilder stdOutput = new StringBuilder();
        final StringBuilder errOutput = new StringBuilder();

        ResultCallback.Adapter<Frame> resultCallback = new ResultCallback.Adapter<Frame>() {
            @Override
            public void onNext(Frame frame) {
                if (frame != null && frame.getStreamType() != null) {
                    switch (frame.getStreamType()) {
                        case STDOUT:
                            stdOutput.append(new String(frame.getPayload(), StandardCharsets.UTF_8));
                            break;
                        case STDERR:
                            errOutput.append(new String(frame.getPayload(), StandardCharsets.UTF_8));
                            break;
                        default:
                            break;
                    }
                }
            }
        };

        dockerClient.execStartCmd(execCreateCmdResponse.getId())
                .exec(resultCallback);

        // 等待执行完成
        resultCallback.awaitCompletion();

        processInteractionInfo.setExitValue(0); // Docker exec无法直接获取退出码
        processInteractionInfo.setSuccessMessage(stdOutput.toString());
        processInteractionInfo.setErrorMessage(errOutput.toString());
        processInteractionInfo.setTime(0L); // 编译时间暂时不统计

        return processInteractionInfo;
    }

    /**
     * 在容器中执行代码
     *
     * @param containerId 容器ID
     * @param inputArgs 输入参数
     * @return 执行结果
     */
    private ProcessInteractionInfo runCodeInContainer(String containerId, String inputArgs) throws InterruptedException {
        // 正确处理命令参数，按空格拆分
        String[] inputArgsArray = inputArgs.split(" ");
        List<String> cmdList = new ArrayList<>();
        cmdList.add("sh");
        cmdList.add("-c");
        StringBuilder cmdBuilder = new StringBuilder();
        cmdBuilder.append("echo '").append(inputArgs).append("' | java Main");
        cmdList.add(cmdBuilder.toString());

        ExecCreateCmdResponse execCreateCmdResponse = dockerClient.execCreateCmd(containerId)
                .withCmd(cmdList.toArray(new String[0]))
                .withWorkingDir(CODE_DIR_IN_CONTAINER) // 在挂载的目录中执行
                .withAttachStdin(true)
                .withAttachStderr(true)
                .withAttachStdout(true)
                .exec();

        // 计时开始
        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        // 执行命令并获取结果
        ProcessInteractionInfo processInteractionInfo = new ProcessInteractionInfo();
        final StringBuilder stdOutput = new StringBuilder();
        final StringBuilder errOutput = new StringBuilder();

        ResultCallback.Adapter<Frame> resultCallback = new ResultCallback.Adapter<Frame>() {
            @Override
            public void onNext(Frame frame) {
                if (frame != null && frame.getStreamType() != null) {
                    switch (frame.getStreamType()) {
                        case STDOUT:
                            stdOutput.append(new String(frame.getPayload(), StandardCharsets.UTF_8));
                            break;
                        case STDERR:
                            errOutput.append(new String(frame.getPayload(), StandardCharsets.UTF_8));
                            break;
                        default:
                            break;
                    }
                }
            }
        };

        dockerClient.execStartCmd(execCreateCmdResponse.getId())
                .exec(resultCallback);

        // 超时控制
        boolean completed = resultCallback.awaitCompletion(TIME_OUT, TimeUnit.MILLISECONDS);
        if (!completed) {
            // 超时
            System.err.println("代码执行超时");
        }

        stopWatch.stop();
        long totalTimeMillis = stopWatch.getTotalTimeMillis();

        processInteractionInfo.setExitValue(0); // Docker exec无法直接获取退出码
        processInteractionInfo.setSuccessMessage(stdOutput.toString());
        processInteractionInfo.setErrorMessage(errOutput.toString());
        processInteractionInfo.setTime(totalTimeMillis);

        return processInteractionInfo;
    }

    /**
     * 获取错误响应
     *
     * @param errorMessage 错误信息
     * @param message      消息
     * @param status       状态码
     * @return 错误响应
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
     * 关闭沙箱，清理资源
     */
    public void close() {
        if (containerId != null) {
            try {
                dockerClient.removeContainerCmd(containerId).withForce(true).exec();
                System.out.println("容器已删除: " + containerId);
            } catch (Exception e) {
                System.err.println("删除容器失败: " + e.getMessage());
            }
        }
    }
}




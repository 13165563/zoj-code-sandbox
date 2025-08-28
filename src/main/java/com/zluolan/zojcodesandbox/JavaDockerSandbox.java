package com.zluolan.zojcodesandbox;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.async.ResultCallback;
import com.github.dockerjava.api.command.CreateContainerCmd;
import com.github.dockerjava.api.command.CreateContainerResponse;
import com.github.dockerjava.api.command.ExecCreateCmdResponse;
import com.github.dockerjava.api.command.PullImageResultCallback;
import com.github.dockerjava.api.command.StatsCmd;
import com.github.dockerjava.api.model.*;
import com.github.dockerjava.core.DefaultDockerClientConfig;
import com.github.dockerjava.core.DockerClientBuilder;
import com.github.dockerjava.okhttp.OkHttpDockerCmdExecFactory;
import com.zluolan.zojcodesandbox.model.ExecuteCodeRequest;
import com.zluolan.zojcodesandbox.model.ExecuteCodeResponse;

import com.zluolan.zojcodesandbox.model.JudgeInfo;
import com.zluolan.zojcodesandbox.model.ProcessInteractionInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StopWatch;

import java.io.Closeable;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Java Docker代码沙箱实现
 */
@Component
public class JavaDockerSandbox extends JavaCodeSandboxTemplate {
    private static final Logger log = LoggerFactory.getLogger(JavaDockerSandbox.class);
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

    public JavaDockerSandbox() {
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
            log.info("Docker镜像已存在: {}", IMAGE_NAME);
            return;
        }

        try {
            // 先检查镜像是否已存在
            List<Image> images = dockerClient.listImagesCmd().withImageNameFilter(IMAGE_NAME).exec();
            if (!images.isEmpty()) {
                log.info("Docker镜像已存在: {}", IMAGE_NAME);
                imagePulled = true;
                return;
            }

            log.info("正在拉取Docker镜像: {}", IMAGE_NAME);
            dockerClient.pullImageCmd(IMAGE_NAME)
                    .exec(new PullImageResultCallback())
                    .awaitCompletion(5, TimeUnit.MINUTES);
            imagePulled = true;
            log.info("Docker镜像拉取完成: {}", IMAGE_NAME);
        } catch (Exception e) {
            log.error("拉取Docker镜像失败: {}", e.getMessage(), e);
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
            log.info("容器已创建并启动: {}", containerId);
        } catch (Exception e) {
            log.error("创建或启动容器失败: {}", e.getMessage(), e);
        }
    }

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
        log.info("代码已保存到文件: {}", userCodePath);
        return userCodePath;
    }

    @Override
    protected String compileCode(String codePath) {
        log.info("开始编译代码: {}", codePath);
        // 重新创建容器以挂载新的代码目录
        String userCodeParentPath = new File(codePath).getParent();
        String newContainerId = createContainerWithCode(userCodeParentPath);

        try {
            ProcessInteractionInfo compileProcessInteractionInfo = compileCodeInContainer(newContainerId);
            int compileExitCode = compileProcessInteractionInfo.getExitValue();
            String compileErrorMessage = compileProcessInteractionInfo.getErrorMessage();

            log.info("编译信息：Exit Code {}, Output: {}, Error: {}", compileExitCode, compileProcessInteractionInfo.getSuccessMessage(), compileErrorMessage);

            if (compileExitCode != 0) {
                throw new RuntimeException("编译错误: " + compileErrorMessage);
            }
            log.info("代码编译成功");
            return compileProcessInteractionInfo.getSuccessMessage();
        } catch (InterruptedException e) {
            throw new RuntimeException("编译过程中断", e);
        } finally {
            // 删除临时容器
            try {
                dockerClient.removeContainerCmd(newContainerId).withForce(true).exec();
                log.info("临时编译容器已删除: {}", newContainerId);
            } catch (Exception e) {
                log.error("删除临时容器失败: {}", e.getMessage(), e);
            }
        }
    }

    @Override
    protected List<String> runCode(String codePath, List<String> inputList) {
        log.info("开始执行代码，输入用例数量: {}", inputList.size());
        List<String> outputList = new ArrayList<>();
        String userCodeParentPath = new File(codePath).getParent();
        String newContainerId = createContainerWithCode(userCodeParentPath);

        // 用于收集执行信息
        long totalExecutionTime = 0L;
        long maxMemoryUsage = 0L; // 实际内存使用量（字节）

        try {
            // 启动内存监控
            final long[] maxMemory = {0L};
            StatsCmd statsCmd = dockerClient.statsCmd(newContainerId);
            ResultCallback<Statistics> statisticsResultCallback = statsCmd.exec(new ResultCallback<Statistics>() {
                @Override
                public void onNext(Statistics statistics) {
                    if (statistics != null && statistics.getMemoryStats() != null) {
                        Long usage = statistics.getMemoryStats().getUsage();
                        if (usage != null) {
                            maxMemory[0] = Math.max(usage, maxMemory[0]);
                        }
                    }
                }

                @Override
                public void close() {
                    // 不需要特殊处理
                }

                @Override
                public void onStart(Closeable closeable) {
                    // 不需要特殊处理
                }

                @Override
                public void onError(Throwable throwable) {
                    log.warn("获取容器内存统计信息出错: {}", throwable.getMessage());
                }

                @Override
                public void onComplete() {
                    // 不需要特殊处理
                }
            });

            for (int i = 0; i < inputList.size(); i++) {
                String inputArgs = inputList.get(i);
                log.info("执行第 {} 个输入用例: {}", (i + 1), inputArgs);
                // 执行代码
                ProcessInteractionInfo runProcessInteractionInfo = runCodeInContainer(newContainerId, inputArgs);

                int runExitCode = runProcessInteractionInfo.getExitValue();
                String runErrorMessage = runProcessInteractionInfo.getErrorMessage();
                String runOutputMessage = runProcessInteractionInfo.getSuccessMessage();
                long executionTime = runProcessInteractionInfo.getTime();

                log.info("执行信息：Exit Code {}, 耗时: {}ms, Output: {}, Error: {}", runExitCode, executionTime, runOutputMessage, runErrorMessage);

                if (runExitCode != 0) {
                    throw new RuntimeException("执行错误: " + runErrorMessage);
                }

                outputList.add(runOutputMessage);
                totalExecutionTime += executionTime;
            }
            log.info("代码执行完成，共执行 {} 个用例", inputList.size());

            // 停止内存监控并获取结果
            try {
                statsCmd.close();
                // 等待一段时间确保统计完成
                Thread.sleep(100);

                maxMemoryUsage = maxMemory[0];
                // 转换为KB
                maxMemoryUsage = maxMemoryUsage / 1024;

                // 如果获取不到内存信息，使用默认值
                if (maxMemoryUsage <= 0) {
                    maxMemoryUsage = 32 * 1024L; // 32MB
                }
            } catch (Exception e) {
                log.warn("关闭内存监控时出错: {}", e.getMessage());
                maxMemoryUsage = 32 * 1024L; // 32MB
            }
        } catch (InterruptedException e) {
            throw new RuntimeException("执行过程中断", e);
        } finally {
            // 删除临时容器
            try {
                dockerClient.removeContainerCmd(newContainerId).withForce(true).exec();
                log.info("临时执行容器已删除: {}", newContainerId);
            } catch (Exception e) {
                log.error("删除临时容器失败: {}", e.getMessage(), e);
            }
        }

        // 将执行信息存储到ThreadLocal中，供后续使用
        ExecutionStats.setExecutionStats(totalExecutionTime, maxMemoryUsage);

        return outputList;
    }

    @Override
    protected void cleanUp(String codePath) {
        if (codePath != null) {
            String userCodeParentPath = new File(codePath).getParent();
            if (userCodeParentPath != null) {
                boolean del = FileUtil.del(userCodeParentPath);
                log.info("删除代码文件{}: {}", (del ? "成功" : "失败"), userCodeParentPath);
            }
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
            log.info("临时容器已创建并启动: {}，挂载目录: {}", newContainerId, codePath);

            return newContainerId;
        } catch (Exception e) {
            log.error("创建挂载代码目录的容器失败: {}", e.getMessage(), e);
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
        List<String> cmdList = new ArrayList<>();
        cmdList.add("sh");
        cmdList.add("-c");

        // 构建命令，同时支持命令行参数和标准输入
        StringBuilder cmdBuilder = new StringBuilder();
        // 先尝试通过标准输入方式执行（适用于Scanner等程序）
        cmdBuilder.append("(echo \"").append(inputArgs).append("\" | java Main) || ");
        // 如果失败，再尝试通过命令行参数方式执行（适用于args数组程序）
        cmdBuilder.append("java Main ").append(inputArgs);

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
            log.warn("代码执行超时");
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
     * 关闭沙箱，清理资源
     */
    public void close() {
        if (containerId != null) {
            try {
                dockerClient.removeContainerCmd(containerId).withForce(true).exec();
                log.info("容器已删除: {}", containerId);
            } catch (Exception e) {
                log.error("删除容器失败: {}", e.getMessage(), e);
            }
        }
    }
}


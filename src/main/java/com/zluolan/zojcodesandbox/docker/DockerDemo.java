package com.zluolan.zojcodesandbox.docker;

import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.command.PullImageCmd;
import com.github.dockerjava.api.command.PullImageResultCallback;
import com.github.dockerjava.api.model.PullResponseItem;
import com.github.dockerjava.core.DefaultDockerClientConfig;
import com.github.dockerjava.core.DockerClientBuilder;
import com.github.dockerjava.netty.NettyDockerCmdExecFactory;
import com.github.dockerjava.okhttp.OkHttpDockerCmdExecFactory;

public class DockerDemo {

    public static void main(String[] args) throws InterruptedException {
        // 默认使用 OkHttp，如果传参 "netty" 则切换 Netty
        String factoryType = args.length > 0 ? args[0].toLowerCase() : "okhttp";

        DockerClient dockerClient = openDockerClient(factoryType);

        String image = "nginx:latest";
        PullImageCmd pullImageCmd = dockerClient.pullImageCmd(image);
        pullImageCmd.exec(new PullImageResultCallback() {
            @Override
            public void onNext(PullResponseItem item) {
                System.out.println("下载镜像：" + item.getStatus());
                super.onNext(item);
            }
        }).awaitCompletion();

        System.out.println("下载完成");

        // 打印 Docker 版本
        System.out.println(dockerClient.versionCmd().exec());
    }

    private static DockerClient openDockerClient(String factoryType) {
        var config = DefaultDockerClientConfig.createDefaultConfigBuilder()
                .withDockerHost("unix:///var/run/docker.sock")
                .build();

        // 根据参数选择执行工厂
        switch (factoryType) {
            case "netty":
                return DockerClientBuilder.getInstance(config)
                        .withDockerCmdExecFactory(new NettyDockerCmdExecFactory())
                        .build();
            case "okhttp":
            default:
                return DockerClientBuilder.getInstance(config)
                        .withDockerCmdExecFactory(new OkHttpDockerCmdExecFactory())
                        .build();
        }
    }
}

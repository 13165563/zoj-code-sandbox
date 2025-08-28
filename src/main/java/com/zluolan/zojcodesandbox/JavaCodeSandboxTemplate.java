package com.zluolan.zojcodesandbox;

import cn.hutool.core.util.StrUtil;
import com.zluolan.zojcodesandbox.model.ExecuteCodeRequest;
import com.zluolan.zojcodesandbox.model.ExecuteCodeResponse;
import com.zluolan.zojcodesandbox.model.JudgeInfo;
import com.zluolan.zojcodesandbox.model.enums.JudgeInfoMessageEnum;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.List;

/**
 * Java代码沙箱模板类
 */
public abstract class JavaCodeSandboxTemplate implements CodeSandbox {
    private static final Logger log = LoggerFactory.getLogger(JavaCodeSandboxTemplate.class);

    /**
     * 模板方法：执行代码的完整流程
     * @param executeCodeRequest 执行代码请求
     * @return 执行代码响应
     */
    @Override
    public final ExecuteCodeResponse executeCode(ExecuteCodeRequest executeCodeRequest) {
        log.info("开始执行代码请求，语言: {}，输入用例数量: {}", executeCodeRequest.getLanguage(), executeCodeRequest.getInputList().size());

        // 清除之前的统计信息
        ExecutionStats.clear();

        // 1. 校验请求参数
        validateRequest(executeCodeRequest);

        // 2. 保存代码到文件
        String codePath = saveCodeToFile(executeCodeRequest.getCode());

        try {
            // 3. 编译代码
            String compileResult = compileCode(codePath);

            // 4. 执行代码
            List<String> outputList = runCode(codePath, executeCodeRequest.getInputList());

            // 5. 收集整理输出结果
            ExecuteCodeResponse executeCodeResponse = buildSuccessResponse(outputList);

            log.info("代码执行成功完成");
            return executeCodeResponse;
        } catch (Exception e) {
            // 6. 错误处理
            log.error("代码执行失败: {}", e.getMessage(), e);

            ExecuteCodeResponse executeCodeResponse = buildErrorResponse(e.getMessage());
            return executeCodeResponse;
        } finally {
            // 7. 清理资源
            cleanUp(codePath);
        }
    }

    /**
     * 构建成功响应
     * @param outputList 输出结果列表
     * @return 执行代码响应
     */
    protected ExecuteCodeResponse buildSuccessResponse(List<String> outputList) {
        ExecuteCodeResponse executeCodeResponse = new ExecuteCodeResponse();
        executeCodeResponse.setOutputList(outputList);
        executeCodeResponse.setMessage("执行成功");
        executeCodeResponse.setStatus(1);

        // 获取执行统计信息
        ExecutionStats.Stats stats = ExecutionStats.getExecutionStats();
        long executionTime = 0L;
        long memoryUsage = 0L;

        if (stats != null) {
            executionTime = stats.getTime();
            memoryUsage = stats.getMemory();
        }

        // 添加JudgeInfo信息，包括时间和内存
        JudgeInfo judgeInfo = JudgeInfo.builder()
                .message("执行成功")
                .messageText("答案正确")
                .status(1)
                .time(executionTime)
                .memory(memoryUsage)
                .build();
        executeCodeResponse.setJudgeInfo(judgeInfo);

        return executeCodeResponse;
    }

    /**
     * 构建错误响应
     * @param errorMessage 错误信息
     * @return 执行代码响应
     */
    protected ExecuteCodeResponse buildErrorResponse(String errorMessage) {
        ExecuteCodeResponse executeCodeResponse = new ExecuteCodeResponse();
        executeCodeResponse.setMessage(errorMessage);
        executeCodeResponse.setStatus(2);
        executeCodeResponse.setOutputList(List.of());

        // 添加JudgeInfo信息
        JudgeInfo judgeInfo = JudgeInfo.builder()
                .message(errorMessage)
                .status(2)
                .time(0L)
                .memory(0L)
                .build();
        executeCodeResponse.setJudgeInfo(judgeInfo);

        return executeCodeResponse;
    }

    /**
     * 校验请求参数
     * @param executeCodeRequest 执行代码请求
     */
    protected void validateRequest(ExecuteCodeRequest executeCodeRequest) {
        if (executeCodeRequest == null) {
            throw new RuntimeException("请求参数为空");
        }

        String code = executeCodeRequest.getCode();
        List<String> inputList = executeCodeRequest.getInputList();
        String language = executeCodeRequest.getLanguage();

        if (StrUtil.isBlank(code)) {
            throw new RuntimeException("代码不能为空");
        }

        if (inputList == null || inputList.isEmpty()) {
            throw new RuntimeException("输入用例不能为空");
        }

        if (StrUtil.isBlank(language)) {
            throw new RuntimeException("语言不能为空");
        }

        if (!"java".equals(language)) {
            throw new RuntimeException("不支持的语言类型");
        }
        log.info("请求参数校验通过");
    }

    /**
     * 保存代码到文件
     * @param code 代码
     * @return 代码文件路径
     */
    protected abstract String saveCodeToFile(String code);

    /**
     * 编译代码
     * @param codePath 代码文件路径
     * @return 编译结果
     */
    protected abstract String compileCode(String codePath);

    /**
     * 执行代码
     * @param codePath 代码文件路径
     * @param inputList 输入用例
     * @return 输出结果列表
     */
    protected abstract List<String> runCode(String codePath, List<String> inputList);

    /**
     * 清理资源
     * @param codePath 代码文件路径
     */
    protected abstract void cleanUp(String codePath);
}
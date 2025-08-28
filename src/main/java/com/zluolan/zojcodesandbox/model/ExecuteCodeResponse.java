package com.zluolan.zojcodesandbox.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ExecuteCodeResponse {
    private List<String> outputList;

    public void setOutputList(List<String> outputList) {
        this.outputList = outputList;
    }

    /**
     * 接口信息
     */
    private String message;

    public void setMessage(String message) {
        this.message = message;
    }

    /**
     * 执行状态
     */
    private Integer status;

    public void setStatus(Integer status) {
        this.status = status;
    }

    /**
     * 判题信息
     */
    private JudgeInfo judgeInfo;

    public void setJudgeInfo(JudgeInfo judgeInfo) {
        this.judgeInfo = judgeInfo;
    }
}
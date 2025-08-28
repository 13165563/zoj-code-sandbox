package com.zluolan.zojcodesandbox.model;

import lombok.Data;

/**
 * 进程交互信息
 */
@Data
public class ProcessInteractionInfo {
    /**
     * 进程退出值
     */
    private Integer exitValue;
    
    public void setExitValue(Integer exitValue) {
        this.exitValue = exitValue;
    }
    
    public Integer getExitValue() {
        return exitValue;
    }

    /**
     * 成功信息
     */
    private String successMessage;
    
    public void setSuccessMessage(String successMessage) {
        this.successMessage = successMessage;
    }
    
    public String getSuccessMessage() {
        return successMessage;
    }

    /**
     * 错误信息
     */
    private String errorMessage;
    
    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
    
    public String getErrorMessage() {
        return errorMessage;
    }

    /**
     * 执行时间
     */
    private Long time;
    
    public void setTime(Long time) {
        this.time = time;
    }
    
    public Long getTime() {
        return time;
    }
}
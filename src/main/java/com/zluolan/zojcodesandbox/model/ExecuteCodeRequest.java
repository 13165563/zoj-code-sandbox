package com.zluolan.zojcodesandbox.model;

import lombok.Data;

import java.util.List;

/**
 * 执行代码请求
 */
@Data
public class ExecuteCodeRequest {
    /**
     * 代码
     */
    private String code;

    /**
     * 输入用例
     */
    private List<String> inputList;

    /**
     * 语言
     */
    private String language;

    /**
     * 沙箱类型（native/docker）
     */
    private String type = "native";
    
    /**
     * 获取代码
     * @return 代码
     */
    public String getCode() {
        return code;
    }
    
    /**
     * 设置代码
     * @param code 代码
     */
    public void setCode(String code) {
        this.code = code;
    }
    
    /**
     * 获取输入用例列表
     * @return 输入用例列表
     */
    public List<String> getInputList() {
        return inputList;
    }
    
    /**
     * 设置输入用例列表
     * @param inputList 输入用例列表
     */
    public void setInputList(List<String> inputList) {
        this.inputList = inputList;
    }
    
    /**
     * 获取语言
     * @return 语言
     */
    public String getLanguage() {
        return language;
    }
    
    /**
     * 设置语言
     * @param language 语言
     */
    public void setLanguage(String language) {
        this.language = language;
    }
    
    /**
     * 获取沙箱类型
     * @return 沙箱类型
     */
    public String getType() {
        return type;
    }
    
    /**
     * 设置沙箱类型
     * @param type 沙箱类型
     */
    public void setType(String type) {
        this.type = type;
    }
}
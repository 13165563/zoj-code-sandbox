package com.zluolan.zojcodesandbox.model;


import com.fasterxml.jackson.annotation.JsonInclude;
import com.zluolan.zojcodesandbox.model.enums.JudgeInfoMessageEnum;
import lombok.Builder;
import lombok.Data;

import java.io.Serializable;

/**
 * 判题信息
 */
@Builder
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class JudgeInfo implements Serializable {

    /**
     * 判题状态
     */
    private Integer status;

    /**
     * 判题信息
     */
    private String message;

    /**
     * 判题信息文本描述
     */
    private String messageText;

    /**
     * 消耗时间（ms）
     */
    private Long time;

    /**
     * 消耗内存（KB）
     */
    private Long memory;

    private static final long serialVersionUID = 1L;

    public JudgeInfo() {
    }

    /**
     * 获取判题信息的文本描述
     *
     * @return
     */
    public String getMessageText() {
        if (message != null) {
            JudgeInfoMessageEnum messageEnum = JudgeInfoMessageEnum.getEnumByValue(message);
            if (messageEnum != null) {
                return messageEnum.getText();
            }
        }
        return message;
    }

    public static JudgeInfoBuilder builder() {
        return new JudgeInfoBuilder();
    }

    public static class JudgeInfoBuilder {
        private Integer status;
        private String message;
        private String messageText;
        private Long time;
        private Long memory;

        public JudgeInfoBuilder status(Integer status) {
            this.status = status;
            return this;
        }

        public JudgeInfoBuilder message(String message) {
            this.message = message;
            return this;
        }

        public JudgeInfoBuilder messageText(String messageText) {
            this.messageText = messageText;
            return this;
        }

        public JudgeInfoBuilder time(Long time) {
            this.time = time;
            return this;
        }

        public JudgeInfoBuilder memory(Long memory) {
            this.memory = memory;
            return this;
        }

        public JudgeInfo build() {
            JudgeInfo judgeInfo = new JudgeInfo();
            judgeInfo.status = this.status;
            judgeInfo.message = this.message;
            judgeInfo.messageText = this.messageText;
            judgeInfo.time = this.time;
            judgeInfo.memory = this.memory;
            return judgeInfo;
        }
    }
}
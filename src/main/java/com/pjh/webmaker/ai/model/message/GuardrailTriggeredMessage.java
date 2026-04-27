package com.pjh.webmaker.ai.model.message;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 护轨触发消息
 */
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@Data
public class GuardrailTriggeredMessage extends StreamMessage {

    private String data;

    public GuardrailTriggeredMessage(String data) {
        super(StreamMessageTypeEnum.GUARDRAIL_TRIGGERED.getValue());
        this.data = data;
    }
}

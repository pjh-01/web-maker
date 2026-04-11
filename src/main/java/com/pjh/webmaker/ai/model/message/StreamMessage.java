package com.pjh.webmaker.ai.model.message;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 流式消息响应基类
 */
@AllArgsConstructor
@NoArgsConstructor
@Data
public class StreamMessage {
    private String type;
}

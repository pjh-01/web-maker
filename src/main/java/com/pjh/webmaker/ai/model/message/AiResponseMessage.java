package com.pjh.webmaker.ai.model.message;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * Ai响应消息
 *
 * @EqualsAndHashCode(callSuper = true)
 *
 * 表示 Lombok 自动帮你生成 equals() 和 hashCode() 方法，
 * 并且：
 *
 * 比较时会把父类 StreamMessage 的字段也算进去。
 *
 * 这个很重要，因为如果父类里有消息类型、时间戳、消息 id 等字段，不加 callSuper = true 的话，这些父类字段不会参与比较。
 *
 * 例如：
 *
 * 父类里有 type
 * 子类里有 data
 *
 * 加了这个配置后，比较两个对象是否相等时，会同时比较：
 *
 * 父类字段
 * 子类字段
 */
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@Data
public class AiResponseMessage extends StreamMessage{

    private String data;

    public AiResponseMessage(String data) {
        super(StreamMessageTypeEnum.AI_RESPONSE.getValue());
        this.data = data;
    }
}

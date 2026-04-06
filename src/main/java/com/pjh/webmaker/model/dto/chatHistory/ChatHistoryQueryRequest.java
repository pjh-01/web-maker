package com.pjh.webmaker.model.dto.chatHistory;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pjh.webmaker.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 对话历史查询请求
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class ChatHistoryQueryRequest extends PageRequest implements Serializable {

    private Long id;

    private String message;

    private String messageType;

    private Long appId;

    private Long userId;

    /**
     * 游标查询-最后一条记录的创建时间
     * 用于分页查询，获取早于此时间的记录
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime beforeCreateTime;

    @Serial
    private static final long serialVersionUID = 1L;
}

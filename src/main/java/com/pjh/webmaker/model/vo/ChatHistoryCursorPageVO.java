package com.pjh.webmaker.model.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 对话历史游标分页视图
 */
@Data
public class ChatHistoryCursorPageVO implements Serializable {

    private List<ChatHistoryVO> records;

    private Boolean hasMore;

    private LocalDateTime nextCursor;

    @Serial
    private static final long serialVersionUID = 1L;
}

package com.pjh.webmaker.service;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.pjh.webmaker.model.dto.chatHistory.ChatHistoryQueryRequest;
import com.pjh.webmaker.model.entity.ChatHistory;
import com.pjh.webmaker.model.entity.User;
import com.pjh.webmaker.model.vo.ChatHistoryCursorPageVO;
import com.pjh.webmaker.model.vo.ChatHistoryVO;

import java.util.List;

/**
 * 对话历史 服务层
 */
public interface ChatHistoryService extends IService<ChatHistory> {

    boolean saveUserMessage(Long appId, User loginUser, String message);

    boolean saveAiMessage(Long appId, User loginUser, String message);

    boolean saveAiErrorMessage(Long appId, User loginUser, String errorMessage);

    Boolean validChatHistoryReadAuth(Long appId, User loginUser);

    ChatHistoryCursorPageVO listAppChatHistoryByCursor(ChatHistoryQueryRequest chatHistoryQueryRequest, User loginUser);

    QueryWrapper getQueryWrapper(ChatHistoryQueryRequest chatHistoryQueryRequest);

    ChatHistoryVO getChatHistoryVO(ChatHistory chatHistory);

    List<ChatHistoryVO> getChatHistoryVOList(List<ChatHistory> chatHistoryList);

    int removeByAppId(Long appId);
}

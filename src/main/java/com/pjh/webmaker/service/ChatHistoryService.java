package com.pjh.webmaker.service;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.pjh.webmaker.model.dto.chatHistory.ChatHistoryQueryRequest;
import com.pjh.webmaker.model.entity.ChatHistory;
import com.pjh.webmaker.model.entity.User;
import com.pjh.webmaker.model.vo.ChatHistoryCursorPageVO;
import com.pjh.webmaker.model.vo.ChatHistoryVO;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;

import java.util.List;

/**
 * 对话历史 服务层
 */
public interface ChatHistoryService extends IService<ChatHistory> {

    boolean saveUserMessage(Long appId, User loginUser, String message);

    boolean saveAiMessage(Long appId, User loginUser, String message);

    boolean saveAiErrorMessage(Long appId, User loginUser, String errorMessage);

    boolean validChatHistoryReadAuth(Long appId, User loginUser);

    ChatHistoryCursorPageVO listAppChatHistoryByCursor(ChatHistoryQueryRequest chatHistoryQueryRequest, User loginUser);

    QueryWrapper getQueryWrapper(ChatHistoryQueryRequest chatHistoryQueryRequest);

    ChatHistoryVO getChatHistoryVO(ChatHistory chatHistory);

    List<ChatHistoryVO> getChatHistoryVOList(List<ChatHistory> chatHistoryList);

    int removeByAppId(Long appId);

    /**
     * AI Service初始化时从Mysql中加载部分记忆到redis中作为上下文
     * @param appId
     * @param chatMemory
     * @param maxCount
     * @return
     */
    boolean loadChatHistoryToMemory(Long appId, MessageWindowChatMemory chatMemory,int maxCount);
}

package com.pjh.webmaker.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.pjh.webmaker.exception.BusinessException;
import com.pjh.webmaker.exception.ErrorCode;
import com.pjh.webmaker.exception.ThrowUtils;
import com.pjh.webmaker.mapper.AppMapper;
import com.pjh.webmaker.mapper.ChatHistoryMapper;
import com.pjh.webmaker.model.dto.chatHistory.ChatHistoryQueryRequest;
import com.pjh.webmaker.model.entity.App;
import com.pjh.webmaker.model.entity.ChatHistory;
import com.pjh.webmaker.model.entity.User;
import com.pjh.webmaker.model.enums.MessageTypeEnum;
import com.pjh.webmaker.model.enums.UserRoleEnum;
import com.pjh.webmaker.model.vo.ChatHistoryCursorPageVO;
import com.pjh.webmaker.model.vo.ChatHistoryVO;
import com.pjh.webmaker.model.vo.UserVO;
import com.pjh.webmaker.service.ChatHistoryService;
import com.pjh.webmaker.service.UserService;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 对话历史 服务层实现
 */
@Service
@Slf4j
public class ChatHistoryServiceImpl extends ServiceImpl<ChatHistoryMapper, ChatHistory> implements ChatHistoryService {

    private static final int DEFAULT_CHAT_PAGE_SIZE = 10;

    @Autowired
    private AppMapper appMapper;

    @Autowired
    private UserService userService;


    /**
     * 因为要 “取最新的 N 条历史”，必须先倒序查，再反转回来；
     * 如果直接正序查，拿到的会是 “最早的 N 条”，而不是 “最新的 N 条”。
     * 比如：
     * 1（老）→ 2 → 3 → 4 → 5（最新）
     * 场景 A：直接按时间正序查询 + limit (3)
     * .orderBy(createTime, true) // 正序
     * .limit(3)
     * 查到的是：1 → 2 → 3（最早的 3 条）
     * 这不是我们想要的！我们要的是最近的聊天，不是最早的。
     * @param appId
     * @param chatMemory
     * @param maxCount
     * @return
     */
    @Override
    public boolean loadChatHistoryToMemory(Long appId, MessageWindowChatMemory chatMemory, int maxCount) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "appId 参数错误");
        ThrowUtils.throwIf(chatMemory == null, ErrorCode.PARAMS_ERROR, "chatMemory 不能为空");
        if (maxCount <= 0) {
            return true;
        }
        try{
            QueryWrapper queryWrapper = QueryWrapper.create()
                    .eq("appId", appId)
                    .orderBy("createTime", false)
                    .orderBy("id", false)
                    .limit(maxCount + 1);
            List<ChatHistory> chatHistoryList = this.list(queryWrapper);
            if (CollUtil.isEmpty(chatHistoryList) || chatHistoryList.size() <= 1) {
                return true;
            }

            // 查询结果是倒序的，第一条是最新消息；初始化记忆时排除它，避免和当前 prompt 重复。
            chatHistoryList = new ArrayList<>(chatHistoryList.subList(1, chatHistoryList.size()));
            chatHistoryList.sort(Comparator.comparing(ChatHistory::getCreateTime).thenComparing(ChatHistory::getId));

            chatMemory.clear();
            for (ChatHistory chatHistory : chatHistoryList) {
                ChatMessage chatMessage = toChatMessage(chatHistory);
                if (chatMessage != null) {
                    chatMemory.add(chatMessage);
                }
            }
            log.info("成功加载历史对话到记忆中，appId:{}，加载数量:{}", appId, chatHistoryList.size());
            return true;
        } catch (Exception e) {
            log.info("加载历史对话失败，appId:{}，error:{}", appId,e.getMessage());
            return false;
        }
    }

    private ChatMessage toChatMessage(ChatHistory chatHistory) {
        if (chatHistory == null || StrUtil.isBlank(chatHistory.getMessage())) {
            return null;
        }
        MessageTypeEnum messageTypeEnum = MessageTypeEnum.getEnumByValue(chatHistory.getMessageType());
        if (messageTypeEnum == null) {
            return null;
        }
        return switch (messageTypeEnum) {
            case USER -> UserMessage.from(chatHistory.getMessage());
            case AI, AI_ERROR -> AiMessage.from(chatHistory.getMessage());
        };
    }

    @Override
    public boolean saveUserMessage(Long appId, User loginUser, String message) {
        return saveMessage(appId, loginUser, message, MessageTypeEnum.USER);
    }

    @Override
    public boolean saveAiMessage(Long appId, User loginUser, String message) {
        return saveMessage(appId, loginUser, message, MessageTypeEnum.AI);
    }

    @Override
    public boolean saveAiErrorMessage(Long appId, User loginUser, String errorMessage) {
        return saveMessage(appId, loginUser, errorMessage, MessageTypeEnum.AI_ERROR);
    }

    @Override
    public boolean validChatHistoryReadAuth(Long appId, User loginUser) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "appId 参数错误");
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);
        App app = appMapper.selectOneById(appId);
        ThrowUtils.throwIf(app == null, ErrorCode.NOT_FOUND_ERROR, "应用不存在");
        boolean isAdmin = UserRoleEnum.ADMIN.getValue().equals(loginUser.getUserRole());
        boolean isOwner = app.getUserId().equals(loginUser.getId());
        ThrowUtils.throwIf(!isAdmin && !isOwner, ErrorCode.NO_AUTH_ERROR, "无权查看当前应用的对话历史");
        return true;
    }


    /**
     * 给应用创建者和管理员用的接口，分页查询对话历史记录，按照创建时间倒序排序
     * 为什么不用this.getQueryWrapper方法呢？
     * 因为这是codex写的，codex任务查询对话历史记录和管理员查询对话记录不是同种业务，应该分开，那行吧~
     * @param chatHistoryQueryRequest
     * @param loginUser
     * @return
     */
    @Override
    public ChatHistoryCursorPageVO listAppChatHistoryByCursor(ChatHistoryQueryRequest chatHistoryQueryRequest, User loginUser) {
        ThrowUtils.throwIf(chatHistoryQueryRequest == null, ErrorCode.PARAMS_ERROR, "请求参数为空");
        Long appId = chatHistoryQueryRequest.getAppId();
        // 只有应用创建者和管理员可以查看历史记录
        this.validChatHistoryReadAuth(appId, loginUser);

        int pageSize = chatHistoryQueryRequest.getPageSize();
        if (pageSize <= 0) {
            pageSize = DEFAULT_CHAT_PAGE_SIZE;
        }
        if (pageSize > 10) {
            pageSize = 10;
        }

        QueryWrapper queryWrapper = QueryWrapper.create()
                .eq("appId", appId)
                .eq("messageType", chatHistoryQueryRequest.getMessageType())
                .like("message", chatHistoryQueryRequest.getMessage());

        LocalDateTime beforeCreateTime = chatHistoryQueryRequest.getBeforeCreateTime();
        if (beforeCreateTime != null) {
            queryWrapper.lt("createTime", beforeCreateTime);
        }

        queryWrapper.orderBy("createTime", false)
                .orderBy("id", false)
                .limit(pageSize + 1);

        List<ChatHistory> chatHistoryList = this.list(queryWrapper);
        boolean hasMore = chatHistoryList.size() > pageSize;
        if (hasMore) {
            chatHistoryList = new ArrayList<>(chatHistoryList.subList(0, pageSize));
        }
        chatHistoryList.sort(Comparator.comparing(ChatHistory::getCreateTime).thenComparing(ChatHistory::getId));

        List<ChatHistoryVO> chatHistoryVOList = this.getChatHistoryVOList(chatHistoryList);
        LocalDateTime nextCursor = CollUtil.isEmpty(chatHistoryVOList) ? null : chatHistoryVOList.get(0).getCreateTime();

        ChatHistoryCursorPageVO result = new ChatHistoryCursorPageVO();
        result.setRecords(chatHistoryVOList);
        result.setHasMore(hasMore);
        result.setNextCursor(nextCursor);
        return result;
    }

    /**
     * 这个是给管理员用的wrapper，里面可以有更多的查询条件
     * @param chatHistoryQueryRequest
     * @return
     */
    @Override
    public QueryWrapper getQueryWrapper(ChatHistoryQueryRequest chatHistoryQueryRequest) {
        if (chatHistoryQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数为空");
        }
        Long id = chatHistoryQueryRequest.getId();
        String message = chatHistoryQueryRequest.getMessage();
        String messageType = chatHistoryQueryRequest.getMessageType();
        Long appId = chatHistoryQueryRequest.getAppId();
        Long userId = chatHistoryQueryRequest.getUserId();
        String sortField = chatHistoryQueryRequest.getSortField();
        String sortOrder = chatHistoryQueryRequest.getSortOrder();
        LocalDateTime beforeCreateTime = chatHistoryQueryRequest.getBeforeCreateTime();

        QueryWrapper queryWrapper = QueryWrapper.create()
                .eq("id", id)
                .eq("messageType", messageType)
                .eq("appId", appId)
                .eq("userId", userId)
                .like("message", message);
        if (beforeCreateTime != null) {
            queryWrapper.lt("createTime", beforeCreateTime);
        }
        if (StrUtil.isBlank(sortField)) {
            queryWrapper.orderBy("createTime", false)
                    .orderBy("id", false);
        } else {
            queryWrapper.orderBy(sortField, "ascend".equals(sortOrder));
        }
        return queryWrapper;
    }

    @Override
    public ChatHistoryVO getChatHistoryVO(ChatHistory chatHistory) {
        if (chatHistory == null) {
            return null;
        }
        ChatHistoryVO chatHistoryVO = new ChatHistoryVO();
        BeanUtil.copyProperties(chatHistory, chatHistoryVO);
        App app = appMapper.selectOneById(chatHistory.getAppId());
        if (app != null) {
            chatHistoryVO.setAppName(app.getAppName());
        }
        User user = userService.getById(chatHistory.getUserId());
        if (user != null) {
            chatHistoryVO.setUser(userService.getUserVO(user));
        }
        return chatHistoryVO;
    }

    @Override
    public List<ChatHistoryVO> getChatHistoryVOList(List<ChatHistory> chatHistoryList) {
        if (CollUtil.isEmpty(chatHistoryList)) {
            return new ArrayList<>();
        }
        Set<Long> userIdSet = chatHistoryList.stream()
                .map(ChatHistory::getUserId)
                .collect(Collectors.toSet());
        Set<Long> appIdSet = chatHistoryList.stream()
                .map(ChatHistory::getAppId)
                .collect(Collectors.toSet());

        Map<Long, UserVO> userVOMap = userService.listByIds(userIdSet).stream()
                .map(userService::getUserVO)
                .collect(Collectors.toMap(UserVO::getId, userVO -> userVO));

        Map<Long, String> appNameMap = appMapper.selectListByIds(appIdSet).stream()
                .collect(Collectors.toMap(App::getId, App::getAppName));

        return chatHistoryList.stream().map(chatHistory -> {
            ChatHistoryVO chatHistoryVO = new ChatHistoryVO();
            BeanUtil.copyProperties(chatHistory, chatHistoryVO);
            chatHistoryVO.setUser(userVOMap.get(chatHistory.getUserId()));
            chatHistoryVO.setAppName(appNameMap.get(chatHistory.getAppId()));
            return chatHistoryVO;
        }).collect(Collectors.toList());
    }

    @Override
    public int removeByAppId(Long appId) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "appId 参数错误");
        QueryWrapper queryWrapper = QueryWrapper.create().eq("appId", appId);
        return this.mapper.deleteByQuery(queryWrapper);
    }

    private boolean saveMessage(Long appId, User loginUser, String message, MessageTypeEnum messageTypeEnum) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "appId 参数错误");
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);
        ThrowUtils.throwIf(StrUtil.isBlank(message), ErrorCode.PARAMS_ERROR, "消息不能为空");
        ThrowUtils.throwIf(messageTypeEnum == null, ErrorCode.PARAMS_ERROR, "消息类型不能为空");

        App app = appMapper.selectOneById(appId);
        ThrowUtils.throwIf(app == null, ErrorCode.NOT_FOUND_ERROR, "应用不存在");

        ChatHistory chatHistory = new ChatHistory();
        chatHistory.setAppId(appId);
        chatHistory.setUserId(loginUser.getId());
        chatHistory.setMessage(message);
        chatHistory.setMessageType(messageTypeEnum.getValue());
        return this.save(chatHistory);
    }


}

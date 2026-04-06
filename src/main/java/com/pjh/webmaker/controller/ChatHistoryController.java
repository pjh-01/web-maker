package com.pjh.webmaker.controller;

import com.mybatisflex.core.paginate.Page;
import com.pjh.webmaker.annotation.AuthCheck;
import com.pjh.webmaker.common.BaseResponse;
import com.pjh.webmaker.common.ResultUtils;
import com.pjh.webmaker.constant.UserConstant;
import com.pjh.webmaker.exception.ErrorCode;
import com.pjh.webmaker.exception.ThrowUtils;
import com.pjh.webmaker.model.dto.chatHistory.ChatHistoryQueryRequest;
import com.pjh.webmaker.model.entity.ChatHistory;
import com.pjh.webmaker.model.entity.User;
import com.pjh.webmaker.model.vo.ChatHistoryCursorPageVO;
import com.pjh.webmaker.model.vo.ChatHistoryVO;
import com.pjh.webmaker.service.ChatHistoryService;
import com.pjh.webmaker.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 对话历史 控制层
 */
@RestController
@RequestMapping("/chatHistory")
public class ChatHistoryController {

    @Autowired
    private ChatHistoryService chatHistoryService;

    @Autowired
    private UserService userService;

    @PostMapping("/list/page/vo")
    public BaseResponse<ChatHistoryCursorPageVO> listChatHistoryVOByCursor(@RequestBody ChatHistoryQueryRequest chatHistoryQueryRequest,
                                                                           HttpServletRequest request) {
        ThrowUtils.throwIf(chatHistoryQueryRequest == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(chatHistoryQueryRequest.getAppId() == null || chatHistoryQueryRequest.getAppId() <= 0,
                ErrorCode.PARAMS_ERROR, "应用 id 错误");
        User loginUser = userService.getLoginUser(request);
        ChatHistoryCursorPageVO result = chatHistoryService.listAppChatHistoryByCursor(chatHistoryQueryRequest, loginUser);
        return ResultUtils.success(result);
    }

    @PostMapping("/list/page/vo/admin")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Page<ChatHistoryVO>> listChatHistoryVOByPageAdmin(@RequestBody ChatHistoryQueryRequest chatHistoryQueryRequest) {
        ThrowUtils.throwIf(chatHistoryQueryRequest == null, ErrorCode.PARAMS_ERROR);
        long pageNum = chatHistoryQueryRequest.getPageNum();
        long pageSize = chatHistoryQueryRequest.getPageSize();
        Page<ChatHistory> chatHistoryPage = chatHistoryService.page(
                Page.of(pageNum, pageSize),
                chatHistoryService.getQueryWrapper(chatHistoryQueryRequest)
        );
        Page<ChatHistoryVO> chatHistoryVOPage = new Page<>(pageNum, pageSize, chatHistoryPage.getTotalRow());
        List<ChatHistoryVO> chatHistoryVOList = chatHistoryService.getChatHistoryVOList(chatHistoryPage.getRecords());
        chatHistoryVOPage.setRecords(chatHistoryVOList);
        return ResultUtils.success(chatHistoryVOPage);
    }
}

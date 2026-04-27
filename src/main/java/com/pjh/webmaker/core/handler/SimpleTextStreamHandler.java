package com.pjh.webmaker.core.handler;


import cn.hutool.core.util.StrUtil;
import com.pjh.webmaker.exception.ErrorCode;
import com.pjh.webmaker.exception.ThrowUtils;
import com.pjh.webmaker.model.entity.User;
import com.pjh.webmaker.service.ChatHistoryService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

/**
 * 简单文本流处理器
 * 处理html、multi_file类型的流式回复
 */
@Slf4j
@Component
public class SimpleTextStreamHandler {

    private static final String GUARDRAIL_MESSAGE_PREFIX = "输入安全护轨已触发：";

    @Resource
    private ChatHistoryService chatHistoryService;

    /**
     *
     * @param originalFlux AI 回复的原始流式数据
     * @param appId
     * @param loginUser
     * @return 处理后的流
     */
    public Flux<String> handle(Flux<String> originalFlux, Long appId, User loginUser) {
        StringBuilder aiReplyBuilder = new StringBuilder();
        return originalFlux
                .doOnNext(aiReplyBuilder::append)
                .doOnComplete(() -> {
                    String aiMessage = aiReplyBuilder.toString();
                    if (StrUtil.isNotBlank(aiMessage)) {
                        boolean saveAiMessageResult = aiMessage.startsWith(GUARDRAIL_MESSAGE_PREFIX)
                                ? chatHistoryService.saveAiErrorMessage(appId, loginUser, aiMessage)
                                : chatHistoryService.saveAiMessage(appId, loginUser, aiMessage);
                        ThrowUtils.throwIf(!saveAiMessageResult, ErrorCode.OPERATION_ERROR, "保存 AI 消息失败");
                    }
                })
                .doOnError(e -> {
                    String partialReply = aiReplyBuilder.toString();
                    String errorMessage = "AI 回复失败：" + e.getMessage();
                    if (StrUtil.isNotBlank(partialReply)) {
                        errorMessage += "\n部分回复内容：\n" + partialReply;
                    }
                    boolean saveErrorMessageResult = chatHistoryService.saveAiErrorMessage(appId, loginUser, errorMessage);
                    ThrowUtils.throwIf(!saveErrorMessageResult, ErrorCode.OPERATION_ERROR, "保存 AI 错误消息失败");
                });
    }
}

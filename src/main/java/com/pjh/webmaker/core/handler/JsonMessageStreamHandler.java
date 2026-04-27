package com.pjh.webmaker.core.handler;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.pjh.webmaker.ai.model.message.*;
import com.pjh.webmaker.ai.tools.BaseTool;
import com.pjh.webmaker.ai.tools.ToolManager;
import com.pjh.webmaker.constant.AppConstant;
import com.pjh.webmaker.core.builder.VueProjectBuilder;
import com.pjh.webmaker.exception.ErrorCode;
import com.pjh.webmaker.exception.ThrowUtils;
import com.pjh.webmaker.model.entity.User;
import com.pjh.webmaker.service.ChatHistoryService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.HashSet;
import java.util.Set;

/**
 * Json格式流处理器
 * 处理Vue_project格式的复杂流式回复（包含工具调用信息）
 */
@Slf4j
@Component
public class JsonMessageStreamHandler {

    private static final String GUARDRAIL_MESSAGE_PREFIX = "输入安全护轨已触发：";

    @Resource
    private ChatHistoryService chatHistoryService;

    @Resource
    private VueProjectBuilder vueProjectBuilder;

    @Resource
    private ToolManager toolManager;


    /**
     * SimpleTextStreamHandler往前端返回的是原始文本，不需要额外操作
     * 但JsonMessageStreamHandler需要把Json处理一遍，拼接出有用的信息给前端看，需要额外操作
     * 即，被拼接进chatHistoryBuilder里的是后端mysql记忆！
     * 被map操作return回去的才是前端看到的内容！
     * <p>
     * 两者相同的部分是保存记忆到mysql中
     *
     * @param originalFlux
     * @param appId
     * @param loginUser
     * @return
     */
    public Flux<String> handle(Flux<String> originalFlux, Long appId, User loginUser) {
        StringBuilder chatHistoryBuilder = new StringBuilder();
        Set<String> toolsSet = new HashSet<>();
        boolean[] guardrailTriggered = new boolean[1];
        return originalFlux
                // doOnNext是一个旁路操作，只能接收一个元素，做点事，但不返回新元素，而map是一个转换操作，可以接收一个元素，做点事，并返回一个新元素
                // 在SimpleTextStreamHandler中，AI回复的每个片段都是纯文本，直接拼接到一起就行了，所以用doOnNext；
                // 而在JsonMessageStreamHandler中，每个片段都是一个JSON对象，需要解析后提取信息并转换成新的字符串返回，所以用map。
                //
                // doOnNext：看看、记一下、顺手处理一下，但流里还是原来的值。
                // map：把旧值变成新值。
                .map(chunk -> handleJsonMessageChunk(chunk, chatHistoryBuilder, toolsSet, guardrailTriggered))
                .filter(StrUtil::isNotEmpty)
                .doOnComplete(() -> {
                    String aiMessage = chatHistoryBuilder.toString();
                    if (StrUtil.isNotBlank(aiMessage)) {
                        boolean saveResult = (guardrailTriggered[0] || aiMessage.startsWith(GUARDRAIL_MESSAGE_PREFIX))
                                ? chatHistoryService.saveAiErrorMessage(appId, loginUser, aiMessage)
                                : chatHistoryService.saveAiMessage(appId, loginUser, aiMessage);
                        boolean saveAiMessageResult = saveResult;
                        ThrowUtils.throwIf(!saveAiMessageResult, ErrorCode.OPERATION_ERROR, "保存 AI 消息失败");
                    }
                    // 异步构建vue项目
                    vueProjectBuilder.buildVueProjectAsync(AppConstant.CODE_OUTPUT_ROOT_DIR + "/vue_project_" + appId);
                })
                .doOnError(e -> {
                    String partialReply = chatHistoryBuilder.toString();
                    String errorMessage = "AI 回复失败：" + e.getMessage();
                    if (StrUtil.isNotBlank(partialReply)) {
                        errorMessage += "\n部分回复内容：\n" + partialReply;
                    }
                    boolean saveErrorMessageResult = chatHistoryService.saveAiErrorMessage(appId, loginUser, errorMessage);
                    ThrowUtils.throwIf(!saveErrorMessageResult, ErrorCode.OPERATION_ERROR, "保存 AI 错误消息失败");
                });
    }

    /**
     * 解析并收集 TokenStream 数据
     */
    private String handleJsonMessageChunk(String chunk, StringBuilder chatHistoryBuilder, Set<String> toolsSet,
                                          boolean[] guardrailTriggered) {
        // 解析 JSON
        StreamMessage streamMessage = JSONUtil.toBean(chunk, StreamMessage.class);
        StreamMessageTypeEnum typeEnum = StreamMessageTypeEnum.getEnumByValue(streamMessage.getType());
        if (typeEnum == null) {
            log.warn("不支持的流式消息类型: {}", streamMessage.getType());
            return "";
        }
        switch (typeEnum) {
            case AI_RESPONSE -> {
                AiResponseMessage aiMessage = JSONUtil.toBean(chunk, AiResponseMessage.class);
                String data = aiMessage.getData();
                // 直接拼接响应
                chatHistoryBuilder.append(data);
                return data;
            }
            case GUARDRAIL_TRIGGERED -> {
                GuardrailTriggeredMessage guardrailTriggeredMessage = JSONUtil.toBean(chunk, GuardrailTriggeredMessage.class);
                String data = guardrailTriggeredMessage.getData();
                guardrailTriggered[0] = true;
                chatHistoryBuilder.append(data);
                return data;
            }
            case TOOL_REQUEST -> {
                ToolRequestMessage toolRequestMessage = JSONUtil.toBean(chunk, ToolRequestMessage.class);
                String toolId = toolRequestMessage.getId();
                String toolName = toolRequestMessage.getName();
                if (StrUtil.isBlank(toolId) || StrUtil.isBlank(toolName)) {
                    return "";
                }
                // 检查是否是第一次看到这个工具 ID
                if (!toolsSet.contains(toolId)) {
                    // 第一次调用这个工具，记录 ID 并完整返回工具信息
                    toolsSet.add(toolId);
                    // 根据工具名称获取工具实例
                    BaseTool tool = toolManager.getTool(toolName);
                    if (tool == null) {
                        log.warn("未找到工具实例，toolName: {}", toolName);
                        return "";
                    }
                    // 返回格式化信息
                    return tool.generateToolRequestResponse();
                } else {
                    // 不是第一次调用这个工具，直接返回空
                    return "";
                }
            }
            case TOOL_EXECUTED -> {
                ToolExecutedMessage toolExecutedMessage = JSONUtil.toBean(chunk, ToolExecutedMessage.class);
                String toolName = toolExecutedMessage.getName();
                if (StrUtil.isBlank(toolName)) {
                    return "";
                }
                JSONObject entries = StrUtil.isBlank(toolExecutedMessage.getArguments())
                        ? new JSONObject()
                        : JSONUtil.parseObj(toolExecutedMessage.getArguments());
                BaseTool tool = toolManager.getTool(toolName);
                if (tool == null) {
                    log.warn("未找到工具实例，toolName: {}", toolName);
                    return "";
                }
                String result = tool.generateToolExecutedResult(entries);
                // 输出前端和要持久化的消息
                String output = String.format("\n\n%s\n\n", result);
                chatHistoryBuilder.append(output);
                return output;
            }
            default -> {
                log.error("不支持的消息类型: {}", typeEnum);
                return "";
            }
        }
    }
}


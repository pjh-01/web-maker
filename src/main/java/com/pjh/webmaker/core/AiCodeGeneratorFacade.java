package com.pjh.webmaker.core;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.pjh.webmaker.ai.AiCodeGeneratorService;
import com.pjh.webmaker.ai.AiCodeGeneratorServiceFactory;
import com.pjh.webmaker.ai.HtmlCodeResult;
import com.pjh.webmaker.ai.MultiFileCodeResult;
import com.pjh.webmaker.ai.model.message.AiResponseMessage;
import com.pjh.webmaker.ai.model.message.GuardrailTriggeredMessage;
import com.pjh.webmaker.ai.model.message.ToolExecutedMessage;
import com.pjh.webmaker.ai.model.message.ToolRequestMessage;
import com.pjh.webmaker.exception.BusinessException;
import com.pjh.webmaker.exception.ErrorCode;
import com.pjh.webmaker.model.entity.App;
import com.pjh.webmaker.model.enums.CodeGenTypeEnum;
import com.pjh.webmaker.parser.CodeParser;
import com.pjh.webmaker.parser.CodeParserExecutor;
import com.pjh.webmaker.saver.CodeSaverExecutor;
import com.pjh.webmaker.service.AppService;
import dev.langchain4j.guardrail.GuardrailException;
import dev.langchain4j.service.TokenStream;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.io.File;

/**
 * AI 代码生成外观类，组合生成和保存功能
 * 这是设计模式——门面模式
 * 门面模式通过提供一个统一的高层接口来隐藏子系统的复杂性，让客户端只需要与这个简化的接口交互，而不用了解内部的复杂实现细节。
 * <p>
 * 因为系统涉及到调用AI，生成代码，保存代码很多不同模块，设计门面模式后，调用时只需要与这一门面打交道即可，不需要四处捡垃圾
 */
@Service
@Slf4j
public class AiCodeGeneratorFacade {

    private static final String GUARDRAIL_MESSAGE_PREFIX = "输入安全护轨已触发：";

    private static final String GUARDRIAL_FAILURE_MARKER = "failed with this message:";

    @Resource
    private AiCodeGeneratorServiceFactory aiCodeGeneratorServiceFactory;


    private Flux<String> processCodeStream(Flux<String> codeStream, CodeGenTypeEnum codeGenTypeEnum, Long appId) {
        StringBuilder codeBuilder = new StringBuilder();
        return codeStream.doOnNext(chunk -> {
                    codeBuilder.append(chunk);
                }
        ).doOnComplete(() -> {
            try {
                String completeCode = codeBuilder.toString();
                Object result = CodeParserExecutor.executeParser(completeCode, codeGenTypeEnum);
                App app = new App();

                File saveDir = CodeSaverExecutor.executeSaver(result, codeGenTypeEnum, appId);
                log.info("代码生成和保存完成，文件保存在: {}", saveDir.getAbsolutePath());
            } catch (Exception e) {
                log.error("处理代码流时发生错误", e);
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "处理代码流时发生错误");
            }
        });

    }

    /** 适配器函数
     * 由于Vue_project返回 LangChain4j 的 TokenStream 事件流，为了兼容以前的代码，需要转换成 Reactor 的 Flux<String>，并且把不同阶段的事件封装成 JSON 字符串往外推
     * Flux<String>里的每一个 String，不是普通文本片段，而是：一条 JSON 格式的消息。
     * 例如某次 sink.next(...) 推出去的内容，可能像这样：{"type":"AI_RESPONSE","data":"你好"}
     *
     * sink.next(x)：往流里推一条数据
     * sink.complete()：告诉下游“流结束了”
     * sink.error(e)：告诉下游“流异常结束了”
     *
     * 所以这段代码本质是：
     *
     * 监听 tokenStream 的各类回调，然后转发给 sink。
     *
     * @param tokenStream
     * @return
     */
    private Flux<String> processTokenStream(TokenStream tokenStream) {
        return Flux.create(sink -> {
            tokenStream.onPartialResponse(partialResponse -> {
                        AiResponseMessage aiResponseMessage = new AiResponseMessage(partialResponse);
                        sink.next(JSONUtil.toJsonStr(aiResponseMessage));
                    })
                    .onPartialToolExecutionRequest((index,toolExecutionRequest) -> {
                        ToolRequestMessage toolRequestMessage = new ToolRequestMessage(toolExecutionRequest);
                        sink.next(JSONUtil.toJsonStr(toolRequestMessage));
                    })
                    .onToolExecuted(toolExecution -> {
                        ToolExecutedMessage toolExecutedMessage = new ToolExecutedMessage(toolExecution);
                        sink.next(JSONUtil.toJsonStr(toolExecutedMessage));
                    })
                    .onCompleteResponse(chatResponse -> {
                        sink.complete(); // 当整个模型流式输出彻底结束时，通知 Flux 也结束。
                    })
                    .onError(error -> {
                        error.printStackTrace();
                        sink.error(error);
                    })
                    .start(); // 这是最后一步，真正启动整个 TokenStream。前面的一切都只是“注册监听器”。
        });
    }

    /**
     * 对Controller暴露的接口，接收用户输入和代码生成类型，返回一个代码流，同时在流处理完成后进行代码解析和保存
     *
     * @param codeGenType 生成代码类型
     * @return 流式结果
     */
    private Flux<String> buildGuardrailFeedbackFlux(GuardrailException e, CodeGenTypeEnum codeGenType) {
        String message = GUARDRAIL_MESSAGE_PREFIX + extractGuardrailReason(e);
        if (CodeGenTypeEnum.VUE_PROJECT.equals(codeGenType)) {
            GuardrailTriggeredMessage guardrailTriggeredMessage = new GuardrailTriggeredMessage(message);
            return Flux.just(JSONUtil.toJsonStr(guardrailTriggeredMessage));
        }
        return Flux.just(message);
    }

    /**
     * 过滤掉 LangChain4j 抛出的英文包装，只保留护轨自身定义的业务提示。
     *
     * @param e 护轨异常
     * @return 护轨原因
     */
    private String extractGuardrailReason(GuardrailException e) {
        String rawMessage = StrUtil.blankToDefault(e.getMessage(), "请修改输入后重试");
        int markerIndex = rawMessage.lastIndexOf(GUARDRIAL_FAILURE_MARKER);
        if (markerIndex < 0) {
            return rawMessage;
        }
        String guardrailReason = rawMessage.substring(markerIndex + GUARDRIAL_FAILURE_MARKER.length()).trim();
        return StrUtil.blankToDefault(guardrailReason, "请修改输入后重试");
    }

    public Flux<String> generateAndSaveCodeStream(String userMessage, CodeGenTypeEnum codeGenType, Long appId) {
        AiCodeGeneratorService AiServices = aiCodeGeneratorServiceFactory.getAiServicesByAppId(appId, codeGenType);
        try {
            Flux<String> resultFlux = switch (codeGenType) {
            case HTML -> {
                Flux<String> codeStream = AiServices.generateHtmlCodeStream(userMessage);
                yield processCodeStream(codeStream, codeGenType, appId);
            }
            case MULTI_FILE -> {
                Flux<String> multiFileCodeStream = AiServices.generateMultiFileCodeStream(userMessage);
                yield processCodeStream(multiFileCodeStream, codeGenType, appId);
            }
            case VUE_PROJECT -> {
                TokenStream vueProjectCodeStream = AiServices.generateVueProjectCodeStream(appId, userMessage);
                yield processTokenStream(vueProjectCodeStream);
            }
            default -> throw new BusinessException(ErrorCode.SYSTEM_ERROR, "不支持的类型");
            };
            return resultFlux.onErrorResume(GuardrailException.class,
                    e -> buildGuardrailFeedbackFlux(e, codeGenType));
        } catch (GuardrailException e) {
            return buildGuardrailFeedbackFlux(e, codeGenType);
        }
    }

}


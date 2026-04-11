package com.pjh.webmaker.core;

import com.pjh.webmaker.ai.AiCodeGeneratorService;
import com.pjh.webmaker.ai.AiCodeGeneratorServiceFactory;
import com.pjh.webmaker.ai.HtmlCodeResult;
import com.pjh.webmaker.ai.MultiFileCodeResult;
import com.pjh.webmaker.exception.BusinessException;
import com.pjh.webmaker.exception.ErrorCode;
import com.pjh.webmaker.model.entity.App;
import com.pjh.webmaker.model.enums.CodeGenTypeEnum;
import com.pjh.webmaker.parser.CodeParser;
import com.pjh.webmaker.parser.CodeParserExecutor;
import com.pjh.webmaker.saver.CodeSaverExecutor;
import com.pjh.webmaker.service.AppService;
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

    /**
     * 对Controller暴露的接口，接收用户输入和代码生成类型，返回一个代码流，同时在流处理完成后进行代码解析和保存
     *
     * @param userMessage 用户信息
     * @param codeGenType 生成代码类型
     * @return 流式结果
     */
    public Flux<String> generateAndSaveCodeStream(String userMessage, CodeGenTypeEnum codeGenType, Long appId) {
        AiCodeGeneratorService AiServices = aiCodeGeneratorServiceFactory.getAiServicesByAppId(appId,codeGenType);
        return switch (codeGenType) {
            case HTML -> {
                Flux<String> codeStream = AiServices.generateHtmlCodeStream(userMessage);
                yield processCodeStream(codeStream, codeGenType, appId);
            }
            case MULTI_FILE -> {
                Flux<String> multiFileCodeStream = AiServices.generateMultiFileCodeStream(userMessage);
                yield processCodeStream(multiFileCodeStream, codeGenType, appId);
            }
            case VUE_PROJECT -> {
                Flux<String> vueProjectCodeStream = AiServices.generateVueProjectCodeStream(appId, userMessage);
                yield processCodeStream(vueProjectCodeStream, CodeGenTypeEnum.MULTI_FILE, appId);
            }
            default -> throw new BusinessException(ErrorCode.SYSTEM_ERROR, "不支持的类型");
        };
    }

}


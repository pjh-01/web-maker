package com.pjh.webmaker.core.handler;


import com.pjh.webmaker.model.entity.User;
import com.pjh.webmaker.model.enums.CodeGenTypeEnum;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

/**
 * 流式回复执行器，总入口
 */
@Slf4j
@Component
public class StreamHandlerExecutor {

    @Resource
    private SimpleTextStreamHandler simpleTextStreamHandler;

    @Resource
    private JsonMessageStreamHandler jsonMessageStreamHandler;

    public Flux<String> execute(Flux<String> originalFlux, Long appId, User loginUser, CodeGenTypeEnum codeGenTypeEnum) {
        return switch (codeGenTypeEnum) {
            case HTML, MULTI_FILE -> simpleTextStreamHandler.handle(originalFlux, appId, loginUser);
            case VUE_PROJECT -> jsonMessageStreamHandler.handle(originalFlux, appId, loginUser);
        };
    }
}

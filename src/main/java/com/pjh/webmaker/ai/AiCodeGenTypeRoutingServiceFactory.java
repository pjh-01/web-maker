package com.pjh.webmaker.ai;

import com.pjh.webmaker.util.SpringContextUtil;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiCodeGenTypeRoutingServiceFactory {

//    //多例模式需要注释原来的单例注入
//    @Resource
//    private ChatModel chatModel;

    /**
     * 多例模式的 AiCodeGenTypeRoutingService，每次注入都会创建新的实例，适用于需要独立状态的场景
     * @return
     */
    public AiCodeGenTypeRoutingService createAiCodeGenTypeEnumService() {
        ChatModel chatModel = SpringContextUtil.getBean("routingChatModelPrototype", ChatModel.class);
        return AiServices.builder(AiCodeGenTypeRoutingService.class)
                .chatModel(chatModel)
                .build();
    }

    /**
     * 默认提供一个Bean方法，供单例模式使用，如果需要多例模式，可以直接调用 aiCodeGenTypeEnumService() 方法获取新的实例
     * @return
     */
    @Bean
    public AiCodeGenTypeRoutingService aiCodeGenTypeRoutingService() {
        return createAiCodeGenTypeEnumService();
    }
}

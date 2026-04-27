package com.pjh.webmaker.config;

import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;

@Configuration
@ConfigurationProperties(prefix = "langchain4j.open-ai.streaming-chat-model")
@Data
public class StreamingChatModelConfig {

    private String baseUrl;

    private String apiKey;

    private String modelName;

    private Integer maxTokens;

    private Double temperature;

    private boolean logRequests;

    private boolean logResponses;

    /**
     * @Scope("prototype") 代表每次调用 streamingChatModelPrototype 方法都会创建一个新的 StreamingChatModel 实例。
     * 即对应多例模式，因为当用户并发请求AI时，由于本来的model是通过spring默认的单例模式注入的，就会导致后一个用户必须等待前一个用户AI回复完成后才能进行AI回复
     * 而使用多例模式后，每个用户请求都会创建一个新的 StreamingChatModel 实例，这样就可以实现并发处理多个用户的AI请求，提升系统的响应能力和用户体验。
     * @return
     */
    @Bean
    @Scope("prototype")
    public StreamingChatModel streamingChatModelPrototype() {
        return OpenAiStreamingChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .modelName(modelName)
                .maxTokens(maxTokens)
                .temperature(temperature)
                .logRequests(logRequests)
                .logResponses(logResponses)
                .build();
    }
}


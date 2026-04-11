package com.pjh.webmaker.ai;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import com.pjh.webmaker.service.ChatHistoryService;
import dev.langchain4j.community.store.memory.chat.redis.RedisChatMemoryStore;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;


/**
 * 结论：
 * 你不需要显式调用 AiCodeGeneratorServiceFactory，核心原因是 Spring 框架的 IoC（控制反转）容器
 * 在启动时会自动处理这个配置类，并将其中的 @Bean 方法生成的实例纳入容器管理，
 * 最终你只需通过依赖注入（如 @Autowired/@Resource）直接使用实例即可。
 *
 * 原理：
 * 1.Spring 启动时扫描 @Configuration 注解
 * Spring 应用启动时，会扫描项目中所有带有 @Configuration 注解的类（包括你的 AiCodeGeneratorServiceFactory），并将这个类标记为「配置类」，纳入容器的管理范围。
 *
 * 2.解析配置类中的 @Bean 方法
 * Spring 会解析配置类中带有 @Bean 注解的 aiCodeGeneratorService() 方法：
 * 首先，Spring 会自动注入方法执行所需的依赖：chatModel（因为你用了 @Resource，Spring 会从容器中找到 ChatModel 类型的实例并注入）；
 * 然后，执行 AiServices.create(AiCodeGeneratorService.class, chatModel) 生成 AiCodeGeneratorService 的实现类实例；
 * 最后，将这个实例以方法名 aiCodeGeneratorService 为「Bean 名称」，注册到 Spring 容器中（默认单例）。
 *
 * 3. 依赖注入使用 Bean
 * 当你在业务代码中通过 @Autowired/@Resource 注入 AiCodeGeneratorService 时：
 * Spring 会从容器中找到之前注册的 AiCodeGeneratorService 实例，自动注入到这个变量中，因此你无需手动调用 Factory 类，直接用即可。
 */
@Configuration
@Slf4j
public class AiCodeGeneratorServiceFactory {


    @Resource
    private StreamingChatModel streamingChatModel;

    @Resource
    private  RedisChatMemoryStore redisChatMemoryStore;

    @Resource
    private ChatHistoryService chatHistoryService;

    /**
     * AI Service实例缓存
     */
    private final Cache<Long,AiCodeGeneratorService> serviceCache= Caffeine.newBuilder()
            .maximumSize(1000)
            .expireAfterWrite(Duration.ofHours(2))
            .build();

    /**
     * 先拿 appId 去缓存里找
     * 如果找到了，直接返回缓存中的 AiCodeGeneratorService
     * 如果没找到，就调用 createAiCodeGeneratorService(appId) 创建一个
     * 创建完后放进缓存
     * 然后返回这个新对象
     * @param appId
     * @return
     */
    public AiCodeGeneratorService getAiServicesByAppId(Long appId) {
        return serviceCache.get(appId,this::createAiCodeGeneratorService);
    }

    /**
     * 为了兼容原来的单例模式，仍然默认提供一个AI Service的Bean
     * @return
     */
    @Bean
    public AiCodeGeneratorService aiCodeGeneratorService() {
        return createAiCodeGeneratorService(1L);
    }

    /**
     * 根据 ID 创建 AiCodeGeneratorService 实例,单独管理模型记忆（全量记忆保存在mysql，运行时再拉到redis）
     *
     * 其实langchain4j已经有chatMemoryStore功能了，也是基于redis管理记忆，但这样的话随着redis的key过期，或者电脑重启，redis都将丢失记忆，
     * 所以选择手动管理 AiCodeGeneratorService 实例的方式，全量记忆保存在mysql，运行时再拉到redis的方式来管理记忆，这样就算重启了也不会丢失记忆了
     * @param appId
     * @return AiCodeGeneratorService
     */
    public AiCodeGeneratorService createAiCodeGeneratorService(Long appId) {
        log.info("Creating new AiCodeGeneratorService instance for appId: {}", appId);
        // 根据appId区分的独立记忆
        MessageWindowChatMemory memory= MessageWindowChatMemory
                .builder()
                .id(appId)
                .chatMemoryStore(redisChatMemoryStore)
                .maxMessages(20)
                .build();
        // 初始化时从mysql加载记忆到redis，作为上下文

        chatHistoryService.loadChatHistoryToMemory(appId, memory, 20);
        // AiServices 是 Spring AI/LangChain4j 的工具类，核心作用是根据自定义接口 + AI 模型，自动生成接口实现类，简化 AI 能力集成
        return AiServices.builder(AiCodeGeneratorService.class)
                .streamingChatModel(streamingChatModel)
                .chatMemory(memory)// 每个对话记忆窗口最多保留 20 条消息
                .build();
    }
}


package com.pjh.webmaker.ai;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import cn.hutool.core.io.resource.ResourceUtil;
import com.pjh.webmaker.ai.guardrail.PromptSafetyInputGuardrail;
import com.pjh.webmaker.ai.tools.*;
import com.pjh.webmaker.model.enums.CodeGenTypeEnum;
import com.pjh.webmaker.service.ChatHistoryService;
import com.pjh.webmaker.util.SpringContextUtil;
import dev.langchain4j.community.store.memory.chat.redis.RedisChatMemoryStore;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.time.Duration;
import java.util.stream.Collectors;


/**
 * 结论：
 * 你不需要显式调用 AiCodeGeneratorServiceFactory，核心原因是 Spring 框架的 IoC（控制反转）容器
 * 在启动时会自动处理这个配置类，并将其中的 @Bean 方法生成的实例纳入容器管理，
 * 最终你只需通过依赖注入（如 @Autowired/@Resource）直接使用实例即可。
 * <p>
 * 原理：
 * 1.Spring 启动时扫描 @Configuration 注解
 * Spring 应用启动时，会扫描项目中所有带有 @Configuration 注解的类（包括你的 AiCodeGeneratorServiceFactory），并将这个类标记为「配置类」，纳入容器的管理范围。
 * <p>
 * 2.解析配置类中的 @Bean 方法
 * Spring 会解析配置类中带有 @Bean 注解的 aiCodeGeneratorService() 方法：
 * 首先，Spring 会自动注入方法执行所需的依赖：chatModel（因为你用了 @Resource，Spring 会从容器中找到 ChatModel 类型的实例并注入）；
 * 然后，执行 AiServices.create(AiCodeGeneratorService.class, chatModel) 生成 AiCodeGeneratorService 的实现类实例；
 * 最后，将这个实例以方法名 aiCodeGeneratorService 为「Bean 名称」，注册到 Spring 容器中（默认单例）。
 * <p>
 * 3. 依赖注入使用 Bean
 * 当你在业务代码中通过 @Autowired/@Resource 注入 AiCodeGeneratorService 时：
 * Spring 会从容器中找到之前注册的 AiCodeGeneratorService 实例，自动注入到这个变量中，因此你无需手动调用 Factory 类，直接用即可。
 */
@Configuration
@Slf4j
public class AiCodeGeneratorServiceFactory {

    private static final String HTML_SYSTEM_PROMPT_PATH = "prompt/codegen-html-system-prompt.txt";

    private static final String MULTI_FILE_SYSTEM_PROMPT_PATH = "prompt/codegen-multi-file-system-prompt.txt";

    private static final String VUE_PROJECT_SYSTEM_PROMPT_PATH = "prompt/codegen-vue-project-system-prompt.txt";

    private static final String IMAGE_COLLECTION_SYSTEM_PROMPT_PATH = "prompt/image-collection-system-prompt.txt";

//    // 因为我要使用多例模式，所以需要注释这段单例模式注入代码。为什么不删了呢？舍不得下面的经验
//
//
//    // langchain4j在AutoConfig.class中为流式模型配置的Bean名称叫openAiStreamingChatModel
//    // 原本是@Resource
//    //    private StreamingChatModel streamingChatModel;
//    // 而@Resource优先按名字匹配，如果依然叫streamingChatModel的话，由于有多个StreamingChatModel类，spring会匹配不上名字，无法注入Bean报错
//    // 原来只有一个时，为什么名字写错也行呢？
//    // 1.Spring 先按名字找 streamingChatModel
//    // 2.没找到同名 Bean
//    // 3.再按类型找 StreamingChatModel
//    // 4.当时容器里 只有一个 StreamingChatModel 类型 Bean,所以它就把那个唯一候选者注入进来了
//    //------------------------------------------------------------------------------------------
//    // 由于src/main/java引入了dev.langchain4j，openAiStreamingChatModel会有多个定义，devtool会不知道注入哪个导致springboot启动失败（即使两个类同名）
//    @Resource
//    private StreamingChatModel openAiStreamingChatModel;
//
//    @Resource
//    private StreamingChatModel reasoningStreamingChatModel;

    @Resource
    private RedisChatMemoryStore redisChatMemoryStore;

    @Resource
    private ChatHistoryService chatHistoryService;

    @Resource
    private ToolManager toolManager;

    /**
     * AI Service实例缓存
     */
    private final Cache<String, AiCodeGeneratorService> serviceCache = Caffeine.newBuilder()
            .maximumSize(1000)
            .expireAfterWrite(Duration.ofHours(2))
            .removalListener((key, value, cause) -> {
                log.debug("AI Service has been removed，remove key:{},remove reason:{}", key, cause);
            })
            .build();

    /**
     * 兼容老逻辑，当时还没有vue模式，AI Service的创建只需要appId
     *
     * @param appId
     * @return
     */
    public AiCodeGeneratorService getAiServicesByAppId(Long appId) {
        return getAiServicesByAppId(appId, CodeGenTypeEnum.HTML);
    }


    /**
     * 先拿 cacheKey 去缓存里找
     * 1.如果找到了，直接返回缓存中的 AiCodeGeneratorService
     * 2.如果没找到，就调用 createAiCodeGeneratorService(appId,codeGenTypeEnum) 创建一个
     * 创建完后放进缓存
     * 然后返回这个新对象
     * 这里的 key-> 只是占位，表示“缓存系统会把 key 传给我”,叫什么都无所谓，只是因为 get 的第二个参数要求你传进去的是一个函数，函数就必须有形参，哪怕你不用它，也得写一个。
     *
     * @param appId
     * @param codeGenTypeEnum
     * @return
     */
    public AiCodeGeneratorService getAiServicesByAppId(Long appId, CodeGenTypeEnum codeGenTypeEnum) {
        String cacheKey = appId + "_" + codeGenTypeEnum.getValue();
        return serviceCache.get(cacheKey, key -> createAiCodeGeneratorService(appId, codeGenTypeEnum));
    }

    /**
     * 为了兼容原来的单例模式，仍然默认提供一个AI Service的Bean
     *
     * @return
     */
    @Bean
    public AiCodeGeneratorService aiCodeGeneratorService() {
        return createAiCodeGeneratorService(1L, CodeGenTypeEnum.HTML);
    }

    /**
     * 根据 ID 创建 AiCodeGeneratorService 实例,单独管理模型记忆（全量记忆保存在mysql，运行时再拉到redis）
     * <p>
     * 其实langchain4j已经有chatMemoryStore功能了，也是基于redis管理记忆，但这样的话随着redis的key过期，或者电脑重启，redis都将丢失记忆，
     * 所以选择手动管理 AiCodeGeneratorService 实例的方式，全量记忆保存在mysql，运行时再拉到redis的方式来管理记忆，这样就算重启了也不会丢失记忆了
     *
     * @param appId
     * @return AiCodeGeneratorService
     */
    public AiCodeGeneratorService createAiCodeGeneratorService(Long appId, CodeGenTypeEnum codeGenTypeEnum) {
        log.info("Creating new AiCodeGeneratorService instance for appId: {}", appId);
        String systemPrompt = buildSystemPrompt(codeGenTypeEnum);
        // 根据appId区分的独立记忆
        MessageWindowChatMemory memory = MessageWindowChatMemory
                .builder()
                .id(appId)
                .chatMemoryStore(redisChatMemoryStore)
                .maxMessages(200) // 不调大一点的话，在vue_project模式下会重复生成已有的文件，本质是AI忘记了之前的对话了，所以调大到200条，基本上就不会忘了
                .build();
        // 初始化时从mysql加载记忆到redis，作为上下文
        chatHistoryService.loadChatHistoryToMemory(appId, memory, 200);
        // AiServices 是 Spring AI/LangChain4j 的工具类，核心作用是根据自定义接口 + AI 模型，自动生成接口实现类，简化 AI 能力集成
        return switch (codeGenTypeEnum) {
            case HTML, MULTI_FILE -> {
                // 使用spring的多例模式解决AI回复的并发问题——普通流式模型
                StreamingChatModel streamingChatModel = SpringContextUtil.getBean("streamingChatModelPrototype", StreamingChatModel.class);
                yield AiServices.builder(AiCodeGeneratorService.class)
                        .streamingChatModel(streamingChatModel)
                        .systemMessageProvider(memoryId -> systemPrompt)
                        .chatMemory(memory)// 每个对话记忆窗口最多保留 xx 条消息,接口不指定memoryId，使用chatMemory方法即可
                        .inputGuardrails(new PromptSafetyInputGuardrail()) // 添加输入安全防护，保护AI不被恶意输入攻击
                        .build();
            }
            case VUE_PROJECT -> {
                // 使用spring的多例模式解决AI回复的并发问题
                StreamingChatModel reasoningStreamingChatModel = SpringContextUtil.getBean("reasoningStreamingChatModelPrototype", StreamingChatModel.class);
                yield AiServices.builder(AiCodeGeneratorService.class)
                        .streamingChatModel(reasoningStreamingChatModel)
                        .systemMessageProvider(memoryId -> systemPrompt)
                        .chatMemoryProvider(memoryId -> memory) // 每个对话记忆窗口最多保留 xx 条消息，接口使用memoryId注解，工厂类就必须要提供memoryProvider了，否则会报错：No MemoryProvider found for memoryId: 1，所以这里使用chatMemory方法提供记忆
                        .tools(toolManager.getAllTools()) //赋予LLM工具调用能力,tools参数要求接收数组，而不是list集合
                        // hallucinatedToolNameStrategy全名“幻觉工具名称策略”，配置了找不到工具的情况，可以告诉LLM找不到工具，让框架帮忙解决LLM的幻觉
                        .hallucinatedToolNameStrategy(toolExecutionRequest -> ToolExecutionResultMessage.from(
                                toolExecutionRequest, "Error : there is no tools called" + toolExecutionRequest.name()
                        ))
                        .inputGuardrails(new PromptSafetyInputGuardrail()) // 添加输入安全防护，保护AI不被恶意输入攻击
                        .build();
            }
        };
    }

    /**
     * 根据代码生成模式拼接系统提示词。
     * 网站生成类提示词统一追加图片收集提示词，保证所有生成模式都有图片搜索能力。
     *
     * @param codeGenTypeEnum 代码生成模式
     * @return 拼接后的系统提示词
     */
    private String buildSystemPrompt(CodeGenTypeEnum codeGenTypeEnum) {
        String codeGenPromptPath = switch (codeGenTypeEnum) {
            case HTML -> HTML_SYSTEM_PROMPT_PATH;
            case MULTI_FILE -> MULTI_FILE_SYSTEM_PROMPT_PATH;
            case VUE_PROJECT -> VUE_PROJECT_SYSTEM_PROMPT_PATH;
        };
        return concatPrompts(codeGenPromptPath, IMAGE_COLLECTION_SYSTEM_PROMPT_PATH);
    }

    /**
     * 按顺序读取并拼接 classpath 下的提示词文件。
     *
     * @param promptPaths 提示词文件路径
     * @return 拼接后的提示词
     */
    private String concatPrompts(String... promptPaths) {
        return Arrays.stream(promptPaths)
                .map(ResourceUtil::readUtf8Str)
                .collect(Collectors.joining("\n\n---\n\n"));
    }
}


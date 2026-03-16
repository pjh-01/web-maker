package com.pjh.webmaker.ai;

import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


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
public class AiCodeGeneratorServiceFactory {


    @Resource
    private StreamingChatModel streamingChatModel;

    @Bean
    public AiCodeGeneratorService aiCodeGeneratorService() {
//        AiServices 是 Spring AI/LangChain4j 的工具类，核心作用是根据自定义接口 + AI 模型，自动生成接口实现类，简化 AI 能力集成
        return AiServices.builder(AiCodeGeneratorService.class)
                .streamingChatModel(streamingChatModel)
                .build();
    }
}


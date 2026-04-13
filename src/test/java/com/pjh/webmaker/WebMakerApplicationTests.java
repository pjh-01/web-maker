package com.pjh.webmaker;

import com.pjh.webmaker.ai.*;

import com.pjh.webmaker.core.AiCodeGeneratorFacade;
import com.pjh.webmaker.model.enums.CodeGenTypeEnum;
import com.pjh.webmaker.util.WebScreenshotUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import reactor.core.publisher.Flux;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@Slf4j
@SpringBootTest
class WebMakerApplicationTests {

    @Resource
    private AiCodeGeneratorFacade aiCodeGeneratorFacade;


    @Resource
    private AiCodeGeneratorService aiCodeGeneratorService;

    @Resource
    private AiCodeGeneratorServiceFactory aiCodeGeneratorServiceFactory;

    @Resource
    private AiCodeGenTypeRoutingService aiCodeGenTypeRoutingService;


    @Test
    void htmlStream() {
        Flux<String> flux = aiCodeGeneratorFacade.generateAndSaveCodeStream("生成一个留言板", CodeGenTypeEnum.HTML, 1L);
        String result = flux.collectList()
                .map(list -> String.join("", list))
                .block();

        System.out.println(result);
    }

    @Test
    void multihtmlStream() {
        Flux<String> flux = aiCodeGeneratorFacade.generateAndSaveCodeStream("生成一个留言板", CodeGenTypeEnum.MULTI_FILE, 1L);
        String result = flux.collectList()
                .map(list -> String.join("", list))
                .block();

        System.out.println(result);
    }


    @Test
    void generateAndSaveCodeStream() {
        Flux<String> codeStream = aiCodeGeneratorFacade.generateAndSaveCodeStream("任务记录网站", CodeGenTypeEnum.MULTI_FILE, 1L);
        // 阻塞等待所有数据收集完成
        List<String> result = codeStream.collectList().block();
        // 验证结果
        Assertions.assertNotNull(result);
        String completeContent = String.join("", result);
        Assertions.assertNotNull(completeContent);
    }

    @Test
    void memoryTest() {
        AiCodeGeneratorService services1 = aiCodeGeneratorServiceFactory.getAiServicesByAppId(1L);
        Flux<String> flux = services1.generateHtmlCodeStream("生成记事本，代码不超过10行");
        String result = flux.collectList()
                .map(list -> String.join("", list))
                .block();

        System.out.println(result);
        Flux<String> flux1 = services1.generateHtmlCodeStream("不要生成代码，直接回答我你刚刚生成了什么东西？");
        String result1 = flux1.collectList()
                .map(list -> String.join("", list))
                .block();

        System.out.println(result1);
        AiCodeGeneratorService services2 = aiCodeGeneratorServiceFactory.getAiServicesByAppId(2L);
        Flux<String> flux2 = services2.generateHtmlCodeStream("生成时钟，代码不超过10行");
        String result2 = flux2.collectList()
                .map(list -> String.join("", list))
                .block();

        System.out.println(result2);
        Assertions.assertNotNull(result);
        Flux<String> flux3 = services2.generateHtmlCodeStream("不要生成代码，直接回答我你刚刚生成了什么东西？");
        String result3 = flux3.collectList()
                .map(list -> String.join("", list))
                .block();

        System.out.println(result3);


    }

    @Test
    void VueTest(){
        Flux<String> flux = aiCodeGeneratorFacade.generateAndSaveCodeStream("生成一个时钟", CodeGenTypeEnum.VUE_PROJECT, 1L);
        String result = flux.collectList()
                .map(list -> String.join("", list))
                .block();
        System.out.println(result);
    }

    @Test
    void ScreenshotTest(){
        WebScreenshotUtils.saveWebPageScreenshot("https://www.bilibili.com/");
    }

    @Test
    public void testRouteCodeGenType() {
        String userPrompt = "做一个简单的个人介绍页面";
        CodeGenTypeEnum result = aiCodeGenTypeRoutingService.selectCodeGenTypeEnum(userPrompt);
        log.info("用户需求: {} -> {}", userPrompt, result.getValue());
        userPrompt = "做一个公司官网，需要首页、关于我们、联系我们三个页面";
        result = aiCodeGenTypeRoutingService.selectCodeGenTypeEnum(userPrompt);
        log.info("用户需求: {} -> {}", userPrompt, result.getValue());
        userPrompt = "做一个电商管理系统，包含用户管理、商品管理、订单管理，需要路由和状态管理";
        result = aiCodeGenTypeRoutingService.selectCodeGenTypeEnum(userPrompt);
        log.info("用户需求: {} -> {}", userPrompt, result.getValue());
    }


}

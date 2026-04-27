package com.pjh.webmaker;

import com.pjh.webmaker.ai.*;

import com.pjh.webmaker.ai.tools.ImageSearchTool;
import com.pjh.webmaker.ai.tools.MermaidDiagramTool;
import com.pjh.webmaker.ai.tools.UndrawIllustrationTool;
import com.pjh.webmaker.common.BaseResponse;
import com.pjh.webmaker.common.ResultUtils;
import com.pjh.webmaker.core.AiCodeGeneratorFacade;
import com.pjh.webmaker.exception.BusinessException;
import com.pjh.webmaker.model.entity.ImageResource;
import com.pjh.webmaker.model.enums.CodeGenTypeEnum;
import com.pjh.webmaker.model.enums.ImageCategoryEnum;
import com.pjh.webmaker.ratelimiter.annotation.RateLimit;
import com.pjh.webmaker.ratelimiter.config.RedissonConfig;
import com.pjh.webmaker.util.WebScreenshotUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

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
    void VueTest() {
        Flux<String> flux = aiCodeGeneratorFacade.generateAndSaveCodeStream("生成一个时钟", CodeGenTypeEnum.VUE_PROJECT, 1L);
        String result = flux.collectList()
                .map(list -> String.join("", list))
                .block();
        System.out.println(result);
    }

    @Test
    void ScreenshotTest() {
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


    @Resource
    private ImageSearchTool imageSearchTool;

    @Test
    void testSearchContentImages() {
        // 测试正常搜索
        List<ImageResource> images = imageSearchTool.searchContentImages("technology");
        assertNotNull(images);
        assertFalse(images.isEmpty());
        // 验证返回的图片资源
        ImageResource firstImage = images.get(0);
        assertEquals(ImageCategoryEnum.CONTENT, firstImage.getCategory());
        assertNotNull(firstImage.getDescription());
        assertNotNull(firstImage.getUrl());
        assertTrue(firstImage.getUrl().startsWith("http"));
        System.out.println("搜索到 " + images.size() + " 张图片");
        images.forEach(image ->
                System.out.println("图片: " + image.getDescription() + " - " + image.getUrl())
        );
    }


    @Resource
    private UndrawIllustrationTool undrawIllustrationTool;

    @Test
    void testSearchIllustrations() {
        // 测试正常搜索插画
        List<ImageResource> illustrations = undrawIllustrationTool.searchIllustrations("happy");
        assertNotNull(illustrations);
        // 验证返回的插画资源
        ImageResource firstIllustration = illustrations.get(0);
        assertEquals(ImageCategoryEnum.ILLUSTRATION, firstIllustration.getCategory());
        assertNotNull(firstIllustration.getDescription());
        assertNotNull(firstIllustration.getUrl());
        assertTrue(firstIllustration.getUrl().startsWith("http"));
        System.out.println("搜索到 " + illustrations.size() + " 张插画");
        illustrations.forEach(illustration ->
                System.out.println("插画: " + illustration.getDescription() + " - " + illustration.getUrl())
        );
    }


    @Resource
    private MermaidDiagramTool mermaidDiagramTool;

    @Test
    void testGenerateMermaidDiagram() {
        // 测试生成 Mermaid 架构图
        String mermaidCode = """
                flowchart LR
                    Start([开始]) --> Input[输入数据]
                    Input --> Process[处理数据]
                    Process --> Decision{是否有效?}
                    Decision -->|是| Output[输出结果]
                    Decision -->|否| Error[错误处理]
                    Output --> End([结束])
                    Error --> End
                """;
        String description = "简单系统架构图";
        List<ImageResource> diagrams = mermaidDiagramTool.generateMermaidDiagram(mermaidCode, description);
        assertNotNull(diagrams);
        // 如果有结果，验证图表资源
        ImageResource firstDiagram = diagrams.get(0);
        assertEquals(ImageCategoryEnum.ARCHITECTURE, firstDiagram.getCategory());
        assertEquals(description, firstDiagram.getDescription());
        assertNotNull(firstDiagram.getUrl());
        System.out.println("生成了架构图: " + firstDiagram.getUrl());
    }



    @Resource
    private RateLimitTestService rateLimitTestService;

    @Test
    void testRateLimit() throws InterruptedException {
        int requestCount = 20;

        AtomicInteger successCount = new AtomicInteger();
        AtomicInteger limitedCount = new AtomicInteger();
        AtomicInteger errorCount = new AtomicInteger();

        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(requestCount);

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < requestCount; i++) {
                int index = i;

                executor.submit(() -> {
                    try {
                        startLatch.await();

                        rateLimitTestService.testRateLimit();

                        successCount.incrementAndGet();
                        System.out.println("request-" + index + " success");
                    } catch (BusinessException e) {
                        limitedCount.incrementAndGet();
                        System.out.println("request-" + index + " limited: " + e.getMessage());
                    } catch (Exception e) {
                        errorCount.incrementAndGet();
                        System.out.println("request-" + index + " error: " + e.getMessage());
                    } finally {
                        finishLatch.countDown();
                    }
                });
            }

            startLatch.countDown();
            finishLatch.await();
        }

        System.out.println("========== 测试结果 ==========");
        System.out.println("成功次数: " + successCount.get());
        System.out.println("限流次数: " + limitedCount.get());
        System.out.println("异常次数: " + errorCount.get());
    }


}

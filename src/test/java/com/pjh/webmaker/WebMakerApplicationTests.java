package com.pjh.webmaker;

import com.pjh.webmaker.ai.AiCodeGeneratorService;
import com.pjh.webmaker.ai.AiCodeGeneratorServiceFactory;
import com.pjh.webmaker.core.AiCodeGeneratorFacade;
import com.pjh.webmaker.model.enums.CodeGenTypeEnum;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class WebMakerApplicationTests {

    @Resource
    private AiCodeGeneratorService aiCodeGeneratorService;

    @Resource
    private AiCodeGeneratorFacade aiCodeGeneratorFacade;


    @Test
    void contextLoads() {
        aiCodeGeneratorService.generateHtmlCode("生成留言板网页");
    }

    @Test
    void facadeLoads() {
        aiCodeGeneratorFacade.generateAndSaveCode("生成留言板网页", CodeGenTypeEnum.HTML);
    }

    @Test
    void facade2Loads() {
        aiCodeGeneratorFacade.generateAndSaveCode("生成留言板网页", CodeGenTypeEnum.MULTI_FILE);
    }

}

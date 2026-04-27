package com.pjh.webmaker;

import dev.langchain4j.community.store.embedding.redis.spring.RedisEmbeddingStoreAutoConfiguration;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

// 不屏蔽这个class的话启动项目就会报错
@SpringBootApplication(exclude = {RedisEmbeddingStoreAutoConfiguration.class})
@EnableAspectJAutoProxy(exposeProxy = true)
// 支持spring data缓存注解
@EnableCaching
@MapperScan("com.pjh.webmaker.mapper")
public class WebMakerApplication {

    public static void main(String[] args) {
        SpringApplication.run(WebMakerApplication.class, args);
    }

}

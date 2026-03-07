package com.pjh.webmaker;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

@SpringBootApplication
@EnableAspectJAutoProxy(exposeProxy = true)
@MapperScan("com.pjh.webmaker.mapper")
public class WebMakerApplication {

    public static void main(String[] args) {
        SpringApplication.run(WebMakerApplication.class, args);
    }

}

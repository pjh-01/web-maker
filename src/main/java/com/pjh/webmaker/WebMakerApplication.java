package com.pjh.webmaker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

@SpringBootApplication
@EnableAspectJAutoProxy(exposeProxy = true)
public class WebMakerApplication {

    public static void main(String[] args) {
        SpringApplication.run(WebMakerApplication.class, args);
    }

}

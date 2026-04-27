package com.pjh.webmaker.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * @Target(ElementType.METHOD)表示 @AuthCheck 这个注解只能加在方法上。
 *
 * @Retention(RetentionPolicy.RUNTIME)表示这个注解在程序运行时仍然存在，可以通过反射读取。(即该注解生效的生命周期)
 *
 * public @interface AuthCheck表示你定义了一个新的注解，名字叫：AuthCheck
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AuthCheck {

    /**
     * 必须有某个角色
     */
    String mustRole() default "";
}


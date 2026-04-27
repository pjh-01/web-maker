package com.pjh.webmaker.ratelimiter.enums;

/**
 * 定义限流类型的枚举类
 */
public enum RateLimitType {
    
    /**
     * 接口级别限流
     */
    API,
    
    /**
     * 用户级别限流
     */
    USER,
    
    /**
     * IP级别限流
     */
    IP
}

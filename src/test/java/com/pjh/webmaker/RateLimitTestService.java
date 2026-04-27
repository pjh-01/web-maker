package com.pjh.webmaker;

import com.pjh.webmaker.ratelimiter.annotation.RateLimit;
import com.pjh.webmaker.ratelimiter.enums.RateLimitType;
import org.springframework.stereotype.Component;

@Component
public class RateLimitTestService {

    @RateLimit(key = "test_api", rate = 5, rateInterval = 1, limitType = RateLimitType.API)
    public void testRateLimit() {
        System.out.println("ok");
    }
}
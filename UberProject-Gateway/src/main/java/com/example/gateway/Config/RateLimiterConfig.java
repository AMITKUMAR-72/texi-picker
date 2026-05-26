package com.example.gateway.Config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.cloud.gateway.server.mvc.filter.ratelimit.KeyResolver;

@Configuration
public class RateLimiterConfig {

    @Bean
    public KeyResolver userKeyResolver() {
        return request -> {
            // Limit by client host IP address
            String ipAddress = request.getRemoteAddr();
            return ipAddress != null ? ipAddress : "anonymous";
        };
    }
}

package com.demo.upimesh.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class AppConfig implements WebMvcConfigurer {
    private final String operatorKey;

    public AppConfig(@Value("${upi.security.operator-key:}") String operatorKey) {
        this.operatorKey = operatorKey;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new OperatorApiKeyInterceptor(operatorKey))
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/server-key", "/api/bridge/ingest");
    }
}

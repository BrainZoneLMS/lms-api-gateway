package com.lms.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
public class CorsConfig {

    @Bean
    public CorsWebFilter corsWebFilter() {
        CorsConfiguration corsConfig = new CorsConfiguration();
        
        // 1. Cho phép các Origins hợp lệ của Hệ sinh thái LMS
        corsConfig.setAllowedOrigins(List.of(
            "http://localhost:3000",
            "http://localhost:5173",
            "http://localhost:80",
            "http://localhost",
            "https://lms.edu.vn"
        ));
        
        // 2. Chấp thuận toàn bộ các HTTP Methods chuẩn RESTful
        corsConfig.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS", "HEAD"));
        
        // 3. Cho phép các Headers tiêu chuẩn và nghiệp vụ LMS
        corsConfig.setAllowedHeaders(Arrays.asList(
            "Authorization",
            "Content-Type",
            "X-Requested-With",
            "Accept",
            "Origin",
            "Access-Control-Request-Method",
            "Access-Control-Request-Headers",
            "Idempotency-Key",
            "X-Device-Id",
            "X-User-Id",
            "X-User-Roles"
        ));
        
        // 4. Phơi bày các Headers phản hồi cho Frontend
        corsConfig.setExposedHeaders(Arrays.asList(
            "Authorization",
            "Content-Disposition",
            "X-Total-Count",
            "Idempotency-Key"
        ));
        
        // 5. Cho phép truyền nhận Cookie / JWT Token
        corsConfig.setAllowCredentials(true);
        corsConfig.setMaxAge(3600L); // 1 giờ

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", corsConfig);
        
        return new CorsWebFilter(source);
    }
}

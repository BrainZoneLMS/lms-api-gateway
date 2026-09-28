package com.lms.gateway.filter;

import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Component
public class InternalAccessBlockFilter implements WebFilter, Ordered {

    private static final String INTERNAL_PATH_PREFIX = "/internal/";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // Kiểm tra xem URI có cố ý truy cập vào phân vùng /internal/** không
        if (path.startsWith(INTERNAL_PATH_PREFIX) || path.equals("/internal")) {
            ServerHttpResponse response = exchange.getResponse();
            response.setStatusCode(HttpStatus.FORBIDDEN);
            response.getHeaders().setContentType(MediaType.valueOf("application/problem+json"));
            response.getHeaders().set(HttpHeaders.CACHE_CONTROL, "no-store");

            // Xây dựng RFC 7807 Problem Details Payload
            String problemJson = String.format("""
                {
                  "type": "https://lms.edu.vn/errors/forbidden",
                  "title": "Access Denied",
                  "status": 403,
                  "detail": "Direct access to internal inter-service endpoints via API Gateway is strictly prohibited.",
                  "instance": "%s",
                  "timestamp": "%s"
                }
                """, path, Instant.now().toString());

            byte[] bytes = problemJson.getBytes(StandardCharsets.UTF_8);
            DataBuffer buffer = response.bufferFactory().wrap(bytes);
            return response.writeWith(Mono.just(buffer));
        }

        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        // Thực thi trước toàn bộ các filters và predicates thông thường
        return Ordered.HIGHEST_PRECEDENCE;
    }
}

package com.lms.gateway.exception;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.ConnectException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeoutException;

/**
 * Chuẩn hóa lỗi kết nối/timeout tới downstream microservices thành HTTP 503 Service Unavailable
 * (RFC 7807 ProblemDetail) thay vì trả HTTP 500 Internal Server Error thô.
 */
@Component
@Order(-2)
public class GatewayGlobalExceptionHandler implements ErrorWebExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GatewayGlobalExceptionHandler.class);
    private final ObjectMapper objectMapper;

    public GatewayGlobalExceptionHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        if (exchange.getResponse().isCommitted()) {
            return Mono.error(ex);
        }

        HttpStatusCode status = resolveStatus(ex);
        String errorCode = status.value() == 503 ? "SERVICE_UNAVAILABLE"
                : status.value() == 504 ? "GATEWAY_TIMEOUT"
                : "GATEWAY_ERROR";
        String title = status.value() == 503 ? "Service Unavailable"
                : status.value() == 504 ? "Gateway Timeout"
                : "Gateway Error";
        String detail = status.value() == 503
                ? "Dịch vụ đích tạm thời không khả dụng. Vui lòng thử lại sau ít phút."
                : status.value() == 504
                ? "Dịch vụ đích phản hồi quá thời gian cho phép."
                : (ex.getMessage() != null ? ex.getMessage() : "Lỗi xử lý tại API Gateway.");

        String path = exchange.getRequest().getPath().value();
        if (status.value() == 503 || status.value() == 504) {
            log.warn("Gateway {} for {} {}: {}", status.value(), exchange.getRequest().getMethod(), path, ex.getMessage());
        } else {
            log.error("Gateway {} for {} {}", status.value(), exchange.getRequest().getMethod(), path, ex);
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", "https://brainzone.vn/errors/" + errorCode.toLowerCase());
        body.put("title", title);
        body.put("status", status.value());
        body.put("error", title);
        body.put("errorCode", errorCode);
        body.put("detail", detail);
        body.put("path", path);
        body.put("timestamp", Instant.now().toString());
        body.put("requestId", exchange.getRequest().getId());

        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);

        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(body);
        } catch (JsonProcessingException e) {
            bytes = ("{\"status\":" + status.value() + ",\"error\":\"" + title + "\"}").getBytes(StandardCharsets.UTF_8);
        }

        DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(bytes);
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }

    private HttpStatusCode resolveStatus(Throwable ex) {
        if (ex instanceof ResponseStatusException rse) {
            return rse.getStatusCode();
        }
        Throwable cursor = ex;
        while (cursor != null) {
            String className = cursor.getClass().getName();
            if (cursor instanceof ConnectException
                    || cursor instanceof UnknownHostException
                    || className.contains("AnnotatedConnectException")
                    || className.contains("NotFoundException")) {
                return HttpStatus.SERVICE_UNAVAILABLE;
            }
            if (cursor instanceof TimeoutException
                    || className.contains("ReadTimeoutException")
                    || className.contains("ConnectTimeoutException")) {
                return HttpStatus.GATEWAY_TIMEOUT;
            }
            cursor = cursor.getCause();
        }
        return HttpStatus.INTERNAL_SERVER_ERROR;
    }
}

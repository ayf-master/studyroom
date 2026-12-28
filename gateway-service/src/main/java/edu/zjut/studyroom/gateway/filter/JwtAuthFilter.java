package edu.zjut.studyroom.gateway.filter;

import edu.zjut.studyroom.common.jwt.JwtUtil;
import io.jsonwebtoken.Claims;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

@Component
public class JwtAuthFilter implements GlobalFilter, Ordered {

    private final JwtUtil jwtUtil;

    public JwtAuthFilter(@Value("${jwt.secret}") String secret,
                         @Value("${jwt.expire-seconds:86400}") long expireSeconds) {
        this.jwtUtil = new JwtUtil(secret, expireSeconds);
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        String method = exchange.getRequest().getMethod().name();

        if ("OPTIONS".equalsIgnoreCase(method)) {
            return chain.filter(exchange);
        }

        if (path.contains("/internal/") || path.endsWith("/internal")) {
            return error(exchange, HttpStatus.FORBIDDEN, 403, "内部接口不允许经网关访问");
        }

        if (isPublicPath(method, path)) {
            return chain.filter(exchange);
        }

        String auth = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (auth == null || !auth.startsWith("Bearer ")) {
            return unauthorized(exchange, "缺少 Authorization");
        }

        try {
            Claims claims = jwtUtil.parse(auth.substring(7));
            String userId = claims.getSubject();
            String role = claims.get("role", String.class);
            if (userId == null || userId.isBlank() || role == null || role.isBlank()) {
                return error(exchange, HttpStatus.UNAUTHORIZED, 401, "token 缺少用户信息");
            }

            ServerHttpRequest request = exchange.getRequest().mutate()
                    .headers(headers -> {
                        headers.remove("X-User-Id");
                        headers.remove("X-User-Role");
                        headers.set("X-User-Id", userId);
                        headers.set("X-User-Role", role);
                    })
                    .build();
            return chain.filter(exchange.mutate().request(request).build());
        } catch (Exception e) {
            return unauthorized(exchange, "token 无效或过期");
        }
    }

    private boolean isPublicPath(String method, String path) {
        if (path.startsWith("/api/user/auth/")) {
            return true;
        }
        return "GET".equalsIgnoreCase(method)
                && (path.endsWith("/health") || path.startsWith("/actuator/health"));
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String msg) {
        return error(exchange, HttpStatus.UNAUTHORIZED, 401, msg);
    }

    private Mono<Void> error(ServerWebExchange exchange,
                             HttpStatus status,
                             int code,
                             String msg) {
        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"code\":" + code + ",\"message\":\"" + msg + "\",\"data\":null}";
        DataBuffer buffer = exchange.getResponse().bufferFactory()
                .wrap(body.getBytes(StandardCharsets.UTF_8));
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -100;
    }
}

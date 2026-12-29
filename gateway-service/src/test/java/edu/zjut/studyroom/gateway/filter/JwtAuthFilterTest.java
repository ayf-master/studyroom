package edu.zjut.studyroom.gateway.filter;

import edu.zjut.studyroom.common.jwt.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAuthFilterTest {
    private static final String SECRET = "studyroom-secret-key-please-change-32bytes";

    private JwtAuthFilter filter;
    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        filter = new JwtAuthFilter(SECRET, 3600);
        jwtUtil = new JwtUtil(SECRET, 3600);
    }

    @Test
    void rejectsMissingToken() {
        MockServerWebExchange exchange = exchange(
                MockServerHttpRequest.post("/api/reservation/seat").build());
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();

        filter.filter(exchange, capture(forwarded)).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(forwarded.get()).isNull();
    }

    @Test
    void validTokenReplacesSpoofedTrustHeadersWithClaims() {
        String token = jwtUtil.generate(7L, "STUDENT");
        MockServerHttpRequest request = MockServerHttpRequest.post("/api/reservation/seat")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .header("X-User-Id", "999")
                .header("X-User-Role", "ADMIN")
                .build();
        MockServerWebExchange exchange = exchange(request);
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();

        filter.filter(exchange, capture(forwarded)).block();

        assertThat(forwarded.get()).isNotNull();
        HttpHeaders headers = forwarded.get().getRequest().getHeaders();
        assertThat(headers.get("X-User-Id")).containsExactly("7");
        assertThat(headers.get("X-User-Role")).containsExactly("STUDENT");
    }

    @Test
    void publicHealthCheckPassesWithoutToken() {
        MockServerWebExchange exchange = exchange(
                MockServerHttpRequest.get("/api/reservation/health").build());
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();

        filter.filter(exchange, capture(forwarded)).block();

        assertThat(forwarded.get()).isNotNull();
        assertThat(exchange.getResponse().getStatusCode()).isNull();
    }

    @Test
    void internalEndpointIsBlockedEvenWithValidToken() {
        String token = jwtUtil.generate(1L, "ADMIN");
        MockServerWebExchange exchange = exchange(
                MockServerHttpRequest.get("/api/credit/internal/credit/ban/check")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .build());
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();

        filter.filter(exchange, capture(forwarded)).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(forwarded.get()).isNull();
    }

    @Test
    void invalidTokenIsRejected() {
        MockServerWebExchange exchange = exchange(
                MockServerHttpRequest.post("/api/reservation/seat")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt")
                        .build());
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();

        filter.filter(exchange, capture(forwarded)).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(forwarded.get()).isNull();
    }

    private MockServerWebExchange exchange(MockServerHttpRequest request) {
        return MockServerWebExchange.from(request);
    }

    private GatewayFilterChain capture(AtomicReference<ServerWebExchange> forwarded) {
        return exchange -> {
            forwarded.set(exchange);
            return Mono.empty();
        };
    }
}

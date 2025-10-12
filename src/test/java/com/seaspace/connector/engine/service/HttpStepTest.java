package com.seaspace.connector.engine.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.seaspace.connector.engine.model.HeaderItem;
import com.seaspace.connector.engine.model.Operation;
import com.seaspace.connector.engine.model.RequestConfig;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.codec.HttpMessageWriter;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.mock.http.client.reactive.MockClientHttpRequest;
import org.springframework.web.reactive.function.BodyInserter;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class HttpStepTest {

    @Test
    void shouldReuseAuthContextInsideOperationPlaceholders() {
        var captured = new CapturedRequest();

        ExchangeFunction exchangeFunction = request -> {
            captured.request = request;
            captured.body = extractBody(request);
            return Mono.just(ClientResponse.create(HttpStatus.OK)
                    .header("Content-Type", "application/json")
                    .body("{\"status\":\"ok\"}")
                    .build());
        };

        WebClient client =
                WebClient.builder().exchangeFunction(exchangeFunction).build();
        HttpStep step = new HttpStep(client);

        Operation op = new Operation();
        RequestConfig config = new RequestConfig();
        config.setMethod(HttpMethod.POST);
        config.setUrl("/oauth_token");

        HeaderItem headerItem = new HeaderItem();
        headerItem.setName("X-Client-Id");
        headerItem.setValue("{{ auth.request.body.client_id }}");
        config.setHeaders(List.of(headerItem));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("grant_type", "client_credentials");
        body.put("client_secret", "{{ auth.request.body.client_secret }}");
        config.setBody(body);

        config.setQuery(Map.of("redirect", "{{ input.redirect }}"));
        op.setRequest(config);

        Map<String, Object> context = new LinkedHashMap<>();
        context.put("input", Map.of("redirect", "https://callback.test"));
        context.put(
                "auth",
                Map.of(
                        "request",
                                Map.of(
                                        "body",
                                        Map.of(
                                                "client_id", "29",
                                                "client_secret", "CuBFGlv2DGUrAJr+rTAcKMcwv9Se0lK4fBxxvM0pusU3D")),
                        "response", Map.of("access_token", "token-xyz")));

        StepVerifier.create(step.call(op, "https://bandcamp.com", "token-xyz", context))
                .expectNext("{\"status\":\"ok\"}")
                .verifyComplete();

        assertThat(captured.request).isNotNull();
        assertThat(captured.request.url())
                .isEqualTo(URI.create("https://bandcamp.com/oauth_token?redirect=https://callback.test"));
        assertThat(captured.request.headers().getFirst("X-Client-Id")).isEqualTo("29");
        assertThat(captured.request.headers().getFirst("Authorization")).isEqualTo("Bearer token-xyz");
        assertThat(captured.body).contains("client_credentials");
        assertThat(captured.body).contains("CuBFGlv2DGUrAJr+rTAcKMcwv9Se0lK4fBxxvM0pusU3D");
    }

    @Test
    void shouldResolveAuthResponsePlaceholders() {
        var capture = new CapturedRequest();

        ExchangeFunction exchangeFunction = request -> {
            capture.request = request;
            return Mono.just(ClientResponse.create(HttpStatus.OK)
                    .header("Content-Type", "application/json")
                    .body("{\"status\":\"ok\"}")
                    .build());
        };

        WebClient client =
                WebClient.builder().exchangeFunction(exchangeFunction).build();
        HttpStep step = new HttpStep(client);

        Operation op = new Operation();
        RequestConfig config = new RequestConfig();
        config.setMethod(HttpMethod.GET);
        config.setUrl("/auth/profile");
        HeaderItem headerItem = new HeaderItem();
        headerItem.setName("X-Token");
        headerItem.setValue("{{ auth.response.access_token }}");
        config.setHeaders(List.of(headerItem));
        op.setRequest(config);

        Map<String, Object> context = Map.of("auth", Map.of("response", Map.of("access_token", "jwt-123")));

        StepVerifier.create(step.call(op, "https://api.escuelajs.co/api/v1", "jwt-123", context))
                .expectNext("{\"status\":\"ok\"}")
                .verifyComplete();

        assertThat(capture.request.headers().getFirst("X-Token")).isEqualTo("jwt-123");
    }

    @Test
    void shouldRespectCustomAuthorizationHeader() {
        var capture = new CapturedRequest();

        ExchangeFunction exchangeFunction = request -> {
            capture.request = request;
            return Mono.just(ClientResponse.create(HttpStatus.OK)
                    .header("Content-Type", "application/json")
                    .body("{}")
                    .build());
        };

        WebClient client =
                WebClient.builder().exchangeFunction(exchangeFunction).build();
        HttpStep step = new HttpStep(client);

        Operation op = new Operation();
        RequestConfig config = new RequestConfig();
        config.setMethod(HttpMethod.GET);
        config.setUrl("/score/bet/v1");

        HeaderItem authorization = new HeaderItem();
        authorization.setName("Authorization");
        authorization.setValue("Token {{ auth.token }}");
        config.setHeaders(List.of(authorization));
        op.setRequest(config);

        Map<String, Object> context = Map.of("auth", Map.of("token", "abc-123"));

        StepVerifier.create(step.call(op, "https://platform.datarisk.io/api", "abc-123", context))
                .expectNext("{}")
                .verifyComplete();

        assertThat(capture.request.headers().get("Authorization")).containsExactly("Token abc-123");
    }

    private String extractBody(ClientRequest request) {
        try {
            MockClientHttpRequest mock = new MockClientHttpRequest(request.method(), request.url());
            BodyInserter.Context context = new BodyInserter.Context() {
                @Override
                public List<HttpMessageWriter<?>> messageWriters() {
                    return ExchangeStrategies.withDefaults().messageWriters();
                }

                @Override
                public Optional<ServerHttpRequest> serverRequest() {
                    return Optional.empty();
                }

                @Override
                public Map<String, Object> hints() {
                    return Map.of();
                }
            };

            if (request.body() != null) {
                request.body().insert(mock, context).block();
                return mock.getBodyAsString().block();
            }
            return "";
        } catch (Exception e) {
            // Handle gracefully if body extraction fails
            return "";
        }
    }

    private static class CapturedRequest {
        private ClientRequest request;
        private String body;
    }
}

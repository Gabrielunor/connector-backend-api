package com.seaspace.connector.engine.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.seaspace.connector.engine.model.AuthConfig;
import com.seaspace.connector.engine.model.ConnectorConfig;
import com.seaspace.connector.engine.model.HeaderItem;
import com.seaspace.connector.engine.model.RequestConfig;
import com.seaspace.connector.engine.model.ResponseMapping;
import com.seaspace.connector.engine.model.RuntimeConfig;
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

class AuthStepTest {

    @Test
    void shouldSkipAuthenticationWhenAuthBlockIsEmpty() {
        ExchangeFunction failingExchange =
                request -> Mono.error(new AssertionError("Auth endpoint must not be called"));
        WebClient client = WebClient.builder().exchangeFunction(failingExchange).build();

        ConnectorConfig config = new ConnectorConfig();
        config.setRuntime(new RuntimeConfig());
        config.setAuth(new AuthConfig());

        AuthStep step = new AuthStep(client);

        StepVerifier.create(step.authenticate(config, Map.of()))
                .assertNext(result -> {
                    assertThat(result.token()).isEmpty();
                    assertThat(result.context()).isEmpty();
                })
                .verifyComplete();
    }

    @Test
    void shouldAuthenticateUsingCustomCallAndExposeContext() {
        var capture = new CapturedRequest();

        ExchangeFunction exchange = request -> {
            capture.request = request;
            capture.body = extractBody(request);

            if (request.url().toString().endsWith("/auth/login")) {
                return Mono.just(ClientResponse.create(HttpStatus.OK)
                        .header("Content-Type", "application/json")
                        .body("{\"access_token\":\"jwt-123\",\"expires_in\":3600}")
                        .build());
            }

            return Mono.error(new AssertionError("Unexpected call"));
        };

        WebClient client = WebClient.builder().exchangeFunction(exchange).build();
        AuthStep step = new AuthStep(client);

        ConnectorConfig config = new ConnectorConfig();
        RuntimeConfig runtime = new RuntimeConfig();
        runtime.setBaseUrl("https://api.escuelajs.co/api/v1");
        config.setRuntime(runtime);

        AuthConfig auth = new AuthConfig();
        auth.setType("custom-call");

        RequestConfig request = new RequestConfig();
        request.setMethod(HttpMethod.POST);
        request.setUrl("/auth/login");
        HeaderItem header = new HeaderItem();
        header.setName("Content-Type");
        header.setValue("application/json");
        request.setHeaders(List.of(header));
        request.setBody(Map.of("email", "john@mail.com", "password", "changeme"));
        auth.setRequest(request);

        ResponseMapping response = new ResponseMapping();
        response.setToken("$.access_token");
        auth.setResponse(response);

        config.setAuth(auth);

        StepVerifier.create(step.authenticate(config, Map.of()))
                .assertNext(result -> {
                    assertThat(result.token()).isEqualTo("jwt-123");
                    assertThat(result.context()).containsKey("request");
                    assertThat(result.context()).containsKey("response");
                    Map<String, Object> requestCtx =
                            (Map<String, Object>) result.context().get("request");
                    assertThat(requestCtx.get("url")).isEqualTo("/auth/login");
                    assertThat(((Map<?, ?>) requestCtx.get("body")).get("email"))
                            .isEqualTo("john@mail.com");

                    Map<String, Object> responseCtx =
                            (Map<String, Object>) result.context().get("response");
                    assertThat(responseCtx.get("access_token")).isEqualTo("jwt-123");
                })
                .verifyComplete();

        assertThat(capture.request.method()).isEqualTo(HttpMethod.POST);
        assertThat(capture.request.url().toString()).isEqualTo("https://api.escuelajs.co/api/v1/auth/login");
        assertThat(capture.request.headers().getFirst("Content-Type")).isEqualTo("application/json");
        assertThat(capture.body).contains("john@mail.com");
        assertThat(capture.body).contains("changeme");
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

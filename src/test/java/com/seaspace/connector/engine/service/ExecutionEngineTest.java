package com.seaspace.connector.engine.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.seaspace.connector.engine.model.ConnectorConfig;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.Test;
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

class ExecutionEngineTest {

    @Test
    void shouldAuthenticateAndReuseTokenDuringOperationCall() {
        AtomicReference<String> lastAuthorizationHeader = new AtomicReference<>();

        ExchangeFunction exchange = request -> {
            if (request.url().toString().endsWith("/auth/login")) {
                return Mono.just(ClientResponse.create(HttpStatus.OK)
                        .header("Content-Type", "application/json")
                        .body("{\"access_token\":\"jwt-abc\"}")
                        .build());
            }

            lastAuthorizationHeader.set(request.headers().getFirst("Authorization"));
            return Mono.just(ClientResponse.create(HttpStatus.OK)
                    .header("Content-Type", "application/json")
                    .body("{\"email\":\"john@mail.com\",\"name\":\"John\"}")
                    .build());
        };

        WebClient client = WebClient.builder().exchangeFunction(exchange).build();
        ExecutionEngine engine = new ExecutionEngine(client);

        ConnectorConfig config = loadConnectorConfig("/fixtures/auth-login-config.json");

        StepVerifier.create(engine.execute(config, "get", Map.of(), Map.of()))
                .assertNext(result -> {
                    assertThat(result).isInstanceOf(Map.class);
                    @SuppressWarnings("unchecked")
                    Map<String, Object> row = (Map<String, Object>) result;
                    assertThat(row.get("email")).isEqualTo("john@mail.com");
                    assertThat(row.get("name")).isEqualTo("John");
                })
                .verifyComplete();

        assertThat(lastAuthorizationHeader.get()).isEqualTo("Bearer jwt-abc");
    }

//    @Test
//    void shouldAuthenticateAndReuseCustomAuthorizationHeader() {
//        AtomicReference<String> lastAuthorizationHeader = new AtomicReference<>();
//        AtomicReference<String> capturedBody = new AtomicReference<>();
//
//        ExchangeFunction exchange = request -> {
//            if (request.url().toString().endsWith("/auth/token")) {
//                return Mono.just(ClientResponse.create(HttpStatus.OK)
//                        .header("Content-Type", "application/json")
//                        .body("{\"token\":\"token-123\",\"expiresIn\":600}")
//                        .build());
//            }
//
//            lastAuthorizationHeader.set(request.headers().getFirst("Authorization"));
//            capturedBody.set(extractBody(request));
//            return Mono.just(ClientResponse.create(HttpStatus.OK)
//                    .header("Content-Type", "application/json")
//                    .body("{\"cpf\":\"12345678900\"}")
//                    .build());
//        };
//
//        WebClient client = WebClient.builder().exchangeFunction(exchange).build();
//        ExecutionEngine engine = new ExecutionEngine(client);
//
//        ConnectorConfig config = loadConnectorConfig("/fixtures/datarisk-config.json");
//
//        StepVerifier.create(engine.execute(config, "bet", Map.of("cpf", "12345678900"), Map.of()))
//                .assertNext(result -> {
//                    assertThat(result).isInstanceOf(Map.class);
//                    @SuppressWarnings("unchecked")
//                    Map<String, Object> row = (Map<String, Object>) result;
//                    assertThat(row.get("cpf")).isEqualTo("12345678900");
//                })
//                .verifyComplete();
//
//        assertThat(lastAuthorizationHeader.get()).isEqualTo("token-123");
//        assertThat(capturedBody.get()).contains("12345678900");
//    }

    @Test
    void shouldResolveInputPlaceholdersFromRequestBody() {
        AtomicReference<String> capturedBody = new AtomicReference<>();

        ExchangeFunction exchange = request -> {
            capturedBody.set(extractBody(request));
            return Mono.just(ClientResponse.create(HttpStatus.OK)
                    .header("Content-Type", "application/json")
                    .body("{\"cpf\":\"65432109876\"}")
                    .build());
        };

        WebClient client = WebClient.builder().exchangeFunction(exchange).build();
        ExecutionEngine engine = new ExecutionEngine(client);

        ConnectorConfig config = loadConnectorConfig("/fixtures/simple-config.json");

        StepVerifier.create(engine.execute(config, "bet", Map.of(), Map.of("cpf", "65432109876")))
                .assertNext(result -> {
                    assertThat(result).isInstanceOf(Map.class);
                    @SuppressWarnings("unchecked")
                    Map<String, Object> row = (Map<String, Object>) result;
                    assertThat(row.get("cpf")).isEqualTo("65432109876");
                })
                .verifyComplete();

        assertThat(capturedBody.get()).contains("65432109876");
    }

    @Test
    void shouldReturnSingleObjectWhenResponsePayloadIsJsonObject() throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            server.enqueue(new MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setBody("{\"id\":42,\"status\":\"ok\"}"));

            WebClient client = WebClient.builder().build();
            ExecutionEngine engine = new ExecutionEngine(client);

            ConnectorConfig config = loadConnectorConfig("/fixtures/health-check-config.json");
            config.getRuntime().setBaseUrl(removeTrailingSlash(server.url("/").toString()));

            StepVerifier.create(engine.execute(config, "health", Map.of(), Map.of()))
                    .assertNext(result -> {
                        assertThat(result).isInstanceOf(Map.class);
                        @SuppressWarnings("unchecked")
                        Map<String, Object> payload = (Map<String, Object>) result;
                        assertThat(payload).containsEntry("identifier", 42).containsEntry("status", "ok");
                    })
                    .verifyComplete();

            assertThat(server.getRequestCount()).isEqualTo(1);
        }
    }

    @Test
    void shouldReturnListWhenResponsePayloadIsArray() throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            server.enqueue(new MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setBody("[{\"id\":1},{\"id\":2}]"));

            WebClient client = WebClient.builder().build();
            ExecutionEngine engine = new ExecutionEngine(client);

            ConnectorConfig config = loadConnectorConfig("/fixtures/list-fetch-config.json");
            config.getRuntime().setBaseUrl(removeTrailingSlash(server.url("/").toString()));

            StepVerifier.create(engine.execute(config, "fetch", Map.of(), Map.of()))
                    .assertNext(result -> {
                        assertThat(result).isInstanceOf(List.class);
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> rows = (List<Map<String, Object>>) result;
                        assertThat(rows).hasSize(2);
                        assertThat(rows.get(0)).containsEntry("identifier", 1);
                        assertThat(rows.get(1)).containsEntry("identifier", 2);
                    })
                    .verifyComplete();

            assertThat(server.getRequestCount()).isEqualTo(1);
        }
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
            return "";
        }
    }

    private String removeTrailingSlash(String baseUrl) {
        if (baseUrl.endsWith("/")) {
            return baseUrl.substring(0, baseUrl.length() - 1);
        }
        return baseUrl;
    }

    private ConnectorConfig loadConnectorConfig(String resourcePath) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            InputStream inputStream = getClass().getResourceAsStream(resourcePath);
            if (inputStream == null) {
                throw new RuntimeException("Resource not found: " + resourcePath);
            }
            return mapper.readValue(inputStream, ConnectorConfig.class);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load connector config from " + resourcePath, e);
        }
    }
}

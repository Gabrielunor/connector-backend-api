package com.seaspace.connector.engine.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.seaspace.connector.engine.model.AuthConfig;
import com.seaspace.connector.engine.model.ConnectorConfig;
import com.seaspace.connector.engine.model.HeaderItem;
import com.seaspace.connector.engine.model.Operation;
import com.seaspace.connector.engine.model.RequestConfig;
import com.seaspace.connector.engine.model.ResponseMapping;
import com.seaspace.connector.engine.model.RuntimeConfig;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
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

        ConnectorConfig config = new ConnectorConfig();
        RuntimeConfig runtime = new RuntimeConfig();
        runtime.setBaseUrl("https://api.escuelajs.co/api/v1");
        config.setRuntime(runtime);

        AuthConfig auth = new AuthConfig();
        auth.setType("custom-call");
        RequestConfig authRequest = new RequestConfig();
        authRequest.setMethod(HttpMethod.POST);
        authRequest.setUrl("/auth/login");
        HeaderItem header = new HeaderItem();
        header.setName("Content-Type");
        header.setValue("application/json");
        authRequest.setHeaders(List.of(header));
        authRequest.setBody(Map.of("email", "john@mail.com", "password", "changeme"));
        auth.setRequest(authRequest);
        ResponseMapping authResponse = new ResponseMapping();
        authResponse.setToken("$.access_token");
        auth.setResponse(authResponse);
        config.setAuth(auth);

        Operation operation = new Operation();
        operation.setId("get");
        RequestConfig opRequest = new RequestConfig();
        opRequest.setMethod(HttpMethod.GET);
        opRequest.setUrl("/auth/profile");
        HeaderItem xToken = new HeaderItem();
        xToken.setName("X-Reuse-Token");
        xToken.setValue("{{ auth.token }}");
        opRequest.setHeaders(List.of(xToken));
        operation.setRequest(opRequest);
        ResponseMapping opResponse = new ResponseMapping();
        opResponse.setMap(Map.of(
                "email", "$.email",
                "name", "$.name"));
        operation.setResponse(opResponse);
        config.setOperations(List.of(operation));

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

    @Test
    void shouldAuthenticateAndReuseCustomAuthorizationHeader() {
        AtomicReference<String> lastAuthorizationHeader = new AtomicReference<>();
        AtomicReference<String> capturedBody = new AtomicReference<>();

        ExchangeFunction exchange = request -> {
            if (request.url().toString().endsWith("/auth/token")) {
                return Mono.just(ClientResponse.create(HttpStatus.OK)
                        .header("Content-Type", "application/json")
                        .body("{\"token\":\"token-123\",\"expiresIn\":600}")
                        .build());
            }

            lastAuthorizationHeader.set(request.headers().getFirst("Authorization"));
            capturedBody.set(extractBody(request));
            return Mono.just(ClientResponse.create(HttpStatus.OK)
                    .header("Content-Type", "application/json")
                    .body("{\"cpf\":\"12345678900\"}")
                    .build());
        };

        WebClient client = WebClient.builder().exchangeFunction(exchange).build();
        ExecutionEngine engine = new ExecutionEngine(client);

        ConnectorConfig config = new ConnectorConfig();
        RuntimeConfig runtime = new RuntimeConfig();
        runtime.setBaseUrl("https://platform.datarisk.io/api");
        config.setRuntime(runtime);

        AuthConfig auth = new AuthConfig();
        auth.setType("custom-call");
        RequestConfig authRequest = new RequestConfig();
        authRequest.setMethod(HttpMethod.POST);
        authRequest.setUrl("/auth/token");
        HeaderItem accept = new HeaderItem();
        accept.setName("accept");
        accept.setValue("application/json");
        HeaderItem contentType = new HeaderItem();
        contentType.setName("content-type");
        contentType.setValue("application/json");
        authRequest.setHeaders(List.of(accept, contentType));
        authRequest.setBody(Map.of(
                "clientId", "duRO4FL7qQ1sb0EDOuSS2YilAGiLJMK4",
                "clientSecret", "m8d32EnpDd9U_k-hUneUfHkFHUpNem1-8Oh-Mqeh5fmrdVydPhB8gcWpUunVym7E"));
        auth.setRequest(authRequest);
        ResponseMapping authResponse = new ResponseMapping();
        authResponse.setToken("$.token");
        auth.setResponse(authResponse);
        config.setAuth(auth);

        Operation operation = new Operation();
        operation.setId("bet");
        RequestConfig opRequest = new RequestConfig();
        opRequest.setMethod(HttpMethod.POST);
        opRequest.setUrl("/score/bet/v1");
        HeaderItem opAccept = new HeaderItem();
        opAccept.setName("accept");
        opAccept.setValue("application/json");
        HeaderItem opContentType = new HeaderItem();
        opContentType.setName("content-type");
        opContentType.setValue("application/json");
        HeaderItem authorization = new HeaderItem();
        authorization.setName("Authorization");
        authorization.setValue("{{ auth.token }}");
        opRequest.setHeaders(List.of(opAccept, opContentType, authorization));
        opRequest.setBody(Map.of("cpf", "{{ input.cpf }}"));
        operation.setRequest(opRequest);
        ResponseMapping opResponse = new ResponseMapping();
        opResponse.setMap(Map.of("cpf", "$.cpf"));
        operation.setResponse(opResponse);
        config.setOperations(List.of(operation));

    StepVerifier.create(engine.execute(config, "bet", Map.of("cpf", "12345678900"), Map.of()))
        .assertNext(result -> {
            assertThat(result).isInstanceOf(Map.class);
            @SuppressWarnings("unchecked")
            Map<String, Object> row = (Map<String, Object>) result;
            assertThat(row.get("cpf")).isEqualTo("12345678900");
        })
                .verifyComplete();

        assertThat(lastAuthorizationHeader.get()).isEqualTo("token-123");
        assertThat(capturedBody.get()).contains("12345678900");
    }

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

        ConnectorConfig config = new ConnectorConfig();
        RuntimeConfig runtime = new RuntimeConfig();
        runtime.setBaseUrl("https://platform.datarisk.io/api");
        config.setRuntime(runtime);

        Operation operation = new Operation();
        operation.setId("bet");
        RequestConfig request = new RequestConfig();
        request.setMethod(HttpMethod.POST);
        request.setUrl("/score/bet/v1");
        request.setBody(Map.of("cpf", "{{ input.cpf }}"));
        operation.setRequest(request);
        ResponseMapping responseMapping = new ResponseMapping();
        responseMapping.setMap(Map.of("cpf", "$.cpf"));
        operation.setResponse(responseMapping);
        config.setOperations(List.of(operation));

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

    private String extractBody(ClientRequest request) {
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
        request.body().insert(mock, context);
        return mock.getBodyAsString().blockOptional().orElse("");
    }
}

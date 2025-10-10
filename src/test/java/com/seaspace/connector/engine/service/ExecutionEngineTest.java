package com.seaspace.connector.engine.service;

import com.seaspace.connector.engine.model.AuthConfig;
import com.seaspace.connector.engine.model.ConnectorConfig;
import com.seaspace.connector.engine.model.HeaderItem;
import com.seaspace.connector.engine.model.Operation;
import com.seaspace.connector.engine.model.RequestConfig;
import com.seaspace.connector.engine.model.ResponseMapping;
import com.seaspace.connector.engine.model.RuntimeConfig;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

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
                "name", "$.name"
        ));
        operation.setResponse(opResponse);
        config.setOperations(List.of(operation));

        StepVerifier.create(engine.execute(config, "get", Map.of(), Map.of()))
                .assertNext(row -> {
                    assertThat(row.get("email")).isEqualTo("john@mail.com");
                    assertThat(row.get("name")).isEqualTo("John");
                })
                .verifyComplete();

        assertThat(lastAuthorizationHeader.get()).isEqualTo("Bearer jwt-abc");
    }
}

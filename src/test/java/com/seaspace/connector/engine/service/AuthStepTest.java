package com.seaspace.connector.engine.service;

import com.seaspace.connector.engine.model.AuthConfig;
import com.seaspace.connector.engine.model.ConnectorConfig;
import com.seaspace.connector.engine.model.RuntimeConfig;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class AuthStepTest {

    @Test
    void shouldSkipAuthenticationWhenAuthBlockIsEmpty() {
        ExchangeFunction failingExchange = request -> Mono.error(new AssertionError("Auth endpoint must not be called"));
        WebClient client = WebClient.builder().exchangeFunction(failingExchange).build();

        ConnectorConfig config = new ConnectorConfig();
        config.setRuntime(new RuntimeConfig());
        config.setAuth(new AuthConfig());

        AuthStep step = new AuthStep(client);

        StepVerifier.create(step.authenticate(config))
                .expectNext("")
                .verifyComplete();
    }
}

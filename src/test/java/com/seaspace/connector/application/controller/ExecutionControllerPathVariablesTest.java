package com.seaspace.connector.application.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.seaspace.connector.engine.model.ConnectorConfig;
import com.seaspace.connector.engine.service.ConnectorRegistry;
import com.seaspace.connector.engine.service.ExecutionEngine;
import java.io.IOException;
import java.io.InputStream;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.client.WebClient;

class ExecutionControllerPathVariablesTest {

    @Test
    void shouldHandlePathVariablesInGetRequest() throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            server.enqueue(new MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setBody("{\"name\":{\"common\":\"Brazil\"},\"capital\":[\"Brasília\"]}"));

            WebClient client = WebClient.builder().build();
            ExecutionEngine engine = new ExecutionEngine(client);
            ConnectorRegistry registry = new InMemoryConnectorRegistry();

            ConnectorConfig config = loadConnectorConfig("/fixtures/path-variables-config.json");
            config.getRuntime().setBaseUrl(removeTrailingSlash(server.url("/").toString()));
            registry.register(config);

            ExecutionController controller = new ExecutionController(registry, engine);
            WebTestClient webTestClient = WebTestClient.bindToController(controller).build();

            webTestClient.get()
                    .uri("/execute/path-variables-example/getUserById/brazil")
                    .exchange()
                    .expectStatus().isOk()
                    .expectHeader().contentType("application/json");

            assertThat(server.getRequestCount()).isEqualTo(1);
            assertThat(server.takeRequest().getPath()).isEqualTo("/users/brazil");
        }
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

    private String removeTrailingSlash(String baseUrl) {
        if (baseUrl.endsWith("/")) {
            return baseUrl.substring(0, baseUrl.length() - 1);
        }
        return baseUrl;
    }

    private static class InMemoryConnectorRegistry implements ConnectorRegistry {
        private final java.util.Map<String, ConnectorConfig> configs = new java.util.concurrent.ConcurrentHashMap<>();

        @Override
        public void register(ConnectorConfig config) {
            configs.put(config.getId(), config);
        }

        @Override
        public ConnectorConfig get(String id) {
            return configs.get(id);
        }

        @Override
        public boolean contains(String id) {
            return configs.containsKey(id);
        }

        @Override
        public boolean remove(String id) {
            return configs.remove(id) != null;
        }
    }
}
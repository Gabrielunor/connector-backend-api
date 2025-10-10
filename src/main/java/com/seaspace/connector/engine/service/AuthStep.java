package com.seaspace.connector.engine.service;

import com.seaspace.connector.engine.model.AuthConfig;
import com.seaspace.connector.engine.model.ConnectorConfig;
import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

@Service
public class AuthStep {
    private final WebClient client;

    public AuthStep(WebClient client) {
        this.client = client;
    }

    public Mono<String> authenticate(ConnectorConfig config) {
        AuthConfig auth = config.getAuth();
        if (auth == null
                || auth.getType() == null
                || auth.getType().isBlank()
                || "none".equalsIgnoreCase(auth.getType())
                || auth.getRequest() == null) {
            return Mono.just("");
        }

        return client.post()
                .uri(config.getRuntime().getBaseUrl() + auth.getRequest().getUrl())
                .headers(h -> {
                    if (auth.getRequest().getHeaders() != null) {
                        auth.getRequest().getHeaders()
                                .forEach(hd -> h.add(hd.getName(), hd.getValue()));
                    }
                })
                .retrieve()
                .bodyToMono(String.class)
                .flatMap(resp -> extractToken(resp, auth));
    }

    private Mono<String> extractToken(String resp, AuthConfig auth) {
        try {
            if (auth.getResponse() != null && auth.getResponse().getToken() != null) {
                String token = JsonPath.read(resp, auth.getResponse().getToken());
                return Mono.justOrEmpty(token);
            }

            Object doc = Configuration.defaultConfiguration().jsonProvider().parse(resp);
            if (doc instanceof Map<?, ?> map) {
                String token = findTokenField(map);
                if (token != null) return Mono.just(token);
            }

            return Mono.error(new IllegalStateException("Token não encontrado na resposta de autenticação."));

        } catch (PathNotFoundException e) {
            return Mono.error(new IllegalStateException("Caminho do token inválido: " + auth.getResponse().getToken()));
        } catch (Exception e) {
            return Mono.error(e);
        }
    }

    @SuppressWarnings("unchecked")
    private String findTokenField(Map<?, ?> map) {
        List<String> candidates = List.of(
                "access_token", "accessToken", "token", "jwt", "bearer", "authToken"
        );

        for (Map.Entry<?, ?> entry : map.entrySet()) {
            String key = entry.getKey().toString();
            Object val = entry.getValue();

            if (candidates.contains(key) && val instanceof String s) {
                return s;
            }

            if (val instanceof Map<?, ?> nested) {
                String inner = findTokenField(nested);
                if (inner != null) return inner;
            }
        }
        return null;
    }
}
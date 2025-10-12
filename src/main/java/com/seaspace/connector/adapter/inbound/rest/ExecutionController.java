package com.seaspace.connector.adapter.inbound.rest;

import com.seaspace.connector.application.service.ConnectorExecutionService;
import com.seaspace.connector.application.service.ConnectorQueryService;
import com.seaspace.connector.domain.model.ConnectorConfig;
import com.seaspace.connector.infrastructure.config.ConnectorProperties;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/execute")
@RequiredArgsConstructor
@Slf4j
public class ExecutionController {

    private final ConnectorQueryService queryService;
    private final ConnectorExecutionService executionService;
    private final ConnectorProperties properties;

    @GetMapping("/{connectorId}/{operationId}")
    public Mono<Object> executeGet(
            @PathVariable String connectorId,
            @PathVariable String operationId,
            @RequestParam Map<String, String> queryParams) {

        log.debug("Executing GET for connector={} operation={} with query={}", connectorId, operationId, queryParams);
        ConnectorConfig config = loadConnector(connectorId);
        return executionService.execute(config, operationId, queryParams, null);
    }

    @GetMapping("/{connectorId}/{operationId}/**")
    public Mono<Object> executeGetWithPathVars(
            @PathVariable String connectorId,
            @PathVariable String operationId,
            @RequestParam Map<String, String> queryParams,
            HttpServletRequest request) {

        ConnectorConfig config = loadConnector(connectorId);
        Map<String, String> pathVars = extractPathVariables(request, connectorId, operationId);
        log.debug("Extracted path variables={} for connector={} operation={}", pathVars, connectorId, operationId);

        Map<String, String> allParams = new LinkedHashMap<>(queryParams);
        allParams.putAll(pathVars);
        return executionService.execute(config, operationId, allParams, null);
    }

    @PostMapping("/{connectorId}/{operationId}")
    public Mono<Object> executePost(
            @PathVariable String connectorId,
            @PathVariable String operationId,
            @RequestParam Map<String, String> queryParams,
            @RequestBody Map<String, Object> body) {

        ConnectorConfig config = loadConnector(connectorId);
        log.debug("Executing POST for connector={} operation={} with query={} bodyKeys={}",
                connectorId, operationId, queryParams, body.keySet());
        return executionService.execute(config, operationId, queryParams, body);
    }

    @PostMapping("/{connectorId}/{operationId}/**")
    public Mono<Object> executePostWithPathVars(
            @PathVariable String connectorId,
            @PathVariable String operationId,
            @RequestParam Map<String, String> queryParams,
            @RequestBody(required = false) Map<String, Object> body,
            HttpServletRequest request) {

        ConnectorConfig config = loadConnector(connectorId);
        Map<String, String> pathVars = extractPathVariables(request, connectorId, operationId);
        Map<String, Object> allParams = new LinkedHashMap<>();
        if (body != null) {
            allParams.putAll(body);
        }
        pathVars.forEach(allParams::put);
        log.debug("POST with path variables for connector={} operation={} pathVars={} bodyKeys={}",
                connectorId,
                operationId,
                pathVars,
                allParams.keySet());
        return executionService.execute(config, operationId, queryParams, allParams);
    }

    private ConnectorConfig loadConnector(String connectorId) {
        ConnectorConfig config = queryService.findActive(connectorId);
        if (config == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Connector not found: " + connectorId);
        }
        return config;
    }

    /**
     * Extracts wildcard path variables by trimming the configured base path and splitting the remainder.
     */
    private Map<String, String> extractPathVariables(
            HttpServletRequest request, String connectorId, String operationId) {
        String fullPath = request.getRequestURI();
        String basePath = buildBasePath(request, connectorId, operationId);
        Map<String, String> pathVars = new LinkedHashMap<>();

        if (!fullPath.startsWith(basePath)) {
            log.debug("Request path {} does not start with {}", fullPath, basePath);
            return pathVars;
        }

        String pathPart = fullPath.substring(basePath.length());
        String[] segments = pathPart.split("/");
        String prefix = properties.getExecution().getPathVariablePrefix();
        int index = 0;
        for (String segment : segments) {
            if (!segment.isBlank()) {
                pathVars.put(prefix + index, segment);
                index++;
            }
        }
        return pathVars;
    }

    private String buildBasePath(HttpServletRequest request, String connectorId, String operationId) {
        String configuredBase = properties.getExecution().getBasePath();
        if (!configuredBase.startsWith("/")) {
            configuredBase = "/" + configuredBase;
        }
        String contextPath = request.getContextPath() != null ? request.getContextPath() : "";
        if (!configuredBase.endsWith("/")) {
            configuredBase = configuredBase + "/";
        }
        return contextPath + configuredBase + connectorId + "/" + operationId + "/";
    }
}

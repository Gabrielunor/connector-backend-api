package com.seaspace.connector.application.controller;

import com.seaspace.connector.engine.model.ConnectorConfig;
import com.seaspace.connector.engine.service.ConnectorRegistry;
import com.seaspace.connector.engine.service.ExecutionEngine;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/execute")
public class ExecutionController {
    private static final Logger log = LoggerFactory.getLogger(ExecutionController.class);
    private final ConnectorRegistry registry;
    private final ExecutionEngine executor;

    public ExecutionController(ConnectorRegistry registry, ExecutionEngine executor) {
        this.registry = registry;
        this.executor = executor;
    }

    @GetMapping("/{connectorId}/{operationId}")
    public Mono<Object> executeGet(
            @PathVariable String connectorId,
            @PathVariable String operationId,
            @RequestParam Map<String, String> queryParams) {

        log.debug("Regular GET endpoint called: /execute/{}/{} with queryParams: {}", connectorId, operationId, queryParams);

        ConnectorConfig config = registry.get(connectorId);
        if (config == null) {
            return Mono.error(new RuntimeException("Connector not found: " + connectorId));
        }

        return executor.execute(config, operationId, queryParams, null);
    }

    @GetMapping("/{connectorId}/{operationId}/**")
    public Mono<Object> executeGetWithPathVars(
            @PathVariable String connectorId,
            @PathVariable String operationId,
            @RequestParam Map<String, String> queryParams,
            HttpServletRequest request) {

        ConnectorConfig config = registry.get(connectorId);
        if (config == null) {
            return Mono.error(new RuntimeException("Connector not found: " + connectorId));
        }

        Map<String, String> pathVars = extractPathVariables(request, connectorId, operationId);
        log.debug("Extracted path variables: {}", pathVars);
        Map<String, String> allParams = new java.util.LinkedHashMap<>(queryParams);
        allParams.putAll(pathVars);
        log.debug("All parameters (query + path): {}", allParams);

        return executor.execute(config, operationId, allParams, null);
    }

    @PostMapping("/{connectorId}/{operationId}")
    public Mono<Object> executePost(
            @PathVariable String connectorId,
            @PathVariable String operationId,
            @RequestParam Map<String, String> queryParams,
            @RequestBody Map<String, Object> body) {

        ConnectorConfig config = registry.get(connectorId);
        if (config == null) {
            return Mono.error(new RuntimeException("Connector not found: " + connectorId));
        }

        return executor.execute(config, operationId, queryParams, body);
    }

    @PostMapping("/{connectorId}/{operationId}/**")
    public Mono<Object> executePostWithPathVars(
            @PathVariable String connectorId,
            @PathVariable String operationId,
            @RequestParam Map<String, String> queryParams,
            @RequestBody(required = false) Map<String, Object> body,
            HttpServletRequest request) {

        ConnectorConfig config = registry.get(connectorId);
        if (config == null) {
            return Mono.error(new RuntimeException("Connector not found: " + connectorId));
        }

        Map<String, String> pathVars = extractPathVariables(request, connectorId, operationId);
        log.debug("Extracted path variables: {}", pathVars);
        Map<String, Object> allParams = new java.util.LinkedHashMap<>();
        if (body != null) {
            allParams.putAll(body);
        }
        pathVars.forEach(allParams::put);
        log.debug("All parameters (body + path): {}", allParams);

        return executor.execute(config, operationId, queryParams, allParams);
    }

    private Map<String, String> extractPathVariables(HttpServletRequest request, String connectorId, String operationId) {
        String fullPath = request.getRequestURI();
        String basePath = "/execute/" + connectorId + "/" + operationId + "/";
        
        log.debug("Extracting path variables from fullPath: {} with basePath: {}", fullPath, basePath);
        
        Map<String, String> pathVars = new java.util.LinkedHashMap<>();
        
        if (fullPath.startsWith(basePath)) {
            String pathPart = fullPath.substring(basePath.length());
            log.debug("Path part to extract: '{}'", pathPart);
            String[] segments = pathPart.split("/");
            
            for (int i = 0; i < segments.length; i++) {
                if (!segments[i].isEmpty()) {
                    // Use simple generic naming: pathVar0, pathVar1, etc.
                    String varName = "pathVar" + i;
                    pathVars.put(varName, segments[i]);
                    log.debug("Added path variable: {} = {}", varName, segments[i]);
                }
            }
        } else {
            log.debug("Full path '{}' does not start with base path '{}'", fullPath, basePath);
        }
        
        log.debug("Final extracted path variables: {}", pathVars);
        return pathVars;
    }
}

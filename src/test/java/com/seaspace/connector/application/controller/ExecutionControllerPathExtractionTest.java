package com.seaspace.connector.application.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import com.seaspace.connector.adapter.inbound.rest.ExecutionController;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class ExecutionControllerPathExtractionTest {

    @Test
    void shouldExtractPathVariablesCorrectly() {
        ExecutionController controller = new ExecutionController(null, null);
        
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/execute/countries/name/brasil");
        
        // Use reflection to call private method for testing
        Map<String, String> pathVars = extractPathVariables(controller, request, "countries", "name");
        
        assertThat(pathVars).containsEntry("id", "brasil");
        assertThat(pathVars).containsEntry("name", "brasil");
        assertThat(pathVars).containsEntry("pathVar0", "brasil");
    }
    
    @SuppressWarnings("unchecked")
    private Map<String, String> extractPathVariables(ExecutionController controller, MockHttpServletRequest request, String connectorId, String operationId) {
        try {
            var method = ExecutionController.class.getDeclaredMethod("extractPathVariables", 
                jakarta.servlet.http.HttpServletRequest.class, String.class, String.class);
            method.setAccessible(true);
            return (Map<String, String>) method.invoke(controller, request, connectorId, operationId);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
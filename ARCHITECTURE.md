# Architecture Documentation

Deep dive into the architecture and design of the API Connector Engine.

## Table of Contents

- [Overview](#overview)
- [Core Components](#core-components)
- [Execution Flow](#execution-flow)
- [Data Models](#data-models)
- [Template System](#template-system)
- [Response Mapping System](#response-mapping-system)
- [Design Patterns](#design-patterns)
- [Technology Choices](#technology-choices)

---

## Overview

The API Connector Engine is built on Spring Boot 3 with a reactive architecture using Spring WebFlux. It follows a modular design with clear separation of concerns.

### Key Architectural Principles

1. **Declarative Configuration**: API integrations are defined using JSON configurations
2. **Reactive Programming**: Non-blocking I/O for high concurrency
3. **Template-based**: Dynamic value injection using `{{ }}` syntax
4. **Extensible**: Easy to add new auth types, mapping strategies, etc.
5. **Stateless**: Operations are stateless (except in-memory connector registry)

---

## Core Components

### 1. Application Layer

**Package:** `com.seaspace.connector.application.controller`

#### ConnectorController
- **Responsibility**: Manages connector lifecycle (register, retrieve)
- **Endpoints**:
  - `POST /connectors` - Register a new connector
  - `GET /connectors/{id}` - Retrieve a connector by ID

#### ExecutionController
- **Responsibility**: Executes operations defined in connectors
- **Endpoints**:
  - `GET /execute/{connectorId}/{operationId}` - Execute with query params
  - `POST /execute/{connectorId}/{operationId}` - Execute with body

**Design Note:** Controllers are thin and delegate to services.

### 2. Engine Layer

**Package:** `com.seaspace.connector.engine`

#### Models (`engine.model`)

Core data structures representing connector configurations:

- **ConnectorConfig**: Top-level configuration
- **RuntimeConfig**: Base URL, default headers, policies
- **AuthConfig**: Authentication configuration
- **Operation**: Individual API operation
- **RequestConfig**: HTTP request details
- **ResponseMapping**: Response extraction and mapping rules
- **PaginationConfig**: Pagination strategy
- **ErrorPolicy**: Error handling rules

#### Services (`engine.service`)

Business logic for connector execution:

- **ConnectorRegistry**: In-memory storage for registered connectors
- **ExecutionEngine**: Orchestrates the entire execution flow
- **AuthStep**: Handles authentication
- **HttpStep**: Executes HTTP requests
- **AuthResult**: Immutable record holding auth results

#### Utilities (`engine.util`)

Helper classes for common operations:

- **TemplateUtil**: Resolves `{{ variable }}` placeholders
- **JsonPathUtil**: Extracts and maps JSON responses using JsonPath

### 3. Configuration Layer

**Package:** `com.seaspace.connector.engine.config`

#### WebClientConfig
- Configures the reactive `WebClient` bean
- Sets up connection pooling, timeouts, etc.

---

## Execution Flow

### High-Level Flow

```
Client Request → ExecutionController → ExecutionEngine → AuthStep → HttpStep → Response Mapping → Client Response
```

### Detailed Flow

1. **Request Reception**
   ```
   Client → ExecutionController.executeGet/executePost()
   ├─ Extract connectorId and operationId from path
   ├─ Extract query params and/or body
   └─ Lookup connector in ConnectorRegistry
   ```

2. **Context Building**
   ```
   ExecutionEngine.buildTemplateContext()
   ├─ Create input context from query params
   ├─ Merge body fields into input context
   └─ Return context map: { input: {...}, <body fields> }
   ```

3. **Authentication Phase**
   ```
   AuthStep.authenticate()
   ├─ Check if auth is required
   ├─ If yes:
   │  ├─ Resolve templates in auth request (URL, headers, body)
   │  ├─ Execute auth HTTP call
   │  ├─ Extract token using JsonPath
   │  └─ Build auth context with token and response data
   └─ Return AuthResult(token, authContext)
   ```

4. **Operation Execution**
   ```
   HttpStep.call()
   ├─ Merge auth context into operation context
   ├─ Resolve templates in operation request
   ├─ Add Authorization header (if token exists and not explicit)
   ├─ Execute HTTP call to external API
   └─ Return raw response as String
   ```

5. **Response Mapping**
   ```
   JsonPathUtil.extractAndMap()
   ├─ Parse response JSON
   ├─ Apply extract path (if specified)
   ├─ For each extracted item:
   │  ├─ Apply field mappings using JsonPath
   │  ├─ Handle nested objects and arrays
   │  └─ Build mapped response object
   └─ Return Flux<Map<String, Object>>
   ```

6. **Response Streaming**
   ```
   Client receives:
   ├─ Single object: One JSON object
   └─ Array: Stream of JSON objects (one per line)
   ```

### Sequence Diagram

```
┌──────┐    ┌──────────────────┐    ┌─────────────────┐    ┌──────────┐    ┌──────────┐
│Client│    │ExecutionController│    │ExecutionEngine │    │ AuthStep │    │ HttpStep │
└──┬───┘    └────────┬─────────┘    └────────┬────────┘    └────┬─────┘    └────┬─────┘
   │                 │                        │                  │               │
   │ GET /execute/   │                        │                  │               │
   │ api/operation   │                        │                  │               │
   ├────────────────>│                        │                  │               │
   │                 │                        │                  │               │
   │                 │ execute(config, op,    │                  │               │
   │                 │         params, body)  │                  │               │
   │                 ├───────────────────────>│                  │               │
   │                 │                        │                  │               │
   │                 │                        │ authenticate()   │               │
   │                 │                        ├─────────────────>│               │
   │                 │                        │                  │               │
   │                 │                        │                  │ POST /auth    │
   │                 │                        │                  ├──────────────>│
   │                 │                        │                  │               │
   │                 │                        │                  │ token response│
   │                 │                        │                  │<──────────────┤
   │                 │                        │                  │               │
   │                 │                        │ AuthResult       │               │
   │                 │                        │<─────────────────┤               │
   │                 │                        │                  │               │
   │                 │                        │ call(op, token)  │               │
   │                 │                        ├─────────────────────────────────>│
   │                 │                        │                  │               │
   │                 │                        │                  │ GET /api/data │
   │                 │                        │                  │<──────────────┤
   │                 │                        │                  │               │
   │                 │                        │ response         │               │
   │                 │                        │<─────────────────────────────────┤
   │                 │                        │                  │               │
   │                 │                        │ extract & map    │               │
   │                 │                        ├──────────┐       │               │
   │                 │                        │          │       │               │
   │                 │                        │<─────────┘       │               │
   │                 │                        │                  │               │
   │                 │ Flux<Map>              │                  │               │
   │                 │<───────────────────────┤                  │               │
   │                 │                        │                  │               │
   │ JSON response   │                        │                  │               │
   │<────────────────┤                        │                  │               │
   │                 │                        │                  │               │
```

---

## Data Models

### ConnectorConfig

The root configuration object.

```java
public class ConnectorConfig {
    private String version;           // "1.0"
    private String id;                // Unique identifier
    private String name;              // Display name
    private RuntimeConfig runtime;    // Base URL and policies
    private AuthConfig auth;          // Authentication config
    private List<Operation> operations; // List of operations
}
```

### RuntimeConfig

Runtime settings for the connector.

```java
public class RuntimeConfig {
    private String baseUrl;                    // Base URL for all operations
    private List<HeaderItem> defaultHeaders;   // Headers added to all requests
    private PolicyConfig policies;             // Timeout, retry, rate limit
}
```

### AuthConfig

Authentication configuration.

```java
public class AuthConfig {
    private String type;                // Type: custom-call, basic, bearer, oauth2, none
    private RequestConfig request;      // Auth request details
    private ResponseMapping response;   // How to extract token and other fields
    private String cacheKey;            // Optional cache key for token
}
```

### Operation

Individual API operation.

```java
public class Operation {
    private String id;                      // Operation identifier
    private RequestConfig request;          // HTTP request config
    private PaginationConfig pagination;    // Pagination strategy (not yet implemented)
    private ResponseMapping response;       // Response extraction and mapping
    private ErrorPolicy errors;             // Error handling rules
}
```

### RequestConfig

HTTP request configuration.

```java
public class RequestConfig {
    private HttpMethod method;              // GET, POST, PUT, PATCH, DELETE
    private String url;                     // URL path (can contain templates)
    private List<HeaderItem> headers;       // HTTP headers
    private Map<String, Object> body;       // Request body
    private Map<String, Object> query;      // Query parameters
}
```

### ResponseMapping

Defines how to extract and map response data.

```java
public class ResponseMapping {
    private String extract;                 // JsonPath expression to extract items
    private Map<String, Object> map;        // Field mappings (outputField -> JsonPath)
    private String token;                   // JsonPath to token (for auth)
    private String expiresIn;               // JsonPath to token expiry
    private TokenPlacement tokenPlacement;  // How to place token in requests
}
```

**Key Points:**
- `extract`: Selects which part of the response to process (e.g., `$[*]` for arrays)
- `map`: Maps each field in the output to a JsonPath expression
- Nested mappings are supported for complex structures

---

## Template System

The template system allows dynamic value injection using `{{ variable }}` syntax.

### Architecture

**Class:** `TemplateUtil`

**Method:** `resolveTemplates(String text, Map<String, Object> context)`

### How It Works

1. Iterate over all context entries
2. For each entry, recursively resolve nested structures
3. Replace placeholders with actual values

**Example:**

```java
Map<String, Object> context = Map.of(
    "input", Map.of("userId", "123"),
    "auth", Map.of("token", "abc-token")
);

String template = "/users/{{ input.userId }}?token={{ auth.token }}";
String resolved = TemplateUtil.resolveTemplates(template, context);
// Result: "/users/123?token=abc-token"
```

### Supported Contexts

1. **input**: Query params + body fields
2. **auth.token**: Extracted authentication token
3. **auth.response.***: Any field from auth response
4. **auth.request.body.***: Auth request body fields
5. **secrets.***: External secrets (requires implementation)

### Recursive Resolution

The template system handles nested objects and arrays:

```java
Map<String, Object> body = Map.of(
    "user", Map.of(
        "id", "{{ input.userId }}",
        "profile", Map.of(
            "name", "{{ input.name }}"
        )
    )
);

// Resolves all nested templates
Object resolved = TemplateUtil.applyTemplates(body, context);
```

---

## Response Mapping System

The response mapping system uses JsonPath for extracting and transforming API responses.

### Architecture

**Class:** `JsonPathUtil`

**Key Methods:**
- `extractAsFlux()`: Extract without mapping
- `extractAndMap()`: Extract and apply field mappings

### Mapping Types

#### 1. Simple Extraction

Extract the entire response or a specific path:

```json
"response": {
  "extract": "$"
}
```

#### 2. Field Mapping

Map specific fields:

```json
"response": {
  "map": {
    "id": "$.userId",
    "name": "$.fullName"
  }
}
```

#### 3. Array Extraction with Mapping

Extract array items and map each:

```json
"response": {
  "extract": "$.users[*]",
  "map": {
    "id": "$.id",
    "name": "$.name"
  }
}
```

#### 4. Nested Object Mapping

```json
"response": {
  "map": {
    "userId": "$.id",
    "address": {
      "street": "$.address.street",
      "city": "$.address.city"
    }
  }
}
```

#### 5. Nested Array Mapping

```json
"response": {
  "map": {
    "title": "$.title",
    "ratings": {
      "extract": "$.ratings[*]",
      "map": {
        "source": "$.source",
        "value": "$.value"
      }
    }
  }
}
```

### Implementation Details

**Step 1: Parse JSON**
```java
Object document = JsonPath.parse(responseString);
```

**Step 2: Extract Items**
```java
Object extracted = JsonPath.read(document, extractPath);
List<Object> items = toItemList(extracted);
```

**Step 3: Apply Mapping**
```java
for (Object item : items) {
    DocumentContext ctx = toDocumentContext(item);
    Map<String, Object> mapped = new LinkedHashMap<>();
    
    for (Entry<String, Object> entry : mapping.entrySet()) {
        String targetField = entry.getKey();
        Object mappingDef = entry.getValue();
        
        Object value = resolveMappingValue(ctx, mappingDef);
        mapped.put(targetField, value);
    }
    
    emit(mapped);
}
```

**Step 4: Recursive Mapping**

For nested mappings, recursively apply the same logic:

```java
if (mappingDef instanceof Map) {
    if (contains "extract" key) {
        // Nested array mapping
        extract nested array
        apply nested mapping to each item
    } else {
        // Nested object mapping
        recursively map each field
    }
}
```

---

## Design Patterns

### 1. Strategy Pattern

Used for different authentication types, pagination strategies, and error handling.

**Example:** `AuthConfig.type` determines which auth strategy to use.

### 2. Builder Pattern

Used implicitly through Spring's reactive chains:

```java
webClient.method(GET)
    .uri(url)
    .headers(...)
    .retrieve()
    .bodyToMono(String.class);
```

### 3. Template Method Pattern

The `ExecutionEngine` defines the execution template:
1. Authenticate
2. Execute request
3. Map response

### 4. Facade Pattern

`ExecutionEngine` acts as a facade, hiding the complexity of auth, HTTP calls, and mapping.

### 5. Registry Pattern

`ConnectorRegistry` maintains a registry of all connectors.

### 6. Immutable Objects

`AuthResult` is an immutable record:

```java
public record AuthResult(String token, Map<String, Object> context) {
    public static AuthResult empty() {
        return new AuthResult(null, Map.of());
    }
}
```

---

## Technology Choices

### Spring Boot 3.5.6

**Why:**
- Mature, production-ready framework
- Excellent ecosystem and community support
- Built-in features for web, configuration, logging
- Easy to deploy and scale

### Spring WebFlux

**Why:**
- Reactive programming model for non-blocking I/O
- Better resource utilization under high load
- Built-in backpressure handling
- Natural fit for HTTP client operations

**Trade-off:** More complex than traditional servlet model

### JsonPath

**Why:**
- Industry standard for JSON querying
- Powerful expression language
- Well-documented and widely used
- Handles complex nested structures

**Alternative considered:** JMESPath

### Jackson

**Why:**
- Default JSON library in Spring
- High performance
- Flexible configuration
- Wide adoption

### Maven

**Why:**
- Standard build tool for Java
- Extensive plugin ecosystem
- Widely understood

---

## Extension Points

The architecture allows for easy extension:

### 1. Custom Auth Providers

Create new auth types by extending `AuthStep` logic.

### 2. Custom Response Mappers

Implement alternative mapping strategies (e.g., XSLT for XML).

### 3. Custom Pagination Strategies

Implement the pagination logic in `ExecutionEngine`.

### 4. Custom Error Handlers

Extend error handling logic in `HttpStep` and `AuthStep`.

### 5. Interceptors/Middleware

Add request/response interceptors using WebFlux filters.

---

## Performance Considerations

### Memory

- **Streaming responses**: Use `Flux` for streaming large result sets
- **Avoid loading entire response in memory**: Process items one at a time

### Concurrency

- **Non-blocking I/O**: WebClient handles concurrency efficiently
- **Connection pooling**: Configure WebClient with appropriate pool sizes

### Caching

- **Auth tokens**: Should be cached (not yet implemented)
- **Responses**: Idempotent operations can be cached

---

## Security Considerations

### Current State

- No authentication on engine endpoints
- No input validation
- Secrets in plaintext in configs

### Required Improvements

- Add API authentication
- Validate all inputs
- Implement secrets management
- Encrypt sensitive data
- Add rate limiting

---

This architecture documentation provides a comprehensive understanding of the system's design and implementation!
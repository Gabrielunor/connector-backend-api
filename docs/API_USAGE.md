# API Usage Guide

This guide explains how to interact with the API Connector Engine's REST endpoints.

## Table of Contents

- [Base Concepts](#base-concepts)
- [Connector Management API](#connector-management-api)
- [Execution API](#execution-api)
- [Context and Parameters](#context-and-parameters)
- [Response Format](#response-format)
- [Error Handling](#error-handling)

---

## Base Concepts

The API Connector Engine exposes two main REST endpoints:

1. **Connector Management** (`/connectors`): Register and retrieve connector configurations
2. **Operation Execution** (`/execute`): Execute operations defined in registered connectors

**Default Port:** 8080 (configurable in `application.properties`)

---

## Connector Management API

### Register a Connector

Upload a connector configuration to the engine.

**Endpoint:** `POST /connectors`

**Headers:**
```
Content-Type: application/json
```

**Body:** Complete connector configuration JSON

**Example:**

```bash
curl -X POST http://localhost:8080/connectors \
  -H "Content-Type: application/json" \
  -d '{
    "version": "1.0",
    "id": "my-api",
    "name": "My API",
    "runtime": {
      "baseUrl": "https://api.example.com"
    },
    "auth": {
      "type": "none"
    },
    "operations": [
      {
        "id": "getUsers",
        "request": {
          "method": "GET",
          "url": "/users"
        },
        "response": {
          "extract": "$[*]"
        }
      }
    ]
  }'
```

**Response:**
```
Connector my-api registered
```

**Status Codes:**
- `200 OK`: Connector successfully registered
- `400 Bad Request`: Invalid configuration format
- `500 Internal Server Error`: Server error

### Register from File

```bash
curl -X POST http://localhost:8080/connectors \
  -H "Content-Type: application/json" \
  -d @my-connector.json
```

### Retrieve a Connector

Get the configuration of a registered connector.

**Endpoint:** `GET /connectors/{id}`

**Parameters:**
- `id` (path): Connector identifier

**Example:**

```bash
curl http://localhost:8080/connectors/my-api
```

**Response:**
```json
{
  "version": "1.0",
  "id": "my-api",
  "name": "My API",
  "runtime": { ... },
  "auth": { ... },
  "operations": [ ... ]
}
```

**Status Codes:**
- `200 OK`: Connector found and returned
- `404 Not Found`: Connector doesn't exist (returns empty response)

### Update a Connector

Replace an existing connector configuration with a new version. The path id must match the configuration id. If the body omits `id`, it will be set from the path.

**Endpoint:** `PUT /connectors/{id}`

**Headers:**
```
Content-Type: application/json
```

**Parameters:**
- `id` (path): Existing connector identifier

**Body:** Complete connector configuration JSON

**Example:**

```bash
curl -X PUT http://localhost:8080/connectors/my-api \
  -H "Content-Type: application/json" \
  -d '{
    "version": "1.1",
    "id": "my-api",
    "name": "My API (updated)",
    "runtime": { "baseUrl": "https://api.example.com" },
    "auth": { "type": "none" },
    "operations": [ { "id": "getUsers", "request": { "method": "GET", "url": "/users" } } ]
  }'
```

**Responses:**
```
Connector my-api updated
```

**Status Codes:**
- `200 OK`: Connector updated
- `400 Bad Request`: Path id and body id mismatch
- `404 Not Found`: Connector does not exist

### Delete a Connector

Remove a connector configuration from the engine.

**Endpoint:** `DELETE /connectors/{id}`

**Parameters:**
- `id` (path): Connector identifier

**Example:**

```bash
curl -X DELETE http://localhost:8080/connectors/my-api
```

**Responses:**
```
Connector my-api deleted
```

**Status Codes:**
- `200 OK`: Connector deleted
- `404 Not Found`: Connector does not exist

---

## Execution API

Execute operations defined in registered connectors.

### GET Operations

Execute operations using HTTP GET method.

**Endpoint:** `GET /execute/{connectorId}/{operationId}`

**Parameters:**
- `connectorId` (path): ID of the registered connector
- `operationId` (path): ID of the operation to execute
- Query parameters: Passed as `input` context to the operation

**Example 1: Simple GET**

```bash
curl "http://localhost:8080/execute/harrypotter-spells/listSpells"
```

**Example 2: GET with Query Parameters**

```bash
curl "http://localhost:8080/execute/omdb/searchMovies?term=Batman&page=1"
```

The query parameters `term` and `page` become available as:
- `{{ input.term }}`
- `{{ input.page }}`

**Example 3: GET with Path Variables**

If your operation URL is `/users/{{ input.userId }}`:

```bash
curl "http://localhost:8080/execute/myapi/getUser?userId=123"
```

### POST Operations

Execute operations using HTTP POST method, typically with a request body.

**Endpoint:** `POST /execute/{connectorId}/{operationId}`

**Headers:**
```
Content-Type: application/json
```

**Parameters:**
- `connectorId` (path): ID of the registered connector
- `operationId` (path): ID of the operation to execute
- Query parameters (optional): Combined with body in `input` context
- Request body: JSON object with operation parameters

**Example 1: POST with Body**

```bash
curl -X POST "http://localhost:8080/execute/ecommerce/createOrder" \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "12345",
    "items": [
      {"productId": "ABC", "quantity": 2},
      {"productId": "XYZ", "quantity": 1}
    ],
    "shippingAddress": {
      "street": "123 Main St",
      "city": "New York",
      "zip": "10001"
    }
  }'
```

All fields in the body become available as:
- `{{ input.customerId }}`
- `{{ input.items }}`
- `{{ input.shippingAddress.street }}`
- etc.

**Example 2: POST with Query Params and Body**

```bash
curl -X POST "http://localhost:8080/execute/myapi/updateUser?userId=123" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "John Doe",
    "email": "john@example.com"
  }'
```

Both query params and body fields are available:
- `{{ input.userId }}` from query
- `{{ input.name }}` from body
- `{{ input.email }}` from body

---

## Context and Parameters

### Input Context

The `input` context contains all parameters passed to the operation:

**For GET requests:**
```bash
curl "http://localhost:8080/execute/api/op?param1=value1&param2=value2"
```

Available as:
- `{{ input.param1 }}` → "value1"
- `{{ input.param2 }}` → "value2"

**For POST requests:**
```bash
curl -X POST "http://localhost:8080/execute/api/op" \
  -d '{"name": "John", "age": 30}'
```

Available as:
- `{{ input.name }}` → "John"
- `{{ input.age }}` → 30

**For POST with both query and body:**
```bash
curl -X POST "http://localhost:8080/execute/api/op?status=active" \
  -d '{"name": "John"}'
```

Available as:
- `{{ input.status }}` → "active"
- `{{ input.name }}` → "John"

### Auth Context

After authentication, the auth context is automatically populated:

- `{{ auth.token }}`: Extracted authentication token
- `{{ auth.response.* }}`: Any field from auth response
- `{{ auth.request.body.* }}`: Auth request body fields
- `{{ auth.request.headers.* }}`: Auth request header values

This context is available to all operations in the connector.

### Secrets Context

For sensitive values, use the `secrets` context:

- `{{ secrets.apikey }}`
- `{{ secrets.clientId }}`
- `{{ secrets.clientSecret }}`

**Note:** The implementation of secrets injection would need to be configured externally (environment variables, secret management system, etc.)

---

## Response Format

### Single Object Response

When an operation returns a single object:

**Original API Response:**
```json
{
  "userId": 123,
  "name": "John Doe",
  "email": "john@example.com"
}
```

**Connector Engine Response:**
```json
{
  "userId": 123,
  "name": "John Doe",
  "email": "john@example.com"
}
```

### Array Response (Streamed)

When an operation extracts an array, items are streamed as separate JSON objects:

**Original API Response:**
```json
[
  {"id": 1, "name": "Item 1"},
  {"id": 2, "name": "Item 2"},
  {"id": 3, "name": "Item 3"}
]
```

**Connector Engine Response:** (Flux stream)
```json
{"id": 1, "name": "Item 1"}
{"id": 2, "name": "Item 2"}
{"id": 3, "name": "Item 3"}
```

Each line is a separate JSON object (newline-delimited JSON).

### Mapped Response

When using response mapping:

**Configuration:**
```json
{
  "response": {
    "map": {
      "id": "$.userId",
      "fullName": "$.name"
    }
  }
}
```

**Original API Response:**
```json
{
  "userId": 123,
  "name": "John Doe",
  "email": "john@example.com"
}
```

**Connector Engine Response:**
```json
{
  "id": 123,
  "fullName": "John Doe"
}
```

### Nested Array Mapping

**Configuration:**
```json
{
  "response": {
    "map": {
      "title": "$.Title",
      "ratings": {
        "extract": "$.Ratings[*]",
        "map": {
          "source": "$.Source",
          "value": "$.Value"
        }
      }
    }
  }
}
```

**Connector Engine Response:**
```json
{
  "title": "Inception",
  "ratings": [
    {"source": "IMDB", "value": "8.8/10"},
    {"source": "Rotten Tomatoes", "value": "87%"}
  ]
}
```

---

## Error Handling

### Connector Not Found

**Request:**
```bash
curl http://localhost:8080/execute/nonexistent/operation
```

**Response:**
```json
{
  "error": "Connector not found: nonexistent"
}
```

**Status:** `500 Internal Server Error`

### Operation Not Found

When an operation ID doesn't exist in the connector:

**Response:**
```
NullPointerException or similar error
```

**Status:** `500 Internal Server Error`

### External API Error

When the external API returns an error (4xx, 5xx):

**Response:**
```
WebClientResponseException with details from the external API
```

**Status:** Depends on the external API's status code

### Authentication Failure

When authentication fails:

**Response:**
```
Error message from AuthStep or external auth API
```

**Status:** `500 Internal Server Error`

### Invalid JsonPath

When response mapping uses an invalid JsonPath:

**Response:**
```json
{
  "error": "Failed to apply response mapping",
  "cause": "Invalid JsonPath expression"
}
```

**Status:** `500 Internal Server Error`

---

## Complete Usage Examples

### Example 1: Public API (No Auth)

**1. Register Connector:**
```bash
curl -X POST http://localhost:8080/connectors \
  -H "Content-Type: application/json" \
  -d '{
    "version": "1.0",
    "id": "jsonplaceholder",
    "name": "JSONPlaceholder API",
    "runtime": {
      "baseUrl": "https://jsonplaceholder.typicode.com"
    },
    "auth": {
      "type": "none"
    },
    "operations": [
      {
        "id": "getUser",
        "request": {
          "method": "GET",
          "url": "/users/{{ input.userId }}"
        },
        "response": {
          "map": {
            "id": "$.id",
            "name": "$.name",
            "email": "$.email"
          }
        }
      }
    ]
  }'
```

**2. Execute Operation:**
```bash
curl "http://localhost:8080/execute/jsonplaceholder/getUser?userId=1"
```

**Response:**
```json
{
  "id": 1,
  "name": "Leanne Graham",
  "email": "Sincere@april.biz"
}
```

### Example 2: API with Authentication

**1. Register Connector:**
```bash
curl -X POST http://localhost:8080/connectors \
  -H "Content-Type: application/json" \
  -d '{
    "version": "1.0",
    "id": "secure-api",
    "name": "Secure API",
    "runtime": {
      "baseUrl": "https://api.secure.com"
    },
    "auth": {
      "type": "custom-call",
      "request": {
        "method": "POST",
        "url": "/auth/login",
        "headers": [
          {"name": "Content-Type", "value": "application/json"}
        ],
        "body": {
          "username": "myuser",
          "password": "mypass"
        }
      },
      "response": {
        "token": "$.access_token"
      }
    },
    "operations": [
      {
        "id": "getData",
        "request": {
          "method": "GET",
          "url": "/api/data"
        },
        "response": {
          "extract": "$[*]"
        }
      }
    ]
  }'
```

**2. Execute Operation:**
```bash
curl "http://localhost:8080/execute/secure-api/getData"
```

The engine will:
1. Authenticate via POST to `/auth/login`
2. Extract the token from the response
3. Call GET `/api/data` with `Authorization: Bearer <token>`
4. Return the mapped response

### Example 3: POST with Complex Body

**1. Execute Operation:**
```bash
curl -X POST "http://localhost:8080/execute/ecommerce/createOrder" \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "CUST-12345",
    "items": [
      {
        "productId": "PROD-001",
        "quantity": 2,
        "price": 29.99
      },
      {
        "productId": "PROD-002",
        "quantity": 1,
        "price": 49.99
      }
    ],
    "shippingAddress": {
      "street": "123 Main Street",
      "city": "Springfield",
      "state": "IL",
      "zip": "62701"
    },
    "paymentMethod": "credit_card"
  }'
```

All nested fields are accessible in the operation configuration:
- `{{ input.customerId }}`
- `{{ input.items }}`
- `{{ input.shippingAddress.street }}`
- `{{ input.paymentMethod }}`

---

## Best Practices

1. **Use meaningful connector and operation IDs**: Makes API calls more readable
2. **Version your connectors**: Include version in the ID (e.g., `myapi-v2`)
3. **Test configurations**: Test with real API endpoints before production use
4. **Handle errors gracefully**: Configure appropriate retry policies
5. **Secure sensitive data**: Use secrets context for API keys and credentials
6. **Document your connectors**: Add meaningful names and descriptions
7. **Monitor execution**: Check application logs for authentication and request details

---

## Testing with cURL

### Testing Authentication

Check logs to verify authentication is working:

```bash
# Execute an operation
curl "http://localhost:8080/execute/my-api/operation"

# Check application logs
tail -f logs/application.log | grep AuthStep
```

### Testing Response Mapping

Compare raw API response with mapped response:

```bash
# Direct API call (raw response)
curl "https://api.example.com/endpoint"

# Via connector engine (mapped response)
curl "http://localhost:8080/execute/my-connector/my-operation"
```

### Testing Template Interpolation

Verify templates are resolved correctly:

```bash
# Check logs for the actual HTTP calls made
tail -f logs/application.log | grep HttpStep
```

You should see logs showing the resolved URLs, headers, and bodies with template values replaced.

---

This guide covers the complete API usage for the API Connector Engine!
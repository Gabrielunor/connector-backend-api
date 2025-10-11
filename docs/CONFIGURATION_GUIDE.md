# Configuration Guide

This guide explains how to create connector configurations for the API Connector Engine.

## Table of Contents

- [Configuration Structure](#configuration-structure)
- [Authentication Configurations](#authentication-configurations)
- [Request Configurations](#request-configurations)
- [Response Mapping](#response-mapping)
- [Template System](#template-system)
- [Pagination](#pagination)
- [Error Handling](#error-handling)

---

## Configuration Structure

A connector configuration is a JSON document with the following top-level structure:

```json
{
  "version": "1.0",
  "id": "unique-connector-id",
  "name": "Human-readable Name",
  "runtime": { ... },
  "auth": { ... },
  "operations": [ ... ]
}
```

### Fields

- **version**: Configuration schema version (currently "1.0")
- **id**: Unique identifier for the connector
- **name**: Display name for the connector
- **runtime**: Runtime configuration (base URL, policies)
- **auth**: Authentication configuration (optional)
- **operations**: List of API operations

---

## Authentication Configurations

The `auth` block defines how to authenticate with the external API.

### 1. No Authentication

For public APIs that don't require authentication:

```json
{
  "auth": {
    "type": "none"
  }
}
```

Or simply omit the `auth` block entirely.

### 2. Custom Authentication Call

For APIs requiring a login/token endpoint:

```json
{
  "auth": {
    "type": "custom-call",
    "request": {
      "method": "POST",
      "url": "/auth/login",
      "headers": [
        { "name": "Content-Type", "value": "application/json" }
      ],
      "body": {
        "username": "john@mail.com",
        "password": "changeme"
      }
    },
    "response": {
      "token": "$.access_token",
      "expiresIn": "$.expiresIn"
    }
  }
}
```

**Key Points:**
- The `request` defines the authentication call
- The `response.token` uses JsonPath to extract the token from the response
- Additional fields can be extracted (e.g., `expiresIn`)

### 3. OAuth2 Client Credentials

```json
{
  "auth": {
    "type": "custom-call",
    "request": {
      "method": "POST",
      "url": "/oauth/token",
      "headers": [
        { "name": "Content-Type", "value": "application/x-www-form-urlencoded" }
      ],
      "body": {
        "grant_type": "client_credentials",
        "client_id": "your-client-id",
        "client_secret": "your-client-secret"
      }
    },
    "response": {
      "token": "$.access_token"
    }
  }
}
```

### 4. API Key in Header

For APIs that require an API key without a separate auth call:

```json
{
  "auth": {
    "type": "none"
  },
  "operations": [
    {
      "id": "someOperation",
      "request": {
        "headers": [
          { "name": "X-API-Key", "value": "{{ secrets.apikey }}" }
        ]
      }
    }
  ]
}
```

### 5. Custom Token Placement

By default, tokens are sent as `Authorization: Bearer <token>`. To customize:

```json
{
  "auth": {
    "type": "custom-call",
    "request": { ... },
    "response": {
      "token": "$.token",
      "tokenPlacement": {
        "type": "header",
        "name": "X-Auth-Token",
        "format": "{{ auth.token }}"
      }
    }
  }
}
```

**Token Placement Types:**
- **header**: Place in HTTP header
- **query**: Add to query string
- **body**: Include in request body

---

## Request Configurations

The `request` block in each operation defines the HTTP call.

### Basic GET Request

```json
{
  "request": {
    "method": "GET",
    "url": "/api/users"
  }
}
```

### GET with Query Parameters

```json
{
  "request": {
    "method": "GET",
    "url": "/api/search",
    "query": {
      "q": "{{ input.searchTerm }}",
      "limit": "10",
      "page": "{{ input.page }}"
    }
  }
}
```

### POST with JSON Body

```json
{
  "request": {
    "method": "POST",
    "url": "/api/users",
    "headers": [
      { "name": "Content-Type", "value": "application/json" }
    ],
    "body": {
      "name": "{{ input.name }}",
      "email": "{{ input.email }}",
      "role": "user"
    }
  }
}
```

### PUT/PATCH with Body

```json
{
  "request": {
    "method": "PUT",
    "url": "/api/users/{{ input.userId }}",
    "headers": [
      { "name": "Content-Type", "value": "application/json" }
    ],
    "body": {
      "name": "{{ input.name }}",
      "status": "active"
    }
  }
}
```

### DELETE Request

```json
{
  "request": {
    "method": "DELETE",
    "url": "/api/users/{{ input.userId }}"
  }
}
```

### Path Variables

Use template syntax in the URL:

```json
{
  "request": {
    "method": "GET",
    "url": "/api/users/{{ input.userId }}/posts/{{ input.postId }}"
  }
}
```

### Custom Headers

```json
{
  "request": {
    "method": "GET",
    "url": "/api/data",
    "headers": [
      { "name": "Accept", "value": "application/json" },
      { "name": "X-API-Version", "value": "v2" },
      { "name": "X-User-Id", "value": "{{ input.userId }}" }
    ]
  }
}
```

### Form-Encoded Body

```json
{
  "request": {
    "method": "POST",
    "url": "/api/login",
    "headers": [
      { "name": "Content-Type", "value": "application/x-www-form-urlencoded" }
    ],
    "body": {
      "username": "{{ input.username }}",
      "password": "{{ input.password }}"
    }
  }
}
```

### Reusing Auth Data in Requests

```json
{
  "request": {
    "method": "GET",
    "url": "/api/profile",
    "headers": [
      { "name": "X-Client-Id", "value": "{{ auth.request.body.client_id }}" },
      { "name": "X-User-Token", "value": "{{ auth.token }}" }
    ]
  }
}
```

---

## Response Mapping

The `response` block defines how to extract and transform API responses.

### 1. Extract Everything

Return the entire response as-is:

```json
{
  "response": {
    "extract": "$"
  }
}
```

Or for arrays:

```json
{
  "response": {
    "extract": "$[*]"
  }
}
```

### 2. Map Simple Fields

Extract specific fields and rename them:

```json
{
  "response": {
    "map": {
      "id": "$.userId",
      "name": "$.fullName",
      "email": "$.emailAddress"
    }
  }
}
```

**Input Response:**
```json
{
  "userId": 123,
  "fullName": "John Doe",
  "emailAddress": "john@example.com"
}
```

**Output:**
```json
{
  "id": 123,
  "name": "John Doe",
  "email": "john@example.com"
}
```

### 3. Extract from Arrays

When the response is an array, extract and map each item:

```json
{
  "response": {
    "extract": "$[*]",
    "map": {
      "spell": "$.spell",
      "use": "$.use"
    }
  }
}
```

**Input Response:**
```json
[
  { "spell": "Expelliarmus", "use": "Disarms opponent", "index": 1 },
  { "spell": "Lumos", "use": "Creates light", "index": 2 }
]
```

**Output:** (Stream of items)
```json
{ "spell": "Expelliarmus", "use": "Disarms opponent" }
{ "spell": "Lumos", "use": "Creates light" }
```

### 4. Nested Objects

Map nested object fields:

```json
{
  "response": {
    "map": {
      "id": "$.id",
      "name": "$.name",
      "address": {
        "street": "$.address.street",
        "city": "$.address.city",
        "zipCode": "$.address.zip"
      }
    }
  }
}
```

### 5. Arrays Within Objects

Extract nested arrays with their own mapping:

```json
{
  "response": {
    "map": {
      "title": "$.Title",
      "year": "$.Year",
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

**Input Response:**
```json
{
  "Title": "Guardians of the Galaxy",
  "Year": "2014",
  "Ratings": [
    { "Source": "IMDB", "Value": "8.0/10" },
    { "Source": "Rotten Tomatoes", "Value": "91%" }
  ]
}
```

**Output:**
```json
{
  "title": "Guardians of the Galaxy",
  "year": "2014",
  "ratings": [
    { "source": "IMDB", "value": "8.0/10" },
    { "source": "Rotten Tomatoes", "value": "91%" }
  ]
}
```

### 6. Extract Primitive Arrays

Extract just the values from an array:

```json
{
  "response": {
    "map": {
      "title": "$.Title",
      "genres": {
        "extract": "$.Genres[*]"
      }
    }
  }
}
```

**Input:**
```json
{
  "Title": "Inception",
  "Genres": ["Action", "Sci-Fi", "Thriller"]
}
```

**Output:**
```json
{
  "title": "Inception",
  "genres": ["Action", "Sci-Fi", "Thriller"]
}
```

### 7. Complex Nested Mapping

```json
{
  "response": {
    "extract": "$.data.items[*]",
    "map": {
      "productId": "$.id",
      "productName": "$.name",
      "pricing": {
        "amount": "$.price.value",
        "currency": "$.price.currency"
      },
      "variants": {
        "extract": "$.variants[*]",
        "map": {
          "variantId": "$.id",
          "color": "$.attributes.color",
          "size": "$.attributes.size"
        }
      }
    }
  }
}
```

---

## Template System

The template system uses `{{ variable }}` syntax to inject dynamic values.

### Available Context Variables

#### 1. Input Context (`input`)

All query parameters and request body fields are available in `input`:

```json
{
  "query": {
    "userId": "{{ input.userId }}",
    "status": "{{ input.status }}"
  }
}
```

**Execution:**
```bash
curl "http://localhost:8080/execute/myapi/getUser?userId=123&status=active"
```

or

```bash
curl -X POST http://localhost:8080/execute/myapi/createUser \
  -d '{"userId": "123", "status": "active"}'
```

#### 2. Auth Context (`auth`)

After authentication, the following are available:

- `{{ auth.token }}`: Extracted token
- `{{ auth.response.* }}`: Any field from auth response
- `{{ auth.request.body.* }}`: Values from auth request body
- `{{ auth.request.headers.* }}`: Values from auth request headers

**Example:**
```json
{
  "headers": [
    { "name": "Authorization", "value": "{{ auth.token }}" },
    { "name": "X-Client-Id", "value": "{{ auth.request.body.client_id }}" },
    { "name": "X-Expires", "value": "{{ auth.response.expiresIn }}" }
  ]
}
```

#### 3. Secrets Context (`secrets`)

For sensitive values (API keys, credentials):

```json
{
  "query": {
    "apikey": "{{ secrets.apikey }}"
  }
}
```

**Note:** The secrets mechanism would need to be implemented externally or configured in the runtime context.

### Template Locations

Templates can be used in:

1. **URLs** (including path variables)
   ```json
   "url": "/api/users/{{ input.userId }}/orders/{{ input.orderId }}"
   ```

2. **Query Parameters**
   ```json
   "query": {
     "search": "{{ input.term }}",
     "page": "{{ input.page }}"
   }
   ```

3. **Headers**
   ```json
   "headers": [
     { "name": "X-User-Id", "value": "{{ input.userId }}" }
   ]
   ```

4. **Request Body**
   ```json
   "body": {
     "userId": "{{ input.userId }}",
     "token": "{{ auth.token }}",
     "timestamp": "{{ input.timestamp }}"
   }
   ```

5. **Nested Body Structures**
   ```json
   "body": {
     "user": {
       "id": "{{ input.userId }}",
       "profile": {
         "name": "{{ input.name }}",
         "email": "{{ input.email }}"
       }
     },
     "metadata": {
       "token": "{{ auth.token }}"
     }
   }
   ```

---

## Pagination

Configure automatic pagination for operations that return paginated results.

### Link-Based Pagination

When the API returns a next page URL:

```json
{
  "pagination": {
    "type": "link",
    "nextPath": "$.pagination.next_url",
    "absolute": true
  }
}
```

**Response Structure:**
```json
{
  "data": [...],
  "pagination": {
    "next_url": "https://api.example.com/data?page=2"
  }
}
```

### Page-Based Pagination

For APIs with page numbers:

```json
{
  "pagination": {
    "type": "page",
    "param": "page",
    "totalPath": "$.totalResults",
    "statusPath": "$.success"
  }
}
```

### Offset-Based Pagination

```json
{
  "pagination": {
    "type": "offset",
    "param": "offset",
    "limit": 20,
    "totalPath": "$.total"
  }
}
```

### Cursor-Based Pagination

```json
{
  "pagination": {
    "type": "cursor",
    "cursorPath": "$.pagination.next_cursor",
    "param": "cursor"
  }
}
```

---

## Error Handling

### Retry Configuration

Configure which HTTP status codes should trigger retries:

```json
{
  "operations": [
    {
      "id": "getData",
      "request": { ... },
      "errors": {
        "retryOn": [429, 500, 502, 503, 504]
      }
    }
  ]
}
```

### Runtime Policies

Set timeout and retry policies at the connector level:

```json
{
  "runtime": {
    "baseUrl": "https://api.example.com",
    "policies": {
      "timeoutMs": 10000,
      "retry": {
        "maxAttempts": 3,
        "backoffMs": 500
      },
      "rateLimit": {
        "permitsPerSecond": 5
      }
    }
  }
}
```

---

## Complete Example

Here's a complete connector configuration demonstrating multiple features:

```json
{
  "version": "1.0",
  "id": "ecommerce-api",
  "name": "E-commerce API",
  "runtime": {
    "baseUrl": "https://api.ecommerce.com/v1",
    "defaultHeaders": [
      { "name": "Accept", "value": "application/json" },
      { "name": "Content-Type", "value": "application/json" }
    ],
    "policies": {
      "timeoutMs": 10000,
      "retry": { "maxAttempts": 3, "backoffMs": 500 },
      "rateLimit": { "permitsPerSecond": 10 }
    }
  },
  "auth": {
    "type": "custom-call",
    "request": {
      "method": "POST",
      "url": "/auth/token",
      "headers": [
        { "name": "Content-Type", "value": "application/json" }
      ],
      "body": {
        "client_id": "{{ secrets.clientId }}",
        "client_secret": "{{ secrets.clientSecret }}"
      }
    },
    "response": {
      "token": "$.access_token",
      "expiresIn": "$.expires_in"
    }
  },
  "operations": [
    {
      "id": "listProducts",
      "request": {
        "method": "GET",
        "url": "/products",
        "query": {
          "category": "{{ input.category }}",
          "limit": "{{ input.limit }}"
        }
      },
      "response": {
        "extract": "$.products[*]",
        "map": {
          "id": "$.product_id",
          "name": "$.product_name",
          "price": "$.pricing.amount",
          "currency": "$.pricing.currency",
          "images": {
            "extract": "$.images[*].url"
          }
        }
      },
      "pagination": {
        "type": "link",
        "nextPath": "$.pagination.next_url",
        "absolute": true
      }
    },
    {
      "id": "createOrder",
      "request": {
        "method": "POST",
        "url": "/orders",
        "headers": [
          { "name": "X-Idempotency-Key", "value": "{{ input.idempotencyKey }}" }
        ],
        "body": {
          "customerId": "{{ input.customerId }}",
          "items": "{{ input.items }}",
          "shippingAddress": {
            "street": "{{ input.address.street }}",
            "city": "{{ input.address.city }}",
            "zip": "{{ input.address.zip }}"
          }
        }
      },
      "response": {
        "map": {
          "orderId": "$.order.id",
          "status": "$.order.status",
          "total": "$.order.total_amount"
        }
      }
    }
  ]
}
```

This covers all major configuration scenarios for the API Connector Engine!
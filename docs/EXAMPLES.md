# Configuration Examples

Real-world connector configuration examples for common API integration scenarios.

## Table of Contents

- [Public APIs (No Authentication)](#public-apis-no-authentication)
- [Token-Based Authentication](#token-based-authentication)
- [OAuth2 Client Credentials](#oauth2-client-credentials)
- [API Key Authentication](#api-key-authentication)
- [Complex Response Mapping](#complex-response-mapping)
- [Pagination Examples](#pagination-examples)
- [Multi-Operation Connectors](#multi-operation-connectors)

---

## Public APIs (No Authentication)

### Example 1: Harry Potter Spells API

A simple public API that returns a list of spells.

**File:** `harrypotter-spells.json`

```json
{
  "version": "1.0",
  "id": "harrypotter-spells",
  "name": "Harry Potter Spells API",
  "runtime": {
    "baseUrl": "https://potterapi-fedeperin.vercel.app/en",
    "policies": {
      "timeoutMs": 8000,
      "retry": { "maxAttempts": 3, "backoffMs": 200 },
      "rateLimit": { "permitsPerSecond": 5 }
    }
  },
  "auth": {
    "type": "none"
  },
  "operations": [
    {
      "id": "listSpells",
      "request": {
        "method": "GET",
        "url": "/spells"
      },
      "response": {
        "extract": "$[*]",
        "map": {
          "spell": "$.spell",
          "use": "$.use",
          "index": "$.index"
        }
      }
    },
    {
      "id": "findCharacterByName",
      "request": {
        "method": "GET",
        "url": "/characters",
        "query": {
          "search": "{{ input.search }}"
        }
      },
      "response": {
        "extract": "$[*]",
        "map": {
          "fullName": "$.fullName",
          "nickname": "$.nickname",
          "hogwartsHouse": "$.hogwartsHouse"
        }
      }
    }
  ]
}
```

**Usage:**

```bash
# List all spells
curl "http://localhost:8080/execute/harrypotter-spells/listSpells"

# Search for a character
curl "http://localhost:8080/execute/harrypotter-spells/findCharacterByName?search=Harry"
```

### Example 2: OMDb Movie Database

Query movie information using IMDb ID.

**File:** `imdb.json`

```json
{
  "version": "1.0",
  "id": "omdb",
  "name": "OMDb API",
  "runtime": {
    "baseUrl": "https://www.omdbapi.com",
    "defaultHeaders": [
      { "name": "Accept", "value": "application/json" }
    ],
    "policies": {
      "timeoutMs": 5000,
      "retry": { "maxAttempts": 2, "backoffMs": 200 },
      "rateLimit": { "permitsPerSecond": 10 }
    }
  },
  "auth": {
    "type": "none"
  },
  "operations": [
    {
      "id": "buscarFilme",
      "request": {
        "method": "GET",
        "url": "/",
        "query": {
          "i": "{{ input.imdbId }}",
          "apikey": "{{ secrets.apikey }}"
        }
      },
      "response": {
        "extract": "$",
        "map": {
          "titulo": "$.Title",
          "ano": "$.Year",
          "diretor": "$.Director",
          "genero": "$.Genre",
          "nota": "$.imdbRating",
          "poster": "$.Poster"
        }
      }
    }
  ]
}
```

**Usage:**

```bash
curl "http://localhost:8080/execute/omdb/buscarFilme?imdbId=tt0372784"
```

---

## Token-Based Authentication

### Example 3: Custom Login Authentication

API requiring username/password login to get a token.

```json
{
  "version": "1.0",
  "id": "escuelajs",
  "name": "Escuelajs API",
  "runtime": {
    "baseUrl": "https://api.escuelajs.co/api/v1"
  },
  "auth": {
    "type": "custom-call",
    "request": {
      "method": "POST",
      "url": "/auth/login",
      "headers": [
        { "name": "Content-Type", "value": "application/json" }
      ],
      "body": {
        "email": "john@mail.com",
        "password": "changeme"
      }
    },
    "response": {
      "token": "$.access_token"
    }
  },
  "operations": [
    {
      "id": "getProfile",
      "request": {
        "method": "GET",
        "url": "/auth/profile"
      },
      "response": {
        "map": {
          "id": "$.id",
          "email": "$.email",
          "name": "$.name",
          "role": "$.role",
          "avatar": "$.avatar"
        }
      }
    },
    {
      "id": "getProducts",
      "request": {
        "method": "GET",
        "url": "/products",
        "query": {
          "limit": "{{ input.limit }}",
          "offset": "{{ input.offset }}"
        }
      },
      "response": {
        "extract": "$[*]",
        "map": {
          "id": "$.id",
          "title": "$.title",
          "price": "$.price",
          "description": "$.description",
          "category": "$.category.name",
          "images": {
            "extract": "$.images[*]"
          }
        }
      }
    }
  ]
}
```

**Usage:**

```bash
# Get user profile (automatically authenticates first)
curl "http://localhost:8080/execute/escuelajs/getProfile"

# Get products with pagination
curl "http://localhost:8080/execute/escuelajs/getProducts?limit=10&offset=0"
```

---

## OAuth2 Client Credentials

### Example 4: OAuth2 Client Credentials Flow

```json
{
  "version": "1.0",
  "id": "oauth2-api",
  "name": "OAuth2 Protected API",
  "runtime": {
    "baseUrl": "https://api.example.com"
  },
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
        "client_id": "{{ secrets.clientId }}",
        "client_secret": "{{ secrets.clientSecret }}",
        "scope": "read:data write:data"
      }
    },
    "response": {
      "token": "$.access_token",
      "expiresIn": "$.expires_in",
      "tokenType": "$.token_type"
    }
  },
  "operations": [
    {
      "id": "listResources",
      "request": {
        "method": "GET",
        "url": "/api/v1/resources"
      },
      "response": {
        "extract": "$.data[*]",
        "map": {
          "id": "$.id",
          "name": "$.name",
          "status": "$.status"
        }
      }
    }
  ]
}
```

---

## API Key Authentication

### Example 5: Header-Based API Key

```json
{
  "version": "1.0",
  "id": "weather-api",
  "name": "Weather API",
  "runtime": {
    "baseUrl": "https://api.weather.com/v1"
  },
  "auth": {
    "type": "none"
  },
  "operations": [
    {
      "id": "getCurrentWeather",
      "request": {
        "method": "GET",
        "url": "/current",
        "headers": [
          { "name": "X-API-Key", "value": "{{ secrets.apiKey }}" }
        ],
        "query": {
          "city": "{{ input.city }}",
          "units": "metric"
        }
      },
      "response": {
        "map": {
          "temperature": "$.main.temp",
          "feelsLike": "$.main.feels_like",
          "humidity": "$.main.humidity",
          "description": "$.weather[0].description",
          "windSpeed": "$.wind.speed"
        }
      }
    }
  ]
}
```

### Example 6: Custom Token Without Bearer Prefix

Some APIs expect the raw token without "Bearer" prefix.

```json
{
  "version": "1.0",
  "id": "datarisk",
  "name": "Datarisk API",
  "runtime": {
    "baseUrl": "https://platform.datarisk.io/api"
  },
  "auth": {
    "type": "custom-call",
    "request": {
      "method": "POST",
      "url": "/auth/token",
      "headers": [
        { "name": "accept", "value": "application/json" },
        { "name": "content-type", "value": "application/json" }
      ],
      "body": {
        "clientId": "{{ secrets.clientId }}",
        "clientSecret": "{{ secrets.clientSecret }}"
      }
    },
    "response": {
      "token": "$.token",
      "expiresIn": "$.expiresIn"
    }
  },
  "operations": [
    {
      "id": "checkScore",
      "request": {
        "method": "POST",
        "url": "/score/check/v1",
        "headers": [
          { "name": "accept", "value": "application/json" },
          { "name": "content-type", "value": "application/json" },
          { "name": "Authorization", "value": "{{ auth.token }}" }
        ],
        "body": {
          "document": "{{ input.document }}"
        }
      },
      "response": {
        "map": {
          "document": "$.document",
          "score": "$.score",
          "status": "$.status"
        }
      }
    }
  ]
}
```

**Note:** When you explicitly define an `Authorization` header, the engine won't add the "Bearer" prefix automatically.

---

## Complex Response Mapping

### Example 7: Nested Objects and Arrays

```json
{
  "version": "1.0",
  "id": "omdb-search",
  "name": "OMDb Search API",
  "runtime": {
    "baseUrl": "https://www.omdbapi.com"
  },
  "auth": {
    "type": "none"
  },
  "operations": [
    {
      "id": "searchMovies",
      "request": {
        "method": "GET",
        "url": "/",
        "query": {
          "apikey": "{{ secrets.apikey }}",
          "s": "{{ input.term }}",
          "page": "{{ input.page }}"
        }
      },
      "response": {
        "map": {
          "results": {
            "extract": "$.Search[*]",
            "map": {
              "title": "$.Title",
              "year": "$.Year",
              "type": "$.Type",
              "poster": "$.Poster",
              "imdbId": "$.imdbID"
            }
          },
          "totalResults": "$.totalResults",
          "responseStatus": "$.Response"
        }
      }
    },
    {
      "id": "getMovieDetails",
      "request": {
        "method": "GET",
        "url": "/",
        "query": {
          "apikey": "{{ secrets.apikey }}",
          "i": "{{ input.imdbId }}"
        }
      },
      "response": {
        "map": {
          "title": "$.Title",
          "year": "$.Year",
          "rated": "$.Rated",
          "runtime": "$.Runtime",
          "genre": "$.Genre",
          "director": "$.Director",
          "actors": "$.Actors",
          "plot": "$.Plot",
          "ratings": {
            "extract": "$.Ratings[*]",
            "map": {
              "source": "$.Source",
              "value": "$.Value"
            }
          },
          "imdbRating": "$.imdbRating",
          "imdbVotes": "$.imdbVotes",
          "boxOffice": "$.BoxOffice"
        }
      }
    }
  ]
}
```

**Usage:**

```bash
# Search for movies
curl "http://localhost:8080/execute/omdb-search/searchMovies?term=Batman&page=1"

# Get movie details with ratings array
curl "http://localhost:8080/execute/omdb-search/getMovieDetails?imdbId=tt0468569"
```

---

## Pagination Examples

### Example 8: Link-Based Pagination

```json
{
  "version": "1.0",
  "id": "arlington",
  "name": "Arlington API",
  "runtime": {
    "baseUrl": "https://api.arlington.com/api/v1"
  },
  "auth": {
    "type": "custom-call",
    "request": {
      "method": "POST",
      "url": "/auth",
      "headers": [
        { "name": "Content-Type", "value": "application/json" }
      ],
      "body": {
        "username": "{{ secrets.username }}",
        "password": "{{ secrets.password }}"
      }
    },
    "response": {
      "token": "$.data.accessToken"
    }
  },
  "operations": [
    {
      "id": "listClients",
      "request": {
        "method": "GET",
        "url": "/clients"
      },
      "pagination": {
        "type": "link",
        "nextPath": "$.data.pagination.next_page_url",
        "absolute": true
      },
      "response": {
        "extract": "$.data.clients[*]",
        "map": {
          "id": "$.id",
          "name": "$.name",
          "email": "$.email",
          "address": {
            "street": "$.address.street",
            "city": "$.address.city",
            "state": "$.address.state",
            "zip": "$.address.zip"
          }
        }
      }
    }
  ]
}
```

### Example 9: Page-Based Pagination

```json
{
  "version": "1.0",
  "id": "github-api",
  "name": "GitHub API",
  "runtime": {
    "baseUrl": "https://api.github.com"
  },
  "auth": {
    "type": "none"
  },
  "operations": [
    {
      "id": "searchRepositories",
      "request": {
        "method": "GET",
        "url": "/search/repositories",
        "headers": [
          { "name": "Accept", "value": "application/vnd.github+json" }
        ],
        "query": {
          "q": "{{ input.query }}",
          "sort": "stars",
          "order": "desc",
          "per_page": "30",
          "page": "{{ input.page }}"
        }
      },
      "pagination": {
        "type": "page",
        "param": "page",
        "totalPath": "$.total_count"
      },
      "response": {
        "extract": "$.items[*]",
        "map": {
          "id": "$.id",
          "name": "$.name",
          "fullName": "$.full_name",
          "description": "$.description",
          "stars": "$.stargazers_count",
          "language": "$.language",
          "url": "$.html_url"
        }
      }
    }
  ]
}
```

---

## Multi-Operation Connectors

### Example 10: E-commerce API

A complete e-commerce connector with multiple operations.

```json
{
  "version": "1.0",
  "id": "ecommerce",
  "name": "E-commerce Platform API",
  "runtime": {
    "baseUrl": "https://api.ecommerce.com/v2",
    "defaultHeaders": [
      { "name": "Accept", "value": "application/json" },
      { "name": "Content-Type", "value": "application/json" }
    ],
    "policies": {
      "timeoutMs": 15000,
      "retry": { "maxAttempts": 3, "backoffMs": 1000 },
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
          "minPrice": "{{ input.minPrice }}",
          "maxPrice": "{{ input.maxPrice }}",
          "limit": "{{ input.limit }}"
        }
      },
      "response": {
        "extract": "$.products[*]",
        "map": {
          "productId": "$.id",
          "sku": "$.sku",
          "name": "$.name",
          "description": "$.description",
          "price": {
            "amount": "$.price.amount",
            "currency": "$.price.currency"
          },
          "images": {
            "extract": "$.images[*].url"
          },
          "inStock": "$.inventory.in_stock",
          "quantity": "$.inventory.quantity"
        }
      }
    },
    {
      "id": "getProduct",
      "request": {
        "method": "GET",
        "url": "/products/{{ input.productId }}"
      },
      "response": {
        "map": {
          "productId": "$.id",
          "name": "$.name",
          "description": "$.description",
          "price": "$.price.amount",
          "currency": "$.price.currency",
          "variants": {
            "extract": "$.variants[*]",
            "map": {
              "variantId": "$.id",
              "color": "$.attributes.color",
              "size": "$.attributes.size",
              "sku": "$.sku",
              "inStock": "$.in_stock"
            }
          },
          "reviews": {
            "averageRating": "$.reviews.average_rating",
            "totalCount": "$.reviews.total_count"
          }
        }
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
            "street": "{{ input.shippingAddress.street }}",
            "city": "{{ input.shippingAddress.city }}",
            "state": "{{ input.shippingAddress.state }}",
            "postalCode": "{{ input.shippingAddress.postalCode }}",
            "country": "{{ input.shippingAddress.country }}"
          },
          "billingAddress": {
            "street": "{{ input.billingAddress.street }}",
            "city": "{{ input.billingAddress.city }}",
            "state": "{{ input.billingAddress.state }}",
            "postalCode": "{{ input.billingAddress.postalCode }}",
            "country": "{{ input.billingAddress.country }}"
          },
          "paymentMethod": "{{ input.paymentMethod }}"
        }
      },
      "response": {
        "map": {
          "orderId": "$.order.id",
          "orderNumber": "$.order.order_number",
          "status": "$.order.status",
          "totalAmount": "$.order.total_amount",
          "currency": "$.order.currency",
          "createdAt": "$.order.created_at",
          "estimatedDelivery": "$.order.estimated_delivery_date"
        }
      }
    },
    {
      "id": "getOrder",
      "request": {
        "method": "GET",
        "url": "/orders/{{ input.orderId }}"
      },
      "response": {
        "map": {
          "orderId": "$.id",
          "orderNumber": "$.order_number",
          "status": "$.status",
          "items": {
            "extract": "$.items[*]",
            "map": {
              "productId": "$.product_id",
              "productName": "$.product_name",
              "quantity": "$.quantity",
              "price": "$.price"
            }
          },
          "subtotal": "$.pricing.subtotal",
          "tax": "$.pricing.tax",
          "shipping": "$.pricing.shipping",
          "total": "$.pricing.total",
          "trackingNumber": "$.shipping.tracking_number",
          "carrier": "$.shipping.carrier"
        }
      }
    },
    {
      "id": "updateOrderStatus",
      "request": {
        "method": "PATCH",
        "url": "/orders/{{ input.orderId }}/status",
        "body": {
          "status": "{{ input.status }}",
          "note": "{{ input.note }}"
        }
      },
      "response": {
        "map": {
          "orderId": "$.id",
          "status": "$.status",
          "updatedAt": "$.updated_at"
        }
      }
    }
  ]
}
```

**Usage Examples:**

```bash
# List products
curl "http://localhost:8080/execute/ecommerce/listProducts?category=electronics&minPrice=100&maxPrice=500&limit=20"

# Get product details
curl "http://localhost:8080/execute/ecommerce/getProduct?productId=PROD-12345"

# Create order
curl -X POST "http://localhost:8080/execute/ecommerce/createOrder" \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "CUST-67890",
    "idempotencyKey": "unique-key-12345",
    "items": [
      {"productId": "PROD-001", "quantity": 2, "variantId": "VAR-001"},
      {"productId": "PROD-002", "quantity": 1, "variantId": "VAR-005"}
    ],
    "shippingAddress": {
      "street": "123 Main St",
      "city": "New York",
      "state": "NY",
      "postalCode": "10001",
      "country": "US"
    },
    "billingAddress": {
      "street": "123 Main St",
      "city": "New York",
      "state": "NY",
      "postalCode": "10001",
      "country": "US"
    },
    "paymentMethod": "credit_card"
  }'

# Get order details
curl "http://localhost:8080/execute/ecommerce/getOrder?orderId=ORD-12345"

# Update order status
curl -X POST "http://localhost:8080/execute/ecommerce/updateOrderStatus" \
  -H "Content-Type: application/json" \
  -d '{
    "orderId": "ORD-12345",
    "status": "shipped",
    "note": "Package picked up by carrier"
  }'
```

---

These examples demonstrate the flexibility and power of the API Connector Engine for various integration scenarios!
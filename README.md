# API Connector Engine

A powerful, flexible Spring Boot application that acts as a universal middleware framework for integrating with third-party REST APIs through JSON-based configurations.

## 🚀 Overview

The API Connector Engine allows you to define external API integrations using declarative JSON configurations instead of writing custom code for each integration. It handles authentication, request templating, response mapping, pagination, error handling, and more.

## ✨ Key Features

- **🔌 Dynamic Connector Registration**: Register API connectors at runtime via REST API
- **🔐 Flexible Authentication**: Support for multiple auth types (Basic, Bearer, OAuth2, Custom)
- **📝 Template System**: Use `{{ }}` placeholders for dynamic values in URLs, headers, bodies
- **🗺️ Response Mapping**: JsonPath-based extraction and field mapping for complex responses
- **🔄 Context Reuse**: Access authentication data across operations
- **📄 Pagination Support**: Built-in support for link, offset, and cursor-based pagination
- **⚡ Reactive Architecture**: Built on Spring WebFlux for non-blocking I/O
- **🛡️ Error Handling**: Configurable retry policies and error handling
- **🔁 Rate Limiting**: Built-in rate limiting support

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                     Client Application                       │
└────────────────────────┬────────────────────────────────────┘
                         │
                         │ HTTP REST
                         │
┌────────────────────────▼────────────────────────────────────┐
│              API Connector Engine (Spring Boot)              │
│                                                               │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐      │
│  │  Connector   │  │  Execution   │  │   Connector  │      │
│  │  Controller  │  │  Controller  │  │   Registry   │      │
│  └──────┬───────┘  └──────┬───────┘  └──────────────┘      │
│         │                  │                                  │
│  ┌──────▼──────────────────▼──────────────────────────┐     │
│  │           Execution Engine                         │     │
│  │  ┌──────────┐  ┌──────────┐  ┌──────────────┐    │     │
│  │  │   Auth   │→ │   HTTP   │→ │   Response   │    │     │
│  │  │   Step   │  │   Step   │  │   Mapping    │    │     │
│  │  └──────────┘  └──────────┘  └──────────────┘    │     │
│  └───────────────────────────────────────────────────┘     │
│                                                               │
│  ┌───────────────┐  ┌────────────────┐                      │
│  │  Template     │  │   JsonPath     │                      │
│  │  Util         │  │   Util         │                      │
│  └───────────────┘  └────────────────┘                      │
└────────────────────────┬────────────────────────────────────┘
                         │
                         │ HTTP Calls
                         │
┌────────────────────────▼────────────────────────────────────┐
│              External APIs (OMDb, Potter, etc.)              │
└──────────────────────────────────────────────────────────────┘
```

## 📦 Core Components

### Controllers
- **ConnectorController**: Registers and retrieves connector configurations
- **ExecutionController**: Executes operations defined in connectors

### Engine Models
- **ConnectorConfig**: Main configuration model containing runtime, auth, and operations
- **AuthConfig**: Authentication configuration (type, request, response mapping)
- **Operation**: Individual API operation with request/response definitions
- **RequestConfig**: HTTP request configuration (method, URL, headers, body, query)
- **ResponseMapping**: Response extraction and field mapping rules
- **PaginationConfig**: Pagination strategy configuration

### Engine Services
- **ExecutionEngine**: Orchestrates the execution flow (auth → request → response mapping)
- **AuthStep**: Handles authentication logic and context building
- **HttpStep**: Executes HTTP requests with template interpolation
- **ConnectorRegistry**: In-memory storage for registered connectors

### Utilities
- **TemplateUtil**: Resolves `{{ variable }}` placeholders with context values
- **JsonPathUtil**: Extracts and maps response data using JsonPath expressions

## 🛠️ Technology Stack

- **Java 17**
- **Spring Boot 3.5.6**
- **Spring WebFlux** (Reactive HTTP client)
- **JsonPath** (Response parsing and extraction)
- **Jackson** (JSON serialization/deserialization)
- **Maven** (Build tool)

## 🚦 Quick Start

### Prerequisites
- Java 17 or higher
- Maven 3.6+

### Build and Run

```bash
# Build the project
./mvnw clean install

# Run the application
./mvnw spring-boot:run
```

The application will start on port 8080 (configurable in `application.properties`).

### Register Your First Connector

```bash
curl -X POST http://localhost:8080/connectors \
  -H "Content-Type: application/json" \
  -d @harrypotter-spells.json
```

### Execute an Operation

```bash
# GET operation
curl http://localhost:8080/execute/harrypotter-spells/listSpells

# POST operation with body
curl -X POST http://localhost:8080/execute/omdb/buscarFilme \
  -H "Content-Type: application/json" \
  -d '{"imdbId": "tt0372784"}'
```

## 📚 Documentation

- **[Configuration Guide](docs/CONFIGURATION_GUIDE.md)**: Detailed guide for creating connector configurations
- **[API Usage](docs/API_USAGE.md)**: REST API endpoints and usage examples
- **[Examples](docs/EXAMPLES.md)**: Real-world connector configuration examples
- **[Improvements TODO](docs/IMPROVEMENTS_TODO.md)**: Planned enhancements and future features

## 🔍 Example Connector Configuration

```json
{
  "version": "1.0",
  "id": "omdb",
  "name": "OMDb API",
  "runtime": {
    "baseUrl": "https://www.omdbapi.com",
    "policies": {
      "timeoutMs": 5000,
      "retry": { "maxAttempts": 2, "backoffMs": 200 }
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
        "map": {
          "titulo": "$.Title",
          "ano": "$.Year",
          "diretor": "$.Director"
        }
      }
    }
  ]
}
```

## 🤝 Use Cases

- **API Gateway/Proxy**: Unified interface for multiple external APIs
- **Integration Platform**: Connect disparate systems without custom code
- **API Aggregation**: Combine data from multiple sources
- **Legacy System Integration**: Modernize access to older APIs
- **Multi-tenant SaaS**: Each tenant can have custom API connectors

## 📄 License

This project is licensed under the terms specified in the pom.xml file.

## 🙏 Acknowledgments

- Built with Spring Boot framework
- Uses JsonPath for response parsing
- Reactive programming with Project Reactor
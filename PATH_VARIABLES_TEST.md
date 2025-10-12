# Path Variables Testing Guide

## Problema identificado:

Pela sua configuração JSON:
```json
{
  "id": "countries-api", // ← connector ID
  "operations": [
    {
      "id": "name", // ← operation ID  
      "request": {
        "url": "/name/{{ input.name }}" // ← precisa do input.name
      }
    }
  ]
}
```

## ❌ Chamada ERRADA (sem path variable):
```bash
curl "http://localhost:8080/execute/countries-api/name"
```
**Resultado:** `GET /name/{{ input.name }}` (template não substituído)

## ✅ Chamada CORRETA (com path variable):
```bash
curl "http://localhost:8080/execute/countries/name/brasil"
```
**Resultado esperado:** `GET /name/brasil` (template substituído corretamente)

## ✅ Alternativa com query parameter:
```bash
curl "http://localhost:8080/execute/countries/name?name=brasil"
```
**Resultado esperado:** `GET /name/brasil` (template substituído via query param)

## 🔧 Debug: Verificar logs

Após a chamada `/execute/countries/name/brasil`, você deve ver logs como:

```
[ExecutionController] Extracting path variables from fullPath: /execute/countries/name/brasil with basePath: /execute/countries/name/
[ExecutionController] Path part to extract: 'brasil'
[ExecutionController] Added path variable: name = brasil (also as pathVar0, id, name)
[ExecutionController] Final extracted path variables: {name=brasil, pathVar0=brasil, id=brasil}
[ExecutionController] All parameters (query + path): {name=brasil, pathVar0=brasil, id=brasil}
[TemplateUtil] Resolving templates in text: '/name/{{ input.name }}' with context: {input={name=brasil, pathVar0=brasil, id=brasil}}
[TemplateUtil] Template resolution successful: '/name/{{ input.name }}' -> '/name/brasil'
[HttpStep] GET https://restcountries.com/v3.1/name/brasil
```

**Se não vir esses logs:** A aplicação precisa ser reiniciada para aplicar as mudanças de código.

## 1. Registre o conector de países:

```bash
curl -X POST http://localhost:8080/connectors \
  -H "Content-Type: application/json" \
  -d '{
    "id": "countries-api",
    "name": "Countries API",
    "description": "API to get information about countries",
    "runtime": {
      "baseUrl": "https://restcountries.com/v3.1"
    },
    "operations": [
      {
        "id": "getCountryByName",
        "request": {
          "method": "GET",
          "url": "/name/{{ input.name }}"
        },
        "response": {
          "extract": "$[0]",
          "map": {
            "name": "$.name.common",
            "capital": "$.capital[0]",
            "population": "$.population",
            "region": "$.region"
          }
        }
      }
    ]
  }'
```

## 2. Teste com path variable (forma correta):

```bash
curl "http://localhost:8080/execute/countries-api/getCountryByName/brazil"
```

Isso deve resultar em uma chamada para: `https://restcountries.com/v3.1/name/brazil`

## 3. Verificar logs:

Procure no console por logs como:
```
[ExecutionController] Extracting path variables from fullPath: /execute/countries-api/getCountryByName/brazil
[ExecutionController] Added path variable: name = brazil
```

## 4. Teste alternativo usando query parameter (forma antiga):

```bash
curl "http://localhost:8080/execute/countries-api/getCountryByName?name=brazil"
```

## 5. Debug adicional:

Se ainda não funcionar, ative logs DEBUG adicionando no application.properties:
```
logging.level.com.seaspace.connector=DEBUG
```
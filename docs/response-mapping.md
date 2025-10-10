# Response mapping cheatsheet

This project supports two ways to devolver dados de uma API externa dentro de uma operação:

1. **Extrair tudo** – quando o campo `response.extract` é definido como `"$.[*]"`, o conector simplesmente repassa a resposta inteira, sem nenhum filtro adicional.
2. **Mapear campos específicos** – quando `response.map` está presente, cada chave do mapa indica qual parte da resposta deve ser retornada.

## Exemplos básicos

```json
"response": {
  "extract": "$.[*]"
}
```

O exemplo acima devolve exatamente o payload da API (objetos, arrays, valores primitivos etc.).

Para mapear campos simples:

```json
"response": {
  "map": {
    "title": "$.Title",
    "year": "$.Year"
  }
}
```

## Mapeando listas e objetos aninhados

Quando um campo é uma lista de objetos, é possível extrair cada item e aplicar um segundo mapa dentro dele usando `extract` e `map` aninhados:

```json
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
```

O resultado será semelhante a:

```json
{
  "title": "Guardians of the Galaxy Vol. 2",
  "ratings": [
    { "source": "Internet Movie Database", "value": "7.6/10" },
    { "source": "Rotten Tomatoes", "value": "85%" },
    { "source": "Metacritic", "value": "67/100" }
  ]
}
```

Se você quiser apenas os valores primitivos da lista (por exemplo, somente os nomes das fontes), basta definir apenas o `extract`:

```json
"response": {
  "map": {
    "ratingSources": {
      "extract": "$.Ratings[*].Source"
    }
  }
}
```

Isso retornará:

```json
{
  "ratingSources": [
    "Internet Movie Database",
    "Rotten Tomatoes",
    "Metacritic"
  ]
}
```

> Dica: todas as expressões usam [JsonPath](https://github.com/json-path/JsonPath), então é possível utilizar filtros e índices conforme necessário.


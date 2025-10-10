# Authentication cheatsheet

Os conectores podem (ou não) executar uma etapa de autenticação antes das operações.
Este guia resume os cenários mais comuns e como reaproveitar os dados de `auth`
dentro das chamadas de `operations`.

## Quando não há autenticação

Se o conector não precisar autenticar, basta omitir o bloco `auth` ou definir um
objeto vazio:

```json
"auth": {}
```

A engine interpreta esse valor como `none`, portanto nenhuma chamada extra é
executada. As operações continuam funcionando normalmente.

## Reaproveitando dados de autenticação

Os campos definidos em `auth.request` ficam disponíveis para interpolação dentro
das operações por meio de expressões `{{ auth... }}`. Isso vale para headers,
query params e também para o corpo da requisição. Além disso, o resultado da
chamada de autenticação é exposto em `auth.response` (quando a resposta é JSON)
e o token extraído fica disponível diretamente em `auth.token`.

Por exemplo, o cURL abaixo representa um fluxo *client credentials* no Bandcamp:

```bash
curl --location 'https://bandcamp.com/oauth_token' \
  --header 'Content-Type: application/x-www-form-urlencoded' \
  --data-urlencode 'grant_type=client_credentials' \
  --data-urlencode 'client_id=29' \
  --data-urlencode 'client_secret=CuBFGlv2DGUrAJr+rTAcKMcwv9Se0lK4fBxxvM0pusU3D'
```

Para modelar isso no conector e reaproveitar os mesmos dados em outras operações:

```json
"auth": {
  "type": "custom-call",
  "request": {
    "method": "POST",
    "url": "/oauth_token",
    "headers": [
      { "name": "Content-Type", "value": "application/x-www-form-urlencoded" }
    ],
    "body": {
      "grant_type": "client_credentials",
      "client_id": "29",
      "client_secret": "CuBFGlv2DGUrAJr+rTAcKMcwv9Se0lK4fBxxvM0pusU3D"
    }
  },
  "response": {
    "token": "$.access_token"
  }
}
```

Depois, qualquer operação pode reaproveitar os valores com placeholders como
`{{ auth.request.body.client_id }}` ou `{{ auth.request.body.client_secret }}`.
Se algum endpoint precisar do token cru, basta usar `{{ auth.token }}`. Para
acessar outros campos retornados pela autenticação, utilize `{{ auth.response... }}`.

## Exemplo com credenciais de usuário

Para fluxos de login que recebem usuário/senha em JSON (como o cURL abaixo):

```bash
curl --location 'https://tourist.com/api/v1/token' \
  --header 'Content-Type: application/json' \
  --data '{
    "username":"mockedUser",
    "password":"mockedPass"
  }'
```

A configuração segue o mesmo padrão:

```json
"auth": {
  "type": "custom-call",
  "request": {
    "method": "POST",
    "url": "/api/v1/token",
    "headers": [
      { "name": "Content-Type", "value": "application/json" }
    ],
    "body": {
      "username": "mockedUser",
      "password": "mockedPass"
    }
  },
  "response": {
    "token": "$.token"
  }
}
```

E uma operação pode reaproveitar as mesmas credenciais caso o endpoint
precise delas novamente:

```json
"operations": [
  {
    "id": "listaReservas",
    "request": {
      "method": "GET",
      "url": "/api/v1/reservas",
      "headers": [
        { "name": "X-Client-Id", "value": "{{ auth.request.body.username }}" }
      ]
    }
  }
]
```

Assim, basta atualizar o bloco `auth` uma vez para que todas as operações
reaproveitem os mesmos valores.

## Exemplo completo com reuso do token

O snippet abaixo reproduz o fluxo da API Escuelajs mencionado na solicitação.
Primeiro autenticamos via `/auth/login` e depois reaproveitamos o token e os
demais campos nas operações seguintes:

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
      "id": "get",
      "request": {
        "method": "GET",
        "url": "/auth/profile",
        "headers": [
          { "name": "X-Reuse-Token", "value": "{{ auth.token }}" },
          { "name": "X-Raw-Token", "value": "{{ auth.response.access_token }}" }
        ]
      },
      "response": {
        "map": {
          "email": "$.email",
          "name": "$.name"
        }
      }
    }
  ]
}
```

Observe que, além do cabeçalho `Authorization` adicionado automaticamente, os
placeholders reaproveitam tanto o token (`{{ auth.token }}`) quanto o valor
bruto retornado em `auth.response`.

## Reutilizando tokens sem o prefixo `Bearer`

Algumas integrações esperam que o cabeçalho `Authorization` contenha apenas o
token retornado no fluxo de autenticação (sem o prefixo `Bearer`). Sempre que
o conector declarar explicitamente um cabeçalho `Authorization`, a engine usa o
valor informado e não adiciona o prefixo automaticamente. Isso permite
modelar cenários como o da Datarisk, em que o token deve ser enviado cru:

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
        "clientId": "duRO4FL7qQ1sb0EDOuSS2YilAGiLJMK4",
        "clientSecret": "m8d32EnpDd9U_k-hUneUfHkFHUpNem1-8Oh-Mqeh5fmrdVydPhB8gcWpUunVym7E"
      }
    },
    "response": {
      "token": "$.token",
      "expiresIn": "$.expiresIn"
    }
  },
  "operations": [
    {
      "id": "bet",
      "request": {
        "method": "POST",
        "url": "/score/bet/v1",
        "headers": [
          { "name": "accept", "value": "application/json" },
          { "name": "content-type", "value": "application/json" },
          { "name": "Authorization", "value": "{{ auth.token }}" }
        ],
        "body": {
          "cpf": "{{ input.cpf }}"
        }
      },
      "response": {
        "map": {
          "cpf": "$.cpf"
        }
      }
    }
  ]
}
```

Os valores de `auth.response` continuam disponíveis para interpolação
(`{{ auth.response.expiresIn }}`). Além disso, o mapa `input` agora reúne tanto
os parâmetros de consulta quanto o corpo recebido pela chamada ao conector, de
forma que os placeholders (`{{ input.cpf }}`) funcionam para dados enviados via
query string ou JSON.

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
query params e também para o corpo da requisição.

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

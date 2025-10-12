# MongoDB Integration Setup

Este projeto agora suporta persistência MongoDB para configurações de conectores.

## Configuração do MongoDB

### 1. Instalação Local do MongoDB

```bash
# Windows (via Chocolatey)
choco install mongodb

# macOS (via Homebrew)
brew tap mongodb/brew
brew install mongodb-community

# Linux (Ubuntu/Debian)
sudo apt-get install mongodb
```

### 2. Iniciar o MongoDB

```bash
# Windows
mongod --dbpath C:\data\db

# macOS/Linux
sudo systemctl start mongod
# ou
mongod --dbpath /usr/local/var/mongodb
```

### 3. Configuração da Aplicação

As configurações estão em `application.properties`:

```properties
# MongoDB Configuration
spring.data.mongodb.uri=mongodb://localhost:27017/connector-engine
spring.data.mongodb.auto-index-creation=true
```

## Funcionalidades Implementadas

### ✅ Storage Persistente
- **Antes**: Conectores armazenados em-memory com `ConcurrentHashMap`
- **Agora**: Persistência MongoDB com versionamento automático

### ✅ Versionamento de Conectores
- Cada atualização cria uma nova versão
- Histórico completo de mudanças preservado
- Soft delete (marca como inativo ao invés de deletar)

### ✅ Audit Trail
- `createdAt` / `updatedAt` automáticos
- `createdBy` / `updatedBy` para rastrear usuários
- `changeDescription` para documentar mudanças
- `previousVersion` para linkagem entre versões

### ✅ CRUD Completo
- **POST** `/connectors` - Criar/Registrar conector
- **GET** `/connectors/{id}` - Buscar conector ativo
- **PUT** `/connectors/{id}` - Atualizar conector (cria nova versão)
- **DELETE** `/connectors/{id}` - Soft delete do conector
- **GET** `/connectors/{id}/versions` - Histórico de versões
- **GET** `/connectors` - Listar todos conectores ativos
- **DELETE** `/connectors/{id}/hard` - Delete permanente (todas as versões)

## Estrutura do Documento MongoDB

```json
{
  "_id": "ObjectId",
  "connectorId": "my-api",
  "version": 1,
  "createdAt": "2025-10-10T21:30:00",
  "updatedAt": "2025-10-10T21:30:00",
  "createdBy": "user@example.com",
  "updatedBy": "user@example.com",
  "config": {
    "id": "my-api",
    "name": "My API Connector",
    "version": "1.0",
    "runtime": { ... },
    "auth": { ... },
    "operations": [ ... ]
  },
  "active": true,
  "changeDescription": "Initial connector registration",
  "previousVersion": null
}
```

## Compatibilidade

### Fallback Automático
- Se MongoDB não estiver disponível, a aplicação usa `InMemoryConnectorRegistry`
- `@ConditionalOnMissingBean` garante que apenas uma implementação seja ativa

### Migração Transparente
- APIs existentes continuam funcionando normalmente
- Nenhuma quebra de compatibilidade
- Controllers existentes usam a interface `ConnectorRegistry`

## Usando MongoDB

### Desenvolvimento Local
1. Inicie o MongoDB: `mongod`
2. Inicie a aplicação: `./mvnw spring-boot:run`
3. A aplicação automaticamente usará MongoDB

### Produção
Configure a URI do MongoDB em `application.properties` ou variáveis de ambiente:

```properties
spring.data.mongodb.uri=mongodb://user:password@host:port/database
```

## Exemplos de Uso

### Criar Conector com Metadata
```bash
curl -X POST http://localhost:8080/connectors \
  -H "Content-Type: application/json" \
  -d '{"id": "my-api", "name": "My API", ...}'
```

### Ver Histórico de Versões
```bash
curl http://localhost:8080/connectors/my-api/versions
```

### Listar Todos Conectores
```bash
curl http://localhost:8080/connectors
```

## Benefícios Alcançados

- ✅ **Persistência**: Conectores sobrevivem a reinicializações
- ✅ **Versionamento**: Histórico completo de mudanças
- ✅ **Audit Trail**: Rastreamento de quem/quando/o que mudou
- ✅ **Escalabilidade**: MongoDB suporta alta concorrência
- ✅ **Backup/Restore**: Fácil backup dos dados de configuração
- ✅ **Consultas Avançadas**: Filtros, agregações, índices
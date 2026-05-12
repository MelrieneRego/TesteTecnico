# Biblioteca de Livros API

Microsserviço REST para gerenciamento de uma biblioteca de livros, desenvolvido com Java 21, Spring Boot 3, MongoDB e Redis.

## Stack

| Tecnologia | Versão |
|
| Java | 21 |
| Spring Boot | 3.3.5 |
| Spring Data MongoDB | via Spring Boot |
| Spring Data Redis | via Spring Boot |
| Maven | 3.9+ |
| Lombok | via Spring Boot |
| ModelMapper | 3.2.1 |
| SpringDoc OpenAPI | 2.6.0 |
| JUnit 5 + Mockito | via Spring Boot |
| Testcontainers | 1.20.3 |

---

## Pré-requisitos

- Java 21+
- Maven 3.9+
- Docker (para MongoDB e Redis)

---

## Como rodar

### 1. Subir as dependências com Docker

```bash
docker run -d --name mongo -p 27017:27017 mongo:7.0
docker run -d --name redis -p 6379:6379 redis:7
```

### 2. Executar a aplicação

```bash
mvn spring-boot:run
```

A API estará disponível em `http://localhost:8080`.

### Variáveis de ambiente (opcional)

| Variável | Padrão | Descrição |
|
| `MONGODB_URI` | `mongodb://localhost:27017/biblioteca` | URI de conexão com o MongoDB |
| `REDIS_HOST` | `localhost` | Host do Redis |
| `REDIS_PORT` | `6379` | Porta do Redis |
| `REDIS_PASSWORD` | _(vazio)_ | Senha do Redis |

---

## Documentação da API

Após iniciar a aplicação, acesse o Swagger UI:

```
http://localhost:8080/swagger-ui.html
```

---

## Endpoints

| Método | Endpoint | Descrição |
|
| `POST` | `/livros` | Cria um novo livro |
| `GET` | `/livros/{id}` | Busca livro por ID (com cache Redis) |
| `GET` | `/livros` | Lista livros com paginação e filtro por gênero |
| `PUT` | `/livros/{id}` | Atualiza um livro e invalida o cache |
| `DELETE` | `/livros/{id}` | Remove um livro e invalida o cache |

### Parâmetros de paginação — `GET /livros`

| Parâmetro | Tipo | Padrão | Descrição |
|
| `pagina` | `int` | `0` | Número da página |
| `tamanho` | `int` | `10` | Itens por página (máx. 100) |
| `genero` | `enum` | — | Filtro por gênero literário |

### Gêneros disponíveis

`FICCAO_CIENTIFICA` · `FANTASIA` · `ROMANCE` · `TERROR` · `BIOGRAFIA` · `HISTORIA` · `TECNOLOGIA` · `INFANTIL`

### Exemplos de requisição

**Criar livro**
```bash
curl -X POST http://localhost:8080/livros \
  -H "Content-Type: application/json" \
  -d '{
    "titulo": "Clean Code",
    "autor": "Robert C. Martin",
    "isbn": "978-0132350884",
    "anoPublicacao": 2008,
    "genero": "TECNOLOGIA",
    "disponivel": true
  }'
```

**Listar com filtro**
```bash
curl "http://localhost:8080/livros?pagina=0&tamanho=10&genero=TECNOLOGIA"
```

### Formato de erro

```json
{
  "codigo": "LIVRO_NAO_ENCONTRADO",
  "mensagem": "Livro com id '123' não encontrado.",
  "timestamp": "2025-04-27T14:30:00"
}
```

---

## Testes

### Executar todos os testes

```bash
mvn clean verify
```

O Testcontainers sobe automaticamente um container MongoDB real durante os testes de integração. O Redis é iniciado via instância embutida na porta `6370`.

### Relatório de cobertura

Após executar os testes, o relatório JaCoCo estará em:

```
target/site/jacoco/index.html
```

A cobertura mínima configurada é 80% o build falha se não atingida.

---

## Arquitetura

```
Controller → Service → Repository → MongoDB
               ↕
            Redis (Cache)
```

| Camada | Responsabilidade |
|---|---|
| **Controller** | Orquestra requisições HTTP, validação de entrada via `@Valid`, documentação OpenAPI |
| **Service** | Regras de negócio, validações server-side, integração com cache |
| **Repository** | Acesso ao MongoDB via Spring Data |
| **Domain** | Entidade `Livro` anotada com `@Document`, enum `GeneroPojo` |
| **DTO** | `record`s Java 21 para entrada (`LivroRequestDTO`) e saída (`LivroResponseDTO`) |

### Cache Redis

- **Chave:** `biblioteca:livro:{id}`
- **TTL:** 10 minutos
- **Invalidação:** automática em `PUT` e `DELETE` via `@CacheEvict`

---

## Decisões técnicas

- **`record` para DTOs:** imutabilidade nativa do Java 21, sem boilerplate
- **Validação do ano no compact constructor do record:** garante que a regra de negócio é aplicada antes mesmo de chegar ao Service
- **`@Indexed(unique = true)` no ISBN:** unicidade garantida a nível de banco, além da validação no Service
- **`@EnableMongoAuditing`:** preenchimento automático de `dataInclusao` e `dataAtualizacao`
- **Credenciais via variáveis de ambiente:** nenhuma senha ou URI hardcoded no código ou nos arquivos de configuração
- **Stack traces nunca expostos:** `server.error.include-stacktrace: never` + `@RestControllerAdvice` com mensagens genéricas e IDs de correlação UUID para rastreabilidade interna

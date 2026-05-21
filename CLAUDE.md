# SchemaSync — Architectural Documentation

> **REGRA:** Leia este arquivo antes de modificar qualquer código.  
> Este documento é a fonte da verdade para arquitetura, convenções e decisões técnicas.

---

## Visão Geral

**SchemaSync** é um engine de análise de risco para migrations SQL.  
Dado um script de migration, o sistema detecta operações destrutivas (DROP TABLE, DROP COLUMN, TRUNCATE),  
classifica violações por severidade e persiste o resultado para auditoria.

**Stack:**  
- Java 21 + Spring Boot 3.2  
- PostgreSQL (produção) / Testcontainers PostgreSQL (testes)  
- Flyway (gerência o schema do próprio SchemaSync)  
- JSQLParser 4.9 (camada infrastructure apenas)  
- JUnit 5 + Testcontainers + jqwik + p6spy

---

## Arquitetura: Clean Architecture

```
┌─────────────────────────────────────────────┐
│              presentation (vazia)            │  ← Sprint 1: sem endpoints REST
├─────────────────────────────────────────────┤
│              application                     │  ← Use cases / orquestração
├─────────────────────────────────────────────┤
│              infrastructure                  │  ← JSQLParser, JPA, Flyway, adapters
├─────────────────────────────────────────────┤
│              domain  ← NÚCLEO PURO           │  ← Entidades, portos, serviços de domínio
└─────────────────────────────────────────────┘
```

### Regra de Dependência (OBRIGATÓRIA)

```
presentation → application → infrastructure → domain
```

- **domain** não importa nada além de `java.*` e `jakarta.*`  
- **domain** NUNCA conhece JSQLParser, Spring, JPA ou qualquer framework  
- **infrastructure** implementa os ports definidos no domain  
- **application** coordena domain + infrastructure via injeção de dependência  

Violação desta regra → **PR rejeitado**.

---

## Estrutura de Pacotes

```
com.schemasync/
├── SchemaSyncApplication.java
│
├── domain/
│   ├── model/
│   │   ├── Migration.java               # Aggregate root
│   │   ├── MigrationAnalysis.java       # Value object — resultado da análise
│   │   ├── RiskViolation.java           # Value object — violação individual
│   │   └── Severity.java               # Enum: BREAKING / WARNING / INFO
│   ├── port/
│   │   ├── MigrationParser.java         # Interface: parse(Migration) → MigrationAnalysis
│   │   └── MigrationRepository.java     # Interface: persistência do aggregate
│   └── service/
│       └── MigrationAnalysisService.java
│
├── application/
│   └── usecase/
│       └── AnalyzeMigrationUseCase.java
│
└── infrastructure/
    ├── parser/
    │   ├── SqlMigrationParser.java       # Implementa MigrationParser — JSQLParser aqui
    │   └── DestructiveOperationDetector.java
    ├── persistence/
    │   ├── MigrationJpaRepository.java   # Spring Data JPA
    │   ├── MigrationEntity.java
    │   └── RiskViolationEntity.java
    └── config/
        └── InfrastructureConfig.java
```

---

## Regras de Dependência por Camada

| Camada | Pode importar | PROIBIDO importar |
|--------|--------------|-------------------|
| `domain` | `java.*`, `jakarta.persistence.*` (anotações JPA só em entidades) | JSQLParser, Spring, qualquer framework |
| `application` | `domain.*`, Spring annotations | JSQLParser, JPA direto |
| `infrastructure` | `domain.*`, `application.*`, JSQLParser, Spring Data | — |
| `presentation` | `application.*` | `domain.*`, `infrastructure.*` direto |

> **Nota sobre JPA no domain:** As entidades JPA (`@Entity`) ficam em `infrastructure/persistence/`.  
> O domain model (`Migration`, `RiskViolation`) são POJOs/records puros.

---

## Schema do Banco de Dados

### Tabela `migrations`
| Coluna | Tipo | Descrição |
|--------|------|-----------|
| id | UUID PK | Identificador único |
| version | VARCHAR(50) | Ex: "V1", "V2__add_users" |
| description | TEXT | Descrição legível |
| script | TEXT | Conteúdo SQL bruto |
| checksum | VARCHAR(64) | SHA-256 do script |
| status | VARCHAR(20) | PENDING/APPLIED/FAILED/ROLLED_BACK |
| applied_at | TIMESTAMPTZ | Quando foi aplicado |
| created_at | TIMESTAMPTZ | Quando foi criado |

### Tabela `risk_violations`
| Coluna | Tipo | Descrição |
|--------|------|-----------|
| id | UUID PK | Identificador único |
| migration_id | UUID FK | Referência à migration |
| statement_index | INT | Índice do statement no script |
| original_sql | TEXT | SQL original do statement |
| severity | VARCHAR(20) | BREAKING / WARNING / INFO |
| description | TEXT | Descrição da violação |
| created_at | TIMESTAMPTZ | Timestamp da detecção |

---

## Convenções de Teste

### REGRAS OBRIGATÓRIAS
1. **Proibido SQL inline nos testes** — todo SQL deve vir de arquivos `.sql` reais
2. Arquivos SQL ficam em `src/test/resources/migrations/`
3. Testes de integração usam Testcontainers + PostgreSQL real (não H2)
4. P6Spy deve estar ativo nos testes de integração para detectar N+1
5. Testes unitários do domínio não precisam de Spring context

### Convenção de Nomenclatura
- `*Test.java` → testes unitários (sem Spring context)
- `*IT.java` → testes de integração (Testcontainers, carrega Spring context)

### Arquivos SQL de Fixture
```
src/test/resources/migrations/
├── drop_table.sql         # DROP TABLE — espera BREAKING
├── drop_column.sql        # ALTER TABLE ... DROP COLUMN — espera BREAKING  
├── truncate_table.sql     # TRUNCATE — espera WARNING
├── safe_add_column.sql    # ALTER TABLE ... ADD COLUMN — zero violações
├── safe_create_table.sql  # CREATE TABLE — zero violações
└── mixed_operations.sql   # Mix: operações seguras + destrutivas
```

---

## ADRs — Architecture Decision Records

### ADR-001: JSQLParser para parsing SQL (em vez de regex)

**Status:** Aceito  
**Data:** 2026-05  
**Contexto:** Precisamos detectar operações SQL destrutivas de forma confiável.  
**Decisão:** Usar JSQLParser 4.9 para parsing AST do SQL.  
**Justificativa:**
- Regex não distingue `DROP TABLE` em comentários vs. código real
- JSQLParser suporta dialetos PostgreSQL, MySQL, Oracle
- API de visitor permite extensão futura para novos detectores
- Versão 4.9 é compatível com Java 21

**Consequências:** JSQLParser fica EXCLUSIVAMENTE na camada `infrastructure`.  
O domain define apenas a interface `MigrationParser` — sem conhecimento do parser.

---

### ADR-002: Testcontainers em vez de H2

**Status:** Aceito  
**Data:** 2026-05  
**Contexto:** Precisamos de testes de integração confiáveis para o schema PostgreSQL.  
**Decisão:** Usar Testcontainers com PostgreSQL real nos testes de integração.  
**Justificativa:**
- H2 tem dialeto diferente do PostgreSQL (problemas com UUID, TIMESTAMPTZ, ENUMs)
- Testcontainers garante paridade com produção
- Flyway migrations são testadas no banco real
- Docker disponível no CI (GitHub Actions)

**Consequências:** Testes de integração requerem Docker. CI deve ter Docker disponível.

---

### ADR-003: Flyway gerenciando o schema do próprio SchemaSync

**Status:** Aceito  
**Data:** 2026-05  
**Contexto:** O SchemaSync analisa migrations de outros projetos. Como gerenciar o próprio schema?  
**Decisão:** Usar Flyway para versionar o schema interno do SchemaSync.  
**Justificativa:**
- Dogfooding: o produto usa a própria abordagem que promove
- Garante migrations reproduzíveis em dev/staging/prod
- `ddl-auto: validate` no JPA (nunca `create-drop` em produção)
- Baseline-on-migrate = false (schema começa do zero)

**Consequências:** Toda mudança no schema requer nova migration Flyway versionada.

---

### ADR-004: jqwik para testes baseados em propriedades

**Status:** Aceito  
**Data:** 2026-05  
**Contexto:** Value objects do domínio (`RiskViolation`, `MigrationAnalysis`) precisam de cobertura de edge cases.  
**Decisão:** Usar jqwik para property-based testing nos value objects do domain.  
**Justificativa:**
- JUnit 5 parametrized tests cobrem casos conhecidos — jqwik descobre casos desconhecidos
- Edge cases em strings SQL (vazio, unicode, muito longo) são difíceis de prever
- Integração natural com JUnit 5 (anotação `@Property`)

**Consequências:** jqwik como dependência de teste. Testes de propriedade em `domain/model/`.

---

### ADR-005: Parseamento SQL múltiplo para isolamento arquitetural no Chain of Responsibility
**Status:** Aceito  
**Data:** 2026-05  
**Contexto:** A engine de análise (`RiskAnalysisEngine`) reside na camada `application` e orquestra múltiplos detectores (Chain of Responsibility). Os detectores concretos residem na `infrastructure` e usam JSQLParser. O AST do JSQLParser não pode vazar para a `application`.  
**Decisão:** Cada detector concreto na `infrastructure` é responsável por fazer o parse do script SQL da `Migration` isoladamente, em vez de compartilhar uma única árvore AST via `application`.  
**Justificativa:**
- Evita que qualquer interface da `application` dependa de objetos do JSQLParser (`Statement`, `ASTNode`, etc.).
- Preserva a regra absoluta de que `application` e `domain` não conhecem frameworks ou bibliotecas de infraestrutura.
- A penalidade de performance de fazer o parse da string SQL múltiplas vezes é insignificante no contexto de uma engine backend rodando assincronamente ou em pipelines de CI/CD.
**Consequências:** Cada detector (`AlterTypeDetector`, etc.) chamará `CCJSqlParserUtil.parseStatements(sql)`. A engine na aplicação trafega apenas objetos de domínio (`Migration`) e tipos primitivos (`rowCount`).

---

### ADR-006: Autenticação JWT Stateless com Bcrypt
**Status:** Aceito  
**Data:** 2026-05  
**Contexto:** O sistema precisa de autenticação para proteger o acesso aos projetos e histórico de análise.  
**Decisão:** Usar Spring Security com tokens JWT stateless (sem armazenamento de sessão) e Bcrypt para hashing de senhas.  
**Justificativa:**  
- JWT stateless escala horizontalmente e não requer state store (ex: Redis).  
- Bcrypt é a restrição arquitetural aprovada para hash.  
**Consequências:** Filtros JWT customizados no pipeline do Spring Security; senhas criptografadas antes da persistência.

---

### ADR-007: Isolamento Multitenant em Nível de Aplicação
**Status:** Aceito  
**Data:** 2026-05  
**Contexto:** Usuários diferentes não podem acessar dados uns dos outros, porém Row-Level Security (RLS) não foi adotado por restrição.  
**Decisão:** Fazer a checagem de locação (Tenant Isolation) no nível de `application` (`ProjectUseCase`), comparando o `user_id` extraído do JWT (contexto de segurança) com o `user_id` dono do projeto sendo acessado.  
**Justificativa:**  
- Simplicidade operacional sem configuração complexa de banco de dados.  
- Testável via unit/integration tests sem scripts específicos de infra.  
**Consequências:** Todos os acessos a dados do usuário devem passar pela checagem de projeto/tenant via application.

---

## Como Rodar Localmente

```bash
# Compilar e testar (requer Docker para Testcontainers)
mvn clean verify

# Apenas testes unitários (sem Docker)
mvn test -Dgroups="unit"

# Relatório de cobertura
open target/site/jacoco/index.html

# Análise de segurança
mvn dependency-check:check
mvn spotbugs:gui
```

---

## Qualidade de Código

| Gate | Ferramenta | Threshold |
|------|-----------|-----------|
| Cobertura domain+infra | JaCoCo | ≥ 80% |
| Vulnerabilidades CVE | OWASP Dependency-Check | CVSS ≥ 7 → falha |
| Imagem Docker | Trivy | CRITICAL → falha |
| Secrets em código | GitLeaks | qualquer → falha |
| Bugs estáticos | SpotBugs | HIGH → falha |
| N+1 queries | p6spy | detectado nos ITs |

---

## Erros Conhecidos e Como Evitá-los

### [2026-05-21] Erro: JWT secret com valor default hardcoded
**O que aconteceu:** `JwtService` tinha `@Value("${jwt.secret:defaultSecretKeyWith...}")` — se `JWT_SECRET` não fosse definido em produção, a chave padrão conhecida seria usada.
**Por que:** Default do `@Value` silencia o erro de inicialização.
**Como prevenir:** NUNCA usar default em `@Value` para secrets. Usar `${JWT_SECRET}` (sem fallback) — a app falha ao iniciar com mensagem clara se a variável não estiver definida.
**Padrão adotado:** `jwt.secret: ${JWT_SECRET}` no application.yml; `jwt.expiration` pode ter default pois não é secret.

---

### [2026-05-21] Erro: Violação de arquitetura — application importando infrastructure
**O que aconteceu:** `AuthUseCase` importava `JwtService` e `UserDetailsImpl` da camada `infrastructure.security`, violando a regra de dependência.
**Por que:** Adicionado sem atenção às regras de camada.
**Como prevenir:** Para qualquer serviço de infrastructure usado pela camada application, criar uma interface em `application.port` e injetá-la. Usar a interface, nunca a implementação concreta.
**Padrão adotado:** Interface `TokenService` em `application.port`; `JwtService` implementa ela; `AuthUseCase` injeta apenas `TokenService`.

---

### [2026-05-21] Erro: N+1 queries em findAllByProjectId
**O que aconteceu:** `MigrationAnalysisRecordEntity.violations` é `@OneToMany(LAZY)`. `findAllByProjectId()` retornava N registros e ao mapear cada um acessava violations, causando N queries adicionais.
**Por que:** `@OneToMany` default é LAZY; ao iterar na camada de adapter ainda está na transação, então lazy load funciona mas gera N+1.
**Como prevenir:** Sempre adicionar `@EntityGraph(attributePaths = "violations")` em queries de lista que precisam dos filhos. Verificar com p6spy nos testes de integração.
**Padrão adotado:** Repositórios com `findAll*ByProjectId` usam `@EntityGraph` para os relacionamentos que serão acessados na conversão para domain.

---

### [2026-05-21] Erro: Checksum hardcoded como string literal
**O que aconteceu:** `AnalyzeAndPersistMigrationUseCase` criava `Migration.create(..., "checksum")` — o campo checksum era uma string literal inútil.
**Por que:** Placeholder deixado durante desenvolvimento.
**Como prevenir:** Qualquer campo que represente um digest/hash deve ser calculado. SHA-256 do script via `MessageDigest.getInstance("SHA-256")`.
**Padrão adotado:** `sha256(script)` calculado na `AnalyzeAndPersistMigrationUseCase` antes de criar o objeto `Migration`.

---

### [2026-05-21] Erro: getUserId() duplicado em controllers
**O que aconteceu:** `ProjectController` e `MigrationController` tinham cópias idênticas de `getUserId()` que importavam `UserDetailsImpl` de infrastructure.
**Por que:** Copy-paste sem extrair a lógica comum.
**Como prevenir:** Lógica de extração de contexto de segurança centralizada em `SecurityContextHelper` package-private na camada presentation.

---

## Padrões do Projeto

### Padrão: TokenService para geração de JWT
A interface `TokenService` em `application.port` abstrai a geração de tokens. `JwtService` em `infrastructure.security` implementa ela.
`AuthUseCase` recebe `TokenService` via injeção — zero acoplamento com a implementação JWT.

### Padrão: Validação de entrada em controllers
Todo `@RequestBody` usa `@Valid`. Records de request usam `@NotBlank`, `@Size` etc. `GlobalExceptionHandler` traduz `MethodArgumentNotValidException` para HTTP 400.
`pom.xml` deve ter `spring-boot-starter-validation` (não incluído pelo spring-boot-starter-web).

### Padrão: Upload de arquivo SQL
`MigrationController.validateSqlFile()` verifica: não-vazio, extensão `.sql`, tamanho ≤ 1 MB.
Limite de multipart configurado em `spring.servlet.multipart.max-file-size: 1MB` no application.yml.

### Padrão: CORS configurado via variável de ambiente
`SecurityConfig` lê `${CORS_ALLOWED_ORIGINS:http://localhost:4200}` — default para localhost em dev.
Em produção, definir `CORS_ALLOWED_ORIGINS=https://schemasync.vercel.app`.
NUNCA usar `allowedOrigins("*")`.

### Padrão: Variáveis de ambiente obrigatórias
`application.yml` referencia todas as configurações sensíveis como `${VAR_NAME}` (sem default para secrets) ou `${VAR_NAME:default}` (com default seguro para configs opcionais).
Secrets obrigatórios: `JWT_SECRET`. Opcionais com default: `JWT_EXPIRATION_MS`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `CORS_ALLOWED_ORIGINS`.

---

## ADRs — Architecture Decision Records

### ADR-008: SecurityContextHelper na presentation layer
**Status:** Aceito
**Data:** 2026-05-21
**Contexto:** `ProjectController` e `MigrationController` precisavam extrair o userId do `SecurityContext`. Isso exigia cast para `UserDetailsImpl` (infrastructure), violando a regra de que presentation não importa infrastructure diretamente.
**Decisão:** Criar `SecurityContextHelper` package-private na camada presentation que centraliza o cast. Ainda há dependência técnica de infrastructure, mas em um único ponto isolado.
**Consequências:** Se `UserDetailsImpl` mudar, apenas `SecurityContextHelper` precisa mudar. Pendente de refatoração futura para interface `UserPrincipal` em `application.port`.
**Dívida técnica documentada:** Solução completa seria criar interface `UserPrincipal` em `application.port` com `getUserId()`, implementada por `UserDetailsImpl`. Isso eliminaria completamente o import de infrastructure nos controllers.

---

## Dívidas Técnicas Documentadas

### DT-001: presentation importa UserDetailsImpl via SecurityContextHelper
**Descrição:** `SecurityContextHelper` ainda importa `UserDetailsImpl` de infrastructure.
**Solução ideal:** Criar interface `UserPrincipal` em `application.port` com `UUID getUserId()`. `UserDetailsImpl` implementa ela. Controllers e helper usam apenas `UserPrincipal`.
**Impacto:** Baixo — está isolado em um único arquivo. Prioridade baixa.

### DT-002: MigrationController retorna MigrationAnalysisRecord (domínio) como response
**Descrição:** Presentation retorna domain object diretamente serializado via Jackson, acoplando o contrato de API ao modelo de domínio.
**Solução ideal:** Criar `MigrationAnalysisRecordResponse` DTO na camada presentation, mapear antes de retornar.
**Impacto:** Médio — mudança de API contract. Não alterar sem versionar a API.

### DT-003: AuthController sem rate limiting
**Descrição:** `/auth/register` e `/auth/login` não têm proteção contra brute force.
**Solução ideal:** Adicionar `bucket4j` ou implementar rate limiting via Spring's `HandlerInterceptor`.
**Impacto:** Alto em produção com usuários reais.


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

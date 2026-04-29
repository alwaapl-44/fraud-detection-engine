# Fraud Detection Engine

A medium-complexity Spring Boot application that ingests transactions, scores them against a configurable rules engine, raises alerts on suspicious activity, and surfaces everything through a small internal admin dashboard.

Built as a portfolio project to showcase end-to-end Java backend skills: clean layered architecture, JPA, Spring Security, Bean Validation, Thymeleaf, OpenAPI, Flyway migrations, Docker, and a balanced unit + integration test suite.

**🌐 Landing page:** see [`docs/index.html`](docs/index.html) — single-file React + Tailwind portfolio site, hosted free via GitHub Pages (see [Hosting the landing page](#hosting-the-landing-page)).

---

## Table of contents

- [Overview](#overview)
- [Features](#features)
- [Tech stack](#tech-stack)
- [Architecture](#architecture)
- [Project structure](#project-structure)
- [Running the project](#running-the-project)
  - [Option 1 — Docker Compose (recommended)](#option-1--docker-compose-recommended)
  - [Option 2 — Local JDK + local Postgres](#option-2--local-jdk--local-postgres)
- [Default credentials](#default-credentials)
- [Dashboard](#dashboard)
- [REST API](#rest-api)
- [Fraud rules](#fraud-rules)
- [Risk scoring & alerting](#risk-scoring--alerting)
- [Testing](#testing)
- [Configuration](#configuration)
- [License](#license)

---

## Overview

The engine processes each ingested transaction through a strategy-pattern rule engine. Triggered rules contribute to a risk score (capped at 100). The score determines the transaction status (`APPROVED` / `FLAGGED` / `REJECTED`) and, when the score crosses a configurable threshold, generates an alert for analysts to triage. Every admin/analyst action is recorded in an audit log.

The dashboard is **internal only** — analysts and admins sign in with form login; everything is server-rendered with Thymeleaf and styled with Bootstrap 5.

The REST API is documented with OpenAPI / Swagger UI and protected with HTTP Basic for service-to-service usage.

---

## Features

- **Transaction ingestion** with synchronous fraud evaluation
- **Configurable rule engine** with eight rules out of the box (see [Fraud rules](#fraud-rules))
- **Risk scoring** (0–100, capped) and **automatic status decisioning** (`APPROVED` / `FLAGGED` / `REJECTED`)
- **Alert generation and triage workflow** (`NEW` → `IN_REVIEW` → `RESOLVED` / `FALSE_POSITIVE`)
- **Audit log** of every admin/analyst write action
- **Risk summary endpoint** with aggregate counts, top-triggered rules, and average / max risk scores
- **Two-role security** (`ANALYST` and `ADMIN`); rule management is admin-only
- **Internal admin dashboard** with overview, transaction list & detail, alert list & detail
- **OpenAPI 3 / Swagger UI** for API exploration
- **Flyway migrations** for schema and seed data
- **Docker Compose** for one-command startup (no JDK or Postgres install required)
- **44 unit tests** + a Testcontainers-backed end-to-end integration test

---

## Tech stack

| Layer | Choice |
|---|---|
| Language / runtime | Java 21 (bytecode target), Spring Boot 3.4 |
| Persistence | PostgreSQL 16, Spring Data JPA, Hibernate 6 |
| Migrations | Flyway |
| Web | Spring MVC + Thymeleaf, Bootstrap 5 (CDN) |
| Security | Spring Security 6 (form login + HTTP Basic, BCrypt) |
| Validation | Jakarta Bean Validation |
| API docs | springdoc-openapi 2.7 / Swagger UI |
| Testing | JUnit 5, Mockito 5, AssertJ, Spring Test, Testcontainers |
| Build / packaging | Maven (wrapper included), multi-stage Dockerfile |

---

## Architecture

A monolithic Spring Boot application with two HTTP entry points wired into the same context:

```
                ┌─────────────────────────────────────────────────────┐
   browser ──▶  │  Thymeleaf MVC controllers   (form login, sessions) │
                │  /dashboard/**, /login                              │
                └─────────────────────────────────────────────────────┘
                                       │
                                       ▼
                ┌─────────────────────────────────────────────────────┐
                │  Service layer                                      │
                │  TransactionService ─▶ FraudEvaluator ─▶ Strategies │
                │                              │                      │
                │                              ▼                      │
                │                          AlertService               │
                │  CustomerService, FraudRuleService, AuditService    │
                └─────────────────────────────────────────────────────┘
                                       ▲
                                       │
                ┌─────────────────────────────────────────────────────┐
   API client ─▶│  REST controllers   (HTTP Basic, stateless, CSRF off)│
                │  /api/**                                            │
                └─────────────────────────────────────────────────────┘
                                       │
                                       ▼
                ┌─────────────────────────────────────────────────────┐
                │  Spring Data JPA repositories / PostgreSQL          │
                └─────────────────────────────────────────────────────┘
```

Two `SecurityFilterChain`s separate the API (stateless, HTTP Basic) from the dashboard (form login, sessions, CSRF). The fraud engine is implemented with the **Strategy pattern** — each rule type is a Spring bean implementing `FraudRuleStrategy`, and `FraudEvaluator` orchestrates them against rules persisted in the database.

---

## Project structure

```
src/main/java/com/fraudengine
├── FraudEngineApplication.java
├── alert/                  # Alert entity, repo, service, controller, DTOs
├── audit/                  # Audit log entity + service (REQUIRES_NEW so audits survive caller rollback)
├── common/exception/       # GlobalExceptionHandler + ApiError + ResourceNotFoundException
├── config/                 # SecurityConfig, OpenApiConfig, DataSeeder
├── customer/               # Customer entity, repo, service, controller, DTOs
├── dashboard/              # Thymeleaf controllers (no business logic)
├── fraud/                  # FraudRule entity, FraudEvaluator, RuleEvaluation, FraudRuleService/Controller
│   └── strategy/           # 8 FraudRuleStrategy implementations
├── risk/                   # RiskSummary DTO + service + read-only controller
├── security/               # AdminUser, Role, UserDetailsService
└── transaction/            # Transaction entity, repo, service, controller, DTOs

src/main/resources
├── application.yml
├── db/migration/           # Flyway: V1 schema, V2 + V3 seed/rules
├── static/css/style.css
└── templates/              # Thymeleaf views (fragments + dashboard pages + login)
```

---

## Running the project

### Option 1 — Docker Compose (recommended)

Requires Docker Desktop only.

```bash
docker compose up --build
```

This builds the app image, starts a Postgres container, waits for it to be healthy, then starts the app. When the logs show `Started FraudEngineApplication`:

- Dashboard: http://localhost:8080/dashboard
- Swagger UI: http://localhost:8080/swagger-ui.html
- Health check: http://localhost:8080/actuator/health

To stop and wipe the database volume:

```bash
docker compose down -v
```

### Option 2 — Local JDK + local Postgres

Requires JDK 21+ and PostgreSQL 14+.

```bash
# Create the database
psql -U postgres -c "CREATE USER fraudengine WITH PASSWORD 'fraudengine';"
psql -U postgres -c "CREATE DATABASE fraudengine OWNER fraudengine;"
psql -U postgres -d fraudengine -c "GRANT ALL ON SCHEMA public TO fraudengine;"

# Start the app via the Maven wrapper
./mvnw spring-boot:run    # macOS / Linux
.\mvnw.cmd spring-boot:run # Windows PowerShell
```

Override DB connection with environment variables if you don't want the defaults:

```bash
DB_URL=jdbc:postgresql://localhost:5432/fraudengine
DB_USERNAME=fraudengine
DB_PASSWORD=fraudengine
```

---

## Default credentials

Seeded by `DataSeeder` on first startup if the user table is empty.

| Role | Username | Password | Permissions |
|---|---|---|---|
| `ADMIN` | `admin` | `admin123` | Full access, including rule management |
| `ANALYST` | `analyst` | `analyst123` | Read + alert triage; cannot create/modify rules |

Override via `app.security.seed-admin-password` / `app.security.seed-analyst-password` in `application.yml` or env vars.

---

## Dashboard

Server-rendered with Thymeleaf. All pages require an authenticated session.

| Page | Path | What it shows |
|---|---|---|
| **Overview** | `/dashboard` | KPI cards (total / flagged / rejected / open alerts), avg + max risk score, alerts by severity, top triggered rules, recent alerts and recent transactions |
| **Transactions** | `/dashboard/transactions` | Paginated, status filter, click-through to detail |
| **Transaction detail** | `/dashboard/transactions/{id}` | Full transaction info, every rule that fired (with weights), and a link to the linked alert (if any) |
| **Alerts** | `/dashboard/alerts` | Triage queue with severity, score, status, triggered rules, status filter |
| **Alert detail** | `/dashboard/alerts/{id}` | Transaction snapshot, triggered rules, **triage form** to update status and notes |

Sign out via the top-right button. Active section is highlighted in the navbar.

---

## REST API

OpenAPI / Swagger UI: **http://localhost:8080/swagger-ui.html**

All endpoints under `/api/**` require HTTP Basic auth. `/api/rules/**` requires `ADMIN`.

### Ingest a transaction

```bash
curl -u admin:admin123 -X POST http://localhost:8080/api/transactions \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": 1,
    "amount": 6500.00,
    "currency": "USD",
    "merchant": "Big Spender Co",
    "country": "BR",
    "ipAddress": "203.0.113.4",
    "deviceId": "alice-laptop"
  }'
```

Response:

```json
{
  "id": 12,
  "customerId": 1,
  "customerName": "Alice Johnson",
  "amount": 6500.00,
  "currency": "USD",
  "merchant": "Big Spender Co",
  "country": "BR",
  "timestamp": "2026-04-29T10:00:00Z",
  "status": "REJECTED",
  "riskScore": 100
}
```

### List alerts

```bash
curl -u admin:admin123 "http://localhost:8080/api/alerts?status=NEW&size=10"
```

### Triage an alert (analyst or admin)

```bash
curl -u analyst:analyst123 -X PATCH http://localhost:8080/api/alerts/1 \
  -H "Content-Type: application/json" \
  -d '{"status": "RESOLVED", "notes": "Confirmed legitimate. Customer travelling."}'
```

### Risk summary

```bash
curl -u admin:admin123 http://localhost:8080/api/risk/summary
```

```json
{
  "totalTransactions": 8,
  "transactionsByStatus": { "APPROVED": 4, "FLAGGED": 2, "REJECTED": 2, "PENDING": 0 },
  "totalAlerts": 4,
  "alertsByStatus": { "NEW": 4, "IN_REVIEW": 0, "RESOLVED": 0, "FALSE_POSITIVE": 0 },
  "alertsBySeverity": { "LOW": 2, "MEDIUM": 0, "HIGH": 2 },
  "openAlerts": 4,
  "averageRiskScore": 46.25,
  "maxRiskScore": 100,
  "topTriggeredRules": [
    { "ruleName": "country_mismatch",          "ruleType": "COUNTRY_MISMATCH",          "count": 4 },
    { "ruleName": "new_customer_high_amount",  "ruleType": "NEW_CUSTOMER_HIGH_AMOUNT",  "count": 2 }
  ]
}
```

### Rule management (admin)

```bash
# List rules
curl -u admin:admin123 http://localhost:8080/api/rules

# Disable a rule (PUT replaces all fields)
curl -u admin:admin123 -X PUT http://localhost:8080/api/rules/1 \
  -H "Content-Type: application/json" \
  -d '{"name":"high_amount","ruleType":"HIGH_AMOUNT","weight":40,"threshold":5000,"enabled":false}'
```

### Audit log

```bash
curl -u admin:admin123 "http://localhost:8080/api/audit-logs?size=20"
```

---

## Fraud rules

Eight rules are seeded on first startup. They're stored in the `fraud_rule` table and can be enabled / disabled / re-weighted via the admin API or directly in SQL — no redeploy needed.

| Rule | Type | Default weight | Behaviour |
|---|---|---|---|
| **high_amount** | `HIGH_AMOUNT` | 40 | Amount ≥ threshold (default 5,000) |
| **velocity_5_per_30min** | `VELOCITY` | 35 | Customer has ≥ 5 transactions in the last 30 minutes |
| **blocked_customer** | `BLOCKED_CUSTOMER` | 60 | Customer status is `BLOCKED` |
| **new_customer_high_amount** | `NEW_CUSTOMER_HIGH_AMOUNT` | 45 | Customer registered within window AND amount ≥ threshold |
| **country_mismatch** | `COUNTRY_MISMATCH` | 25 | Transaction country differs from customer's registered home country |
| **device_change** | `DEVICE_CHANGE` | 30 | Device ID never used by this customer in the lookback window (skipped on first device) |
| **amount_spike_3x** | `AMOUNT_SPIKE` | 35 | Amount ≥ multiplier × customer's recent average (requires ≥ 3 prior transactions) |
| **new_country_for_customer** | `NEW_COUNTRY_FOR_CUSTOMER` | 30 | Country never seen for this customer in the lookback window (skipped on first transaction) |

Adding a new rule is a 3-step process:
1. Add a new value to `RuleType`.
2. Implement `FraudRuleStrategy` and annotate with `@Component`. It auto-registers.
3. Insert a row in the `fraud_rule` table (Flyway migration or admin API).

---

## Risk scoring & alerting

```
score = sum(weight of triggered rules), capped at 100

status decision (configurable threshold: app.fraud.alert-threshold, default 50)
  score < 50    →  APPROVED   (no alert)
  50 ≤ score < 80 → FLAGGED   (alert raised)
  score ≥ 80    →  REJECTED   (alert raised)

alert severity from score
  score < 65    →  LOW
  65 ≤ score < 80 → MEDIUM
  score ≥ 80    →  HIGH
```

Every triggered rule produces a `RuleEvaluation` row tying that rule to the transaction, so analysts can see exactly which rules contributed to the score from the alert detail page.

---

## Testing

The suite is split into fast unit tests (no Docker) and one end-to-end integration test (Docker required).

```bash
# 44 unit tests — pure JUnit + Mockito, no DB
./mvnw test

# Unit tests + Testcontainers integration test (spins up Postgres in a container)
./mvnw verify
```

What's covered:

- **Strategy unit tests** (8 classes) — every rule's trigger / no-trigger / null-config / edge cases
- **`FraudEvaluatorTest`** — score summing, score cap at 100, missing-strategy fallback, evaluation persistence
- **`TransactionServiceTest`** — `APPROVED` / `FLAGGED` / `REJECTED` decisioning, alert creation gated on threshold, customer-not-found error path
- **`AlertServiceTest`** — severity bucketing from score, `resolvedBy` set only on terminal status, audit calls
- **`FraudPipelineIT`** (Testcontainers) — anonymous → 401, analyst → 403 on rule create, end-to-end ingestion → alert → summary, analyst triage workflow

---

## Configuration

All config lives in `src/main/resources/application.yml`. Environment-overridable values:

| Property | Env var | Default |
|---|---|---|
| `spring.datasource.url` | `DB_URL` | `jdbc:postgresql://localhost:5432/fraudengine` |
| `spring.datasource.username` | `DB_USERNAME` | `fraudengine` |
| `spring.datasource.password` | `DB_PASSWORD` | `fraudengine` |
| `app.fraud.alert-threshold` | — | `50` |
| `app.security.seed-admin-username` | — | `admin` |
| `app.security.seed-admin-password` | — | `admin123` |
| `app.security.seed-analyst-username` | — | `analyst` |
| `app.security.seed-analyst-password` | — | `analyst123` |

---

## Hosting the landing page

`docs/index.html` is a fully self-contained, single-file React + Tailwind portfolio site (no build step). It's set up to be served free via GitHub Pages straight from this repo:

1. Push this repository to GitHub.
2. Open **Settings → Pages**.
3. **Source:** *Deploy from a branch*. **Branch:** `main`, **Folder:** `/docs`. Save.
4. Within ~60 seconds GitHub gives you a URL of the form `https://<username>.github.io/<repo>/`.
5. (Optional) Replace the `🌐 Landing page` line above with that URL once it's live.

The `docs/.nojekyll` file is intentional — it disables Jekyll processing so all assets serve verbatim.

## License

MIT — see [LICENSE](LICENSE).

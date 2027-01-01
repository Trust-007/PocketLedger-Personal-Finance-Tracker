# PocketLedger - Personal Finance Tracker

[![CI](https://github.com/Trust-007/PocketLedger-Personal-Finance-Tracker/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/Trust-007/PocketLedger-Personal-Finance-Tracker/actions/workflows/ci.yml)

**[Try the live API in Swagger UI](https://pocketledger-personal-finance-tracker.onrender.com/swagger-ui/index.html)** (hosted on Render; the first visit can take a minute or two while it wakes up)

A backend service that allows users to record transactions, categorize expenses, and monitor their spending.

Built with Kotlin 2.4, Spring Boot 4.2, Java 21, PostgreSQL 17 and Flyway, with JWT bearer-token authentication.

## Features

- **Accounts** - register and log in; every request after that carries a JWT access token.
- **Transactions** - create, read, update and delete income and expense transactions.
- **Categories** - every account starts with default income and expense categories; add, rename and delete your own.
- **Filtering** - list transactions by date range, category and type.
- **Monthly summary** - total income, total expenses, net, and a per-category breakdown with percentages.
- **API docs** - OpenAPI spec and Swagger UI.
- **Monitoring** - Prometheus metrics and alerts, and [Grafana dashboards](#kubernetes-and-monitoring), on a local Kubernetes cluster.
- **Tests** - unit tests (MockK) and integration tests against a real PostgreSQL (Testcontainers).

## Kubernetes and monitoring

The app runs on a local Kubernetes cluster with Prometheus collecting its metrics, Grafana showing them and alert rules
watching for failures. Everything is in [`k8s/`](k8s): plain manifests, no Helm.

```mermaid
flowchart LR
    user([API client]) --> api
    subgraph app["namespace: pocketledger"]
        api["PocketLedger<br/>2 pods"] --> db[("PostgreSQL<br/>persistent volume")]
    end
    subgraph mon["namespace: monitoring"]
        prom["Prometheus<br/>metrics and alert rules"] --> graf["Grafana<br/>2 dashboards"]
        ksm["kube-state-metrics"] --> prom
    end
    api -- "metrics, port 8081" --> prom
    app -. "pod status" .-> ksm
```

(Arrows show the direction data flows.)

### What the dashboards show

These screenshots are from the local cluster, with generated traffic.

**[Service overview](k8s/monitoring/dashboards/service-overview.json)** answers "is the API up, fast and error-free?": healthy pods,
firing alerts, requests by result, response time percentiles, the busiest endpoints, and CPU, memory and database connections.

![Service overview dashboard: two healthy pods, request rate, response times and per-endpoint table](docs/images/service-overview.png)

**[Business activity](k8s/monitoring/dashboards/business-activity.json)** answers "is it being used?": new accounts, transactions
recorded, and successful and failed logins. These are event counts only; amounts, emails and user ids are never exported as metrics.

![Business activity dashboard: new accounts, transactions by type and logins over time](docs/images/business-activity.png)

**During an outage.** Here Postgres was stopped and both app pods were taken down on purpose to test the alerts:

![Service overview during a test outage: no healthy pods, server errors and five firing alerts](docs/images/outage-alerts.png)

### Deploy it to a local cluster

Needs Docker, `kubectl` (included in Docker Desktop) and [kind](https://kind.sigs.k8s.io/) (`winget install Kubernetes.kind`).
On Windows, from the repository folder:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\deploy-local.ps1
```

[The script](scripts/deploy-local.ps1) creates a kind cluster named `pocketledger`, builds and loads the image, generates random
secrets inside the cluster and applies everything in `k8s/`. Run it again to roll out changes; data and secrets are kept.

| What | Address (only reachable from your computer) |
|---|---|
| API / Swagger UI | http://localhost:8090/swagger-ui.html |
| Grafana (user `admin`) | http://localhost:3001 |
| Prometheus | http://localhost:9090 |

To show the generated Grafana password:

```powershell
$p = kubectl --context kind-pocketledger -n monitoring get secret grafana-admin -o jsonpath='{.data.password}'
[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($p))
```

To delete the cluster **and all data in it**: `kind delete cluster --name pocketledger`

### Alerts

Prometheus checks the rules in [`alerts.yml`](k8s/monitoring/alerts.yml) every 15 seconds:

| Alert | Severity | Fires when |
|---|---|---|
| `HighServerErrorRate` | critical | Over 5% of API requests (and at least 5) got a 5xx response in the last 5 minutes, for 1 minute |
| `PocketLedgerDown` | critical | No app pod has been reachable for 1 minute |
| `PostgresDown` | critical | The database pod has not been ready for 1 minute |
| `PodsMissing` | warning | The app or a monitoring tool has had fewer pods than it should for 2 minutes |
| `PodRestarted` | warning | A container restarted in the last 15 minutes |
| `PodMetricsMissing` | warning | The source of the pod alerts (kube-state-metrics) has been unreachable for 2 minutes |

See them at http://localhost:9090/alerts or in the "Firing alerts" panel of the service overview dashboard.
They are not sent anywhere yet: email or chat notifications need Alertmanager, which is not set up.
If Prometheus itself is down, nothing can alert.

The rules have [tests](k8s/monitoring/alerts.test.yml), which CI runs too. In PowerShell:

```powershell
docker run --rm -v "${PWD}/k8s/monitoring:/work:ro" -w /work --entrypoint promtool prom/prometheus:v3.17.0 test rules alerts.test.yml
```

## Running it

To run it with Kubernetes and monitoring, see [Deploy it to a local cluster](#deploy-it-to-a-local-cluster).

### With Docker Compose (app and database)

Needs Docker.

```bash
cp .env.example .env
# Edit .env and set JWT_SECRET to a random value of at least 32 characters, e.g.: openssl rand -base64 48
docker compose up --build
```

The API is at http://localhost:8080 and Swagger UI at http://localhost:8080/swagger-ui.html.

### From source

Needs JDK 21 and Docker (for the database).

```bash
docker compose up -d db
SPRING_PROFILES_ACTIVE=local ./gradlew bootRun
```

The `local` profile supplies a development-only JWT secret. On Windows PowerShell:

```powershell
docker compose up -d db
$env:SPRING_PROFILES_ACTIVE = "local"; .\gradlew.bat bootRun
```

### Configuration

| Environment variable | Default | Meaning |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/pocketledger` | JDBC URL |
| `DB_USERNAME` | `pocketledger` | Database user |
| `DB_PASSWORD` | `pocketledger` | Database password |
| `JWT_SECRET` | *(none - required)* | HMAC-SHA256 signing key, at least 32 bytes. The app refuses to start without it. |
| `JWT_EXPIRATION` | `1h` | Token lifetime, e.g. `30m`, `2h` |

## Tests

```bash
./gradlew test
```

Docker must be running: the integration tests start a PostgreSQL container with Testcontainers.
Test reports are written to `build/reports/tests/test/index.html`.

CI (`.github/workflows/ci.yml`) runs the same build on every push to `main` and every pull request.

## API

All endpoints except `/api/auth/**`, the API docs and `/actuator/health` need an `Authorization: Bearer <token>` header.
Errors are returned as [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) problem details; validation errors list each bad field under `errors`.

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/auth/register` | Create an account. Returns a token. |
| `POST` | `/api/auth/login` | Log in. Returns a token. |
| `GET` | `/api/users/me` | Your profile |
| `GET` | `/api/categories?type=EXPENSE` | List categories (`type` is optional) |
| `POST` | `/api/categories` | Create a category |
| `GET` / `PUT` / `DELETE` | `/api/categories/{id}` | Get, rename or delete a category |
| `GET` | `/api/transactions?from=&to=&categoryId=&type=` | List transactions, newest first (all filters optional) |
| `POST` | `/api/transactions` | Create a transaction |
| `GET` / `PUT` / `DELETE` | `/api/transactions/{id}` | Get, replace or delete a transaction |
| `GET` | `/api/summary/monthly?month=2026-12` | Monthly summary (defaults to the current month, UTC) |

### Example

```bash
# Register (returns accessToken)
curl -s -X POST localhost:8080/api/auth/register -H 'Content-Type: application/json' \
  -d '{"email":"ada@example.com","password":"correct-horse","displayName":"Ada","currency":"EUR"}'

TOKEN=...   # the accessToken from the response

# Record an expense in one of your categories (find ids with GET /api/categories)
curl -s -X POST localhost:8080/api/transactions -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"type":"EXPENSE","amount":"54.30","categoryId":2,"description":"Market","occurredOn":"2026-12-03"}'

# December's summary
curl -s "localhost:8080/api/summary/monthly?month=2026-12" -H "Authorization: Bearer $TOKEN"
```

### Rules worth knowing

- Amounts are always positive, with at most 2 decimal places; `type` (`INCOME` or `EXPENSE`) says which way the money moved.
- A transaction's category must have the same type as the transaction. The category is optional.
- A category's type can't change after it's created; only its name can.
- Deleting a category keeps its transactions; they become uncategorized and show up as "Uncategorized" in summaries.
- Category names are unique per user and type, ignoring letter case.
- Each user has one currency, set at registration (ISO 4217 code, default `USD`). There is no currency conversion.
- You only ever see your own data; another user's transaction or category is reported as not found (404).

## Project layout

```
src/main/kotlin/com/pocketledger/
  auth/          register, login, JWT issuing
  user/          user entity, /api/users/me
  category/      categories and the defaults new users get
  transaction/   transactions, filtering
  summary/       monthly summary
  config/        security, JWT, OpenAPI, clock
  common/        exceptions and error responses
src/main/resources/db/migration/   Flyway SQL migrations
k8s/                              Kubernetes manifests, Prometheus config, Grafana dashboards
scripts/deploy-local.ps1          deploys it all to a local kind cluster
```

## License

MIT - see [LICENSE](LICENSE).

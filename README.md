# PocketLedger - Personal Finance Tracker

A backend service that allows users to record transactions, categorize expenses, and monitor their spending.

Built with Kotlin 2.4, Spring Boot 4.2, Java 21, PostgreSQL 17 and Flyway, with JWT bearer-token authentication.

## Features

- **Accounts** - register and log in; every request after that carries a JWT access token.
- **Transactions** - create, read, update and delete income and expense transactions.
- **Categories** - every account starts with default income and expense categories; add, rename and delete your own.
- **Filtering** - list transactions by date range, category and type.
- **Monthly summary** - total income, total expenses, net, and a per-category breakdown with percentages.
- **API docs** - OpenAPI spec and Swagger UI.
- **Tests** - unit tests (MockK) and integration tests against a real PostgreSQL (Testcontainers).

## Running it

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
```

## License

MIT - see [LICENSE](LICENSE).

# Architecture

## System shape

StockFlow is one deployable Spring Boot application. Controllers expose `/api/v1` JSON endpoints
and Thymeleaf pages. Services own transactions and business rules. Spring Data repositories persist
to PostgreSQL. Flyway owns schema evolution. After-commit listeners publish STOMP events so clients
never observe rolled-back stock changes.

```text
Browser (Thymeleaf + jQuery)
  |-- HTTPS / REST JSON --> Security filters --> Controllers --> Services --> Repositories --> PostgreSQL
  `-- WSS / STOMP <---------------- Messaging <--- AFTER_COMMIT application events
```

## Frontend

The UI is server-rendered with Thymeleaf and progressively enhanced with CSS, JavaScript, and
jQuery. `core.js` owns authenticated API calls and session behavior. Feature modules own individual
workspaces. The application has no frontend compilation step.

## Security boundaries

- BCrypt stores password hashes.
- Short-lived JWT access tokens authenticate REST and STOMP connections.
- Refresh tokens are hashed, rotated, revocable, and stored separately.
- Database request maps provide fail-closed path/method authorization.
- Method security provides a second authorization layer for critical operations.
- Passwords, tokens, and verification codes are excluded from logs and audit snapshots.

## Transaction and concurrency model

Purchasing receipts, completed sales, and completed transfers lock the relevant records and mutate
all stock lines in one transaction. Every quantity change creates an immutable movement. Stock
events are delivered only after commit. A failure on any line rolls back the complete operation.

## Observability

Every API response includes `X-Request-ID`. The same value appears in application logs through MDC.
Operational transitions log stable entity identifiers, status, actor ID, and quantities without
logging sensitive payloads.

## Testing

Fast unit tests cover services, security, messages, exceptions, and event listeners. The Spring Boot
context/OpenAPI test uses Testcontainers PostgreSQL, validating all Flyway migrations against a clean
PostgreSQL 16 instance. GitHub Actions runs the tests and builds the production container.

# StockFlow

StockFlow is an inventory, warehouse, purchasing, sales, and order-management
portfolio application built as a conventional Spring Boot web application with
Thymeleaf page composition plus a CSS, JavaScript, and jQuery frontend.

## Implemented foundation

- Java 21 and Spring Boot 3.5
- PostgreSQL 16
- Flyway migrations
- Maven wrapper
- Docker Compose
- Public health endpoint at `GET /actuator/health`
- Generated OpenAPI contract and Swagger UI
- Stable machine-readable API error codes
- JWT login and protected API endpoints
- Rotating, revocable refresh tokens
- BCrypt password hashing and role-based authorities
- Bootstrap administrator for local development
- Responsive login and authentication security console
- Hibernate Envers revision auditing for users, roles, and role assignments
- Admin-only table-revision viewer (password hashes and tokens excluded)
- Admin-only user and role management with account-status and password-reset controls
- Email verification codes for self-service and forgotten-password recovery
- Database-backed request access rules by path, HTTP method, priority, and role
- Supplier master data and purchase orders with submit, approve, and partial-receipt workflows
- Audited inventory domain: categories, products, warehouses, stock balances, and stock movements
- Searchable product UI with receive, issue, and adjustment workflows
- JWT-authenticated STOMP updates, durable user notifications, and live dashboard refreshes

## Prerequisites

Install a working JDK 21 and start Docker Desktop. Maven does not need to be
installed because the repository contains Maven Wrapper.

Verify the tools:

```powershell
java -version
docker version
```

## Run with Docker

```powershell
$configFile = Join-Path $env:USERPROFILE '.stockflow\stockflow.properties'
docker compose --env-file $configFile up --build
```

When the containers are healthy, open:

- Health: http://localhost:8080/actuator/health
- Application: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

## External configuration

Runtime configuration lives physically outside the repository. Create the
per-user configuration directory, copy the tracked example there, and replace
every `change-this` or `replace-with` value before startup:

```powershell
$configDirectory = Join-Path $env:USERPROFILE '.stockflow'
New-Item -ItemType Directory -Force -Path $configDirectory
Copy-Item .env.example (Join-Path $configDirectory 'stockflow.properties')
```

Spring automatically imports `%USERPROFILE%\.stockflow\stockflow.properties`
for local and IntelliJ runs. Set `STOCKFLOW_CONFIG_FILE` to use another absolute
path. Operating-system environment variables and command-line arguments override
the file. Required secrets have no fallback in `application.yml`, so startup
fails immediately when they are missing.

The complete configuration catalog and safe development defaults are documented
in `.env.example`. It covers database pooling, JWT lifetimes, BCrypt strength,
request-rule caching, bootstrap administration, SMTP timeouts, verification-code
policy, template caching, graceful shutdown, localization, Flyway, and management
endpoints. The real configuration file is outside the Git worktree and cannot
be accidentally committed from this repository.

`STOCKFLOW_CURRENCY` defines the accounting currency used by product prices,
orders, dashboards, reports, and CSV headings. It defaults to `AMD`. Inventory
quantities are whole units; fractional quantities are rejected by both the API
and the stock service.

## Local administrator

The application creates the administrator configured by `ADMIN_EMAIL` and
`ADMIN_PASSWORD` the first time it starts. There is intentionally no password
default. If the administrator already exists, changing the external file does not
change its stored password; use the change-password endpoint instead.

## Authentication API

Login:

```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"<ADMIN_EMAIL>","password":"<ADMIN_PASSWORD>"}'
```

The response contains an `accessToken` and a `refreshToken`. Send the access
token to protected endpoints:

```bash
curl http://localhost:8080/api/v1/auth/me \
  -H "Authorization: Bearer <access-token>"
```

Refresh rotates the refresh token, so discard the old token and retain the new
one:

```bash
curl -X POST http://localhost:8080/api/v1/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{"refreshToken":"<refresh-token>"}'
```

Logout revokes a refresh token:

```bash
curl -X POST http://localhost:8080/api/v1/auth/logout \
  -H "Content-Type: application/json" \
  -d '{"refreshToken":"<refresh-token>"}'
```

## API error contract

Error responses include a stable `code` for client logic and a localized
`message` for display. Field-validation failures also include a
`validationErrors` object keyed by request-field name.

```json
{
  "timestamp": "2026-08-09T14:00:00Z",
  "status": 409,
  "error": "Conflict",
  "code": "CUSTOMER_ALREADY_EXISTS",
  "message": "Customer already exists",
  "path": "/api/v1/sales/customers",
  "validationErrors": {}
}
```

The OpenAPI contract groups endpoints by business capability and declares the
JWT bearer authentication scheme used by protected operations.

Change password with a valid access token:

```bash
curl -X POST http://localhost:8080/api/v1/auth/change-password \
  -H "Authorization: Bearer <access-token>" \
  -H "Content-Type: application/json" \
  -d '{"currentPassword":"<CURRENT_PASSWORD>","newPassword":"<NEW_STRONG_PASSWORD>"}'
```

Stop the environment with:

```powershell
docker compose --env-file $configFile down
```

Database data is retained in the `stockflow-postgres` named volume.

## Run from the host

Start only PostgreSQL:

```powershell
$configFile = Join-Path $env:USERPROFILE '.stockflow\stockflow.properties'
docker compose --env-file $configFile up -d postgres
```

Then run:

```powershell
.\mvnw.cmd spring-boot:run
```

## Repository layout

```text
stockflow/
|-- src/
|   |-- main/
|   |   |-- java/
|   |   `-- resources/
|   |       |-- db/migration/
|   |       |-- templates/           # Thymeleaf pages and reusable fragments
|   |       `-- static/              # CSS and JavaScript assets
|   `-- test/java/
|-- pom.xml
|-- mvnw
|-- mvnw.cmd
|-- docs/
|-- Dockerfile
|-- docker-compose.yml
`-- README.md
```

The frontend deliberately has no build step. Shared authentication/session and API
behavior lives in `js/core.js`; the login, application shell, inventory, user
administration, and audit behaviors are isolated in their own modules.

## Sprint 10 workspace

The responsive workspace completes the Sprint 0–10 workflows: product and stock
operations, warehouse and category management, suppliers and purchasing,
customers and sales, warehouse transfers, stock-movement history, operational
reports with CSV export, security administration, and the operational dashboard.
Role-aware controls expose only authorized actions, while lifecycle transitions
remain enforced by the backend.

Stock mutations publish application events inside the owning transaction. After-commit
listeners broadcast inventory, activity, dashboard, and role-restricted low-stock events;
manager and administrator alerts are also persisted in each user's notification inbox.
WebSocket clients authenticate in the STOMP `CONNECT` frame using the current JWT.

## Warehouse transfers

Transfers move through `DRAFT`, `SUBMITTED`, `APPROVED`, and `COMPLETED`.
Managers create, edit, submit, and approve transfers; managers and warehouse
employees can complete an approved transfer. Completion locks and validates all
source balances before applying any changes, then creates paired `TRANSFER_OUT`
and `TRANSFER_IN` movements in one transaction.

Transfer endpoints are under `/api/v1/transfers/**`.

## Operational reports

Read-only endpoints under `/api/v1/reports/**` provide dashboard totals,
warehouse-level inventory valuation and low-stock filtering, completed-sales
summaries by date range, and stock-movement summaries by date range.

## Sales workflow

Sales orders move through `DRAFT`, `SUBMITTED`, and `COMPLETED`. Sales employees,
managers, and administrators manage customers and orders. Completing a submitted
order locks and validates every affected stock balance before making any change,
then deducts all quantities and creates immutable `SALE` stock movements in one
transaction. If any line has insufficient stock, the entire operation is rolled back.

## Purchasing workflow

Purchase orders move through `DRAFT`, `SUBMITTED`, `APPROVED`,
`PARTIALLY_RECEIVED`, and `RECEIVED`. Managers create and approve orders;
warehouse employees can receive approved orders. Each partial or full receipt:

- Validates the quantity against the remaining order quantity.
- Locks the purchase order and affected stock balance in one transaction.
- Increases stock in the order's destination warehouse.
- Creates an immutable `PURCHASE_RECEIPT` stock movement.
- Updates each line's received quantity and the overall order status.

Supplier and purchasing endpoints are under `/api/v1/purchasing/**`; their
request-level roles are seeded into the Access rules module and their critical
operations retain method-level authorization.

## User administration API

All endpoints below require the `ADMIN` role:

- `GET /api/v1/admin/users?q=&page=0&size=20` searches and pages users.
- `POST /api/v1/admin/users` creates an enabled user with one or more roles.
- `PUT /api/v1/admin/users/{id}` updates identity, roles, and account status.
- `POST /api/v1/admin/users/{id}/reset-password` changes the password and revokes existing refresh tokens.
- `GET /api/v1/admin/roles` returns the supported role names.

The service prevents administrators from disabling themselves, removing their own
administrator role, or removing the final enabled administrator. Disabling an
account also revokes its active refresh tokens.

## Password recovery email

StockFlow sends a single-use six-digit code when a signed-in user changes their
own password or when someone uses **Forgot password** on the login page. Codes
expire after 10 minutes, are limited to five attempts, and cannot be requested
more than once per minute. Only a SHA-256 hash of the code is stored.

Configure an SMTP provider in `.env`:

```text
MAIL_HOST=smtp.example.com
MAIL_PORT=587
MAIL_USERNAME=your-smtp-user
MAIL_PASSWORD=your-smtp-password
MAIL_SMTP_AUTH=true
MAIL_SMTP_STARTTLS=true
MAIL_FROM=no-reply@example.com
```

For local development, start the included Mailpit service and PostgreSQL:

```powershell
$configFile = Join-Path $env:USERPROFILE '.stockflow\stockflow.properties'
docker compose --env-file $configFile up -d postgres mailpit
```

Mailpit accepts SMTP on port `1025`. Open its development inbox at
http://localhost:8025 to read verification emails. When the application runs
inside Docker Compose it uses the `mailpit` service hostname automatically;
when it runs from IntelliJ it uses `localhost`.

Password-code endpoints:

- `POST /api/v1/auth/password-change/code` sends a code to the signed-in user.
- `POST /api/v1/auth/password-change/confirm` verifies it and changes the password.
- `POST /api/v1/auth/forgot-password` accepts an email without revealing whether the account exists.
- `POST /api/v1/auth/forgot-password/confirm` verifies the code and resets the password.

A successful password change revokes all existing refresh tokens.

## Request access rules

Administrators can open **Access rules** in the application sidebar to manage
request-level authorization without editing Java configuration. Every rule has:

- A name and Ant-style API path pattern, such as `/api/v1/inventory/**`.
- An optional HTTP method; an empty method matches every method.
- One or more allowed roles.
- A priority; lower numbers are evaluated first and the first match wins.
- An enabled state.

The evaluator is fail-closed: an authenticated API request that does not match an
enabled rule is denied. Public login and password-recovery routes remain fixed in
`SecurityConfig`, and the access-rule editor is permanently restricted to
administrators to prevent accidental lockout. Existing `@PreAuthorize` method
rules remain as an additional restriction, so a request must pass both layers.

Access-rule administration API:

- `GET /api/v1/admin/access-rules`
- `POST /api/v1/admin/access-rules`
- `PUT /api/v1/admin/access-rules/{id}`
- `DELETE /api/v1/admin/access-rules/{id}`

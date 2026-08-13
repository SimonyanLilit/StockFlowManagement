# Operations

## Runtime configuration

Copy `.env.example` outside the repository to `~/.stockflow/stockflow.properties`. Replace every
placeholder secret. Never commit the resulting file. Production should inject values using its
secret manager rather than baking them into an image.

## Logging

Console logging is the default and is appropriate for containers. Each API log contains timestamp,
level, thread, request ID, logger, and message. Send a client request ID using `X-Request-ID`; unsafe
values are discarded and replaced.

Set `LOG_FILE=logs/stockflow.log` for a rolling host file. `LOG_MAX_FILE_SIZE`, `LOG_MAX_HISTORY`, and
`LOG_TOTAL_SIZE_CAP` control retention. Keep application logs at `INFO` in production; enable `DEBUG`
for `com.stockflow` only during bounded diagnosis.

Never log passwords, JWTs, refresh tokens, password codes, SMTP/database secrets, or complete
authentication request bodies.

## Health and shutdown

- Liveness/readiness signal: `GET /actuator/health`
- Docker Compose waits for PostgreSQL and checks application health.
- Graceful shutdown is enabled; `SHUTDOWN_TIMEOUT` controls the drain window.

## Database backup and recovery

Back up before each production migration and test restores regularly:

```bash
pg_dump --format=custom --no-owner --file=stockflow.dump "$DB_URL"
pg_restore --clean --if-exists --no-owner --dbname="$DB_URL" stockflow.dump
```

Restore into a separate database first, validate Flyway history and business totals, then schedule
the production recovery. Never edit an already-released Flyway migration; add a new migration.

## Retention and monitoring

Define retention for notifications, expired refresh tokens, password codes, and audit history.
Alert on sustained 5xx responses, database-pool exhaustion, repeated authentication failures,
email delivery failures, unhealthy probes, and disk/backup failures.

## Incident checklist

1. Capture the request ID, timestamp, user ID, and affected business record.
2. Correlate application, reverse-proxy, and database logs.
3. Preserve relevant audit and stock-movement records.
4. Prefer compensating business operations over direct database edits.
5. Record the cause, recovery, and follow-up test or alert.

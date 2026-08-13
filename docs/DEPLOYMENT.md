# Deployment

## Build

```bash
./mvnw --batch-mode verify
docker build --tag stockflow:local .
```

The image uses Java 21, runs as a non-root `stockflow` user, and exposes port 8080. Build once and
promote the same image digest between environments.

## Required production services

- PostgreSQL 16 with encrypted connections and automated backups
- SMTP provider
- HTTPS reverse proxy/load balancer with WebSocket upgrade support
- Secret manager for database, JWT, administrator, and SMTP credentials
- Central log collection and health monitoring

## Release procedure

1. Require a green GitHub Actions run.
2. Review dependency and migration changes.
3. Back up the production database and verify restore readiness.
4. Deploy to staging and run login, purchase receipt, sale, transfer, report, notification, and
   WebSocket reconnect smoke tests.
5. Deploy the immutable image to production.
6. Confirm health, Flyway version, error rate, and WebSocket connections.
7. Roll back the application image if necessary. Database recovery must follow the migration-specific
   recovery plan; do not delete Flyway history manually.

## Production settings

- Use long random JWT and administrator secrets.
- Set Thymeleaf caching to true.
- Restrict or disable Swagger/OpenAPI if it should not be public.
- Expose only required Actuator endpoints.
- Configure the reverse proxy to pass `X-Request-ID` and WebSocket upgrade headers.
- Keep console logging enabled; let the platform handle collection and retention.

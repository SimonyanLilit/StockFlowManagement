# Security

## Implemented controls

- BCrypt password hashing and configurable work factor
- JWT bearer authentication with rotating hashed refresh tokens
- Disabled-account rejection and refresh-token revocation
- Role and database-backed request authorization
- Method-level authorization for critical business actions
- Authenticated STOMP connect and destination authorization
- Validation, stable API error codes, and secret-free logging/auditing
- External runtime configuration excluded from Git

## Production checklist

- Terminate TLS using modern protocols and redirect HTTP to HTTPS.
- Configure a strict origin allowlist and security headers.
- Rate-limit login, refresh, password recovery, and verification attempts.
- Use a managed secret store and rotate credentials on an established schedule.
- Disable bootstrap administration after initial provisioning where operationally possible.
- Restrict management and API-documentation endpoints.
- Run dependency, container, and source security scans in CI.
- Review administrator, access-rule, and audit activity regularly.
- Define maximum WebSocket connections, subscriptions, and message sizes.

## Browser token risk

The current portfolio UI stores tokens in browser storage. This keeps the implementation simple but
increases the impact of cross-site scripting. A higher-security deployment should evaluate moving
refresh authentication to `HttpOnly`, `Secure`, `SameSite` cookies with CSRF protection while keeping
access tokens short-lived and in memory.

## Reporting vulnerabilities

Do not open a public issue containing secrets, personal data, or an exploitable proof of concept.
Privately provide the affected version, reproduction steps, impact, and suggested mitigation to the
repository owner.

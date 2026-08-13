# StockFlow documentation

StockFlow is a modular Spring Boot application with a server-rendered Thymeleaf workspace,
REST APIs, PostgreSQL persistence, and authenticated STOMP/WebSocket updates.

- [Architecture](ARCHITECTURE.md) describes application boundaries, request flow, data integrity,
  security, and real-time delivery.
- [Operations](OPERATIONS.md) covers configuration, logging, health checks, backups, recovery,
  and production monitoring.
- [Deployment](DEPLOYMENT.md) provides container deployment and release verification guidance.
- [Security](SECURITY.md) records the security model and production hardening checklist.
- `StockFlow_Project_Documentation_v2.docx` is the original planning document. Where it mentions
  React, the implemented architecture described here is authoritative: Thymeleaf, HTML, CSS,
  JavaScript, and jQuery are used instead.

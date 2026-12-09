[![Java CI](https://github.com/vankudothuadhinaik/UPI_Without_Internet/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/vankudothuadhinaik/UPI_Without_Internet/actions/workflows/ci.yml)
[![Java 17](https://img.shields.io/badge/Java-17-007396?logo=openjdk&logoColor=white)](https://adoptium.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

# UPI Offline Mesh — Offline Payment Simulation

A Java and Spring Boot prototype for studying encrypted payment messages, simulated offline exchange, store-and-forward delivery, and idempotent settlement. It is a learning project, not a UPI implementation or a real payment service.

> **Safety and scope:** The application has a development simulator and a production-profile bridge-ingestion path. Native Android, Bluetooth LE, and Wi-Fi Direct transport are not implemented. There is no NPCI or bank integration and no real money movement. Secure device enrollment, end-user identity, per-account authorization, operational key management, and independent security review remain incomplete. Run only in a local or isolated test environment; do not expose it publicly or use it for real payments. See [security issue #15](https://github.com/vankudothuadhinaik/UPI_Without_Internet/issues/15).

## Visual overview

![Architecture diagram showing encrypted QR messages, simulated store-and-forward delivery, and the settlement gateway](docs/upi-offline-architecture.svg)

The [demo video](https://youtu.be/_jcLwtK2IOU) shows QR generation and the simulated delivery-to-settlement flow. The image above is an architecture diagram; it is not a captured application screenshot.

## What is implemented

- Hybrid payload encryption with AES-256-GCM and RSA-OAEP key wrapping.
- RSA-PSS signatures for payment instructions, with sender public-key lookup and verification.
- Freshness and replay checks using signed timestamps, expiry, nonce uniqueness, and packet fingerprints.
- Idempotent settlement guarded by database uniqueness and atomic state changes.
- Development-only QR and dashboard flows, plus a server-side mesh/store-and-forward simulation.
- Production-profile bridge ingestion authenticated with per-bridge HMAC credentials and timestamp/nonce replay checks backed by Redis.
- PostgreSQL support, Flyway migrations, OpenAPI documentation, Docker Compose, and GitHub Actions CI.

## Architecture and trust boundaries

```text
Device simulation                 Simulated bridge                Settlement service
  create + sign                       store/forward                    verify + settle
       │                                  │                                  │
       └── AES-GCM payload in QR ────────►│── signed bridge request ────────►│
                                          │                                  ├─ verify signature/freshness
                                          │                                  ├─ reject replay/duplicate
                                          │                                  └─ atomically update ledger
```

The current mesh is server-side simulation. The bridge API is not a native radio transport, and the demo operator key is not user identity or account-level authorization.

## Quick start

**Requirements:** JDK 17 and the included Maven Wrapper. Docker is optional for the local demo.

Run the development profile:

```bash
./mvnw spring-boot:run
```

On Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

Open the local dashboard at `http://localhost:8080`, the QR demo at `http://localhost:8080/qr-demo`, or Swagger UI at `http://localhost:8080/swagger-ui.html`. Development-only simulator routes require `X-Demo-Operator-Key`; configure `UPI_OPERATOR_KEY` for a local value rather than reusing a shared credential.

### Docker production-profile bridge demo

The Compose stack uses the `prod` profile, which disables the dashboard, QR simulator, demo seeding, and account/transaction listing routes. Copy `.env.example` to `.env`, replace every placeholder with local random secrets, and then run:

```bash
docker compose up --build
```

Keep `.env` out of version control. Bridge ingestion fails closed unless bridge credentials are configured and Redis replay protection is available. See [bridge request signing](docs/bridge-request-signing.md) for the canonical request format and client example.

## API surface

| Method | Endpoint | Availability |
|---|---|---|
| `GET` | `/api/server-key` | Public server-key discovery |
| `POST` | `/api/bridge/ingest` | Production profile; signed bridge request required |
| `POST` | `/api/demo/send` | Development profile; operator key required |
| `POST` | `/api/demo/qr` | Development profile; operator key required |
| `POST` | `/api/mesh/gossip` | Development profile; operator key required |
| `POST` | `/api/mesh/flush` | Development profile; operator key required |
| `GET` | `/api/accounts` | Development profile; operator key required |
| `GET` | `/api/transactions` | Development profile; operator key required |

Demo endpoints are not registered in the production profile. Exact request/response schemas are available in Swagger UI when the local application is running.

## Verification evidence

The [latest recorded successful Java CI run](https://github.com/vankudothuadhinaik/UPI_Without_Internet/actions/runs/47817536371), dated 2026-12-07, runs the project’s automated checks, including tests for encryption/decryption, tamper rejection, duplicate and concurrent settlement, replay prevention, operator-key enforcement, and bridge authentication. CI is evidence for those checks; it is not a payment-security certification.

Run the test suite locally:

```bash
./mvnw test
```

On Windows:

```powershell
.\mvnw.cmd test
```

## Repository guide

- `src/main/java` — API controllers, domain models, cryptography, services, and configuration.
- `src/main/resources` — application configuration and dashboard templates.
- `src/test/java` — unit and integration tests.
- `docs/bridge-request-signing.md` — signed bridge request contract and example.
- `docs/upi-offline-architecture.svg` — architecture and trust-boundary diagram.

## Maintainer

[Vankudothu Adhi Naik](https://github.com/vankudothuadhinaik)

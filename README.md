[![Java CI](https://github.com/vankudothuadhinaik/UPI_Without_Internet/actions/workflows/ci.yml/badge.svg)](https://github.com/vankudothuadhinaik/UPI_Without_Internet/actions)

# **🔐 UPI Offline Mesh — Offline Payment Simulation**

[![Java 17](https://img.shields.io/badge/Java-17-blue)](https://adoptium.net/)
[![Spring Boot 3.3](https://img.shields.io/badge/Spring%20Boot-3.3-green)](https://spring.io/projects/spring-boot)
![License](https://img.shields.io/badge/License-MIT-yellow)

> **A backend prototype for encrypted offline-payment message simulation and idempotent settlement.**
>
> Two devices with zero network connectivity can exchange payment information through encrypted QR codes. When a device or bridge regains connectivity, the transaction can be forwarded to the backend settlement gateway for verification and idempotent processing.

> ⚠️ **Current Status:** This repository implements the **backend settlement gateway**, **QR-code payment simulation**, and **server-side mesh/store-and-forward simulation**. Native Bluetooth LE / WiFi Direct transport and Android integration are planned future work.
>
> **Security warning:** The `dev` profile protects simulator, dashboard, and account/transaction routes with `X-Demo-Operator-Key`. The `prod` profile does not register demo account seeding, dashboard pages, QR simulation, or mesh mutation routes; bridge ingestion requires individually configured HMAC credentials, timestamp and nonce, plus a Redis replay check. This is service-level/operator authentication, not end-user identity or per-account authorization. Secure device enrollment and persistent production server-key management remain missing, and the protocol has not had an independent security review. Run only in an isolated local/test environment. Do not expose this service to the public internet or use it for real payments. Track remaining gates in [security issue #15](https://github.com/vankudothuadhinaik/UPI_Without_Internet/issues/15).

---

## **🏗️ Architecture**

![UPI offline payment architecture and trust boundaries](docs/upi-offline-architecture.svg)

```text
┌────────────────────┐
│   Sender Device    │
│     Offline        │
│                    │
│ • Compose payment  │
│ • Encrypt payload  │
│ • Generate QR      │
└─────────┬──────────┘
          │
          │ QR / Transaction
          ▼
┌────────────────────┐
│   Mesh / Bridges   │
│                    │
│ • Store & forward  │
│ • Gossip delivery  │
│ • Duplicate packet │
│   handling         │
└─────────┬──────────┘
          │
          │ Connectivity restored
          ▼
┌────────────────────────────────┐
│     Spring Boot Gateway         │
│                                │
│ • Receive transaction          │
│ • Verify / decrypt payload     │
│ • Generate transaction hash    │
│ • Idempotency check            │
│ • Atomic settlement            │
│ • Update transaction ledger    │
└──────────────┬─────────────────┘
               │
               ▼
        ┌───────────────┐
        │ Account / DB  │
        │    State      │
        └───────────────┘
```

## 🚀 Live Demo

Run the application locally and open:
QR Demo: http://localhost:8080/qr-demo
The demo allows you to generate an encrypted payment QR code and follow the transaction through the simulated offline payment and settlement flow.

### **🎥 Demo Video**

[Watch the full demo on YouTube](https://youtu.be/_jcLwtK2IOU) — Flow shown: QR generation → transaction propagation → bridge ingestion → settlement

## ✨ Key Features

| Feature                           | Implementation                                 | Purpose                                    |
| --------------------------------- | ---------------------------------------------- | ------------------------------------------ |
| 🔐 **Hybrid Encryption**          | RSA-OAEP + AES-256-GCM                         | Protect payment payloads                   |
| 📱 **Offline QR Payments**        | ZXing QR generation                            | Exchange payment data without internet     |
| 🌐 **Store-and-Forward Mesh**     | Server-side mesh simulation                    | Model disconnected transaction propagation |
| ⚡ **Idempotent Settlement**       | SHA-256 transaction fingerprint + atomic claim | Prevent duplicate settlement               |
| 🔄 **Gossip Propagation**         | Bridge/node simulation                         | Demonstrate transaction forwarding         |
| 🪪 **Operator API Key**           | Constant-time check on operator routes         | Protect demo mutations and private reads   |
| 🔏 **Bridge Request Authentication** | Per-node HMAC-SHA256, timestamp, Redis nonce guard | Bind bridge ID to signed request bytes |
| 🛡️ **Authenticated Encryption**  | AES-GCM authentication tag                     | Detect modified ciphertext                 |
| 📊 **Transaction Dashboard**      | Dev-profile Spring Boot + Thymeleaf            | Monitor isolated demo activity              |
| 📚 **API Documentation**          | OpenAPI / Swagger                              | Explore and test APIs                      |
| 🐳 **Docker Support**             | Docker / Docker Compose                        | Simplify local deployment                  |
| 🔄 **Database Migration Support** | Flyway                                         | Manage database schema changes             |
| 🔏 **Digital Signatures**         | RSA-PSS per-device keypairs                    | Verify signed payment instructions; secure enrollment remains out of scope |
| 🤖 **CI**                         | GitHub Actions                                 | Automatically build and test changes       |   

## 🛠️ Tech Stack

| Layer                     | Technology                             |
| ------------------------- | -------------------------------------- |
| **Language**              | Java 17                                |
| **Backend**               | Spring Boot 3.3                        |
| **API**                   | REST APIs                              |
| **Security**              | RSA-OAEP,AES-256-GCM, RSA-PSS, SHA-256 |
| **Database**              | H2 for development, PostgreSQL support |
| **Caching / Idempotency** | ConcurrentHashMap, Redis support       |
| **QR Generation**         | ZXing                                  |
| **Frontend / Dashboard**  | Thymeleaf                              |
| **API Documentation**     | OpenAPI 3 / Swagger UI                 |
| **Database Migration**    | Flyway                                 |
| **Build Tool**            | Maven                                  |
| **Containerization**      | Docker / Docker Compose                |
| **CI**                    | GitHub Actions                         |

## 🚀 Quick Start

### Prerequisites
Make sure you have:
• JDK 17 or higher
• Maven Wrapper included in the repository
• Docker and Docker Compose (optional)

### Run Locally

Linux / macOS
./mvnw spring-boot:run

Windows
mvnw.cmd spring-boot:run

**Open in Browser**

| 🏠 Dashboard   | [http://localhost:8080](http://localhost:8080)                           |
| 📱 QR Demo     | [http://localhost:8080/qr-demo](http://localhost:8080/qr-demo)           |
| 📚 Swagger UI  | [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html) |
| 🗄️ H2 Console | [http://localhost:8080/h2-console](http://localhost:8080/h2-console)     |

The isolated `dev` profile uses local demo key `local-demo-only-change-this-token-32-chars` unless `UPI_OPERATOR_KEY` is set. Every `/api/**` demo/operator route requires the `X-Demo-Operator-Key` header; the dashboard and QR demo ask for the key and keep it in page memory only. Production mode does not load demo seeding, QR, mesh, dashboard, or account-list routes. It exposes public server-key discovery and signed bridge ingestion only; bridge ingestion fails closed until node credentials are configured and Redis replay protection is reachable. The production operator-key setting is also required by Compose and protects any future operator routes.

Bridge credentials use comma-separated `bridge-id=base64url-secret` entries. Generate each secret from at least 32 random bytes, keep it in a secret manager, and rotate by adding a new bridge ID before revoking the old ID. See [bridge request signing](docs/bridge-request-signing.md) for the canonical request and client example.

### Run with Docker (`prod` profile; bridge endpoint only)

```bash
cp .env.example .env
# Replace the placeholders with new random secrets before starting the stack.
docker compose up --build
```

The container publishes app, PostgreSQL, and Redis ports on loopback only. The `prod` profile disables simulator and dashboard routes; use the local Maven `dev` profile for the interactive demo.

To stop the containers:

```bash
docker compose down
```

#### PostgreSQL + Redis production-profile smoke test

The repository CI starts PostgreSQL and Redis and runs the test suite with the `prod` profile. For a local Compose deployment, set `DB_PASSWORD` in your shell or an untracked `.env` file before running Compose:

```bash
export DB_PASSWORD='choose-a-local-development-password'
export UPI_OPERATOR_KEY='replace-with-at-least-32-random-bytes-as-hex'
SPRING_PROFILES_ACTIVE=prod docker compose up --build
```

This is still a prototype. Do not use production-profile configuration as evidence of production payment readiness; key provisioning, operational controls, recovery workflows, and independent security review remain incomplete.

## 📡 API Endpoints

| Method | Endpoint             | Description                                    |
| ------ | -------------------- | ---------------------------------------------- |
| `GET`  | `/api/server-key`    | Retrieve the server RSA public key             |
| `POST` | `/api/demo/send`     | Create and inject a demo payment               |
| `POST` | `/api/demo/qr`       | Generate an encrypted payment QR (JSON body; `dev` profile) |
| `POST` | `/api/mesh/gossip`   | Execute a mesh gossip propagation round        |
| `POST` | `/api/mesh/flush`    | Flush queued bridge transactions               |
| `POST` | `/api/bridge/ingest` | Submit an HMAC-authenticated transaction (signed body; `prod` profile) |
| `GET`  | `/api/accounts`      | Retrieve demo account information (`dev` profile; operator key required) |
| `GET`  | `/api/transactions`  | Retrieve demo transaction history (`dev` profile; operator key required) |

All remaining simulator endpoints above are available only in the `dev` profile and require `X-Demo-Operator-Key`. In the `prod` profile, the demo endpoints and dashboard are not registered.

## 🔐 Security Model

**1. Hybrid Encryption**
The payment payload uses a hybrid encryption approach:

Payment Payload
      │
      ▼
AES-256-GCM
      │
      ▼
Encrypted Payload
      │
      +
      │
RSA-OAEP
      │
      ▼
Protected AES Key

AES-256-GCM provides:

• Confidentiality
• Authenticated encryption
• Tamper detection
RSA-OAEP is used for protecting the symmetric encryption key rather than encrypting the entire payment payload directly. This combines the efficiency of symmetric encryption with asymmetric key protection.

**2. Transaction Fingerprinting**
Identical ciphertext deliveries use a SHA-256 fingerprint for the fast idempotency cache. Each signed payment instruction also carries a stable UUID nonce that is stored under a database unique constraint, so re-encrypting the same signed instruction cannot create a second settlement.

Transaction Data
       │
       ▼
    SHA-256
       │
       ▼
Transaction Fingerprint

The fingerprint is used during the idempotency/duplicate-processing flow.

**3. Idempotent Settlement**
The system is designed to prevent the same transaction from being settled multiple times when duplicate bridge deliveries occur.

Bridge A ─────┐
              │
Bridge B ─────┼────► Settlement Gateway
              │
Bridge C ─────┘
                       │
                       ▼
                 Idempotency Check
                       │
              ┌────────┴────────┐
              ▼                 ▼
          First Claim        Duplicate
              │                 │
              ▼                 ▼
           Settle             Reject

This is particularly important in a store-and-forward system where the same transaction may reach the settlement gateway through multiple paths.

**4. Transaction Freshness & Replay Defense**

Each `PaymentInstruction` contains:
- **`nonce`** — a canonical UUID unique to the payment intent and stored under a database unique constraint
- **`signedAt`** — epoch millis when the sender signed
- **`expiresAt`** — epoch millis when the payment expires (default 24h)

The settlement gateway rejects packets where:
- `age` exceeds `maxAgeSeconds` (configurable, default 86400)
- `age` is more than 5 minutes in the future (clock-skew tolerance)
- the same signed `nonce` has already been recorded, even if a new ciphertext was generated

This provides explicit replay-attack protection within the configured time window.

**5. Hardware Security Roadmap**
Future Android integration can use hardware-backed key storage such as:

• Android StrongBox
• Trusted Execution Environment (TEE)

This is planned future work, not part of the current backend implementation.

### **6. Digital Signature Verification (Authentication Boundary)**

Each device generates its own 2048-bit RSA keypair. The private key never leaves the device. The public key is registered with the settlement gateway and linked to the device's VPA.

```text
Payment Instruction (canonical)
       │
       ▼
   RSA-PSS Sign
   (device private key)
       │
       ▼
   Signature
       │
       +────► Encrypted into packet
       │
       ▼
Settlement Gateway
       │
       ▼
   Decrypt packet
       │
       ▼
   Look up sender's public key by fingerprint
       │
       ▼
   Verify RSA-PSS signature
       │
   ┌───┴───┐
   ▼       ▼
  VALID   INVALID
   │         │
   ▼         ▼
 Settle    Reject

## 🔄 Payment Flow

             CREATE PAYMENT
                    │
                    ▼
          Build Transaction
                    │
                    ▼
          Sign with Device Key
             RSA-PSS
                    │
                    ▼
          Encrypt Payload
          AES-256-GCM
                    │
                    ▼
        Protect Encryption Key
             RSA-OAEP
                    │
                    ▼
             Generate QR
                    │
                    ▼
          OFFLINE EXCHANGE
                    │
                    ▼
          Store / Forward
                    │
                    ▼
            Bridge Node
                    │
                    │ Internet Available
                    ▼
          Settlement Gateway
                    │
                    ▼
               Decrypt
                    │
                    ▼
          Verify Signature
         (sender's public key)
                    │
              ┌────┴────┐
              ▼         ▼
           VALID     INVALID
              │         │
              ▼         ▼
         Check Fresh   Reject
         (nonce/expiry)
              │
              ▼
         Idempotency
              │
       ┌──────┴──────┐
       ▼             ▼
   Duplicate      New TX
       │             │
       ▼             ▼
    Reject       Atomic Claim
                      │
                      ▼
                 Debit / Credit
                      │
                      ▼
                    SETTLED

## 🌐 Mesh / Store-and-Forward Model

The current project simulates the behavior of disconnected bridge nodes on the backend.
A simplified propagation flow is:

Node A
  │
  ▼
Node B
  │
  ├────────► Node C
  │
  ▼
Node D
  │
  │ Internet restored
  ▼
Settlement Gateway

A bridge can temporarily retain a transaction and forward it when connectivity becomes available.
**Important scope:** The current repository does not implement native Bluetooth LE or WiFi Direct communication. Instead, the backend models the transaction propagation and settlement behavior that such a transport layer could use.

## 🧪 Testing
Run the test suite with:

Linux / macOS
./mvnw test

Windows
mvnw.cmd test

Current tests cover encryption/decryption, tamper rejection, duplicate/concurrent settlement, payment replay, operator-key enforcement, and bridge HMAC authentication/replay checks.

Existing protocol tests also cover:

• Encryption/decryption round-trip
• Tampered ciphertext rejection
• Duplicate transaction handling
• Concurrent duplicate ingestion
• Idempotent settlement behavior
• Replay attack defense (same packet submitted twice)
• Digital signature verification (valid signature, forged signature, duplicate)

Concurrency Scenario
The project includes a concurrency test that simulates multiple delivery attempts for the same transaction.

             Same Transaction
                    │
        ┌───────────┼───────────┐
        ▼           ▼           ▼
     Thread 1    Thread 2    Thread 3
        │           │           │
        └───────────┼───────────┘
                    ▼
             Idempotency Check
                    │
          ┌─────────┴─────────┐
          ▼                   ▼
       SETTLED             DUPLICATE

The purpose is to verify that concurrent duplicate delivery does not result in multiple settlements.

## 🔎 Observability

The application includes a web dashboard for viewing transaction activity during development and demonstrations.
The dashboard helps visualize:

• Accounts
• Transactions
• Settlement status
• Transaction flow

This is intended primarily for development, testing, and demonstration.

## ⚠️ Limitations
This project is a research/educational prototype and is not a production UPI implementation.
Current limitations include:

• No direct integration with NPCI or real bank settlement rails
• No real bank accounts or monetary transfers
• Native Bluetooth LE transport is not implemented
• Native WiFi Direct transport is not implemented
• Mesh networking is currently simulated server-side
• H2 is used for local development
• Identity and key provisioning are simplified
• Android hardware-backed key storage is not yet integrated
• The cryptographic protocol has not undergone formal security certification
• Production-grade deployment infrastructure is outside the current scope

These limitations are intentional and define the current prototype boundary.

## 🔮 Future Work
Planned improvements include:

📱 Native Mobile Layer

• Android sender/receiver application
• Bluetooth LE communication
• WiFi Direct communication
• Offline device discovery

### Idempotency store availability

The single-process development profile explicitly permits a local in-memory fallback when Redis is unavailable. The production profile disables this fallback: if Redis cannot claim a packet hash, ingestion fails closed instead of pretending a process-local map can prevent duplicate settlement across multiple application instances. This is a safety property of the simulation, not a claim of production payment readiness. Each Redis claim stores a unique owner token, and release uses an atomic compare-and-delete script. A delayed worker therefore cannot delete a newer worker's claim after the original TTL expires. The database's unique packet-hash and payment-nonce constraints remain the durable final guard.

### **🔐 Security**
- ~~Digital signatures for sender authentication~~ ✅ Implemented
- Stronger device identity provisioning (certificate chains, attestation)

🌐 Distributed System

• More realistic mesh simulation
• Network failure simulation
• Multi-hop routing
• Duplicate propagation analysis
• Malicious-node / Byzantine behavior handling

🗄️ Persistence

• Production PostgreSQL deployment
• Strong database-level transaction constraints
• Durable transaction ledger
• Improved recovery mechanisms

📊 Performance

• Concurrent settlement benchmarks
• Encryption performance measurements
• Load testing
• Mesh propagation latency analysis

🔬 Research

• Formal protocol specification
• Security threat modeling
• Protocol verification
• Failure-mode analysis

## 🧩 Project Structure

src/
├── main/
│   ├── java/
│   │   └── com/demo/upimesh/
│   │       ├── config/
│   │       ├── controller/
│   │       ├── crypto/
│   │       ├── model/
│   │       ├── service/
│   │       └── ...
│   │
│   └── resources/
│       ├── templates/
│       └── application.properties
│
└── test/
    └── java/
        └── com/demo/upimesh/

The project separates API controllers, cryptographic components, domain models, services, and configuration to keep the backend modular.

## 📋 Example Transaction Lifecycle

• Sender creates payment
• Payment payload is encrypted
• Encrypted payload is encoded into QR
• Transaction can be exchanged offline
• Bridge/store-and-forward layer retains transaction
• Connectivity becomes available
• Bridge submits transaction to gateway
• Gateway decrypts and validates transaction
• Transaction fingerprint is checked
• Duplicate transactions are rejected
• Valid transaction is settled
• Transaction is recorded in the ledger


## 👤 Author

**Vankudothu Adhi Naik**
GitHub: [vankudothuadhinaik](https://github.com/vankudothuadhinaik)














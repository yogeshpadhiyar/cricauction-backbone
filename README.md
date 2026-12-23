# CricAuction Backbone

High-performance, ultra-low-latency backend infrastructure powering the **CricAuction** real-time tournament, team, player, and live cricket auction platform. Built with **Spring Boot 4.1.1**, **Java 23 Virtual Threads (Project Loom)**, and **Pure PostgreSQL 16+** with dynamic Master-Replica connection routing.

---

## Technical Highlights

- **Pure PostgreSQL Strategy**: Leverages transactional advisory locks (`pg_advisory_xact_lock`), partial indexes, and optimistic locking (`@Version`) without external Redis dependencies.
- **Master-Replica Routing**: Custom `DynamicDataSourceRouter` that automatically routes `@Transactional(readOnly = true)` queries to the Read Replica while directing micro-writes and locked queries to the Primary Master DB.
- **CQRS Read-Before-Write Pattern**: Separates read verification from micro-write transactions (`AuthQueryService` vs `AuthPersistenceService`, `TeamQueryService` vs `TeamPersistenceService`, etc.) to minimize Master connection hold times to under 2 ms.
- **Resilience Engine**: Token-bucket sliding window rate limiting, service-isolated `CircuitBreaker`, and exponential retry with jitter.
- **Enterprise Security (OWASP Top 10 API)**: Stateless HMAC-SHA256 JWT, immediate deactivated session revocation in `JwtAuthenticationFilter`, PII masking, and directory root traversal defenses.
- **Automated Housekeeping**: `@Scheduled` hourly cleanup of expired OTPs and revoked refresh tokens via `AuthTokenCleanupScheduler`.

---

## Architectural Modules

| Module | Scope | Master Documentation Guide |
|---|---|---|
| **Module 1** | Authentication, RBAC, OAuth2, OTP & Security | [MODULE_1_AUTHENTICATION_AND_SECURITY_MASTER_GUIDE.md](MODULE_1_AUTHENTICATION_AND_SECURITY_MASTER_GUIDE.md) |
| **Module 2** | Profile, Player Cricket Stats & Storage | [MODULE_2_PROFILE_MANAGEMENT_MASTER_GUIDE.md](MODULE_2_PROFILE_MANAGEMENT_MASTER_GUIDE.md) |
| **Module 4** | Tournament Lifecycle, Purse & Rules Wizard | [MODULE_4_TOURNAMENT_MANAGEMENT_MASTER_GUIDE.md](MODULE_4_TOURNAMENT_MANAGEMENT_MASTER_GUIDE.md) |
| **Module 5** | Team Provisioning, Captain Claims & Squads | [MODULE_5_TEAM_AND_CAPTAIN_MANAGEMENT_MASTER_GUIDE.md](MODULE_5_TEAM_AND_CAPTAIN_MANAGEMENT_MASTER_GUIDE.md) |

---

## Technical Architecture & Reports

- **Database Architecture**: [cricauction-database-architecture.md](cricauction-database-architecture.md)
- **API Specification**: [cricauction-api-specification.md](cricauction-api-specification.md)
- **Read-Before-Write Guide**: [STRATEGY_1_READ_BEFORE_WRITE_IMPLEMENTATION_GUIDE.md](STRATEGY_1_READ_BEFORE_WRITE_IMPLEMENTATION_GUIDE.md)
- **Security Audit Report**: [SECURITY_AUDIT_REPORT.md](SECURITY_AUDIT_REPORT.md)
- **Ponytail Audit Report**: [PONYTAIL_AUDIT_FIXES_REPORT.md](PONYTAIL_AUDIT_FIXES_REPORT.md)
- **5,000 Concurrent Users Benchmark**: [CONCURRENCY_5000_USERS_FULL_FLOW_TEST_REPORT.md](CONCURRENCY_5000_USERS_FULL_FLOW_TEST_REPORT.md)

---

## Getting Started

### Installing Docker
No local Java, Maven, or PostgreSQL installation is required—only Docker with Docker Compose.

- **macOS (Apple Silicon / Intel)**
  1. Download **Docker Desktop for Mac** from [docker.com/products/docker-desktop](https://www.docker.com/products/docker-desktop/) (or install via Homebrew: `brew install --cask docker`).
  2. Open **Docker.app** from Applications and complete the initial setup until the whale icon shows Docker is running.
- **Windows (10/11 64-bit)**
  1. Download and run the **Docker Desktop for Windows** installer from [docker.com/products/docker-desktop](https://www.docker.com/products/docker-desktop/).
  2. Enable the **WSL 2** option during setup (reboot if prompted).
  3. Launch **Docker Desktop** and wait until the engine status shows running.
- **Linux (Ubuntu / Debian)**
  ```bash
  curl -fsSL https://get.docker.com | sh
  sudo usermod -aG docker "$USER"
  # Log out and back in (or run: newgrp docker) so you can run docker without sudo
  ```
  Docker's official install script includes the Compose plugin (`docker compose`). For other distros, see [docs.docker.com/engine/install](https://docs.docker.com/engine/install/).

Verify installation in a terminal:
```bash
docker --version && docker compose version
```

### One-Click Run with Docker (Recommended for Any Device)
Only **Docker Desktop** (or Docker Engine + Compose) is required — no local Java, Maven, or PostgreSQL installation needed.

- **macOS**: Double-click [start.command](start.command)
- **Windows**: Double-click [start.bat](start.bat)
- **Linux / macOS Terminal**: `./start.sh`
- **Manual CLI**: `docker compose up --build -d`

On first run the launcher copies `.env.example` to `.env` (generating a random `JWT_SECRET` when `openssl` is available), builds the Java 23 Spring Boot image, starts PostgreSQL 16, applies all Flyway migrations (`V1`–`V35`), waits until the API is healthy, and opens Swagger UI at `http://localhost:8080/swagger-ui.html`.

| Service | URL / Command |
|---|---|
| API Base | `http://localhost:8080/api/v1` |
| Swagger UI | `http://localhost:8080/swagger-ui.html` |
| OpenAPI JSON | `http://localhost:8080/v3/api-docs` |
| WebSocket (Auction) | `ws://localhost:8080/ws/v1/auction` |
| WebSocket (Matches) | `ws://localhost:8080/ws/v1/matches` |
| Stop stack | `docker compose down` |
| Stop & wipe DB/uploads | `docker compose down -v` |
| View logs | `docker compose logs -f app` |

Copy `.env.example` to `.env` to change ports (`APP_PORT`, `HOST_DB_PORT`), database credentials, pool sizes (`DB_POOL_MAX`), `JWT_SECRET`, CORS origins, or Google OAuth settings.

#### Running Directly with `Dockerfile` (Without Compose)
If you want to build and run the [Dockerfile](Dockerfile) manually (Java 23) instead of using Docker Compose:

```bash
# 1. Create a shared Docker network
docker network create cricauction-net

# 2. Start PostgreSQL 16
docker run -d --name cricauction-postgres \
  --network cricauction-net \
  -e POSTGRES_DB=cricauction \
  -e POSTGRES_USER=cricauction \
  -e POSTGRES_PASSWORD=cricauction_dev_password \
  -p 5432:5432 \
  -v postgres_data:/var/lib/postgresql/data \
  postgres:16-alpine -c max_connections=200

# 3. Build the application image from Dockerfile
docker build -t cricauction-backbone:latest .

# 4. Run the application container
docker run -d --name cricauction-app \
  --network cricauction-net \
  -p 8080:8080 \
  -e DB_HOST=cricauction-postgres \
  -e DB_PORT=5432 \
  -e DB_NAME=cricauction \
  -e DB_USER=cricauction \
  -e DB_PASSWORD=cricauction_dev_password \
  -e SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE=20 \
  -e SPRING_DATASOURCE_HIKARI_MINIMUM_IDLE=5 \
  -e JWT_SECRET=change_this_to_a_random_secret_at_least_32_characters_long \
  -e CRICAUCTION_STORAGE_LOCAL_BASE_DIR=/app/uploads \
  -v uploads_data:/app/uploads \
  cricauction-backbone:latest

# 5. Check logs & open Swagger UI (http://localhost:8080/swagger-ui.html)
docker logs -f cricauction-app

# 6. Stop & remove containers when finished (add volume rm to wipe data)
docker rm -f cricauction-app cricauction-postgres
docker network rm cricauction-net
```

> **Note:** To connect to an existing PostgreSQL database on your host machine instead of starting a Postgres container, omit step 2 and pass `-e DB_HOST=host.docker.internal` (macOS/Windows) or `--network host -e DB_HOST=localhost` (Linux).

### Local Development (Without Docker)
#### Prerequisites
- **JDK 23+** (OpenJDK 23 recommended)
- **Maven 3.9+** (or project `./mvnw` wrapper)
- **PostgreSQL 16+** (for production/live profiles; H2 in PostgreSQL compatibility mode used for test suite)

#### Running the Application
```bash
./mvnw spring-boot:run
```

#### Running the Automated Test Suite (83 Tests)
```bash
./mvnw test
```

All 83 automated unit, integration, and high-concurrency tests (including 5,000-user actual DB benchmarks) run in ~60 seconds with **0 failures, 0 errors, 0 skipped**.

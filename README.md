# TrustFlow Pulse — API Health Monitoring & Predictive Incident Management System

An enterprise-style full-stack observability platform built with **Java 21 + Spring Boot 3 + MySQL 8** and **React + Vite + Tailwind CSS + Recharts**.

---

## Core Capabilities

- **Multi-Service Telemetry Ingestion**: Collects response latency, database connection pool utilization, request timeout rate, and failure rate per API service.
- **Historical Metrics & Baseline Analysis**: Queries 1h, 24h, 7d, and 30d telemetry history and computes historical baselines to detect sudden spikes.
- **Configurable Rule-Based Risk Scoring Engine (0–100)**:
  - High response time (`+25` default)
  - High DB connection usage (`+25` default)
  - High timeout rate (`+30` default)
  - High failure rate (`+20` default)
  - Classifications: `HEALTHY` (0–29), `LOW_RISK` (30–49), `MEDIUM_RISK` (50–69), `HIGH_RISK` (70–89), `CRITICAL` (90–100), plus `DOWN` for severe unavailability.
- **Automated Incident Generation & Root-Cause Diagnostics**:
  - Automatically creates incidents when configured risk thresholds are exceeded.
  - Deduplicates active (`OPEN` / `INVESTIGATING`) incidents for the same service and condition signature.
  - Separates **observed telemetry evidence** (`incident_evidence`) from **possible diagnostic causes** and **recommended corrective actions**.
- **Security & Role-Based Access Control (RBAC)**:
  - BCrypt password hashing (`BCryptPasswordEncoder`).
  - JWT authentication delivered via `HttpOnly` cookies for the React web app (avoiding `localStorage` token storage) and `Authorization: Bearer <token>` for monitoring agents and API clients.
  - `ADMIN` vs `USER` permissions enforced in Spring Security and React route guards.
- **Interactive Enterprise Dashboard**:
  - Dark-themed observability console with live summary cards, 4 Recharts visualizations, auto-refresh polling, manual refresh, and simulated demo telemetry indicators.

---

## Monorepo Structure

```text
api-health-monitor/
├── backend/                  # Spring Boot 3 (Java 21) REST API & Engines
│   ├── src/main/java/com/trustflow/apimonitor/
│   │   ├── config/           # OpenAPI config & DataInitializer
│   │   ├── controller/       # Thin REST controllers
│   │   ├── dto/              # Request & Response records
│   │   ├── engine/           # RiskScoringEngine, RootCauseDiagnosticEngine, IncidentGeneratorEngine
│   │   ├── entity/           # JPA entities mapped to MySQL tables
│   │   ├── exception/        # GlobalExceptionHandler & domain exceptions
│   │   ├── repository/       # Spring Data JPA repositories
│   │   ├── security/         # JWT filter, SecurityConfig, UserDetailsService
│   │   └── service/          # Business logic services
│   ├── src/main/resources/application.yml
│   ├── src/test/             # JUnit 5, Mockito & SpringBootTest suite
│   └── pom.xml
├── frontend/                 # React 18 + Vite + Tailwind CSS + Recharts
│   ├── src/
│   │   ├── components/       # StatCard, StatusBadge
│   │   ├── context/          # AuthContext (cookie session state)
│   │   ├── layouts/          # MainLayout (sidebar + header)
│   │   ├── pages/            # All 9 application pages
│   │   ├── routes/           # ProtectedRoute (auth + ADMIN guard)
│   │   ├── services/         # Centralized Axios API client
│   │   ├── test/             # Vitest + React Testing Library suite
│   │   └── utils/            # Formatters and health status helpers
│   └── package.json
├── monitoring-agent/         # Simulated telemetry agent (Node.js)
├── database/                 # MySQL 8 schema.sql & docker-compose.yml
├── docs/                     # Architecture & beginner-friendly guide
├── .env.example              # Environment variable template
└── README.md
```

---

## Prerequisites

- **Java 21+**
- **Apache Maven 3.9+**
- **Node.js 18+ & npm**
- **MySQL 8.0** (local installation or Docker Desktop)

---

## Quick Start Guide

### 1. Start MySQL 8 Database

**Option A — Using Docker Compose:**
```bash
cd api-health-monitor/database
docker compose up -d
```

**Option B — Existing Local MySQL 8:**
Run `database/schema.sql` in your MySQL client to initialize `api_health_monitor`:
```bash
mysql -u root -p < api-health-monitor/database/schema.sql
```

### 2. Configure Environment Variables

Copy `.env.example` values or export environment variables in your terminal before starting the backend:
```powershell
$env:DB_HOST="localhost"
$env:DB_PORT="3306"
$env:DB_NAME="api_health_monitor"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="root"
$env:JWT_SECRET="ChangeThisToAStrongRandom256BitSecretKeyForProductionUseOnly123456"
```

### 3. Run the Spring Boot Backend

```bash
cd api-health-monitor/backend
mvn spring-boot:run
```
- Backend API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

> On first startup (`app.seed.enabled=true`), `DataInitializer` seeds:
> - **Admin**: `admin@trustflow.io` / `Admin@12345`
> - **Standard User**: `analyst@trustflow.io` / `User@12345`
> - 5 sample services with simulated baseline telemetry (flagged `simulated: true`).

### 4. Run the React Frontend

```bash
cd api-health-monitor/frontend
npm install
npm run dev
```
- Frontend UI: `http://localhost:5173`

### 5. Run the Simulated Monitoring Agent (Optional Demo Stream)

In a separate terminal:
```bash
cd api-health-monitor/monitoring-agent
node agent.mjs
```
The agent logs in via `POST /api/auth/login` (using `X-Include-Token: true`), retrieves registered services, and posts simulated telemetry every 10 seconds with `simulated: true`.

---

## Running Automated Tests

### Backend (JUnit 5 + Mockito + Spring Boot Test)
```bash
cd api-health-monitor/backend
mvn test
```

### Frontend (Vitest + React Testing Library)
```bash
cd api-health-monitor/frontend
npm test
```

---

## Key REST API Endpoints

| Domain | Endpoints |
|---|---|
| **Auth** | `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/me` |
| **Services** | `GET /api/services`, `POST /api/services` (ADMIN), `GET /api/services/{id}`, `PUT /api/services/{id}` (ADMIN), `DELETE /api/services/{id}` (ADMIN) |
| **Metrics** | `POST /api/metrics/{serviceId}`, `GET /api/metrics/{serviceId}`, `GET /api/metrics/{serviceId}/history?range=1h\|24h\|7d\|30d` |
| **Risk** | `GET /api/risk/{serviceId}`, `GET /api/risk/overview` |
| **Incidents** | `GET /api/incidents`, `GET /api/incidents/{id}`, `GET /api/incidents/service/{serviceId}`, `PUT /api/incidents/{id}/status` (ADMIN) |
| **Dashboard** | `GET /api/dashboard/overview`, `GET /api/dashboard/services`, `GET /api/dashboard/recent-incidents` |
| **Thresholds** | `GET /api/thresholds` (ADMIN), `POST /api/thresholds` (ADMIN), `PUT /api/thresholds/{id}` (ADMIN) |
| **Users** | `GET /api/users` (ADMIN), `PUT /api/users/{id}/role` (ADMIN), `PUT /api/users/{id}/status` (ADMIN) |

# Architecture & Beginner-Friendly Walkthrough

This document explains how every part of **TrustFlow Pulse** fits together so you can understand both the Spring Boot backend and the React frontend.

---

## 1. Layered Backend Architecture (Spring Boot)

1. **`entity/` (Database Models)**:
   - `User` (`users`), `MonitoredService` (`services`), `ServiceMetric` (`service_metrics`), `RiskThreshold` (`risk_thresholds`), `Incident` (`incidents`), and `IncidentEvidence` (`incident_evidence`).
   - All entities extend `BaseEntity`, which automatically manages `created_at` and `updated_at` timestamps.
2. **`repository/` (Database Access)**:
   - Spring Data JPA interfaces (`UserRepository`, `MonitoredServiceRepository`, etc.) generate SQL queries automatically and run custom JPQL queries such as `findBaselineStats` (computing 24-hour historical averages).
3. **`dto/` (Data Transfer Objects)**:
   - Java `record` classes (e.g., `ServiceRequest`, `ServiceResponse`, `MetricIngestionRequest`, `IncidentResponse`) act as the public API contract. JPA entities are never exposed directly in REST responses.
4. **`engine/` (Core Intelligence)**:
   - `RiskScoringEngine`: Evaluates incoming metrics against active `RiskThreshold` limits and 24-hour historical baseline averages, producing a deterministic `0–100` score and health classification.
   - `RootCauseDiagnosticEngine`: Translates breached rules and baseline deviations into structured `IncidentEvidence` records (observed facts), `possibleCauses` (diagnostic hypotheses), and `recommendedActions` (runbook steps).
   - `IncidentGeneratorEngine`: Automatically creates incidents when risk exceeds `incidentRiskThreshold` (or when a service is `DOWN`), while preventing duplicate `OPEN`/`INVESTIGATING` incidents for the same condition signature.
5. **`service/` (Business Workflows)**:
   - Orchestrates repositories, transactions (`@Transactional`), validation, and engines.
6. **`controller/` (Thin HTTP Layer)**:
   - Maps HTTP routes (`/api/...`), validates `@RequestBody` inputs with Bean Validation, enforces `@PreAuthorize` role rules, and delegates everything to services.
7. **`security/` (JWT & RBAC)**:
   - `SecurityConfig`: Configures stateless sessions, CORS, and endpoint authorization rules (`ADMIN` vs `USER`).
   - `JwtAuthenticationFilter`: Reads the JWT either from the `HttpOnly` cookie (`trustflow_auth_token`) or from `Authorization: Bearer <token>`, validates it via `JwtService`, and populates Spring Security's `SecurityContextHolder`.
8. **`exception/`**:
   - `GlobalExceptionHandler` catches validation errors, missing resources (`404`), conflicts (`409`), bad requests (`400`), and security exceptions (`401`/`403`) into a uniform `ApiErrorResponse` JSON payload.

---

## 2. How Data Flows End-to-End (React → Spring Boot → MySQL)

1. **Monitoring Agent / Client** sends `POST /api/metrics/{serviceId}` with response time, DB pool usage, timeout rate, and failure rate.
2. **`MetricsController`** validates the DTO and calls **`MetricsService.ingestMetric()`**.
3. **`MetricsService`** loads the active **`RiskThreshold`** and historical baseline from MySQL via **`ServiceMetricRepository`**.
4. **`RiskScoringEngine`** calculates the `0–100` risk score and status.
5. **`MetricsService`** saves the new **`ServiceMetric`** row and updates **`MonitoredService`**'s latest snapshot in MySQL.
6. If the risk score breaches the incident threshold, **`IncidentGeneratorEngine`** invokes **`RootCauseDiagnosticEngine`** and persists an **`Incident`** + **`IncidentEvidence`** rows in MySQL.
7. **React Dashboard (`DashboardPage`)** polls `GET /api/dashboard/overview`, `GET /api/dashboard/services`, and `GET /api/dashboard/recent-incidents` via Axios (`withCredentials: true`), automatically sending the `HttpOnly` JWT cookie, and renders the live cards, Recharts charts, and tables.

---

## 3. How Authentication Works

- **Web Browser (React)**:
  - On `POST /api/auth/login`, Spring Boot verifies the email/password against the BCrypt hash in `users`, generates a signed JWT, and attaches it in an `HttpOnly` cookie (`Set-Cookie: trustflow_auth_token=...; HttpOnly; SameSite=Lax`).
  - JavaScript (`document.cookie` / `localStorage`) never touches or stores the JWT, protecting against XSS token theft.
  - On page reload, `AuthContext` calls `GET /api/auth/me` to restore the logged-in user's profile and role (`ADMIN` or `USER`).
- **Monitoring Agent / CLI**:
  - Sends `X-Include-Token: true` on login so it receives the JWT in the response body and attaches `Authorization: Bearer <token>` on subsequent `POST /api/metrics/{id}` calls.

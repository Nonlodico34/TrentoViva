# Backend Architecture & Team Conventions

Architectural blueprint and collaboration guidelines for the **Trento Viva** Java backend (`com.trentoviva.backend`).

---

## 1. Layered Architecture & Package Structure

The backend follows a standard 4-layer architecture (`Controller → Service → Repository → SQLite`) using Spring Boot and `JdbcTemplate`:

```mermaid
flowchart LR
    Client["React Frontend / Swagger UI"] --> Security["Security & JWT Filter"]
    Security --> Controller["Controller Layer (@RestController)"]
    Controller --> Service["Service Layer (Business Logic & Transactions)"]
    Service --> Repository["Repository Layer (JdbcTemplate SQL)"]
    Repository --> DB[("SQLite (trentoviva.db)")]
    Service -.-> Stripe["Stripe API / Webhook"]
```

### Directory Layout (`backend/src/main/java/com/trentoviva/backend/`)

```text
com.trentoviva.backend/
├── config/          # CorsConfig, SecurityConfig, JwtAuthenticationFilter, WebMvcConfig (uploads)
├── model/           # Domain models & Enums (UserRole, SpaceStatus, BookingStatus, etc.)
├── dto/             # Request/Response payloads (AuthResponse, QuoteRequest, ErrorResponse, etc.)
├── repository/      # SQLite data access classes using JdbcTemplate
├── service/         # Business rules (split-fee math, anti-overbooking, PDF generation, GDPR)
├── controller/      # REST endpoints matching static/openapi.yaml
└── exception/       # Custom exceptions + @RestControllerAdvice global handler
```

---

## 2. Parallel Workstreams (Team Split)

To avoid merge conflicts, the backend is partitioned into four independent feature modules built on top of the shared `config/`, `model/`, and `exception/` foundation:

| Module | Scope & Endpoints | Key Classes |
| :--- | :--- | :--- |
| **1. Auth & Users** | `/api/auth/*`, `/api/users/*`, JWT, BCrypt, GDPR anonymization | `AuthController`, `UserController`, `AuthService`, `UserRepository`[cite: 1] |
| **2. Spaces & Admin** | `/api/spaces/*`, `/api/admin/spaces/*`, local file upload (max 5 photos, 2MB) | `SpaceController`, `AdminSpaceController`, `SpaceService`, `SpaceRepository`[cite: 2] |
| **3. Bookings & Payments** | `/api/bookings/*`, `/api/payments/stripe/*`, split fees (`+10%`/`-5%`), contract PDF | `BookingController`, `PaymentController`, `BookingService`, `BookingRepository`[cite: 3, 4] |
| **4. Events, Reviews & Analytics** | `/api/events/*`, favorites, `/api/bookings/{id}/reviews`, `/api/reports/*`, `/api/analytics/*` | `EventController`, `ReviewController`, `AnalyticsController`, `ReportService`[cite: 4, 5, 6] |

---

## 3. Standard Error Handling (`ErrorResponse`)

All exceptions must be caught by `GlobalExceptionHandler` (`@RestControllerAdvice`) and serialized to match the `ErrorResponse` schema in `openapi.yaml`:

```json
{
  "timestamp": "2026-11-19T21:00:00Z",
  "status": 409,
  "error": "DATE_OVERLAP",
  "message": "Selected dates overlap with an existing booking for this space."
}
```

### Standard HTTP Status Mapping
- **`400 Bad Request`**: Invalid input fields, duration outside 1–30 days, file > 2MB or > 5 photos[cite: 2, 7].
- **`401 Unauthorized`**: Missing, expired, or invalid JWT token / wrong login credentials[cite: 1].
- **`403 Forbidden`**: Role mismatch (e.g. `CITIZEN` calling `/api/admin/*`) or accessing another user's private resource[cite: 2, 7].
- **`404 Not Found`**: Entity ID does not exist in SQLite.
- **`409 Conflict`**: Double-booking date overlap, duplicate email on register, or deleting a space with active bookings[cite: 1, 3, 7].

---

## 4. Git & Collaboration Rules

- **Branching:** Never push directly to `main`. Create feature branches per module (e.g. `feat/backend-auth`, `feat/backend-spaces`, `feat/frontend-map`).
- **Pull Requests:** Require at least 1 peer review before merging into `main`.
- **Database Sync:** Never commit `*.db` or `*.sqlite` files. Any schema change must be updated in `backend/src/main/resources/schema.sql` and communicated to the team.
- **API Contract Sync:** Any endpoint or payload change must be reflected in `backend/src/main/resources/static/openapi.yaml` before opening a PR.

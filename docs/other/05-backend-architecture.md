# Backend Architecture & Team Conventions

Architectural blueprint and collaboration guidelines for the **Trento Viva** Java backend (`com.trentoviva.backend`).

---

## 1. Layered Architecture & Package Structure

The backend follows a 4-layer architecture (`Controller → Service → Repository → SQLite`) using Spring Boot and `JdbcTemplate`:

```mermaid
flowchart LR
    Client["React Frontend / Swagger UI"] --> Security["Security & Multi-Role JWT Filter"]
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
├── model/           # Domain models & Enums (User, UserRole, SpaceStatus, BookingStatus, etc.)
├── dto/             # Request/Response payloads (AuthResponse, QuoteRequest, ErrorResponse, etc.)
├── repository/      # SQLite data access classes using JdbcTemplate
├── service/         # Business rules (multi-role auth, split-fee math, anti-overbooking, PDF generation, GDPR)
├── controller/      # REST endpoints
└── exception/       # Custom exceptions + @RestControllerAdvice global handler
```

---

## 2. Multi-Role Security & Authorization

* **JWT Claims & Authorities:** `JwtService` embeds both `role` (primary role) and `roles` (full list of active `UserRole` values). On each authenticated request, `JwtAuthenticationFilter` loads the user's current roles from SQLite and populates Spring Security `GrantedAuthority` entries (`ROLE_CITIZEN`, `ROLE_CREATOR`, `ROLE_LANDLORD`, `ROLE_ADMIN`, `ROLE_PUBLIC_ENTITY`).
* **Dynamic Role Extension:** Users registered as `CITIZEN` can enable `CREATOR` and/or `LANDLORD` via `POST /api/users/me/roles` without creating separate accounts.

---

## 3. Feature Modules

| Module | Scope & Endpoints | Key Classes |
| --- | --- | --- |
| **1. Auth & Users** | `/api/auth/*`, `/api/users/me`, `/api/users/me/roles`, JWT, BCrypt, GDPR anonymization | `AuthController`, `UserController`, `AuthService`, `UserRepository` |
| **2. Spaces & Admin** | `/api/spaces/*`, `/api/admin/spaces/*`, local file upload (max 5 photos, 2MB) | `SpaceController`, `AdminSpaceController`, `SpaceService`, `SpaceRepository` |
| **3. Bookings & Payments** | `/api/bookings/*` (`?asRole=`), `/api/payments/stripe/*`, split fees (`+10%`/`-5%`), contract OTP & PDF | `BookingController`, `PaymentController`, `BookingService`, `BookingRepository` |
| **4. Events, Reviews & Analytics** | `/api/events/*`, favorites, `/api/bookings/{id}/reviews`, `/api/reports/*`, `/api/analytics/*` | `EventController`, `ReviewController`, `AnalyticsController`, `ReportService` |

---

## 4. Standard Error Handling (`ErrorResponse`)

All exceptions are caught by `GlobalExceptionHandler` (`@RestControllerAdvice`) and serialized to match the `ErrorResponse` schema:

```json
{
  "timestamp": "2026-11-19T21:00:00Z",
  "status": 409,
  "error": "DATE_OVERLAP",
  "message": "Selected dates overlap with an existing booking for this space."
}

```

### Standard HTTP Status Mapping
- **`400 Bad Request`**: Invalid input fields, duration outside 1–30 days, missing `taxCodeOrVat` on role activation, self-booking attempt, file > 2MB or > 5 photos.
- **`401 Unauthorized`**: Missing, expired, or invalid JWT token / wrong login credentials.
- **`403 Forbidden`**: Role mismatch (e.g. non-`ADMIN` calling `/api/admin/*`) or accessing another user's private resource.
- **`404 Not Found`**: Entity ID does not exist in SQLite.
- **`409 Conflict`**: Double-booking date overlap, duplicate email on register, or deleting a space with active bookings.

---

## 5. Git & Collaboration Rules

- **Database Sync:** Never commit `*.db` or `*.sqlite` files. Any schema change must be reflected in `backend/src/main/resources/schema.sql`.
- **Secrets Protection:** Never commit `.env` files or API keys (`VITE_CARTO_API_KEY`, Stripe keys); keep only `.env.example` templates in version control.
- **API Contract Sync:** Any endpoint or payload change must be reflected in `backend/src/main/resources/static/openapi.yaml` and `docs/`.
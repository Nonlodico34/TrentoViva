# Entity-Relationship Diagram (MVP)

Concise conceptual ER model for the **Trento Viva** platform (excluding Gamification).

> **Single Source of Truth:**
> - **SQLite Schema (DDL & Enums):** [`backend/src/main/resources/schema.sql`](../../backend/src/main/resources/schema.sql)
> - **REST API Contract (OpenAPI 3.0):** [`backend/src/main/resources/static/openapi.yaml`](../../backend/src/main/resources/static/openapi.yaml)

```mermaid
erDiagram
    USER ||--o{ SPACE : "owns (Landlord)"
    USER ||--o{ BOOKING : "books (Creator)"
    USER ||--o{ FAVORITE : "saves"
    USER ||--o{ REVIEW : "writes"
    USER ||--o{ REVIEW : "receives"

    SPACE ||--o{ SPACE_MEDIA : "contains"
    SPACE ||--o{ BOOKING : "reserved in"

    BOOKING ||--|| CONTRACT : "generates"
    BOOKING ||--|| PAYMENT : "settled by"
    BOOKING ||--o| EVENT : "hosts"
    BOOKING ||--o{ REVIEW : "enables"

    EVENT ||--o{ FAVORITE : "bookmarked in"
```

## Cardinality & Domain Notes

- **`USER` → `SPACE` (`1:N`)**: Users with the `LANDLORD` role own and manage one or more commercial spaces.
- **`SPACE` → `SPACE_MEDIA` (`1:N`)**: Each space supports up to 5 photos (`PHOTO`: `.jpg`, `.jpeg`, `.png`, `.webp`) plus floorplans/technical documents (`DOCUMENT`: `.pdf`), max 2MB per file.
- **`USER` + `SPACE` → `BOOKING` (`1:N`)**: Users with the `CREATOR` role book a validated (`FREE`) space for a flash lease of 1 to 30 days.
- **`BOOKING` → `CONTRACT` (`1:1`)**: Every booking creates a pre-filled lease draft consolidated upon checkbox/OTP acceptance.
- **`BOOKING` → `PAYMENT` (`1:1`)**: Tracks the Stripe PaymentIntent status and split-fee amounts (`+10%` Creator fee, `-5%` Landlord fee) without storing card details (PCI-DSS).
- **`BOOKING` → `EVENT` (`1:0..1`)**: Once a booking reaches `PAID`, the Creator can publish one public pop-up store or event listing on the map.
- **`USER` + `EVENT` → `FAVORITE` (`N:M`)**: Citizens bookmark active events to build personalized recommendations.
- **`BOOKING` + `USER` → `REVIEW` (`1:N`)**: Upon booking completion (`COMPLETED`), both Creator and Landlord can submit one role-specific review each (`is_public` flag supported).

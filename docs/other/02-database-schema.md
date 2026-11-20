# Database Schema (SQLite)

- **Source of Truth:** [`backend/src/main/resources/schema.sql`](../../backend/src/main/resources/schema.sql)

## Notes for Developers
- Executed automatically on Spring Boot startup (`spring.sql.init.mode=always`).
- Uses `TEXT` columns with `CHECK` constraints to enforce Java `enum` values (`UserRole`, `SpaceCategory`, `SpaceStatus`, `BookingStatus`, `PaymentStatus`, `EventCategory`, `ReviewAuthorRole`).
- Soft-delete / GDPR anonymization on `users` is handled via the `is_deleted` flag while preserving foreign keys on historical bookings and contracts.

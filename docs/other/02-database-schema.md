# Database Schema (SQLite)

- **Source of Truth:** [`backend/src/main/resources/schema.sql`](../../backend/src/main/resources/schema.sql)

## Notes for Developers
- Executed automatically on Spring Boot startup (`spring.sql.init.mode=always`).
- Uses `TEXT` columns with `CHECK` constraints to enforce Java `enum` values (`UserRole`, `SpaceCategory`, `SpaceStatus`, `BookingStatus`, `PaymentStatus`, `EventCategory`, `ReviewAuthorRole`).
- **Multi-Role Storage (`users.roles`):** Alongside the primary `users.role` column, `UserRepository` maintains a comma-separated `roles` column (auto-migrated at startup if missing) so a single user account can hold multiple capabilities (`CITIZEN`, `CREATOR`, `LANDLORD`) simultaneously.
- **GDPR Anonymization:** Soft-delete on `users` is handled via `is_deleted = 1` and scrubbing of PII (`email`, `full_name`, `phone`, `bio`, `avatar_url`, `tax_code_or_vat`) while preserving foreign-key integrity for historical contracts and accounting records.
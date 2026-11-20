# Technical Working Drafts (`docs/other/`)

## Purpose & Living Document Philosophy

The files in this folder represent an **initial technical baseline (working draft)** designed to align the team on database structure, REST API contracts, entity lifecycles, and backend module boundaries before writing code.

**These specifications are not rigid constraints.** As implementation progresses, you are encouraged to freely edit, refine, or refactor any diagram, schema, or endpoint definition whenever you encounter edge cases, better technical solutions, or flawed initial assumptions.

## Guidelines for Updating

- **Unblock development first:** If a design decision in these documents slows down implementation or creates unnecessary friction, change it rather than forcing a workaround in code.
- **Keep the Single Source of Truth updated:** Whenever you adjust an API payload, a status transition, or a table column, update the corresponding source file (`schema.sql`, `openapi.yaml`, or the `.md` files here) in the same Pull Request so the rest of the team stays in sync.
- **Official Deliverables:** Formal course documents (D1, D2, D3) live in the parent `docs/` directory and will be consolidated from these working drafts once the implementation stabilizes.

## Index

- [`01-er-diagram.md`](./01-er-diagram.md) — Conceptual Entity-Relationship diagram
- [`02-database-schema.md`](./02-database-schema.md) — Reference to the SQLite DDL (`schema.sql`)
- [`03-openapi-contract.md`](./03-openapi-contract.md) — Reference to the OpenAPI 3.0 specification (`openapi.yaml`) and Swagger UI
- [`04-state-machines.md`](./04-state-machines.md) — Lifecycle state machines for `Space` and `Booking`
- [`05-backend-architecture.md`](./05-backend-architecture.md) — Java package layout, team module split, and error conventions

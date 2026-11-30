# Technical Working Drafts (`docs/other/`)

## Purpose & Living Document Philosophy

The files in this folder represent the **technical baseline** aligning backend and frontend on database structure, REST API contracts, entity lifecycles, and module boundaries for the **Trento Viva** MVP.

## Guidelines for Updating

* **Unblock development first:** If a design decision in these documents slows down implementation or creates unnecessary friction, change it rather than forcing a workaround in code.
* **Keep the Single Source of Truth updated:** Whenever an API payload, status transition, or table column changes, update `schema.sql`, `openapi.yaml`, and the markdown files here together.
* **Post-MVP Roadmap:** Planned production evolutions (OTP email/SMS delivery, Stripe Connect split payouts, notifications, PostgreSQL/PostGIS migration, collaborative filtering, and optional gamification) live in [suspicious link removed].

## Index

* [`01-er-diagram.md`](https://www.google.com/search?q=./01-er-diagram.md) — Conceptual Entity-Relationship diagram and multi-role model
* [`02-database-schema.md`](https://www.google.com/search?q=./02-database-schema.md) — Reference to the SQLite DDL (`schema.sql`) and dynamic migrations
* [`03-openapi-contract.md`](https://www.google.com/search?q=./03-openapi-contract.md) — Reference to the OpenAPI 3.0 specification (`openapi.yaml`) and Swagger UI
* [`04-state-machines.md`](https://www.google.com/search?q=./04-state-machines.md) — Lifecycle state machines for `Space` and `Booking`
* [`05-backend-architecture.md`](https://www.google.com/search?q=./05-backend-architecture.md) — Java package layout, multi-role security, module split, and error conventions
* [`06-frontend-navigation.md`](https://www.google.com/search?q=./06-frontend-navigation.md) — Centralized frontend navigation hierarchy (`AppShell`, contextual sidebar, mobile drawer/bottom bar) and Mermaid diagram
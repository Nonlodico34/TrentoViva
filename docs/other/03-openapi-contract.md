# REST API Contract (OpenAPI 3.0)

- **Source of Truth:** [`backend/src/main/resources/static/openapi.yaml`](../../backend/src/main/resources/static/openapi.yaml)

## Interactive Documentation & Type Generation
1. Start the backend server (`cd backend && .\run_backend.ps1` or `./mvnw spring-boot:run`).
2. Browse the interactive Swagger UI at `http://localhost:8080/swagger-ui.html` or download the raw spec at `http://localhost:8080/openapi.yaml`.
3. Generate TypeScript interfaces for the frontend with:
```bash
npx openapi-typescript http://localhost:8080/openapi.yaml -o frontend/src/api/types.generated.ts
```
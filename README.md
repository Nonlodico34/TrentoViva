# TrentoViva

Piattaforma per la locazione temporanea (*flash lease* da 1 a 30 giorni) di spazi commerciali sfitti a Trento, con gestione contrattuale, pagamenti con split-fee, mappa degli eventi/pop-up e recensioni.

## Struttura

- `backend/` — API REST in Java (Spring Boot, Spring Security + JWT, SQLite, Stripe)
- `frontend/` — Web app in React + TypeScript (Vite)
- `docs/` — Specifiche tecniche, schema DB, contratto OpenAPI e roadmap

## Avvio in Locale

### Backend

Con script PowerShell (avvia anche il listener webhook della Stripe CLI, se installata):

```powershell
.\backend\run_backend.ps1
```

Oppure manualmente con Maven:

```bash
cd backend
./mvnw spring-boot:run
```

API e Swagger UI disponibili su `http://localhost:8080/swagger-ui.html`.

### Frontend

```bash
cd frontend
npm install
npm run dev
```

*(Opzionale)* Rigenerazione dei tipi TypeScript dal contratto OpenAPI con backend avviato:

```bash
npx openapi-typescript http://localhost:8080/openapi.yaml -o frontend/src/types/api.ts
```
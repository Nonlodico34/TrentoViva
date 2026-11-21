# Evoluzione Sistema Notifiche Transazionali (`RF-04` / `RF-05` / `UC-09`)

## Stato Attuale: Polling REST & Stato Sincrono
Attualmente gli utenti verificano lo stato delle proprie richieste (approvazione spazi, stato prenotazioni, disponibilità recensioni) interrogando direttamente gli endpoint REST (`GET /api/spaces`, `GET /api/bookings/me`). Non è presente un sistema di invio notifiche asincrone via email, push o in-app.

---

## Architettura Target per il Prodotto Finale

### 1. Notifiche In-App Persistenti
Introdurre un centro notifiche interno consultabile dal frontend:
- **Tabella `notifications`:** `id`, `user_id`, `type`, `title`, `body`, `reference_type` (`SPACE`, `BOOKING`, `EVENT`, `REVIEW`), `reference_id`, `is_read`, `created_at`.
- **Endpoint REST:**
  - `GET /api/notifications` — Elenco notifiche dell'utente autenticato (con filtro non lette).
  - `PATCH /api/notifications/{id}/read` e `POST /api/notifications/read-all` — Marcatura come lette.
- **Real-Time (opzionale):** canale **Server-Sent Events (SSE)** o **WebSocket (STOMP)** per aggiornare istantaneamente il badge nell'header senza polling.

### 2. Notifiche Email Transazionali (`@Async`)
Configurare un dispatcher basato su **Spring Application Events** (`@TransactionalEventListener(phase = AFTER_COMMIT)`) così da inviare email solo dopo il commit effettivo su database:

| Evento Dominio | Destinatario | Contenuto Notifica |
| :--- | :--- | :--- |
| `SpaceValidatedEvent` (`FREE` / `REJECTED`) | `LANDLORD` | Esito revisione Admin con eventuale `rejectionReason` |
| `BookingCreatedEvent` | `LANDLORD` & `CREATOR` | Riepilogo nuova richiesta e scadenza pagamento 30 minuti |
| `BookingPaidEvent` | `LANDLORD` & `CREATOR` | Conferma pagamento + allegato PDF contratto firmato |
| `BookingCancelledEvent` | `LANDLORD` & `CREATOR` | Avviso annullamento, motivazione ed esito rimborso |
| `BookingCompletedEvent` | `LANDLORD` & `CREATOR` | Invito a lasciare la recensione reciproca entro 14 giorni |
| `NewFavoriteCategoryEvent` | `CITIZEN` | Digest settimanale nuovi pop-up nei quartieri/categorie preferiti |

### 3. Gestione Preferenze Utente
Aggiungere una tabella `user_notification_preferences` per permettere agli utenti (in conformità GDPR) di attivare/disattivare separatamente le email transazionali non essenziali e i digest settimanali sugli eventi.
# Evoluzione Infrastruttura, Scalabilità & Sicurezza (`RNF-01` – `RNF-05`)

## Stato Attuale: Deployment Single-Node MVP
Il backend MVP è ottimizzato per semplicità di sviluppo e avvio locale: utilizza **SQLite** su file singolo (`trentoviva.db`), salvataggio file su filesystem locale (`uploads/`), pulizia scadenze on-demand e autenticazione stateless con solo Access Token JWT.

---

## Interventi per il Deployment in Produzione

### 1. Migrazione Database: da SQLite a PostgreSQL + PostGIS (`RNF-01` / `RNF-02`)
- **Concorrenza & Locking:** SQLite serializza le scritture a livello di intero file database; in produzione con prenotazioni simultanee è necessario migrare a **PostgreSQL** con lock pessimistici o serializzabili (`SELECT ... FOR UPDATE`) sulla verifica anti-overbooking.
- **Query Geospaziali:** adottare l'estensione **PostGIS** per filtrare spazi ed eventi entro un raggio chilometrico reale (`ST_DWithin`) rispetto alla posizione del cittadino a Trento.
- **Migrazioni Versionate:** introdurre **Flyway** o **Liquibase** al posto di `spring.sql.init` per gestire evoluzioni incrementali dello schema senza perdita dati.

### 2. Object Storage Cloud per Media e PDF (`RF-03` / `RNF-02`)
- Sostituire lo storage su disco locale (`SpaceService.uploadMedia`) con un bucket **S3-compatible** (AWS S3, Cloudflare R2 o MinIO).
- Servire immagini e planimetrie tramite CDN con URL firmati o pubblici cacheabili, evitando la perdita dei file al riavvio dei container.
- Integrare una pipeline di ottimizzazione immagini (compressione/resize automatico) e scansione antivirus (ClamAV) prima del salvataggio definitivo.

### 3. Job Schedulati in Background (`@Scheduled`)
Attualmente le prenotazioni `PENDING_PAYMENT` scadute vengono marcate `CANCELLED` in modo *lazy* alla prima operazione utile e lo stato `COMPLETED` viene derivato in lettura. In produzione attivare `@EnableScheduling` con due job dedicati:
- **Cleanup Scadenze (ogni 5 minuti):** chiusura automatica delle prenotazioni con `expires_at <= now()` e rilascio immediato delle date.
- **Chiusura Locazioni & Reminder (ogni notte alle 00:30):** consolidamento a `COMPLETED` delle prenotazioni con `end_date < today` e invio promemoria recensioni.

### 4. Hardening Sicurezza & Sessioni (`RNF-04` / `RNF-05`)
- **Rate Limiting:** applicare limiti di frequenza (es. tramite **Bucket4j** + Redis) sugli endpoint sensibili (`/api/auth/login`, `/api/auth/register`, `/api/auth/oauth/google`, `/api/bookings/{id}/contract/otp`).
- **Refresh Token & Revoca:** affiancare all'Access Token JWT a breve durata (15 minuti) un **Refresh Token** salvato in cookie `HttpOnly; Secure; SameSite=Strict` con tabella di revoca per invalidare immediatamente le sessioni al logout o al cambio password.
- **Osservabilità & Backup:** esporre metriche Prometheus tramite Spring Boot Actuator, logging strutturato JSON centralizzato e backup automatici giornalieri cifrati del database.
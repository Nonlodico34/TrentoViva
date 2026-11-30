# Roadmap & Stato Sviluppo — Trento Viva

Questo documento riepiloga lo stato di completamento dell'**MVP** e raccoglie le evoluzioni pianificate per il rilascio in produzione.

---

## 1. Completato nell'MVP

* **Backend Spring Boot + SQLite:**
* Autenticazione locale (BCrypt + JWT) e Google OAuth, gestione profilo e anonimizzazione GDPR (`DELETE /api/users/me`).
* **Supporto Multi-Ruolo Dinamico:** estensione dell'account cittadino ai ruoli `CREATOR` e/o `LANDLORD` tramite `POST /api/users/me/roles` con verifica Codice Fiscale / Partita IVA e separazione delle prenotazioni (`GET /api/bookings/me?asRole=...`).
* Gestione locali commerciali (`C1`, `C2`, `C3`, `A10`), upload foto e planimetrie PDF (max 5 foto, 2MB), coda di validazione `ADMIN`.
* Motore di prenotazione flash (1–30 giorni) con blocco anti-overbooking, scadenza bozze a 30 minuti, calcolo split-fee (`+10%` Creator / `-5%` Landlord), firma contrattuale tramite OTP a 6 cifre, generazione PDF e integrazione Stripe PaymentIntent + Webhook.
* Pubblicazione pop-up store/eventi su mappa, preferiti, motore di raccomandazione content-based, recensioni bidirezionali post-locazione, report fiscale PDF IMU/TARI e cruscotto statistico anonimizzato per il Comune di Trento (`PUBLIC_ENTITY`) con export CSV.


* **Frontend React + TypeScript + Bootstrap 5 (Sass):**
* SPA completa per tutti gli attori (`GUEST`, `CITIZEN`, `CREATOR`, `LANDLORD`, `ADMIN`, `PUBLIC_ENTITY`).
* Header di navigazione unico e costante (`AppNavbar`) condiviso tra mappa, viste elenco, profilo e aree gestionali.
* Mappa interattiva Leaflet con basemap **CARTO Voyager** configurata tramite `.env` (`VITE_CARTO_API_KEY`).
* Attivazione immediata dei ruoli Creatore/Proprietario sia dal profilo (`/profile#roles`) sia inline nella scheda locale (`/spaces/:id`).



---

## 2. Evoluzioni Post-MVP (Produzione)

Le specifiche tecniche dettagliate per i prossimi rilasci sono raccolte nei seguenti documenti:

1. **Consegna Reale OTP & Audit Trail Contrattuale:**
* Invio codici OTP via Email/SMS (AWS SES / Twilio), rimozione `devOtpCode` in produzione, TTL 5 minuti e rate-limiting anti brute-force → [`otp-production-evolution.md`](https://www.google.com/search?q=./otp-production-evolution.md)


2. **Pagamenti Split & Fatturazione Elettronica:**
* Onboarding KYC proprietari con **Stripe Connect**, trasferimenti automatici (`landlord_net_payout`) e generazione fatture XML SDI (FatturaPA) → [`payments-payouts-evolution.md`](https://www.google.com/search?q=./payments-payouts-evolution.md)


3. **Sistema Notifiche Asincrone:**
* Centro notifiche in-app e dispatcher email transazionali (`@Async` / `@TransactionalEventListener`) sugli eventi di dominio → [`notifications-evolution.md`](https://www.google.com/search?q=./notifications-evolution.md)


4. **Infrastruttura, Scalabilità & Hardening Sicurezza:**
* Migrazione da SQLite a **PostgreSQL + PostGIS** con Flyway, storage media su **S3/R2**, job `@Scheduled` per scadenze/completamenti, rate-limiting Bucket4j e Refresh Token `HttpOnly` → [`infrastructure-security-evolution.md`](https://www.google.com/search?q=./infrastructure-security-evolution.md)


5. **Motore di Raccomandazione Avanzato:**
* Evoluzione da euristiche content-based a **Collaborative Filtering** user-to-user con fallback cold-start → [`recommendation-engine-evolution.md`](https://www.google.com/search?q=./recommendation-engine-evolution.md)


6. **Gamification & Community Engagement (Opzionale):**
* Eventuale introduzione futura di punti XP, check-in QR presso i pop-up store e badge cittadini → [`gamification-evolution.md`](https://www.google.com/search?q=./gamification-evolution.md)
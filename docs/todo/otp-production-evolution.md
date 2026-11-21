# Evoluzione del Sistema OTP per la Firma Contrattuale (`RF-05` / `UC-05`)

## Stato Attuale: Implementazione MVP / Sviluppo
Attualmente l'endpoint `POST /api/bookings/{id}/contract/otp` genera un codice numerico a 6 cifre tramite `SecureRandom`, ne salva l'hash **BCrypt** nella colonna `contracts.otp_code_hash` e, per consentire test end-to-end senza infrastruttura esterna, espone il codice in chiaro nel campo `devOtpCode` della risposta JSON oltre a loggarlo su console.

In un ambiente di produzione, questo meccanismo deve essere sostituito dall'invio reale tramite canali esterni verificati (**Email** e/o **SMS**) e rafforzato con controlli anti-abuso e scadenza temporale.

---

## Architettura Target per la Produzione

### 1. Canali di Invio (`OtpDeliveryService`)
Introdurre un'interfaccia `OtpChannelProvider` con due strategie selezionabili dal Creator (o in fallback automatico se il numero di telefono non è valorizzato):

1. **Canale Email (Primario / Default):**
   - **Provider consigliati:** AWS SES, Resend, Postmark o server SMTP istituzionale tramite `spring-boot-starter-mail`.
   - **Destinatario:** `users.email` dell'utente autenticato (mai passata dal client nel payload).
   - **Contenuto:** Template HTML/testo con codice a 6 cifre, identificativo prenotazione (`#id`), titolo spazio e avviso di scadenza (5 minuti).

2. **Canale SMS (Opzionale / Secondario):**
   - **Provider consigliati:** Twilio Verify / Programmable Messaging, AWS SNS o Vonage.
   - **Prerequisito:** Campo `users.phone` in formato internazionale E.164 (es. `+393401234567`).
   - **Sender ID:** Alfanumerico `"TrentoViva"` (supportato in Italia previa registrazione AGCOM) oppure numero dedicato.

### 2. Rimozione del Codice in Chiaro dalle API
- Rimuovere `devOtpCode` da `ContractOtpResponse` (o popolarlo esclusivamente quando `@Profile({"local", "dev"})` è attivo, restituendo sempre `null` in `prod`).
- Rimuovere il log del codice OTP in chiaro dai log applicativi in produzione (`log.info` deve registrare solo `bookingId` e canale usato, mai il valore dell'OTP).

---

## Sicurezza, Scadenza e Protezione Anti-Abuso

Per garantire validità probatoria e resistenza ad attacchi automated/brute-force, estendere la tabella `contracts` (o introdurre una tabella dedicata `contract_otps`):

| Colonna | Tipo | Scopo |
| :--- | :--- | :--- |
| `otp_code_hash` | `TEXT` | Hash BCrypt/Argon2 del codice a 6 cifre |
| `otp_expires_at` | `TEXT` | Timestamp di scadenza breve (**5 minuti** dalla generazione) |
| `otp_attempts` | `INTEGER` | Contatore tentativi falliti su `POST /contract/accept` (max **3 tentativi**) |
| `otp_sent_count` | `INTEGER` | Numero di invii effettuati per la stessa prenotazione (max **3 invii**) |
| `otp_last_sent_at` | `TEXT` | Timestamp ultimo invio per applicare **cooldown di 60 secondi** |

### Regole di Validazione in `BookingService`
1. **TTL Breve (5 minuti):** Se `now > otp_expires_at`, rifiutare con `400 OTP_EXPIRED` e richiedere la generazione di un nuovo codice.
2. **Blocco Brute-Force (Max 3 tentativi):** Ad ogni codice errato incrementare `otp_attempts`. Al terzo errore invalidare `otp_code_hash = NULL` e restituire `429 OTP_MAX_ATTEMPTS_EXCEEDED`.
3. **Rate Limiting sull'Invio:** Impedire un nuovo invio prima di 60 secondi da `otp_last_sent_at` (`429 OTP_COOLDOWN_ACTIVE`) e limitare a massimo 3 invii per prenotazione per prevenire costi SMS indesiderati (SMS pumping).
4. **Single-Use (Invalidazione post-firma):** Una volta accettato il contratto (`is_accepted = 1`), azzerare `otp_code_hash = NULL` e registrare nell'audit trail del PDF contrattuale: timestamp UTC, IP del Creator, hash SHA-256 del testo contrattuale e metodo di verifica (`OTP_EMAIL` / `OTP_SMS`).

---

## Piano di Migrazione nel Backend Spring Boot

1. **Dipendenze Maven (`pom.xml`):**
   - Aggiungere `spring-boot-starter-mail` per l'invio email SMTP/TLS e l'SDK HTTP del provider SMS scelto (es. `com.twilio.sdk:twilio` o chiamate REST via `RestClient`).
2. **Configurazione (`application-prod.properties`):**
   - Esternalizzare le credenziali tramite variabili d'ambiente (`SPRING_MAIL_HOST`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`, `TWILIO_ACCOUNT_SID`, `TWILIO_AUTH_TOKEN`, `APP_OTP_EXPOSE_DEV_CODE=false`).
3. **Invio Asincrono (`@Async`):**
   - Eseguire la chiamata verso il provider Email/SMS in modo asincrono (con retry breve su errori di rete transienti) per non bloccare il thread HTTP della richiesta REST.
4. **Aggiornamento Schema & OpenAPI:**
   - Aggiungere le colonne `otp_expires_at`, `otp_attempts`, `otp_sent_count`, `otp_last_sent_at` in `schema.sql` e aggiornare `ContractOtpRequest` / `ContractOtpResponse` in `openapi.yaml` aggiungendo il parametro opzionale `channel: EMAIL | SMS`.
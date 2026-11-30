# Piano di Sviluppo Frontend — Trento Viva (Stato: MVP Completato)

Documento tecnico di riferimento per la Single Page Application (SPA) **Trento Viva** in `frontend/`, allineata all'API REST esposta dal backend Spring Boot e ai requisiti funzionali (`RF-01`–`RF-06`, `RF-08`–`RF-12`).

> **Nota di Scope MVP:** Come concordato per il rilascio MVP, il modulo opzionale di Gamification (`RF-07` / `UC-06`, route `/checkin` e `/rewards`) è stato escluso dal frontend ed è documentato in [`gamification-evolution.md`](./gamification-evolution.md).

---

## 1. Stack Tecnologico & Architettura SCSS

Il progetto frontend in `frontend/` è realizzato con **Vite + React 19 + TypeScript**. **Bootstrap 5** è compilato direttamente dai sorgenti **Sass (`.scss`)** sovrascrivendo le variabili di tema prima del build.

### 1.1 Librerie Installate

* **UI & Styling:** `bootstrap`, `bootstrap-icons`, `sass`
* **Routing & HTTP:** `react-router-dom`, `axios` (con interceptor JWT in `src/api/client.ts`)
* **Mappa Interattiva:** `leaflet`, `react-leaflet` con basemap **CARTO Voyager** configurata tramite variabile d'ambiente `VITE_CARTO_API_KEY` (`.env` escluso da Git, `.env.example` versionato)

### 1.2 Palette & Stile Visivo (`frontend/src/styles/`)

* **Colore Primario (`$primary`):** `#3B6666` (Verde petrolio/salvia scuro)
* **Primario Hover / Dark (`$primary-dark`):** `#2C4E4E`
* **Sfondo Applicazione (`$body-bg`):** `#EEF2F2`
* **Testo Principale (`$body-color`):** `#1E2424`

```text
src/styles/
├── _variables.scss       # Override variabili Bootstrap ($primary, $body-bg, $border-radius, font)
├── _layouts.scss         # Layout map-shell, sidebar gestionale e bottom-nav mobile
├── _components.scss      # Stili per tv-card, tv-pill-filter, MediaDropzone, pin mappa
└── main.scss             # Entry point unico

```

---

## 2. Modello Multi-Ruolo & Navigazione Costante (`AppNavbar`)

### 2.1 Supporto Multi-Ruolo Dinamico

Un singolo utente registrato come **Cittadino (`CITIZEN`)** può estendere in qualsiasi momento il proprio account alle funzionalità di **Creatore (`CREATOR`)** e/o **Proprietario (`LANDLORD`)** senza dover creare account separati:

* Dal pannello **Abilitazioni Account** in `/profile#roles` (`AccountSettingsPage`), inserendo Codice Fiscale o Partita IVA (`POST /api/users/me/roles`).
* Direttamente inline nella scheda di un locale sfitto (`/spaces/:id` — `SpaceDetailPage`) quando desidera avviare una prenotazione flash.
* Le prenotazioni effettuate come Creatore (`GET /api/bookings/me?asRole=CREATOR`) e quelle ricevute come Proprietario (`GET /api/bookings/me?asRole=LANDLORD`) restano chiaramente separate nelle rispettive sezioni.

### 2.2 Header Unificato (`AppNavbar`)

Tutte le viste dell'applicazione (Mappa principale, Elenco, Dettagli, Profilo, Area Creatore, Area Proprietario, Validazione Admin e Cruscotto Comune) condividono il medesimo componente **`AppNavbar`**, mantenendo la barra superiore costante e prevedibile durante tutta la navigazione.

| Ruolo / Capacità | Enum | Area Principale | Funzionalità Implementate |
| --- | --- | --- | --- |
| **Visitatore** | `GUEST` | Esplorazione Pubblica | Mappa interattiva Leaflet, ricerca, filtri rapidi e schede dettaglio spazi/eventi |
| **Cittadino** | `CITIZEN` | Scoperta & Preferiti | Salvataggio eventi nei preferiti (`/saved`) e suggerimenti personalizzati |
| **Creatore** | `CREATOR` | Prenotazioni Flash & Pop-up | Preventivo live (+10% fee), contratto con OTP 6 cifre, checkout Stripe, pubblicazione pop-up, recensioni |
| **Proprietario** | `LANDLORD` | Gestione Locali & Fisco | Dashboard KPI, CRUD locali (max 5 foto / PDF planimetrie, 2MB), prenotazioni ricevute, report PDF IMU/TARI |
| **Amministratore** | `ADMIN` | Moderazione Locali | Coda validazione (`/admin/validation`) con approvazione o rifiuto motivato |
| **Ente Pubblico** | `PUBLIC_ENTITY` | Cruscotto Comune di Trento | Statistiche aggregate anonimizzate (`/municipality/dashboard`), filtro date, trend mensile, heatmap, export CSV |

---

## 3. Mappa delle Route (`AppRouter`)

### 3.1 Route Pubbliche & Esplorazione

* `/` — `ExploreMapPage`: mappa interattiva di Trento a schermo intero con ricerca, filtri rapidi (`Tutti`, `Pop-up Store`, `Eventi`, `Locali sfitti`, `Oggi`) e `MapPreviewCard`.
* `/explore` — `ExploreListPage`: vista elenco sincronizzata con filtri per categoria, metratura e prezzo massimo.
* `/events/:id` — `EventDetailPage`: dettaglio evento/pop-up store attivo con salvataggio nei preferiti.
* `/spaces/:id` — `SpaceDetailPage`: galleria foto, planimetrie PDF, recensioni, preventivo date live (1–30 gg) o attivazione rapida ruolo Creatore.
* `/users/:id` — `PublicProfilePage`: profilo pubblico e storico recensioni verificate.

### 3.2 Autenticazione & Profilo Multi-Ruolo

* `/login` — `LoginPage`
* `/register` — `RegisterPage`
* `/forgot-password` — `ForgotPasswordPage`
* `/profile` — `AccountSettingsPage`: attivazione ruoli `CREATOR`/`LANDLORD`, modifica anagrafica e cancellazione account GDPR.

### 3.3 Route Protette per Ruolo (`RoleGuard`)

* **Cittadino (`CITIZEN`):** `/saved` (`SavedEventsPage`)
* **Creatore (`CREATOR`):** `/creator/bookings` (`CreatorBookingsPage`), `/creator/bookings/:id/checkout` (`BookingCheckoutPage`), `/creator/bookings/:id/event` (`ManagePopupEventPage`), `/creator/bookings/:id/review` (`LeaveReviewPage`)
* **Proprietario (`LANDLORD`):** `/landlord/dashboard` (`LandlordDashboardPage`), `/landlord/spaces` (`LandlordSpacesPage`), `/landlord/spaces/new` (`AddSpacePage`), `/landlord/spaces/:id/edit` (`EditSpacePage`), `/landlord/bookings` (`LandlordBookingsPage`), `/landlord/tax-report` (`LandlordTaxReportPage`)
* **Admin (`ADMIN`):** `/admin/validation` (`AdminSpaceValidationPage`)
* **Comune (`PUBLIC_ENTITY`):** `/municipality/dashboard` (`MunicipalityDashboardPage`)

---

## 4. Struttura del Codice (`frontend/src/`)

```text
frontend/src/
├── api/                        # Client Axios + moduli tipizzati (auth, spaces, bookings, payments, events, reviews, admin, analytics)
├── components/
│   ├── common/                 # ConfirmModal, LogoTrentoViva, StarRating, StatusBadge
│   ├── forms/                  # MediaDropzone (upload foto/planimetrie con validazione dimensione/formato)
│   ├── layout/                 # AppNavbar (header unico), StandardLayout, SidebarLayout
│   └── map/                    # TrentoMap (Leaflet + CARTO Voyager), MapPreviewCard
├── context/                    # AuthContext (multi-ruolo hasRole/enableRole), ToastContext
├── pages/                      # account/, admin/, auth/, citizen/, creator/, explore/, landlord/, municipality/
├── routes/                     # AppRouter, RoleGuard
└── styles/                     # _variables.scss, _layouts.scss, _components.scss, main.scss

```

---

## 5. Stato Avanzamento Implementazione

* [x] **Step 1 — Setup Sass, Bootstrap & Tipi API:** Configurazione tema `#3B6666`, client Axios con JWT e tipi TypeScript allineati al backend.
* [x] **Step 2 — Autenticazione Multi-Ruolo, RoleGuard & Header Unificato:** Implementazione `AuthContext`, estensione ruoli dinamica (`POST /api/users/me/roles`), cancellazione GDPR e `AppNavbar` costante su tutte le viste.
* [x] **Step 3 — Mappa Interattiva CARTO & Esplorazione:** Implementazione `/`, `/explore`, `/events/:id`, `/spaces/:id` e `/saved`.
* [x] **Step 4 — Flusso Proprietario & Moderazione Admin:** Implementazione area `/landlord/*`, `MediaDropzone` e coda `/admin/validation`.
* [x] **Step 5 — Affitto Flash, Contratto OTP, Stripe & Recensioni:** Implementazione flusso prenotazione 1–30 giorni, firma OTP 6 cifre, checkout Stripe, pubblicazione pop-up e recensioni reciproche.
* [x] **Step 6 — Cruscotto Comune di Trento:** Implementazione `/municipality/dashboard` con filtri temporali, andamento mensile, concentrazione urbana ed esportazione CSV.
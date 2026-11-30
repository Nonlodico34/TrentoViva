# Piano di Sviluppo Frontend — Trento Viva

Documento di riferimento per la progettazione e lo sviluppo della Single Page Application (SPA) **Trento Viva** in `frontend/`, basato sull'analisi dei requisiti funzionali (`RF-01`–`RF-12`), degli Use Case (`UC-01`–`UC-10`), delle User Story (`US-01`–`US-06`) del documento **D1-V1.4** e dell'API REST esposta dal backend Spring Boot (`openapi.yaml`).

---

## 1. Stack Tecnologico & Integrazione Sass + Bootstrap + React

Il progetto frontend in `frontend/` è basato su **Vite + React 19 + TypeScript**. Per mantenere il codice pulito, modulare e privo di CSS ridondante, **Bootstrap 5** verrà compilato direttamente dai sorgenti **Sass (`.scss`)** sovrascrivendo le variabili di tema prima del build.

### 1.1 Librerie Principali

```bash
cd frontend

# Styling & Iconografia (compilazione SCSS nativa)
npm install bootstrap bootstrap-icons
npm install -D sass

# Routing & Comunicazione HTTP
npm install react-router-dom axios

# Mappa Interattiva & Heatmap (UC-02, UC-09)
npm install leaflet react-leaflet leaflet.heat
npm install -D @types/leaflet @types/leaflet.heat

# Grafici Dashboard Ente Pubblico & Proprietario (UC-09)
npm install recharts

# Scansione QR Code per Check-in Gamification (UC-06)
npm install html5-qrcode

# Gateway Pagamenti Simulato / Stripe Elements (UC-05, RNF-07)
npm install @stripe/stripe-js @stripe/react-stripe-js

# Generazione automatica tipi TypeScript da OpenAPI backend
npm install -D openapi-typescript
```

### 1.2 Architettura SCSS & Stile Visivo

Dai mockup di riferimento adottiamo una palette istituzionale/urbana coerente su tutta l'applicazione:

* **Colore Primario (`$primary`):** `#3B6666` (Verde petrolio/salvia scuro — sidebar, bottoni CTA, pin mappa, filtri attivi).
* **Primario Hover / Dark (`$primary-dark`):** `#2C4E4E`.
* **Sfondo Applicazione (`$body-bg`):** `#EEF2F2` (Grigio ghiaccio tenue per viste gestionali e checkout) e `#FFFFFF` per card e modali.
* **Testo Principale (`$body-color`):** `#1E2424` (Antracite scuro) e `#637070` per sottotitoli/metadati.
* **Stati Semantici:**
  * `$success`: `#236B43` su sfondo `#E3F4EA` (locale validato, prenotazione confermata, trend positivo).
  * `$warning`: `#9A6700` su sfondo `#FFF8C5` (in attesa di validazione, pagamento in sospeso).
  * `$danger`: `#B42318` su sfondo `#FEE4E2` (locale rifiutato, cancellazione).
* **Geometria:** Card con `border-radius: 1rem` (`16px`), ombreggiatura leggera `0 4px 20px rgba(0, 0, 0, 0.05)`, chip filtro a pillola (`9999px`) e logo esagonale con profilo montuoso **TRENTO VIVA**.

Struttura `frontend/src/styles/`:

```text
src/styles/
├── _variables.scss       # Override variabili Bootstrap ($primary, $body-bg, $border-radius, font)
├── _mixins.scss          # Mixin riutilizzabili (tv-card, tv-pill-filter, tv-sidebar-link)
├── _layouts.scss         # AppShell: MapLayout, SidebarLayout, CheckoutLayout, BottomNav mobile
├── _components.scss      # Stili per CalendarRangePicker, MediaDropzone, MapPins, QrScannerBox
└── main.scss             # Entry point unico: @import variables -> @import bootstrap -> @import partials
```

---

## 2. Attori e Ruoli dell'Applicazione (`RF-01`, `UC-01`)

L'interfaccia adatta dinamicamente navigazione, permessi e dashboard in base allo stato dell'utente:

| Ruolo | Enum / Stato | Area Principale | Funzionalità Chiave |
| :--- | :--- | :--- | :--- |
| **Visitatore** | `GUEST` (non loggato) | Esplorazione Pubblica | Mappa interattiva in sola lettura, ricerca/filtri eventi e locali sfitti (`RF-01`, `UC-02`) |
| **Cittadino / Studente** | `CITIZEN` | Esplorazione & Gamification | Preferiti, consigliati, check-in QR code nei pop-up store, punti e badge (`RF-06`, `RF-07`, `UC-06`) |
| **Creatore** | `CREATOR` | Ricerca Spazi & Affitto Flash | Prenotazione locali (1–30 gg), firma contratto OTP, pagamento Stripe, pubblicazione scheda pop-up, recensioni (`RF-04`, `RF-05`, `RF-08`, `RF-09`, `RF-10`) |
| **Proprietario** | `LANDLORD` | Gestione Immobili & Fisco | Inserimento locali sfitti (foto/planimetrie), calendario affitti ricevuti, recensioni, report PDF incentivi IMU/TARI (`RF-03`, `RF-08`, `RF-11`) |
| **Amministratore** | `ADMIN` | Back-Office Moderazione | Coda validazione nuovi locali (`Approva` / `Rifiuta` con motivazione), supervisione piattaforma (`RF-03`, `UC-04`) |
| **Ente Pubblico** | `AUDITOR` / `ADMIN` | Cruscotto Comune di Trento | Dashboard statistica sola lettura, dati anonimizzati, heatmap affluenza, export CSV (`RF-12`, `UC-09`) |

---

## 3. Architettura Completa delle Route (`AppRouter`)

Tutte le route dell'applicazione sono progettate per coprire **ogni Requisito Funzionale e Use Case** garantendo il vincolo di usabilità **RNF-02** (raggiungimento della mappa e completamento prenotazione in massimo 4 click/tap).

### 3.1 Route Pubbliche & Esplorazione (`GUEST` + tutti i ruoli)

| Route | Pagina / Componente | Requisiti & UC | Descrizione Funzionale |
| :--- | :--- | :--- | :--- |
| `/` | `ExploreMapPage` | `RF-01`, `RF-04`, `RF-06`, `UC-02`, `US-01` | Mappa interattiva di Trento a schermo intero con barra ricerca, filtri rapidi (`Tutti`, `Eventi`, `Pop-up Store`, `Locali Sfitti`, filtro data odierna), pin cliccabili e card anteprima in sovrimpressione. |
| `/explore` | `ExploreListPage` | `RF-04`, `RF-06`, `UC-02` | Vista tabellare/griglia sincronizzata con la mappa e filtri avanzati (metratura min/max, fascia prezzo giornaliero, categoria, quartiere). |
| `/events/:id` | `EventDetailPage` | `RF-06`, `UC-02` | Scheda pubblica del pop-up store o evento attivo: descrizione, orari di apertura, posizione su mini-mappa, pulsante *"Salva nei preferiti"* e pulsante *"Fai Check-in"* (se Cittadino). |
| `/spaces/:id` | `SpaceDetailPage` | `RF-04`, `RF-05`, `RF-08`, `UC-02`, `UC-05` | Scheda pubblica locale sfitto: galleria fotografica, metratura, badge `Validato`, descrizione, storico recensioni ricevute dal proprietario, calendario disponibilità e widget laterale di prenotazione diretta per i Creatori. |
| `/users/:id` | `PublicProfilePage` | `RF-02`, `RF-08`, `UC-07` | Profilo pubblico di un Creatore o Proprietario con media valutazioni (1–5 stelle) e lista delle recensioni verificate ricevute. |

### 3.2 Route di Autenticazione & Profilo Personale (`RF-01`, `RF-02`)

| Route | Pagina / Componente | Requisiti & UC | Descrizione Funzionale |
| :--- | :--- | :--- | :--- |
| `/login` | `LoginPage` | `RF-01`, `UC-01` | Login con e-mail e password + pulsante integrazione Google OAuth; redirect automatico alla dashboard del ruolo. |
| `/register` | `RegisterPage` | `RF-01`, `RF-02`, `UC-01` | Registrazione con selezione esplicita del ruolo (`Cittadino/Studente`, `Creatore`, `Proprietario`) e campi anagrafici/fiscali (CF/P.IVA per Creatori e Proprietari). |
| `/forgot-password` | `ForgotPasswordPage` | `UC-01` (Est. 1) | Procedura di recupero password tramite invio link/codice via e-mail. |
| `/profile` | `AccountSettingsPage` | `RF-02`, `RNF-05` | Consultazione e modifica dati personali (nome, contatti, avatar) + sezione **Privacy & GDPR** per l'esportazione dati o la cancellazione definitiva dell'account (diritto all'oblio con anonimizzazione). |

### 3.3 Route Cittadino / Studente — Scoperta & Gamification (`RF-06`, `RF-07`)

| Route | Pagina / Componente | Requisiti & UC | Descrizione Funzionale |
| :--- | :--- | :--- | :--- |
| `/saved` | `SavedEventsPage` | `RF-06` | Elenco degli eventi e pop-up store salvati nei preferiti + sezione dinamica *"Consigliati per te"* basata sulle interazioni dell'utente. |
| `/checkin` | `QrCheckinPage` | `RF-07`, `UC-06`, `US-04` | Scanner QR Code da fotocamera (`html5-qrcode`) o inserimento codice/verifica orario per registrare la presenza fisica presso un pop-up store attivo e riscattare `+50 punti`. |
| `/rewards` | `GamificationWalletPage` | `RF-07`, `UC-06`, `US-04` | Saldo punti attuale, barra avanzamento livello, bacheca badge digitali (sbloccati e da sbloccare) e cronologia dei check-in effettuati in città. |

### 3.4 Route Creatore — Prenotazioni Flash, Contratti & Pop-up (`RF-05`, `RF-08`, `RF-09`, `RF-10`)

| Route | Pagina / Componente | Requisiti & UC | Descrizione Funzionale |
| :--- | :--- | :--- | :--- |
| `/creator/bookings` | `CreatorBookingsPage` | `RF-05`, `UC-05` | Gestione delle proprie prenotazioni (attive, in attesa di pagamento, passate, cancellate), download contratto PDF e ricevuta, annullamento (se `>= 48h` prima). |
| `/creator/bookings/:id/checkout` | `BookingCheckoutPage` | `RF-05`, `RF-09`, `RF-10`, `UC-05`, `US-03`, `RNF-07` | Riepilogo prenotazione con calcolo trasparente split-fee (`Tariffa locale` + `10% fee piattaforma`), generazione e verifica **OTP 6 cifre** per firma contratto elettronico e pagamento sicuro tramite Gateway (Stripe). |
| `/creator/bookings/:id/event` | `ManagePopupEventPage` | `RF-05`, `UC-10` | Form per pubblicare o aggiornare la scheda pubblica dell'evento/pop-up store (titolo, descrizione, categoria, orari di apertura, generazione QR Code check-in per i visitatori). |
| `/creator/bookings/:id/review` | `LeaveReviewPage` | `RF-08`, `UC-07` | Form abilitato solo a locazione conclusa (`COMPLETED`) per valutare locale e Proprietario (punteggio 1–5 stelle + commento). |

### 3.5 Route Proprietario — Gestione Locali & Incentivi Comunali (`RF-03`, `RF-08`, `RF-11`)

| Route | Pagina / Componente | Requisiti & UC | Descrizione Funzionale |
| :--- | :--- | :--- | :--- |
| `/landlord/dashboard` | `LandlordDashboardPage` | `RF-03`, `RF-10` | Riepilogo KPI del proprietario: locali attivi, giorni totali riattivati, ricavi netti maturati (`-5%` trattenuta piattaforma) e prossime prenotazioni. |
| `/landlord/spaces` | `LandlordSpacesPage` | `RF-03`, `UC-03` | Elenco dei propri immobili con badge di stato (`In attesa di validazione`, `Libero`, `Rifiutato` con nota dell'Admin, `Sospeso`) e azioni rapide (sospendi, riattiva, elimina). |
| `/landlord/spaces/new` | `AddSpacePage` | `RF-03`, `UC-03`, `US-02` | Modulo inserimento nuovo locale sfitto: indirizzo, metratura (mq), tariffa giornaliera (€), categoria, descrizione e area drag & drop per massimo 5 foto e planimetrie (max 2MB/file). |
| `/landlord/spaces/:id/edit` | `EditSpacePage` | `RF-03`, `UC-03` (Est. 1) | Modifica dettagli, calendario indisponibilità e media di un locale esistente (se `Rifiutato`, il salvataggio lo rimette in coda di validazione). |
| `/landlord/bookings` | `LandlordBookingsPage` | `RF-03`, `RF-08`, `UC-07` | Elenco delle prenotazioni ricevute sui propri spazi, download contratti stipulati e rilascio recensione al Creatore a fine affitto. |
| `/landlord/tax-report` | `LandlordTaxReportPage` | `RF-11`, `UC-08` | Selezione anno fiscale di riferimento, anteprima giorni effettivi di riattivazione per singolo immobile e generazione/download del **PDF certificato** per sgravi IMU/TARI. |

### 3.6 Route Amministratore & Ente Pubblico (`RF-03`, `RF-12`)

| Route | Pagina / Componente | Requisiti & UC | Descrizione Funzionale |
| :--- | :--- | :--- | :--- |
| `/admin/validation` | `AdminSpaceValidationPage` | `RF-03`, `UC-04`, `US-05` | Coda di moderazione dei locali in stato `In attesa di validazione`: ispezione foto, planimetrie e dati catastali con azioni **Approva** (`Libero`) o **Rifiuta** (con motivazione obbligatoria). |
| `/admin/spaces` | `AdminAllSpacesPage` | `RF-03` | Registro completo dei locali censiti sulla piattaforma con filtri per stato e quartiere. |
| `/municipality/dashboard` | `MunicipalityStatsPage` | `RF-12`, `UC-09`, `US-06`, `RNF-05` | **Cruscotto Statistico Comune di Trento** (sola lettura, dati anonimizzati): selettore periodo, KPI (*Locali Riattivati*, *Check-in Totali*, *Pop-up Attivi*), grafico andamento mensile, **Mappa di Calore Affluenza** ed esportazione **CSV**. |

---

## 4. Struttura Modulare del Codice (`frontend/src/`)

```text
frontend/src/
├── api/
│   ├── client.ts               # Istanza Axios con interceptor JWT e gestione centralizzata ErrorResponse
│   ├── types.ts                # Tipi generati da openapi.yaml + interfacce estese Gamification
│   ├── auth.api.ts             # login, register, oauth/google, forgotPassword, profile, deleteGdpr
│   ├── spaces.api.ts           # CRUD locali, uploadMedia, disponibilità calendario, adminValidate
│   ├── bookings.api.ts         # quote, createBooking, requestOtp, acceptContract, cancel, downloadPdf
│   ├── payments.api.ts         # createPaymentIntent, conferma transazione Stripe
│   ├── events.api.ts           # getEvents, getRecommended, createOrUpdateEvent, toggleFavorite
│   ├── reviews.api.ts          # createReview, getSpaceReviews, getUserReviews
│   ├── gamification.api.ts     # submitCheckin, getWalletAndBadges (con fallback mock se endpoint WIP)
│   └── analytics.api.ts        # getMunicipalityOverview, getHeatmap, exportCsv, getLandlordTaxPdf
├── context/
│   ├── AuthContext.tsx         # Gestione utente, token JWT, role-checking (isCitizen, isCreator, isLandlord, isAdmin, isAuditor)
│   └── ToastContext.tsx        # Notifiche toast Bootstrap per conferme ed errori graceful (RNF-04)
├── hooks/
│   ├── useBookingQuote.ts      # Calcolo live tariffa + split fee 10% al cambio date sul calendario
│   ├── useDebouncedValue.ts    # Debounce per filtri di ricerca sulla mappa (< 2s RNF-06)
│   └── useMapFilters.ts        # Sincronizzazione stato filtri (categoria, query, data) tra Mappa e Lista
├── components/
│   ├── common/
│   │   ├── LogoTrentoViva.tsx  # Logo vettoriale SVG (variante scura e bianca per sidebar)
│   │   ├── StatusBadge.tsx     # Badge semantici per stati Space e Booking
│   │   ├── StarRating.tsx      # Visualizzazione e input stelle (1–5) per recensioni
│   │   └── ConfirmModal.tsx    # Modale di conferma Bootstrap (es. cancellazione GDPR, rifiuto locale)
│   ├── layout/
│   │   ├── PublicMapLayout.tsx # Top search bar + chip filtri + bottom bar mobile / navbar desktop
│   │   ├── SidebarLayout.tsx   # Sidebar #3B6666 responsive (offcanvas su mobile) per Landlord, Admin, Comune
│   │   └── StandardLayout.tsx  # Header pulito per pagine dettaglio, checkout, profilo e gamification
│   ├── map/
│   │   ├── TrentoMap.tsx       # Mappa Leaflet centrata su Trento (46.0679, 11.1211) con cluster/pin custom
│   │   ├── MapPreviewCard.tsx  # Scheda di sintesi flottante al click su un pin (AC-US01-02)
│   │   └── TrentoHeatmap.tsx   # Mappa con layer termico leaflet.heat per il Comune (AC-US06-02)
│   ├── booking/
│   │   ├── DateRangeCalendar.tsx # Calendario interattivo con giorni occupati bloccati (AC-US03-01)
│   │   ├── SplitFeeSummary.tsx   # Dettaglio trasparente tariffa + 10% commissione piattaforma (AC-US03-02)
│   │   └── ContractOtpBox.tsx    # Visualizzazione contratto generato + verifica OTP 6 cifre (UC-05)
│   └── forms/
│       └── MediaDropzone.tsx   # Upload drag & drop max 5 file (foto/PDF), limite 2MB/file (AC-US02-02)
├── routes/
│   ├── AppRouter.tsx           # Definizione completa delle route sopra elencate
│   └── RoleGuard.tsx           # Protezione rotte per ruolo con redirect automatico
└── main.tsx                    # Bootstrap app + import './styles/main.scss'
```

---

## 5. Note di Allineamento con il Backend Esistente

Prima di iniziare la scrittura dei componenti, tenere presenti due accorgimenti tecnici verificati sul repository:

1. **Integrazione API Pronte vs. Gamification (`RF-07` / `UC-06`):**
   * Tutti i flussi di **Autenticazione, Profilo GDPR, Locali, Validazione Admin, Prenotazioni, Contratti OTP, Pagamenti Stripe, Eventi, Preferiti, Recensioni, Report Fiscale PDF e Cruscotto Comune** sono già mappati sugli endpoint di `backend/src/main/resources/static/openapi.yaml`.
   * Il modulo **Gamification & Check-in QR (`RF-07`, `UC-06`)** è previsto nel documento di requisiti D1 ma documentato come evoluzione in `docs/todo/gamification-evolution.md`. Nel frontend realizzeremo comunque le pagine `/checkin` e `/rewards` isolando le chiamate in `src/api/gamification.api.ts` con uno stato locale persistente di fallback, così da permettere il collaudo completo della UX end-to-end fin da subito e collegare l'endpoint REST non appena rilasciato dal team backend.
2. **Sicurezza & Conformità (`RNF-05`, `RNF-07`):**
   * Nessun dato della carta di credito transita o viene salvato nello state persistente del frontend: il form di pagamento delega interamente la tokenizzazione al componente Stripe.
   * Nel cruscotto del Comune (`/municipality/dashboard`), tutti i componenti ricevono ed espongono esclusivamente metriche aggregate prive di identificativi personali.

---

## 6. Piano di Implementazione Incrementale

* **Step 1 — Setup Sass, Bootstrap & Tipi API:** Configurazione `bootstrap` + `sass` in Vite, creazione `_variables.scss` con i colori di Trento Viva, setup proxy `/api` e generazione di `src/api/types.ts`.
* **Step 2 — Autenticazione, RoleGuard & Layout Shell:** Implementazione `AuthContext`, pagine `/login`, `/register`, `/profile` (con flusso cancellazione GDPR) e dei layout `PublicMapLayout`, `SidebarLayout` e `StandardLayout`.
* **Step 3 — Mappa Interattiva & Esplorazione (`UC-02`):** Implementazione `/`, `/explore`, `/events/:id`, `/spaces/:id` con pin differenziati per Pop-up Store/Eventi e Locali Sfitti, filtri live e preferiti (`/saved`).
* **Step 4 — Flusso Proprietario & Moderazione Admin (`UC-03`, `UC-04`, `UC-08`):** Sviluppo area `/landlord/*` (inserimento locale con dropzone 5 file/2MB, gestione stati, report PDF incentivi) e coda `/admin/validation`.
* **Step 5 — Checkout Affitto Flash, Contratto OTP & Recensioni (`UC-05`, `UC-07`, `UC-10`):** Sviluppo calendario range 1–30 giorni, calcolo split-fee, modale contratto con OTP, pagamento Stripe, pubblicazione evento pop-up e sistema recensioni reciproche.
* **Step 6 — Gamification Cittadino & Cruscotto Comune (`UC-06`, `UC-09`):** Sviluppo scanner QR `/checkin` + bacheca `/rewards` e dashboard statistica `/municipality/dashboard` con grafico mensile, heatmap e export CSV.
# Frontend Navigation & Layout Architecture

Architectural specification for the **Trento Viva** Single Page Application navigation layer (`frontend/src/config/navigation.ts` and `frontend/src/components/layout/AppShell.tsx`).

---

## 1. Core Design Principles

1. **Single Persistent Shell (`AppShell`):**
   All public and authenticated application routes render inside a single top-level layout route (`<Route element={<AppShell />}>` in `AppRouter.tsx`). Individual pages never wrap themselves in layout components; consequently, navigation bars never unmount or disappear when moving between sections or into sub-flows. Only full-screen authentication routes (`/login`, `/register`, `/forgot-password`) sit outside `AppShell`.

2. **Centralized Hierarchical Source of Truth (`navigation.ts`):**
   A single declarative tree (`getNavigationSections`) drives all four navigation surfaces simultaneously:
   - **Desktop Top Header:** Displays primary macro-sections (`NavSection`), while user account settings (`/profile`) and logout live in the top-right user dropdown menu so primary navigation stays focused on operational workspaces.
   - **Desktop Contextual Sidebar:** Renders automatically **only when the active macro-section contains more than one sub-page** (`activeSection.items.length > 1`). Single-hub sections (`I miei Affitti`, `Validazione`, `Cruscotto`) expand content to full width without an empty or redundant sidebar.
   - **Mobile Bottom Tab Bar (`< 992px`):** Mirrors the exact same top-level macro-sections for thumb-friendly switching, while the top-right profile icon remains accessible in the header.
   - **Mobile Burger Drawer (`< 992px`):** Controlled via React state (`mobileDrawerOpen`) rather than imperative Bootstrap JS data attributes, automatically closing on route change (`location.pathname`) and exposing the full tree of sections, sub-items, and account actions.

3. **Hubs vs. Secondary Chains (`matchPrefixes`):**
   - **Primary Hubs** are directly reachable from the Header, Contextual Sidebar, or Mobile Bottom Bar.
   - **Secondary Chains** (detail views, OTP contract checkout, pop-up event editor, space edit form, review submission) are entered from a Hub, yet keep their parent macro-section and sub-item highlighted via `matchPrefixes` so the user always retains spatial orientation and a one-click escape route.

---

## 2. Navigation Matrix by Actor

| Actor / Role | Top Header & Mobile Bottom Bar | Top-Right User Menu | Contextual Green Sidebar (`items.length > 1`) | Secondary Chain Routes (`matchPrefixes`) |
| :--- | :--- | :--- | :--- | :--- |
| **Guest** (`!isAuthenticated`) | 1. **Mappa** (`/`)<br>2. **Elenco** (`/explore`)<br>3. **Accedi** (`/login`)<br>4. **Registrati** (`/register`) | *Accedi* (mobile shortcut) | *None* | `/spaces/:id`, `/events/:id`, `/users/:id` |
| **User** (`CITIZEN` / `CREATOR` / `LANDLORD`) | 1. **Esplora** (`/`)<br>2. **I miei Affitti** (`/creator/bookings` or `/profile#roles`)<br>3. **I miei Locali** (`/landlord/dashboard` or `/profile#roles`) | • `Profilo & Ruoli` (`/profile`)<br>• `Esci` | • **Esplora:** `Mappa Trento` (`/`), `Elenco Catalogo` (`/explore`), `Eventi Salvati` (`/saved`)<br>• **I miei Locali** *(if `LANDLORD`)*: `Panoramica` (`/landlord/dashboard`), `Elenco Locali` (`/landlord/spaces`), `Aggiungi Locale` (`/landlord/spaces/new`), `Prenotazioni` (`/landlord/bookings`), `Report Fiscale` (`/landlord/tax-report`) | • Under **Esplora:** `/spaces/:id`, `/events/:id`, `/users/:id`<br>• Under **I miei Affitti:** `/creator/bookings/:id/checkout`, `/creator/bookings/:id/event`, `/creator/bookings/:id/review`<br>• Under **I miei Locali:** `/landlord/spaces/:id/edit` |
| **Admin** (`ADMIN`) | 1. **Validazione** (`/admin/validation`)<br>2. **Esplora** (`/`) | • `Profilo & Ruoli` (`/profile`)<br>• `Esci` | • **Esplora:** `Mappa Trento` (`/`), `Elenco Catalogo` (`/explore`) | `/spaces/:id`, `/events/:id`, `/users/:id` |
| **Public Entity** (`PUBLIC_ENTITY`) | 1. **Cruscotto** (`/municipality/dashboard`)<br>2. **Esplora** (`/`) | • `Profilo & Ruoli` (`/profile`)<br>• `Esci` | • **Esplora:** `Mappa Trento` (`/`), `Elenco Catalogo` (`/explore`) | `/spaces/:id`, `/events/:id`, `/users/:id` |

---

## 3. Navigation & Routing Diagram

```mermaid
flowchart TD
    classDef shell fill:#3B6666,stroke:#2C4E4E,color:#ffffff,font-weight:bold
    classDef macro fill:#e6f0f0,stroke:#3B6666,color:#1E2424,font-weight:bold
    classDef hub fill:#ffffff,stroke:#3B6666,color:#1E2424
    classDef chain fill:#f8fafc,stroke:#94a3b8,color:#334155
    classDef auth fill:#fef3c7,stroke:#d97706,color:#78350f
    classDef guard fill:#e0e7ff,stroke:#4f46e5,color:#1e1b4b,font-weight:bold

    Entry([App Entry / URL]):::guard --> Shell{AppShell Persistente<br/>Header + User Dropdown + Sidebar contestuale<br/>Mobile: Bottom Bar + Burger Drawer}:::shell

    subgraph AuthFull [Full-Screen Auth - Fuori AppShell]
        Login["/login — Accedi"]:::auth
        Reg["/register — Registrati"]:::auth
        Forgot["/forgot-password — Recupero"]:::auth
        Login <--> Reg
        Login --> Forgot
    end

    Shell -.->|Ospite clicca Accedi / Registrati| Login
    Login -->|JWT OK| RoleCheck{Ruolo Utente?}:::guard

    %% USER DROPDOWN
    Shell -->|Menu Utente in alto a destra| ProfileHub["/profile — Account, Attivazione Ruoli & GDPR"]:::hub

    %% ADMIN
    RoleCheck -->|ADMIN| AdminSec["1. Validazione (No Sidebar)"]:::macro
    AdminSec --> AdminHub["/admin/validation"]:::hub

    %% COMUNE
    RoleCheck -->|PUBLIC_ENTITY| MunSec["1. Cruscotto (No Sidebar)"]:::macro
    MunSec --> MunHub["/municipality/dashboard"]:::hub

    %% USER MACRO-SECTIONS (3 Top-Level Tabs)
    RoleCheck -->|USER| SecExplore["1. Esplora<br/>(Sidebar: 3 voci)"]:::macro
    RoleCheck -->|USER| SecCreator["2. I miei Affitti<br/>(No Sidebar)"]:::macro
    RoleCheck -->|USER| SecLandlord["3. I miei Locali<br/>(Sidebar: 5 voci se LANDLORD)"]:::macro

    %% 1. ESPLORA
    subgraph ExploreGroup [Macro-Sezione: Esplora]
        MapHub["/ — Mappa Trento (Hub)"]:::hub
        ListHub["/explore — Elenco Catalogo (Hub)"]:::hub
        SavedHub["/saved — Eventi Salvati (Hub)"]:::hub

        SpaceDet["/spaces/:id — Dettaglio Locale"]:::chain
        EventDet["/events/:id — Dettaglio Evento"]:::chain
        UserPub["/users/:id — Profilo Pubblico"]:::chain

        SecExplore --> MapHub
        SecExplore --> ListHub
        SecExplore --> SavedHub

        MapHub --> SpaceDet
        MapHub --> EventDet
        ListHub --> SpaceDet
        ListHub --> EventDet
        SavedHub --> EventDet
        SpaceDet --> UserPub
        EventDet --> UserPub
    end

    %% 2. CREATOR
    subgraph CreatorGroup [Macro-Sezione: I miei Affitti]
        CreatorHub["/creator/bookings — Prenotazioni Flash (Hub)"]:::hub
        Checkout["/creator/bookings/:id/checkout — Contratto OTP & Stripe"]:::chain
        ManageEv["/creator/bookings/:id/event — Gestione Pop-up Store"]:::chain
        LeaveRev["/creator/bookings/:id/review — Lascia Recensione"]:::chain

        SecCreator -->|CREATOR attivo| CreatorHub
        SecCreator -.->|Ruolo non attivo| ProfileHub
        SpaceDet -->|Prenota 1-30 gg| Checkout
        Checkout -->|Pagato| CreatorHub
        CreatorHub --> ManageEv
        CreatorHub --> LeaveRev
    end

    %% 3. LANDLORD
    subgraph LandlordGroup [Macro-Sezione: I miei Locali]
        LandDash["/landlord/dashboard — Panoramica (Hub)"]:::hub
        LandSpaces["/landlord/spaces — Elenco Locali (Hub)"]:::hub
        LandNew["/landlord/spaces/new — Aggiungi Locale (Hub)"]:::hub
        LandEdit["/landlord/spaces/:id/edit — Modifica Locale"]:::chain
        LandBook["/landlord/bookings — Prenotazioni Ricevute (Hub)"]:::hub
        LandTax["/landlord/tax-report — Report IMU/TARI (Hub)"]:::hub

        SecLandlord -->|LANDLORD attivo| LandDash
        SecLandlord --> LandSpaces
        SecLandlord --> LandNew
        SecLandlord --> LandBook
        SecLandlord --> LandTax
        SecLandlord -.->|Ruolo non attivo| ProfileHub
        LandSpaces --> LandEdit
    end

```

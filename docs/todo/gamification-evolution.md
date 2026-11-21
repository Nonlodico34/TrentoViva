# Evoluzione Gamification & Community Engagement (`RF-07` / `UC-06` / `US-04`)

## Stato Attuale: Escluso dal Perimetro MVP
Come concordato per il rilascio MVP, il sistema di gamification (`RF-07` / `UC-06` / `US-04`) non è stato implementato nella prima release per dare priorità ai flussi core di locazione, contrattualistica e pagamenti.

---

## Obiettivi per il Prodotto Finale
Incentivare la partecipazione attiva dei **Cittadini (`CITIZEN`)** agli eventi temporanei sul territorio di Trento e premiare i **Creator (`CREATOR`)** e **Proprietari (`LANDLORD`)** più virtuosi.

### 1. Sistema Punti ed Esperienza (`XP`)
Assegnazione automatica di punti tramite eventi di dominio asincroni:
- **Check-in / Partecipazione Eventi (`CITIZEN`):** scansione di un QR code dinamico esposto presso il pop-up store durante le date dell'evento (`+50 punti`).
- **Recensioni Verificate (`CITIZEN` / `CREATOR` / `LANDLORD`):** pubblicazione di una recensione post-evento (`+20 punti`).
- **Attivazione Pop-Up (`CREATOR`):** completamento con successo di una locazione `COMPLETED` senza cancellazioni (`+100 punti`).
- **Riattivazione Spazi Sfitti (`LANDLORD`):** raggiungimento di soglie cumulative di giornate riattivate (`+150 punti` ogni 30 giorni).

### 2. Badge e Livelli
- **Badge Tematici:** *"Esploratore del Centro"*, *"Sostenitore dell'Artigianato"*, *"Pioniere Urbano"*, *"Host d'Eccellenza"* (rating medio >= 4.8 con almeno 5 locazioni).
- **Livelli Utente:** progressione visibile sul profilo pubblico (`GET /api/users/{id}`).

### 3. Classifiche e Premi Locali
- **Leaderboard Mensile / Quartiere:** classifica opt-in dei cittadini più attivi per quartiere di Trento.
- **Riscatto Premi:** conversione dei punti accumulati in buoni sconto utilizzabili presso i pop-up store aderenti o riduzione delle commissioni di servizio piattaforma per i Creator.

---

## Modello Dati & Endpoint Previsti
- **Nuove Tabelle:** `user_points_ledger` (storico transazioni punti), `badges`, `user_badges`, `event_checkins` (con validazione geofencing/QR).
- **Nuovi Endpoint:**
  - `GET /api/gamification/me` — Saldo punti, livello attuale e badge sbloccati.
  - `GET /api/gamification/leaderboard` — Classifica pubblica per periodo/quartiere.
  - `POST /api/events/{id}/checkin` — Registrazione presenza tramite token QR dell'evento.
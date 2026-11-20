# Evoluzione del Motore di Raccomandazione (`GET /api/events/recommended`)

## Stato Attuale: Approccio Content-Based con Euristiche
Attualmente l'endpoint `GET /api/events/recommended` utilizza una metrica deterministica basata sulle preferenze esplicite del singolo utente (categorie e quartieri degli eventi salvati in `favorites`). Sebbene efficace e privo di complessità infrastrutturale nella fase iniziale, questo approccio tende a suggerire contenuti strettamente simili a quelli già visti, limitando la scoperta di nuove tipologie di eventi.

---

## Sviluppo Futuro: Collaborative Filtering (User-to-User)
Con la crescita della base utenti e delle interazioni sulla piattaforma **TrentoViva**, l'algoritmo potrà evolvere verso un approccio di **Collaborative Filtering**, basato sulle affinità tra cittadini anziché su pesi statici definiti a codice.

### Principio di funzionamento
1. **Individuazione degli utenti simili ("vicini"):**  
   Dato un utente $u$, si confronta il suo insieme di eventi salvati nei preferiti ($F_u$) con quello degli altri utenti $v$ ($F_v$), calcolando una metrica di similarità (ad esempio **Similarità di Jaccard** o **Cosine Similarity**):
   $$\text{sim}(u, v) = \frac{|F_u \cap F_v|}{|F_u \cup F_v|}$$

2. **Selezione degli eventi candidati:**  
   Si raccolgono gli eventi salvati nei preferiti dagli utenti più simili a $u$ ($v \in N(u)$), **escludendo** quelli che $u$ ha già salvato ($e \notin F_u$).

3. **Ranking pesato:**  
   Ogni evento candidato $e$ riceve uno score proporzionale alla somma delle similarità degli utenti affini che lo hanno apprezzato:
   $$\text{Score}(u, e) = \sum_{v \in N(u) \,:\, e \in F_v} \text{sim}(u, v)$$

### Vantaggi attesi
- **Serendipity (scoperta trasversale):** permette di consigliare eventi di categorie o quartieri diversi da quelli abituali, purché apprezzati da utenti con gusti sovrapponibili.
- **Adattamento automatico:** non richiede taratura manuale dei pesi (`+10`, `+5`, `+3`), poiché le relazioni emergono direttamente dai comportamenti reali della community.
- **Gestione ibrida del Cold-Start:** nei casi in cui un utente abbia pochi preferiti o la matrice di interazioni sia ancora sparsa, il sistema può mantenere l'attuale logica content-based come fallback.

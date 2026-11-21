# Evoluzione Pagamenti: Stripe Connect & Fatturazione Elettronica (`RF-05` / `UC-05` / `RNF-04`)

## Stato Attuale: Incasso Singolo & Calcolo Split-Fee Interno
Nell'MVP, il pagamento viene incassato integralmente sulla piattaforma tramite **Stripe PaymentIntents** (`total_charged_amount = base_amount + 10%`). Il backend calcola e salva la quota netta spettante al proprietario (`landlord_net_payout = base_amount - 5%`), ma il trasferimento reale dei fondi verso il conto corrente del `LANDLORD` e l'emissione dei documenti fiscali sono demandati a processi manuali.

---

## Sviluppi per il Prodotto Finale

### 1. Stripe Connect (Split Payout Automatico)
Passare da un modello *direct charge* singolo a un'architettura marketplace tramite **Stripe Connect (Express o Standard)**:
1. **Onboarding KYC Proprietari:**
   - Aggiungere `stripe_connect_account_id` e `stripe_onboarding_completed` sulla tabella `users`.
   - Esporre l'endpoint `POST /api/landlord/payouts/onboarding-link` per reindirizzare il `LANDLORD` al flusso Stripe Hosted Onboarding (verifica identità e IBAN).
   - Bloccare la pubblicazione (`FREE`) degli spazi finché il proprietario non ha completato la verifica KYC.
2. **Destination Charges / Separate Charges & Transfers:**
   - Alla conferma del pagamento (`payment_intent.succeeded`), trattenere automaticamente l'application fee della piattaforma (`creator_fee + landlord_fee = 15%` del canone base) e programmare il trasferimento (`Transfer`) di `landlord_net_payout` verso l'account Connect del proprietario al termine della locazione (`COMPLETED`) o al superamento della finestra di rimborso (48h).
3. **Gestione Rimborsi con Storno Transfer:**
   - In caso di cancellazione valida (`>= 48h`), eseguire automaticamente il rimborso al Creator e l'eventuale storno del transfer collegato.

### 2. Fatturazione Elettronica SDI (FatturaPA)
Per la conformità fiscale italiana della piattaforma:
- **Fattura Commissioni Piattaforma:** generazione automatica di fattura elettronica XML (tramite provider API come Fatture in Cloud, Aruba SDI o Finanza.tech) intestata a Creator (per la fee del `10%`) e Landlord (per la commissione del `5%`).
- **Ricevuta / Quietanza Locazione:** generazione automatica di ricevuta non fiscale o fattura tra Landlord e Creator in base al regime fiscale dichiarato in `users.tax_code_or_vat` (privato con Codice Fiscale vs impresa/professionista con Partita IVA).
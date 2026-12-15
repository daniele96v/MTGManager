# Guida Completa a MTGManager (v1.8.0)

**MTGManager** è un'applicazione multipiattaforma per **Android** e **PC (Windows, macOS, Linux)** pensata per gestire la tua collezione di *Magic: The Gathering*, i raccoglitori, i mazzi (con focus avanzato su **Commander / EDH**), i prezzi multi-negozio e la sincronizzazione automatica tra dispositivi con architettura **Offline-First**.

---

## Indice
1. [Interfaccia Adattiva & Piattaforme](#1-interfaccia-adattiva--piattaforme)
2. [Catalogo Carte & Ricerca Offline](#2-catalogo-carte--ricerca-offline)
3. [Collezione, Raccoglitori & Storico Valore](#3-collezione-raccoglitori--storico-valore)
4. [Ordinamento & Raggruppamento (Stile ManaBox)](#4-ordinamento--raggruppamento-stile-manabox)
5. [Deck Builder & Mazzi in Collezione](#5-deck-builder--mazzi-in-collezione)
6. [Commander: Bracket WotC, Combo & Suggerimenti EDHREC](#6-commander-bracket-wotc-combo--suggerimenti-edhrec)
7. [Statistiche, Ruoli Funzionali & Simulatore Mano](#7-statistiche-ruoli-funzionali--simulatore-mano)
8. [Alert Automatico di Cambio Legalità](#8-alert-automatico-di-cambio-legalità)
9. [Prezzi Multi-Negozio & Aggiornamento Dati](#9-prezzi-multi-negozio--aggiornamento-dati)
10. [Scanner Carte con Fotocamera (Android)](#10-scanner-carte-con-fotocamera-android)
11. [Sincronizzazione Cloud PC ↔ Smartphone (Supabase)](#11-sincronizzazione-cloud-pc--smartphone-supabase)
12. [Import / Export, Drag & Drop & Backup Locale](#12-import--export-drag--drop--backup-locale)
13. [Installazione & Aggiornamenti Automatici](#13-installazione--aggiornamenti-automatici)
14. [Fonti Dati & Architettura Tecnica](#14-fonti-dati--architettura-tecnica)

---

## 1. Interfaccia Adattiva & Piattaforme

L'app utilizza **Kotlin Multiplatform + Compose Multiplatform (Material 3)** con estetica ispirata a **ManaBox** ed **EDHREC**:

- **Android (Smartphone & Tablet)**:
  - Navigazione touch-first con *Bottom Navigation Bar* (su schermi stretti) o *Navigation Rail* (su tablet/landscape).
  - Griglia immagini ridimensionabile (`S`, `M`, `L`) e vista Lista compatta.
  - Scanner carte tramite fotocamera integrato.
- **PC Desktop (Windows, macOS, Linux)**:
  - Sidebar di navigazione laterale + layout **Master-Detail** a doppia colonna (lista raccoglitori/mazzi a sinistra, contenuto e dettagli a destra).
  - Vista tabellare ad alta densità nel Catalogo.
  - **Scorciatoie da tastiera**: `Ctrl+K` (Windows/Linux) o `Cmd+K` (macOS) per aprire istantaneamente la ricerca rapida da qualsiasi schermata.
  - **Drag & Drop nativo**: trascina un file `.txt` o `.csv` direttamente sulla finestra dell'app per importare mazzi o raccoglitori.
- **Tema**: Tema scuro predefinito ad alto contrasto con possibilità di passare al tema chiaro o automatico di sistema dalle *Impostazioni*.
- **Funzionamento Offline-First**: Tutti i dati del catalogo e della tua collezione risiedono in database SQLite locali; l'app funziona senza internet e sincronizza automaticamente le modifiche appena torna la connessione.

---

## 2. Catalogo Carte & Ricerca Offline

- **Ricerca istantanea locale**: Cerca per nome, testo Oracle, sottotipi o codice espansione direttamente sul DB SQLite locale (con indice FTS e lookup indicizzato case-insensitive).
- **Filtri avanzati**:
  - Colori e Identità Colore (modalità *Include*, *Esatto*, *Al massimo* — ideale per cercare carte legali nel proprio Commander).
  - Tipo di carta (Creatura, Istantaneo, Stregoneria, Artefatto, Incantesimo, Planeswalker, Terra, Battaglia).
  - Costo di Mana (CMC min/max), Rarità, Espansione (Set), Formato legale, fascia di prezzo.
- **Supporto completo alle carte MTG speciali**:
  - Carte bifronte (**DFC / Transform / Modal DFC**) con pulsante per girare fronte/retro e vedere entrambe le immagini e i testi.
  - Carte **Split, Adventure, Flip, Meld e Token**.
- **Ristampe & Navigazione per Espansione**:
  - Nella scheda carta (o nell'**Ispettore in sovrimpressione** aprendo una carta da Collezione/Mazzi) puoi visualizzare tutte le ristampe/art alternative e cambiare versione senza perdere la posizione.
  - Cliccando sul nome/codice dell'**espansione** di una carta si apre direttamente il filtro del Catalogo su tutte le carte di quel set.
- **Azioni rapide**:
  - Zoom immagine HD a schermo intero (*Lightbox*).
  - Selezione del testo e pulsante **Copia nome** con 1 clic.
  - Aggiunta rapida a qualsiasi raccoglitore o mazzo scegliendo finitura, condizione, lingua e quantità.

---

## 3. Collezione, Raccoglitori & Storico Valore

- **Contenitori organizzati per categoria**:
  - **Raccoglitori** (*Collezione Principale*, *Scambi*, raccoglitori personalizzati).
  - **Mazzi in Collezione** (contenitori fisici collegati 1-a-1 a una decklist).
  - **Liste** (es. *Wishlist*, esclusa di default dal valore totale del portfolio).
- **Tracciamento dettagliato per copia**:
  - Finiture: *Normal*, *Foil*, *Etched*.
  - Condizioni standard Cardmarket: *MT (Mint)*, *NM (Near Mint)*, *EX (Excellent)*, *GD (Good)*, *LP (Light Played)*, *PL (Played)*, *PO (Poor)*.
  - Lingua, flag speciali (*Signed*, *Altered*, *Misprint*), flag **Proxy** (valutato €0,00 nel valore del portfolio), prezzo d'acquisto e note personali.
- **Gestione rapida e sicura**:
  - Pulsanti `+` / `-` diretti sia in vista Griglia sia in vista Lista.
  - **Sposta tra raccoglitori** (anche solo una parte delle copie).
  - **Ispettore carta in sovrimpressione**: cliccando su una carta nella collezione o in un mazzo vedi prezzi, testo, legalità e puoi cambiare stampa/edizione senza uscire dalla schermata corrente.
- **Grafico Storico del Valore**:
  - Registra automaticamente l'andamento del valore con punti intraday/giornalieri a ogni variazione di collezione o aggiornamento prezzi.
  - Toggle **Totale** (tutto il portfolio incluso) vs **Contenitore** (singolo raccoglitore o mazzo montato), con indicazione di *Min*, *Max*, *Valore attuale* e *Delta*.

---

## 4. Ordinamento & Raggruppamento (Stile ManaBox)

Sia in **Collezione** che nei **Mazzi** è disponibile una barra compatta con tre controlli indipendenti:

- **Ordina per** (9 criteri):
  1. **Data aggiunta** *(default in Collezione)* — basata sulla data di creazione (`created_at`), **mai** sulla data di modifica: incrementare o decrementare la quantità con `+`/`-` non sposta mai la carta in prima posizione.
  2. **Nome (A–Z)** *(default nei Mazzi)*.
  3. **Prezzo**.
  4. **Costo di Mana (CMC)** (terre raggruppate in fondo).
  5. **Colore (WUBRG)** — ordine canonico: Monocolore (`W → U → B → R → G`) → Multicolore (`2 → 3 → 4 → 5` colori) → Incolore → Terre.
  6. **Tipo Carta** (Creature → Planeswalker → Istantanei → Stregonerie → Artefatti → Incantesimi → Battaglie → Terre).
  7. **Rarità** (Mitica → Rara → Non Comune → Comune).
  8. **Espansione & Numero** (ordinamento numerico sul collector number: `#2` prima di `#10`).
  9. **Quantità**.
- **Direzione (`Cresc.` / `Decresc.`)**: inverte l'ordinamento con 1 clic (`↑` / `↓`).
- **Raggruppa per**:
  - **Collezione**: *Nessuno*, *Tipo Carta*, *Colore*, *Costo di Mana*, *Espansione*, *Rarità*.
  - **Mazzi**: *Tipo Carta*, *Costo di Mana*, *Colore*, *Rarità*, *Sezione (Board)*, *Nessuno* (mantenendo sempre il Comandante in alto e Sideboard/Maybeboard separate).

---

## 5. Deck Builder & Mazzi in Collezione

- **Formati supportati**: *Commander / EDH*, *Standard*, *Pioneer*, *Modern*, *Legacy*, *Vintage*, *Pauper*, *Brawl*, *Casual*.
- **Validazione regole in tempo reale**:
  - Controllo automatico del numero di carte (es. 100 esatte per Commander, 60+ per formati costruiti), limite copie (singleton in Commander / 4x negli altri formati, eccezioni terre base), identità colore del Comandante e legalità di ogni carta.
- **Gestione Comandante facilitata**:
  - In fase di creazione di un nuovo mazzo Commander puoi cercare e scegliere subito il Comandante (con apertura automatica dei suggerimenti EDHREC).
  - **Tasto Coroncina** in alto a destra sulle immagini delle creature leggendarie (e carte eligibili) in vista Griglia per impostarle/rimuoverle come Comandante con 1 clic.
- **Mazzi in Collezione (Monta / Riconcilia / Smonta)**:
  - Un mazzo nasce come lista digitale oppure può essere **Montato in Collezione** creando un `DECK_BINDER` dedicato che sposta fisicamente le carte possedute dai tuoi raccoglitori al mazzo (tenendo traccia del raccoglitore d'origine).
  - Se modifichi la lista, l'app rileva le differenze (*mismatch*) e ti permette di **Riconciliare** le copie fisiche.
  - Con **Smonta Mazzo** puoi decidere se riportare automaticamente le carte nei raccoglitori di provenienza, spostarle in un raccoglitore scelto o rimuoverle.
  - Guardie applicative impediscono l'eliminazione accidentale di mazzi montati senza prima smontarli.
- **Gestione Proxy per slot**: supporta copie reali e copie proxy nella stessa voce del mazzo, con badge dedicato e conteggio separato nel valore.

---

## 6. Commander: Bracket WotC, Combo & Suggerimenti EDHREC

### Report Commander Salt, Manabase Ipergeometrica & Scheda Rule 0 *(Tab "Report")*
- **Power Level (`1.0 – 10.0`) & Grafico Radar a 6 Assi**: valuta *Manabase*, *Velocità*, *Consistenza*, *Interazione*, *Sinergia* e *Chiusura*, con stima del turno di minaccia, punti di forza e suggerimenti pratici di miglioramento.
- **Salt Score, 11 Salt Families & 22 Salt Personalities**: misura quanto il mazzo può risultare frustrante al tavolo (indipendentemente dalla potenza), identifica la carta più "salty" (*Loudest Card*) e raggruppa le carte per famiglia (*Land Denial*, *Stax & Tasse*, *Turni Extra*, *Furto*, *Hand Hate*, *Counter*, *Combo/Lock*, *Board Wipe*, *Veleno*, *Caos*, *Fast Mana*).
- **Analisi Matematica Manabase (Ipergeometrica)**: 3 voti su 100 (*Supporto Colori*, *Qualità Terre*, *Castabilità On-Time ≥ 60%*), probabilità esatta di **Land Drop T1 → T6**, supporto per colore e lista delle carte a **rischio Color Screw** con le fonti mancanti consigliate.
- **Scheda Rule 0 copiabile**: pulsante *"Copia Rule 0"* con 1 clic per condividere il riepilogo pre-partita su WhatsApp/Discord.

### Sistema Commander Bracket (Regole WotC 14 Dicembre 2026)
L'app analizza automaticamente ogni mazzo Commander e mostra il **Bracket stimato (1–5)** sia nella lista mazzi sia nell'intestazione del mazzo, con finestra di dettaglio completa:
- **Bracket 1 – Exhibition** (tematico/showcase, zero Game Changers, zero MLD, zero turni extra concatenati, zero combo a 2 carte).
- **Bracket 2 – Battlecruiser** (livello Precon / Core, nessun Game Changer).
- **Bracket 3 – Clash** (Upgraded: fino a **3 Game Changers**, combo solo late-game).
- **Bracket 4 – High-Power** (Optimized: Game Changers illimitati, MLD/fast mana/combo veloci ammessi).
- **Bracket 5 – Unlimited** (cEDH / competitivo).
- **Rilevamento automatico dei 59 Game Changers ufficiali** suddivisi nei 5 pilastri WotC (inclusi i 12 *Permanent Fast Mana*), oltre a *Mass Land Denial (MLD)*, *Extra Turns* e *Tutori non-terra*.

### Rilevamento Combo (Commander Spellbook)
- Scheda **Combo** dedicata per ogni mazzo: interroga **Commander Spellbook API** (`find-my-combos`) e mostra tutte le **combo complete presenti nel mazzo** (con prerequisiti, passaggi e risultati) e le **combo quasi complete** (a cui manca 1 carta).

### Suggerimenti EDHREC (Top Cards & High Synergy)
- Scheda **EDHREC** per i mazzi Commander: scarica live le carte più giocate e a più alta sinergia per il tuo Comandante da **EDHREC**.
- **Filtri rapidi**:
  - *Solo carte possedute* (incrociate istantaneamente con la tua Collezione locale).
  - *Nascondi già nel mazzo*.
- Pulsante `+` diretto su ogni carta suggerita per aggiungerla al mazzo con 1 clic.

---

## 7. Statistiche, Ruoli Funzionali & Simulatore Mano

- **Scheda Statistiche**:
  - **Curva di Mana** (distribuzione per CMC `0` → `7+`).
  - **Distribuzione Colori vs Fonti di Mana**: confronta i simboli colorati nei costi di lancio con le fonti prodotte dalle terre/artefatti del mazzo.
  - **Analisi Ruoli Funzionali** (confrontata in tempo reale con le medie **EDHREC** del tuo Comandante):
    - Terre, Ramp, Pescaggio (*Card Draw*), Rimozioni Singole (*Spot Removal*), Board Wipe, Counter / Protezioni, Tutori, Ricorsione, Carte di Sinergia.
    - Cliccando su una categoria puoi ispezionare le carte classificate in quel ruolo.
  - Costo totale stimato, conteggio proxy e carte già possedute in collezione.
- **Scheda Mano (Simulatore Mano Iniziale)**:
  - Mescola virtualmente il mazzo, pesca 7 carte, supporta **Mulligan** (stile London Mulligan) e pesca progressiva turno per turno per testare la consistenza della mana base.

---

## 8. Alert Automatico di Cambio Legalità

- Dopo ogni aggiornamento del catalogo o delle legalità (o cliccando il controllo manuale nei Mazzi), MTGManager confronta la legalità attuale di ogni carta nei tuoi mazzi salvati con l'ultima fotografia salvata (`deck_legality_snapshots`).
- Se una carta viene **bannata**, **limitata** o **sbannata** nel formato del mazzo, compare un **banner Alert** con il riepilogo del cambio di stato (es. `Legale → Bannata`) e un badge rosso sul mazzo interessato.

---

## 9. Prezzi Multi-Negozio & Aggiornamento Dati

- **Negozi supportati** (configurabili nelle *Impostazioni* e sincronizzati tra i tuoi dispositivi):
  - **Cardmarket** (EUR — predefinito)
  - **TCGplayer** (USD)
  - **Card Kingdom** (USD)
  - **Cardhoarder** (TIX)
- **Metriche e Valuta**: scelta della metrica (*Trend*, *Low*, *Average*) e valuta di visualizzazione (*EUR* / *USD*, automatico *TIX* per Cardhoarder).
- **Motore di aggiornamento efficiente**:
  - Scaricamento in streaming dei **Bulk Data Scryfall** per catalogo, testi, ristampe, immagini HD, legalità e prezzi base.
  - Integrazione con **MTGJSON (`AllPricesToday`)** per listini multi-negozio dettagliati.
  - Aggiornamento automatico periodico in background (su Android tramite *WorkManager*, con opzione *Solo Wi-Fi*) + pulsanti manuali *"Aggiorna Catalogo + Prezzi"* e *"Aggiorna solo Prezzi"* con barra di avanzamento e data ultimo aggiornamento.

---

## 10. Scanner Carte con Fotocamera (Android)

- Basato su **CameraX + Google ML Kit OCR** con lookup offline immediato sul catalogo locale.
- **Scansione continua senza interruzioni**: inquadra una carta dopo l'altra; appena riconosciuta, viene aggiunta automaticamente alla **Coda di Scansione** senza dover premere conferme manuali tra una carta e l'altra.
- **Coda di revisione dedicata**:
  - Al termine della scansione apri la coda per verificare le carte lette, correggere quantità o rimuovere falsi positivi.
  - Decidi se **caricarle nel raccoglitore o mazzo** da cui hai avviato lo scanner, **tenerle temporaneamente in memoria** o **svuotare la sessione**.
- Comandi rapidi in schermata fotocamera: tocco per messa a fuoco, pausa/riprendi, torcia flash.

---

## 11. Sincronizzazione Cloud PC ↔ Smartphone (Supabase)

- **Backend**: **Supabase** (PostgreSQL + Auth Email/Password + **Row Level Security** — ogni utente accede esclusivamente ai propri dati).
- **Architettura Offline-First con Sync Outbox**:
  - Ogni modifica (aggiunta carta, cambio quantità, nuovo mazzo, impostazioni) viene salvata subito in SQLite locale e accodata nella tabella `sync_outbox`.
  - Quando il dispositivo è online, le modifiche vengono sincronizzate automaticamente; lo stato (*Sincronizzato*, *In sincronizzazione*, *Offline in coda*) è sempre visibile nell'interfaccia.
- **Merge intelligente tra dispositivi**:
  - Se al login vengono rilevati dati sia locali sia sul cloud (es. 1 raccoglitore sul telefono e 1 mazzo sul PC), l'app chiede come procedere e permette di **fondere (Merge)** i due stati senza perdere dati, oppure scegliere quale prevalere.
- **Risoluzione deterministica dei conflitti**: basata su UUID v7 generati lato client, timestamp `updated_at` e cancellazioni *soft-delete* (`deleted_at` / tombstones).
- **Modalità Locale**: puoi usare l'app completamente senza account e collegare un account Supabase in qualsiasi momento successivo per migrare i dati sul cloud.

---

## 12. Import / Export, Drag & Drop & Backup Locale

- **Importazione liste carte (TXT / CSV / URL)**:
  - Compatibile con i formati **ManaBox**, **Moxfield**, **Archidekt**, **MTG Arena** e testo semplice (`4 Lightning Bolt (LEA)`).
  - Supporto **importazione diretta da URL pubblico** Archidekt / Moxfield, selezione file da Esplora File/Telefono, incolla manuale del testo e **Drag & Drop** diretto sulla finestra dell'app su PC.
  - Anteprima con report di risoluzione prima di importare in un **Mazzo** o in un **Raccoglitore** (esistente o nuovo).
- **Esportazione**:
  - Esporta qualsiasi raccoglitore o mazzo in formato CSV/TXT compatibile con i principali tool MTG.
- **Backup & Ripristino Locale (JSON)**:
  - Nelle *Impostazioni* puoi esportare un **backup completo locale** in formato `.json` (raccoglitori, carte, mazzi, storico valutazioni e impostazioni) e ripristinarlo in qualsiasi momento indipendentemente dal cloud.

---

## 13. Installazione & Aggiornamenti Automatici

- **Android**:
  - Installa l'APK dalla pagina delle release pubbliche (`MTGManager-releases`).
  - **Aggiornamento automatico integrato**: all'avvio dell'app Android controlla automaticamente `version.json` sulla release pubblica; se esiste una versione più recente mostra una finestra con le novità e permette di **scaricare e installare l'aggiornamento direttamente dall'app** (senza dover disinstallare la versione precedente grazie alla chiave di firma deterministica). È presente anche il pulsante manuale *"Controlla aggiornamenti"* nelle Impostazioni.
- **Windows PC**:
  - **Installer `.msi`**: installa MTGManager con icona nel Menu Start e sul Desktop.
  - **Versione portatile (`MTGManager.exe`)**: eseguibile direttamente senza installazione.
  - Anche su PC, dalle *Impostazioni*, è possibile controllare se è disponibile una nuova versione e aprire la pagina di download con 1 clic.

---

## 14. Fonti Dati & Architettura Tecnica

| Ambito | Fonte / Tecnologia |
|---|---|
| Catalogo, Immagini HD, Testi, Ristampe, Legalità | **Scryfall API & Bulk Data** |
| Listini Prezzi Multi-Negozio | **Scryfall** + **MTGJSON (`AllPricesToday`)** |
| Regole Commander Bracket & 59 Game Changers | **WotC Commander Bracket System** (aggiornato al 14 Dicembre 2026) |
| Combo Commander | **Commander Spellbook API** |
| Top Cards, High Synergy & Benchmark Ruoli | **EDHREC JSON API** |
| Database Locale (Offline-First) | **SQLite + SQLDelight** (`catalog.db` + `user_data.db`) |
| Cloud Sync & Autenticazione | **Supabase** (PostgreSQL + Auth + RLS) |
| Scanner Fotocamera Android | **CameraX + Google ML Kit Text Recognition** |
| UI Multipiattaforma | **Kotlin Multiplatform + Compose Multiplatform (Material 3)** |

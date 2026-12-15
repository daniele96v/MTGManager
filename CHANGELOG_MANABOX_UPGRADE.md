# Riepilogo Modifiche — Upgrade Architettura, Scanner Android e UI (Stile ManaBox)

Questo documento riassume tutte le modifiche implementate su **MTG_manager** per introdurre l'architettura a 6 pilastri per mazzi e collezione, ottimizzare la pipeline Android CameraX dello scanner carte e avvicinare l'interfaccia grafica allo stile semplice, tonale ed elementare di ManaBox.

---

## 1. Architettura Mazzi & Collezione (6 Pilastri)

### Pilastro 1 — Separazione `Card` (`oracle_id`) vs `CardPrinting` (`scryfall_id`)
- In collezione ogni riga continua a puntare alla stampa specifica (`scryfall_id`) e all'identità astratta (`oracle_id`).
- Nei mazzi e durante il montaggio/riconciliazione verso la collezione viene sempre privilegiato il match esatto per `(scryfall_id, finish, is_proxy)`, con fallback flessibile su `(oracle_id, is_proxy)` così ristampe diverse vengono riconosciute correttamente senza duplicazioni.

### Pilastro 2 — Modello unificato Container (`binders`) con `DECK_BINDER`
- Introdotto `BinderType.DECK_BINDER` (`deck_binder`) accanto a `COLLECTION`, `TRADE`, `CUSTOM` e `WISHLIST`.
- Aggiunta colonna `linked_deck_id TEXT` sulla tabella `binders` con:
  - vincolo `CHECK ((type = 'deck_binder' AND linked_deck_id IS NOT NULL) OR (type <> 'deck_binder' AND linked_deck_id IS NULL))`
  - indice univoco parziale `idx_binders_linked_deck_active` (relazione 1-a-1 attiva tra un mazzo e il suo contenitore fisico)
  - FK `ON DELETE CASCADE` su `collection_entries(binder_id)` e `deck_cards(deck_id)`.
- Aggiunta migrazione SQLDelight non distruttiva (`1.sqm`) e migrazione PostgreSQL/Supabase (`002_manabox_collection_decks_and_proxies.sql`).

### Pilastro 3 — Tracciamento `source_binder_id` per smontaggio 1-tap
- Aggiunta colonna `source_binder_id TEXT` su `collection_entries`.
- Quando una carta viene prelevata da un raccoglitore per entrare in un `DECK_BINDER`, l'app salva il `source_binder_id` originale.
- Lo smontaggio del mazzo (`DisassembleDeckMode.RETURN_TO_SOURCE_BINDERS`) restituisce automaticamente ogni carta al proprio raccoglitore di provenienza con un solo tap (con supporto anche a `MOVE_ALL_TO_BINDER` e `DELETE_FROM_COLLECTION`).

### Pilastro 4 — Gestione separata di `quantity` e `proxy_quantity` / `is_proxy`
- Aggiunta colonna `proxy_quantity INTEGER NOT NULL DEFAULT 0` su `deck_cards` e `is_proxy INTEGER NOT NULL DEFAULT 0` su `collection_entries`.
- Nei mazzi: `realQuantity` (`quantity`) e `effectiveProxyQuantity` (`proxy_quantity`) sono tracciate separatamente; `totalQuantity = realQuantity + effectiveProxyQuantity` conta per dimensione mazzo, curva di mana e limiti copie, mentre le proxy valgono sempre **0,00** nella valutazione economica.
- In collezione: le carte marcate `is_proxy = true` valgono sempre **0,00** (sia nel totale che negli snapshot giornalieri) e sono escluse dal conteggio delle copie reali possedute (`getOwnedQuantityForOracle`).

### Pilastro 5 — Riconciliazione esplicita Mazzo ↔ Collezione
- Le modifiche alla decklist non mutano più in modo distruttivo l'inventario fisico.
- Introdotto il motore puro di dominio `DeckCollectionReconciler` con:
  - **Pianificazione in 4 bucket** (`ALREADY_IN_DECK`, `MOVE_FROM_BINDER`, `MOVE_FROM_OTHER_DECK`, `CREATE_NEW_MISSING`).
  - **Calcolo diff esplicito** (`CollectionDeckDiff`) tra carte in decklist e carte fisiche nel `DECK_BINDER`.
  - **Due direzioni esplicite di allineamento**:
    - *Sincronizza Mazzo → Collezione* (`buildOrSyncCollectionDeckFromDecklist`)
    - *Aggiorna Decklist ← Collezione* (`syncDecklistFromCollectionDeck`)

### Pilastro 6 — UUID, integrità referenziale, Guard e Sync/Backup FK-ordered
- Introdotta `DeckInCollectionGuardException`: impedisce l'eliminazione diretta di un mazzo montato in collezione o l'eliminazione grezza di un `DECK_BINDER` finché il mazzo non viene esplicitamente smontato.
- Aggiornati **Backup Locale JSON** (schema v2 retrocompatibile con v1) e **Cloud Sync Supabase**: `decks` e `deck_cards` vengono esportati/ripristinati/sincronizzati prima di `binders` e `collection_entries` per garantire il rispetto di tutte le chiavi esterne (`linked_deck_id`, `source_binder_id`).

---

## 2. Ottimizzazione Scanner Fotocamera Android (CameraX + ML Kit)

- **Preview hardware & risoluzione mirata**: passaggio a `PreviewView.ImplementationMode.PERFORMANCE` e `ResolutionSelector` (~1280×720 con `FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER`) per OCR rapido, nitido e con minor consumo energetico.
- **Selettore lenti posteriori (`Camera2CameraInfo`)**: enumerazione delle camere posteriori con selettore rapido nell'HUD (`0.5x` / `1x` / `2x`) per evitare lenti macro sfocate.
- **Gesture da scanner professionale**:
  - **Pinch-to-zoom** (`ScaleGestureDetector` + `cameraControl.setZoomRatio`) con indicatore zoom live.
  - **Doppio tap** per messa a fuoco + esposizione (`FocusMeteringAction`) con anello di fuoco animato.
  - **Singolo tap** mentre una carta è agganciata nel riquadro per accodare istantaneamente una copia aggiuntiva senza sollevare la carta (scansione back-to-back).
- **Auto-pausa per inattività (45s)**: mette automaticamente in pausa la fotocamera per ridurre calore e consumo batteria, con overlay di ripresa in 1 tap.
- **Blocca Set (Set Locking)**: selettore ricercabile nell'HUD per vincolare/prioritizzare il matching offline su uno o più set specifici (ideale durante l'apertura di bustine o box).
- **Indicatore possesso live (`In coll: Nx` / `Nuova`)**: mostra immediatamente quante copie reali della carta inquadrata sono già presenti in collezione.
- **Feedback sonoro non intrusivo**: toni differenziati per fascia di valore su `AudioManager.STREAM_MUSIC` (`ToneGenerator`), disattivabili dall'HUD e senza interrompere musica o podcast in riproduzione.
- **Persistenza su disco della sessione**: la coda di scansione viene salvata automaticamente in `filesDir/scan_session.json` e ripristinata anche in caso di chiusura forzata dell'app.
- **Modifica massiva (Bulk Edit)**: barra rapida nella schermata di revisione coda per selezionare/deselezionare tutte le carte e impostare in blocco Foil/Normal o Main/Sideboard.

---

## 3. Restyling Grafico Minimale (Stile ManaBox)

- **Nuovo tema Nero OLED (`AppThemeMode.OLED`)**: sfondo nero puro `#000000` con superfici tonali scure, affiancato a temi Scuro (grafite/carbone neutro), Chiaro e Sistema.
- **Gerarchia tonale senza rumore visivo**: rimossi i bordi `1.dp` ripetitivi su tile griglia, righe lista e card delle impostazioni, sostituiti da superfici tonali (`surfaceContainerLow` / `surfaceContainerHigh`) con un unico accento coerente.
- **Navigazione più fluida**: barra inferiore pulita con divisore hairline `0.5.dp`; toccare nuovamente la tab già attiva riporta automaticamente alla lista radice (`onDestinationReselected`).
- **Schermata Collezione riorganizzata**:
  - Contenitori suddivisi in 3 sezioni chiare: **Raccoglitori**, **Mazzi in Collezione** e **Liste**.
  - Banner dedicato nei `DECK_BINDER` con azioni rapide *Apri Decklist*, *Riconcilia* e *Smonta Mazzo*.
  - Toggle *Proxy (valore 0)*, visualizzazione del raccoglitore d'origine e spostamento rapido tra raccoglitori direttamente dal dialog di modifica copia.
- **Schermata Mazzi ripulita**:
  - Azioni secondarie consolidate in un menu overflow (`⋮`) per lasciare l'header pulito.
  - Barra di stato compatta per *Monta in Collezione*, stato *In Collezione / Disallineato (N)*, *Riconcilia*, *Apri in Collezione* e *Smonta*.
  - Controllo indipendente delle copie reali e delle copie Proxy integrato nell'Inspector della carta e badge `Proxy` / `1P` su righe e griglia.

---

## 4. Elenco Completo dei File Creati e Modificati

### Nuovi file (4)
- `core/model/src/commonMain/kotlin/com/mtgmanager/core/model/CollectionDeckModels.kt`
- `core/database/src/commonMain/sqldelight/user/com/mtgmanager/core/database/user/1.sqm`
- `supabase/migrations/002_manabox_collection_decks_and_proxies.sql`
- `composeApp/src/commonMain/kotlin/com/mtgmanager/screens/CollectionDeckDialogs.kt`

### File modificati (32)
**Core Model**
- `core/model/src/commonMain/kotlin/com/mtgmanager/core/model/AppPreferences.kt`
- `core/model/src/commonMain/kotlin/com/mtgmanager/core/model/CardScannerMatcher.kt`
- `core/model/src/commonMain/kotlin/com/mtgmanager/core/model/CollectionModels.kt`
- `core/model/src/commonMain/kotlin/com/mtgmanager/core/model/DeckModels.kt`
- `core/model/src/commonMain/kotlin/com/mtgmanager/core/model/LocalBackupModels.kt`
- `core/model/src/commonTest/kotlin/com/mtgmanager/core/model/DeckRulesAndStatsTest.kt`

**Core Database**
- `core/database/src/commonMain/sqldelight/user/com/mtgmanager/core/database/user/UserData.sq`
- `core/database/src/commonMain/kotlin/com/mtgmanager/core/database/repository/CatalogRepository.kt`
- `core/database/src/commonMain/kotlin/com/mtgmanager/core/database/repository/CollectionRepository.kt`
- `core/database/src/commonMain/kotlin/com/mtgmanager/core/database/repository/DeckRepository.kt`
- `core/database/src/commonMain/kotlin/com/mtgmanager/core/database/repository/LocalBackupRepository.kt`
- `core/database/src/commonMain/kotlin/com/mtgmanager/core/database/repository/CloudSyncLocalStore.kt`
- `core/database/src/desktopTest/kotlin/com/mtgmanager/core/database/CollectionAndDeckRepositoryTest.kt`
- `core/database/src/desktopTest/kotlin/com/mtgmanager/core/database/LocalBackupRepositoryTest.kt`

**Core Network & Sync**
- `core/network/src/commonMain/kotlin/com/mtgmanager/core/network/supabase/SupabaseDto.kt`
- `core/sync/src/commonMain/kotlin/com/mtgmanager/core/sync/CloudSyncEngine.kt`

**Core UI**
- `core/ui/src/commonMain/kotlin/com/mtgmanager/core/ui/theme/Color.kt`
- `core/ui/src/commonMain/kotlin/com/mtgmanager/core/ui/theme/MtgTheme.kt`
- `core/ui/src/commonMain/kotlin/com/mtgmanager/core/ui/adaptive/AdaptiveAppScaffold.kt`
- `core/ui/src/commonMain/kotlin/com/mtgmanager/core/ui/components/CardVisualGridTile.kt`
- `core/ui/src/commonMain/kotlin/com/mtgmanager/core/ui/components/MtgBadges.kt`

**Compose App (Stato, Schermate & Scanner)**
- `composeApp/src/commonMain/kotlin/com/mtgmanager/App.kt`
- `composeApp/src/commonMain/kotlin/com/mtgmanager/state/AppStateHolder.kt`
- `composeApp/src/commonMain/kotlin/com/mtgmanager/screens/CollectionScreen.kt`
- `composeApp/src/commonMain/kotlin/com/mtgmanager/screens/DecksScreen.kt`
- `composeApp/src/commonMain/kotlin/com/mtgmanager/screens/CardActionDialogs.kt`
- `composeApp/src/commonMain/kotlin/com/mtgmanager/screens/CardInspectorOverlayDialog.kt`
- `composeApp/src/commonMain/kotlin/com/mtgmanager/screens/ImportCardsDialog.kt`
- `composeApp/src/commonMain/kotlin/com/mtgmanager/screens/SettingsSkeletonScreen.kt`
- `composeApp/src/commonMain/kotlin/com/mtgmanager/screens/CardScannerOverlay.kt`
- `composeApp/src/desktopMain/kotlin/com/mtgmanager/screens/CardScannerOverlay.desktop.kt`
- `composeApp/src/androidMain/kotlin/com/mtgmanager/screens/CardScannerOverlay.android.kt`

---

## 5. Verifiche Eseguite

- **Test unitari aggiunti**:
  - Ciclo completo Collection Deck (`planBuild` → montaggio `DECK_BINDER` → verifica `source_binder_id` → guard di eliminazione → rilevamento diff → `Sync Collection → Deck` → smontaggio 1-tap con ritorno ai raccoglitori d'origine).
  - Valutazione Proxy = `0,00` sia in Collezione che nei Mazzi (con inclusione nei limiti copie e dimensione mazzo).
  - Scanner Set Locking su ristampe multiple (`matchScannedCard`).
  - Export/Restore Backup Locale JSON v2 con `linked_deck_id`, `source_binder_id`, `is_proxy` e `proxy_quantity`.
- **Build & Test verificati con successo**:
  - `:core:model:desktopTest`
  - `:core:database:desktopTest`
  - `:core:network:desktopTest`
  - `:composeApp:desktopTest`
  - `:composeApp:compileDebugKotlinAndroid`

> **Nota per Cloud Sync (Supabase)**: se utilizzi la sincronizzazione cloud, esegui il file `supabase/migrations/002_manabox_collection_decks_and_proxies.sql` nello SQL Editor del tuo progetto Supabase.

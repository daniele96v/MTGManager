# MTGManager (Kotlin Multiplatform + Compose Multiplatform)

Applicazione multipiattaforma **Android + PC (Windows, macOS, Linux)** per gestire collezione Magic: The Gathering, raccoglitori, mazzi, analisi Commander (Bracket WotC, Combo, EDHREC, Ruoli Funzionali), prezzi multi-negozio (Cardmarket predefinito) e sincronizzazione cloud **Offline-First** su **Supabase**.

> **Cerchi l'elenco completo delle funzionalità e come usarle?** Leggi la **[Guida Completa a MTGManager (GUIDA_MTGMANAGER.md)](GUIDA_MTGMANAGER.md)**.

## Struttura Moduli
- `:core:model` — Modelli di dominio puri, motore di ordinamento/raggruppamento stile ManaBox, validatore regole mazzi, stima Commander Bracket (WotC Dicembre 2026), analizzatore ruoli funzionali, import/export parser.
- `:core:database` — Database SQLite locali SQLDelight (`catalog.db` + `user_data.db`), repository offline-first e `sync_outbox`.
- `:core:network` — Client Ktor per Scryfall Bulk/API, MTGJSON, Commander Spellbook, EDHREC e controllo aggiornamenti.
- `:core:sync` — Motore di sincronizzazione cloud bidirezionale con Supabase (Auth + PostgREST + RLS + Merge intelligente).
- `:core:ui` — Design System Material 3 (tema scuro/chiaro), componenti MTG (`ManaPip`, `LegalityBadge`, `PriceBadge`, `CardVisualGridTile`, `CardSortSelector`, `ValueHistoryChart`, `ManaCurveChart`) e layout adattivi (`AdaptiveAppScaffold`, `MasterDetailLayout`).
- `:composeApp` — App Android (`MainActivity`, scanner CameraX + ML Kit, auto-updater APK) e Desktop JVM (`Main.kt` con `Ctrl/Cmd+K` e Drag & Drop nativo).

## Comandi Principali

### Desktop (Windows / macOS / Linux)
```bash
# Avvia l'app Desktop
./gradlew :composeApp:run

# Crea l'app portatile (.exe su Windows) e l'installer (.msi)
./gradlew :composeApp:createDistributable :composeApp:packageMsi
```

### Android
```bash
# Compila l'APK Debug
./gradlew :composeApp:assembleDebug
```

### Test
```bash
# Esegue tutti i test unitari multiplatform
./gradlew :core:model:desktopTest :core:database:desktopTest :composeApp:desktopTest
```

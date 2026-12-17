# MTGManager (Kotlin Multiplatform + Compose Multiplatform)

Cross-platform **Android + PC (Windows, macOS, Linux)** app to manage your Magic: The Gathering collection, binders, decks, Commander analysis (WotC Brackets, Combos, EDHREC, Functional Roles), multi-store prices (Cardmarket by default) and **Offline-First** cloud sync on **Supabase**.

> **Looking for the full feature list and how to use it?** Read the **[MTGManager Complete Guide (GUIDA_MTGMANAGER.md)](GUIDA_MTGMANAGER.md)** (Italian).

## Module Structure
- `:core:model` — Pure domain models, ManaBox-style sorting/grouping engine, deck rule validator, Commander Bracket estimator (WotC December 2026), functional role analyzer, import/export parsers.
- `:core:database` — Local SQLDelight SQLite databases (`catalog.db` + `user_data.db`), offline-first repositories and `sync_outbox`.
- `:core:network` — Ktor clients for Scryfall Bulk/API, MTGJSON, Commander Spellbook, EDHREC and update checks.
- `:core:sync` — Bidirectional cloud sync engine with Supabase (Auth + PostgREST + RLS + smart merge).
- `:core:ui` — Material 3 design system (dark/light theme), MTG components (`ManaPip`, `LegalityBadge`, `PriceBadge`, `CardVisualGridTile`, `CardSortSelector`, `SectionJumpRail`, `ValueHistoryChart`, `ManaCurveChart`) and adaptive layouts (`AdaptiveAppScaffold`, `MasterDetailLayout`).
- `:composeApp` — Android app (`MainActivity`, CameraX + ML Kit scanner, APK auto-updater) and JVM Desktop app (`Main.kt` with `Ctrl/Cmd+K` and native Drag & Drop).

## Main Commands

### Desktop (Windows / macOS / Linux)
```bash
# Run the Desktop app
./gradlew :composeApp:run

# Build the portable app (.exe on Windows) and the installer (.msi)
./gradlew :composeApp:createDistributable :composeApp:packageMsi
```

### Android
```bash
# Build the Debug APK
./gradlew :composeApp:assembleDebug
```

### Tests
```bash
# Run all multiplatform unit tests
./gradlew :core:model:desktopTest :core:database:desktopTest :composeApp:desktopTest
```

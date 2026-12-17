# MTGManager (Kotlin Multiplatform + Compose Multiplatform)

Cross-platform **Android + PC (Windows, macOS, Linux)** app to manage your *Magic: The Gathering* collection, binders, decks, Commander analysis (WotC Brackets, Combos, EDHREC, Functional Roles, Salt Score & Hypergeometric Manabase), multi-store prices (Cardmarket by default), **English & Italian UI** (with automatic system locale detection and live language switcher), and **Offline-First** cloud sync on **Supabase**.

> **Looking for the full feature list and how to use it?** Read the **[MTGManager Complete Guide (GUIDA_MTGMANAGER.md)](GUIDA_MTGMANAGER.md)** (Italian).

## Download

Download the latest signed release directly from the **[Releases (`latest-android`)](https://github.com/daniele96v/MTGManager-releases/releases/tag/latest-android)** page:

| Platform | File | Direct Link |
| :--- | :--- | :--- |
| **Android** (Smartphone & Tablet) | `MTGManager-release.apk` | **[Download Android APK](https://github.com/daniele96v/MTGManager-releases/releases/download/latest-android/MTGManager-release.apk)** |
| **Windows PC** (x64) | `MTGManager-Windows-x64.msi` | **[Download Windows Installer (.msi)](https://github.com/daniele96v/MTGManager-releases/releases/download/latest-android/MTGManager-Windows-x64.msi)** |

*(See the [Releases Repository](https://github.com/daniele96v/MTGManager-releases) for installation steps and optional personal Supabase cloud sync setup.)*

## Module Structure
- `:core:model` — Pure domain models, customizable sorting/grouping engine, deck rule validator, Commander Bracket estimator (WotC December 2026), Salt Score / Power Profile & Hypergeometric Manabase analyzers, functional role analyzer, import/export parsers, EN/IT localization.
- `:core:database` — Local SQLDelight SQLite databases (`catalog.db` + `user_data.db`), offline-first repositories and `sync_outbox`.
- `:core:network` — Ktor clients for Scryfall Bulk/API, MTGJSON, Commander Spellbook, EDHREC and update checks.
- `:core:sync` — Bidirectional cloud sync engine with Supabase (Auth + PostgREST + RLS + smart merge).
- `:core:ui` — Material 3 design system (dark/OLED/light theme + 11 accent colors), MTG components (`ManaPip`, `LegalityBadge`, `PriceBadge`, `CardVisualGridTile`, `CardSortSelector`, `SectionJumpRail`, `ValueHistoryChart`, `ManaCurveChart`, `DeckRadarChart`, `ManabaseGradesCard`) and adaptive layouts (`AdaptiveAppScaffold`, `MasterDetailLayout`).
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
./gradlew :core:model:desktopTest :core:database:desktopTest :core:network:desktopTest :core:sync:desktopTest :composeApp:desktopTest
```

## License

Licensed under the **[GNU General Public License v3.0 (GPL-3.0)](LICENSE)**.

## Data Sources & Legal Notes

- Card data, legalities, images and symbology: [Scryfall](https://scryfall.com/)
- Multi-store price lists: [MTGJSON](https://mtgjson.com/) & Scryfall
- Combo & Bracket analysis: [Commander Spellbook](https://commanderspellbook.com/)
- Commander recommendations and benchmarks: [EDHREC](https://edhrec.com/)

*MTGManager is unofficial Fan Content permitted under the Wizards of the Coast Fan Content Policy. Magic: The Gathering and its related trademarks, images and symbols are property of Wizards of the Coast LLC.*

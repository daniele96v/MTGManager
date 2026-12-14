# MTGManager (Kotlin Multiplatform + Compose Multiplatform)

Applicazione multipiattaforma **Android + PC (Windows, macOS, Linux)** per gestire collezione Magic: The Gathering, raccoglitori (binder), mazzi, prezzi multi-negozio (Cardmarket predefinito) e controllo legalità reattivo, con architettura **Offline-First** e sincronizzazione cloud su **Supabase**.

## Struttura Moduli (Fase 1)
- `:core:model` — Modelli di dominio puri (colori WUBRG bitmask, finiture, condizioni Cardmarket, negozi prezzi, formati e legalità).
- `:core:ui` — Design System Material 3 (tema scuro di default + chiaro), componenti MTG (`ManaPip`, `LegalityBadge`, `PriceBadge`, `SyncStatusChip`) e layout adattivi (`AdaptiveAppScaffold`, `MasterDetailLayout`).
- `:composeApp` — Entry point Android (`MainActivity`) e Desktop JVM (`Main.kt` con shortcut `Ctrl/Cmd+K`).

## Comandi Principali

### Desktop (Windows / macOS / Linux)
```bash
# Compila e avvia l'app Desktop
./gradlew :composeApp:run

# Compila il JAR Desktop
./gradlew :composeApp:desktopJar
```

### Android
```bash
# Compila l'APK Debug
./gradlew :composeApp:assembleDebug
```

### Test
```bash
# Esegue i test unitari multiplatform
./gradlew :core:model:desktopTest :composeApp:desktopTest
```

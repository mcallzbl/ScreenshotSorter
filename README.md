## 📸 Screenshot Sorter

[English](README.md) | [中文](README_zh.md)


This app can organize screenshots (.png/.jpg) in a chosen directory into year/month/day folders by last-modified time.

How it works
- Permission: On first run, the app requests “Manage All Files” (Android 11+). Without it, sorting will be disabled.
- Choose directory: Use the system picker (SAF) to select the screenshots folder. The choice is stored with DataStore and can be changed anytime.
- Scope: Only .png/.jpg in the chosen root are processed; other files are ignored.
- Rule: Files are moved to `YYYY/MM/DD/` (e.g., `…/Screenshots/2025/12/15/IMG_1234.jpg`). Sorting uses modification time.
- Atomicity & resume: Moves use the system DocumentsContract move API within the chosen tree. If canceled, progress can be resumed later; already-moved files are skipped.
- Progress & cancel: A progress bar shows status. You can cancel at any time.

Limitations
- Some document providers may not preserve or expose modification time; in those cases, current time may be used.
- Cross-volume behavior depends on the provider; large moves may take time.
# ScreenshotSorter — Android Screenshot Organizer

[English](README.md) | [中文](README_zh.md)

Note: This project’s Screenshot Sorter feature was implemented by AI and reviewed by a human.

## Overview
Organize screenshots (.png/.jpg) in a chosen folder into `YYYY/MM/DD/` subfolders based on last‑modified time. Remembers the chosen directory with DataStore, shows progress, supports cancel, and can resume later.

## Quick Start
1. Build: `./gradlew assembleDebug` (or run from Android Studio).
2. Grant permission: On first launch, grant “Manage All Files” (Android 11+).
3. Choose folder: Use the system picker (SAF) to select your screenshots directory. The choice is saved and can be changed anytime.
4. Sort: Tap “Start”. You can cancel and rerun; already‑moved files are skipped.

## Behavior & Performance
- Scope: Only `.png`/`.jpg` in the selected root are touched; other files are ignored.
- Rule: Destination is `YYYY/MM/DD/` (e.g., `…/Screenshots/2025/12/15/IMG_1234.jpg`). Uses file modification time (mtime).
- Speed: Uses fast atomic moves when possible (direct File API with all‑files access on local storage). Falls back to DocumentsContract move or copy+delete for providers that don’t support atomic moves.

## Limitations
- Some storage providers don’t preserve or expose mtime; current time may be used in those cases.
- Cross‑volume/provider moves may be slower and depend on provider support.

## Development
- App module: `app/`
- Build: `./gradlew assembleDebug`
- Unit tests: `./gradlew testDebugUnitTest`
- UI/Instrumented tests: `./gradlew connectedAndroidTest`

## AI Attribution
This repository’s screenshot sorting feature and documentation were created by AI and then reviewed by a human maintainer.

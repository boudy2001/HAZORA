# HAZORA — Offline-First HSE, Emergency Preparedness & Dual NFC/QR Safety Platform

> **GitHub Short Description (for the repository "About" section):**
> *Offline-first Android HSE & emergency preparedness platform with hardware anti-metal NFC/QR inspection, interactive zoomable escape maps with hazard heatmaps, muster roll-call, maintenance alarms, and signed Civil Defense PDF audit reports.*

---

## Overview

**HAZORA** is a native Android Health, Safety, and Environment (HSE) and emergency response application built with **Kotlin** and **Jetpack Compose (Material 3)**. Engineered with an **offline-first architecture**, HAZORA keeps safety inspections, equipment verification, dynamic evacuation routing, and occupant roll-call fully operational during power or network outages, while supporting hybrid cloud synchronization when connectivity returns.

---

## Key Features

### Command Center & Location-Based Safety Scoring
- **Per-Place Safety Score Panels**: Isolate and track safety compliance separately for the entire facility, **Floor 1**, **Floor 2**, **Floor 3**, and **Assembly Points**.
- **Audit Weighting Profiles**: Switch between facility compliance profiles and inspect sector-by-sector readiness scores.
- **Enterprise Side Navigation Drawer**: Centralized access to compliance certificates, digital signatures, maintenance alarms, sponsor ROI briefs, hardware tools, voice warden controls, and network/scenario settings.
- **Hybrid Offline / Cloud Sync**: Operates 100% offline with a local queue and pending-sync tracker that flushes logs when online mode is restored.

### Hardware NFC & Dual QR Inspection Engine
- **Real Android Hardware NFC Reader & Writer**: Foreground `NfcAdapter` NDEF reading and writing designed for physical anti-metal equipment tags, with an optional **anti-tamper read-only lock byte**.
- **Tag Provisioning Studio**: Generate structured offline tag payloads (`HAZORA|ASSET|...`) across equipment categories, buildings, and floors.
- **Printable NFPA 704 Equipment Labels**: Generate print-ready safety badges featuring the 4-quadrant NFPA hazard diamond, 2D QR code matrix, tag ID, and inspection stamp.

### Interactive Evacuation Map & Emergency Response
- **Pinch-to-Zoom & Pan Blueprint**: Multi-touch zoom (1.0x–3.5x), bounded panning, double-tap reset, and floating Zoom HUD controls.
- **Hazard Risk Heatmap Layer**: Toggle between standard egress routes and thermal hazard overlays highlighting high-risk areas (480V Server/Battery Lab), moderate-risk zones (Chemical Storage), and safe stairwell corridors.
- **Dynamic Rerouting & SOS Beacon**: Instant alternate-exit calculation when a primary exit is blocked, full-screen SOS trapped strobe/distress broadcast, voice warden TTS guidance, and **3 Offline Pocket First-Aid Triage Cards**.

### Muster Console & Visitor Gate
- **Evacuation Drill Stopwatch**: Live drill timer with baseline comparison and efficiency telemetry.
- **Occupant Roll-Call & PEEP Tracking**: Track accounted/missing personnel, prioritize Personal Emergency Evacuation Plans (PEEP), and merge offline warden rosters via batch sync QR.
- **Visitor Gate Control**: Register and track facility visitors offline for accurate headcounts during drills and evacuations.

### Automated Maintenance & Civil Defense Certification
- **14-Day Expiry & Hydrostatic Alarms**: Flags upcoming equipment expirations and dispatches Android notification alarms with runtime permission handling on Android 13+.
- **Digital Signature Pad**: Smooth Bézier-curve touch signature canvas for Lead HSE Inspector credentials and attestation.
- **Official Civil Defense Audit PDF**: Generates offline A4 compliance certificates (`android.graphics.pdf.PdfDocument`) embedding facility scores, asset matrices, inspector signature bitmap, and a verifiable QR audit stamp—ready for direct Android printing (`PrintManager`) or sharing.

---

## Tech Stack

- **Language & UI**: Kotlin, Jetpack Compose, Material Design 3
- **Architecture**: MVVM with `AndroidViewModel`, Coroutines, and `StateFlow`
- **Hardware & System APIs**: Android NFC (`NfcAdapter`, NDEF), Text-to-Speech (`TextToSpeech`), Android Notifications, Native `PdfDocument` & `PrintManager`
- **Testing**: JUnit 4 & Robolectric

---

## Downloading or Building the APK

### Option 1: Download from GitHub Actions / Releases
1. Push this repository to GitHub.
2. Open the **Actions** tab and run (or wait for) the **Build Android APK** workflow.
3. Download the **`HAZORA-debug-apk`** artifact from the workflow summary—or push a git tag (e.g. `git tag v1.0.0 && git push origin v1.0.0`) to automatically create a **GitHub Release** with the installable `.apk` attached.

### Option 2: Build Locally
```bash
# Decode the debug keystore (first time only)
base64 -d debug.keystore.base64 > debug.keystore

# Run unit tests and build the debug APK
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

The compiled APK will be generated at:
`app/build/outputs/apk/debug/app-debug.apk`

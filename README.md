# J.A.R.V.I.S. OS v2.0 — Endgame Helmet HUD Android Launcher (`com.jarvis.launcher`)

A zero-dependency, hardware-accelerated native Android home screen launcher inspired by Tony Stark's Endgame helmet HUD — combining **multi-accent tri-color holographic visuals**, **8 animated Arc Reactor cores**, **live circular diagnostic dials**, **neural waveform spectrum**, and the **`JarvisBrain` v2.0 Natural Language Understanding Engine** with Android Text-to-Speech voice replies.

## Built APK (In-Place Update Over v1.0)
- Output: `build/JarvisOS-Launcher-v2.0.apk` (signed with the same keystore, zipaligned, verified via `apksigner` & `aapt2`, **105 KB**)
- Targets: Android 8.0 Oreo (`minSdk 26`) through Android 15 (`targetSdk 35`)
- Recompile anytime with: `./build-apk.sh`

## What's New in v2.0
- **10 Multi-Accent Tri-Color Palettes**: Every theme blends `primary` + `secondary` + **`accent` highlight** (*Endgame Holo*, *Quantum Prism*, *Mark VII Cyan*, *Mark LXXXV Gold*, *Arc Reactor Ice*, *Hulkbuster Amber*, *Stealth Emerald*, *Vibranium Violet*, *Crimson Protocol*, *Stark Titanium*) plus custom HEX overrides for all 3 colors + backdrop.
- **8 Animated Arc Reactors**: Added **Stark Helmet HUD** (72-tick vernier azimuth ring, multi-color armor blades, orbiting satellite vector connectors) and **Quantum Lattice** (counter-rotating sacred geometry) + dual shockwaves & charge tip glow.
- **3D Horizon Grid & Advanced Helmet HUD FX**: Added animated **3D Perspective Horizon Grid**, pulsing **Hex Matrix**, **Neural Constellation lines**, floating **Pitch Ladders & Coordinates**, **Circular Diagnostic Dials (`PWR`/`MEM`/`STO`)**, and **Live Neural Waveform Spectrum** bar.
- **`JarvisBrain` v2.0 NLU & UK Voice Engine**:
  - 4 selectable intelligence levels (`LVL-1 Basic`, `LVL-2 Tactical`, `LVL-3 Genius`, **`LVL-4 Omni AI`** default)
  - Fuzzy Levenshtein spell-correction (`whtsap` → WhatsApp)
  - Natural language intents (*"its dark here"*, *"how is my phone"*, *"make it iron man gold"*, *"reactor helmet"*, *"bg 3d"*)
  - Natural math, percentages & GST (`15% of 4500`, `1200 + 18% gst`), unit conversions (`100 km to miles`, `72 f to c`)
  - Persistent **Memory Vault Notes** (`remember ...`, `show notes`, `delete note 1`)
  - Real Android **Timer / Alarm / Google Maps Navigation / Dialer** intents
  - Multi-turn follow-ups (`open it`, `repeat`, `+ 18%`, `* 2`) + intent confidence readout (`[98%]`)
  - Optional **Android Text-to-Speech UK voice replies** with pitch & speed sliders

## How to Install & Set as Default Launcher
1. Download `JarvisOS-Launcher-v2.0.apk` from your project resources and tap to install (installs cleanly over v1.0).
2. Open **J.A.R.V.I.S. OS**.
3. Tap **⚙ HUD** → **PRESETS** → **SET AS DEFAULT PHONE LAUNCHER** (or Android **Settings → Apps → Default apps → Home app → J.A.R.V.I.S. OS**).

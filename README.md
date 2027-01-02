# GarminPulse

A private Android fitness dashboard (Jetpack Compose / Material 3) with **Garmin Connect Personal API** integration, structured training planning, a **Google Gemini AI Coach**, and direct workout sync via **Intervals.icu**.

## Features

- **Health & Performance:** Syncs sleep (including sleep stages), HRV, resting heart rate, Body Battery, stress, and activities directly from Garmin Connect — real measured data only, no synthetic curves.
- **Interactive Route Maps & `.FIT` Parser:** Downloads original `.FIT` activity files with GPS tracks, 1 km splits, time series, and **Open-Meteo ambient temperature** (instead of the watch's wrist temperature sensor). Interactive route maps feature selectable **Pace**, **GAP**, **HR**, and **Cadence** color coding via MapLibre (Android) and Leaflet (Web).
- **Running Dynamics Over Time:** Longitudinal trends and summaries for cadence, ground contact time, balance, vertical ratio, vertical oscillation, and stride length (`30D / 90D / All`), complete with Garmin zone bands and AI Coach context.
- **Training Readiness & Recovery Time:** Parses official Firstbeat `recovery_time` directly from `.FIT` files with a stress-aware countdown from activity end, a calibrated 6-factor Training Readiness breakdown, and Garmin Connect's `0.80–1.50` optimal ACWR corridor.
- **Cross-Week Training Calendar:** Drag & drop workouts across week boundaries (Android & Web) to move or swap sessions between earlier and later weeks.
- **Structured Training Plans:** Science-based plans for **Running**, **Cycling** (HR with −5 bpm offset or Power/FTP using Coggan zones), and **Strength** (detailed exercises with repeat-loop blocks).
- **Workout Details & Tracking:**
  - Estimated total distance plus distances for **individual steps and repeat blocks**.
  - Automatic sport-type matching against recorded Garmin activities (completion badge & weekly progress).
  - Manual **completion toggle** for strength workouts directly in the calendar and detail card.
  - Strict **GAP target-vs-actual comparison** for planned running workouts to dynamically adjust threshold pace.
- **AI Coach (Google Gemini):** Daily briefing, chat analysis, direct multi-week workout generation, flexible calendar rescheduling (e.g., illness, breaks, or moving sessions via atomic moves, rest days, and return-to-training workouts), and a selectable Gemini model dropdown.
- **Watch & Indoor Sync:** Direct push of planned workouts to Garmin Connect (and automatically to **MyWhoosh** in ERG mode via `%FTP` & ramps) through **Intervals.icu**, or export as a `.FIT` file.
- **Daily Suggestions:** 3 flexible daily options each for **Running**, **Cycling**, and **Strength**.
- **Guided Strength Timer:** Full-screen timer with a 3-2-1 countdown, round counter, audio cues, half-time cue for side switches, pause/`+15s`/skip controls, and one-tap completion saving.
- **Responsive Tablet Layouts:** Adaptive 2-column layouts and a side `NavigationRail` at `≥ 600dp` (including master-detail Activities).
- **Design:** Auto / Light / Dark modes with a calm, rounded Material 3 UI.

## Download (APK)

Pre-built APKs are available under [GitHub Releases](https://github.com/kirkslayer/garmin-pulse/releases/latest) (currently `GarminPulse-v1.1.3-debug.apk`).

## Requirements & Build

- Android Studio (or command line with JDK 17)
- Android SDK 36 (`minSdk 26`, `targetSdk 36`)

```bash
./gradlew assembleDebug
```

## API Key Setup

For a step-by-step guide to obtaining and configuring your own credentials (Garmin Personal API Key, Google Gemini API Key, Intervals.icu), see [API_SETUP_GUIDE.md](API_SETUP_GUIDE.md).

## Indoor Cycling with MyWhoosh (via Intervals.icu)

Structured cycling workouts from GarminPulse can be ridden on both your Garmin watch and in **MyWhoosh (ERG mode)** without extra manual steps:

1. **Connect accounts:** On the MyWhoosh website under *Connections / Settings*, link your **Intervals.icu** account once. Planned cycling workouts for the next ~7 days will then appear automatically in your MyWhoosh calendar.
2. **Enable Power / FTP:** In GarminPulse, set cycling intensity control to **Power / FTP** and enter the exact same **FTP value** in GarminPulse, Intervals.icu, and MyWhoosh.
3. **Automatic export:** In Power mode, both the Android app and web server emit clean **`%FTP` targets** including progressive warmup/cooldown ramps (`ramp 50-65%`, `ramp 60-45%`) and native `rpm` cadence tags — with digit-free step headers. This works reliably in both **MyWhoosh (ERG)** and **Garmin Connect**.

## Optional Companion Server & Web Dashboard (`web-server/`)

The Android app works completely standalone without any server. Optionally, `web-server/` provides a lightweight self-hosted **FastAPI + SQLite** server (e.g., for a Raspberry Pi or Docker) to keep your phone, tablet, and browser in sync.

- **5-Tab Web Dashboard** matching the app's design: *Health* (including real intraday charts & AI daily briefing), *Performance* (readiness gauge, 4-week load focus & Z1–Z5 zones), *Activities* (master-detail with route map & splits), *History & Trends* (`7D / 30D / 90D`), and *AI Coach* (training plan with cross-week drag & drop, 4-way workout creator with keyboard duration input, guided strength timer, and optional Gemini chat).
- **Multi-Device Sync:** Synchronizes your training plan, planned sessions, rest days, cycling settings, up to 90 days of health metrics (last 7 days intraday), AI daily briefings, and 60 activities.

### Quick Start (Raspberry Pi / Linux)

```bash
cd web-server
python3 -m venv .venv
.venv/bin/pip install -r requirements.txt
cp .env.example .env   # Set SYNC_TOKEN (and optionally INTERVALS_*/GEMINI_*)
.venv/bin/uvicorn app:app --host 127.0.0.1 --port 8088
```

Or with **Docker Compose**:

```bash
cd web-server
cp .env.example .env   # Set SYNC_TOKEN
docker compose up -d --build
```

A ready-to-use `systemd` unit is included at [`web-server/garminpulse-web.service`](web-server/garminpulse-web.service).

### Connect the App

In the Android app under **Settings → Webserver & Tablet-Sync** (*Einstellungen → Webserver & Tablet-Sync*), enter your server URL and the `SYNC_TOKEN` from your `.env` file. On the first sync from your primary device, tap **"Lokal → Server erzwingen"** (Force Local → Server).

## Privacy

All API keys, activities, and health metrics are stored exclusively locally on your Android device (`SharedPreferences` and a local SQLite database). If you enable the optional companion server, synced data lives solely in your own SQLite database protected by `SYNC_TOKEN`. This repository contains no personal keys, domains, or training data.

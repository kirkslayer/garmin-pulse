# GarminPulse

Ein privates Android-Fitness-Dashboard (Jetpack Compose / Material 3) mit **Garmin Connect Personal API**-Integration, strukturierter Trainingsplanung, **Google Gemini KI-Coach** und direktem Workout-Sync über **Intervals.icu**.

## Features

- **Gesundheit & Leistung:** Sync von Schlaf (inkl. Phasen), HRV, Ruhepuls, Body Battery, Stress und Aktivitäten direkt aus Garmin Connect – ausschließlich echte Messwerte ohne synthetische Kurven.
- **Interaktive Streckenkarten & `.FIT`-Parser:** Lädt die echten `.FIT`-Aktivitätsdateien mit GPS-Tracks, 1-km-Splits, Zeitreihen und **Open-Meteo-Außentemperatur** (statt Handgelenks-Sensor). Karten mit wählbarer Farbcodierung (**Pace**, **GAP**, **HF**, **Kadenz**) via MapLibre (Android) und Leaflet (Web).
- **Laufdynamik-Auswertung über die Zeit:** Longitudinaler Verlauf und Kurzfazit für Kadenz, Bodenkontaktzeit, Balance, vertikales Verhältnis, vertikale Bewegung und Schrittlänge (`30T / 90T / Alle`) inkl. Garmin-Zonenbändern und KI-Coach-Kontext.
- **Wochenübergreifender Trainingskalender:** Einheiten per Drag & Drop über die Wochenränder (Android) bzw. Wochen-Buttons/Pillen (Web) in frühere oder spätere Wochen verschieben und tauschen.
- **Trainingsbereitschaft & Akutlast:** 10-Tage-Akutlast-Gewichtung, Erholungsstatus und transparenter 6-Faktoren-Readiness-Überblick.
- **Strukturierte Trainingspläne:** Wissenschaftlich aufgebaute Pläne für **Laufen**, **Rennrad** (HF mit −5 bpm Offset oder Wattmeter/FTP nach Coggan-Zonen) und **Krafttraining** (detaillierte Übungen mit Wiederholungs-Schleifenblöcken).
- **Workout-Details & Tracking:**
  - Erwartete Gesamtdistanz sowie Distanzen für **einzelne Abschnitte und Wiederholungsblöcke**.
  - Automatischer Sportarten-Abgleich mit erkannten Garmin-Aktivitäten (`Absolviert`-Badge & Wochenfortschritt).
  - Manuelle **Erledigt-Markierung** für Krafttrainings direkt im Kalender und in der Detailkarte.
  - Strenger **GAP-Soll-Ist-Abgleich** für geplante Lauf-Workouts zur dynamischen Schwellenpace-Anpassung.
- **KI-Coach (Google Gemini):** Tägliches Briefing, Chat-Analyse und direkte Workout-Erstellung inkl. wählbarem Gemini-Modell per Dropdown.
- **Uhr- & Indoor-Sync:** Direkter Push geplanter Workouts in Garmin Connect (sowie automatisch in **MyWhoosh** im ERG-Modus via `%FTP` & Rampen) über **Intervals.icu** oder Export als `.FIT`-Datei.
- **Tagesvorschläge:** 3 flexible Tagesoptionen für **Laufen**, **Rennrad** und **Kraft**.
- **Geführter Krafttrainings-Timer:** Vollbild-Timer mit 3-2-1-Countdown, Rundenanzeige, Audio-Signalen, Halbzeit-Hinweis (`SEITENWECHSEL`), Pause/`+15s`/Skip und direkter Erledigt-Speicherung.
- **Responsive Tablet-Layouts:** Adaptive 2-Spalten-Ansichten und seitliche `NavigationRail` ab `600dp` (inkl. Aktivitäten Master-Detail).
- **Design:** Auto / Hell / Dunkel-Modus, ruhiges Material-Rounded-Design.

## Download (APK)

Fertig gebaute APKs findest du unter [GitHub Releases](https://github.com/kirkslayer/garmin-pulse/releases/latest) (aktuell `GarminPulse-v1.1.2-debug.apk`).

## Voraussetzungen & Build

- Android Studio (oder Kommandozeile mit JDK 17)
- Android SDK 36 (`minSdk 26`, `targetSdk 36`)

```bash
./gradlew assembleDebug
```

## API-Keys einrichten

Eine Schritt-für-Schritt-Anleitung für die eigenen Zugangsdaten (Garmin Personal API Key, Google Gemini API Key, Intervals.icu) findest du in [API_SETUP_GUIDE.md](API_SETUP_GUIDE.md).

## Indoor-Radtraining mit MyWhoosh (via Intervals.icu)

Strukturierte Rad-Workouts aus GarminPulse lassen sich ohne Umwege sowohl auf deiner Garmin-Uhr als auch in **MyWhoosh (ERG-Modus)** fahren:

1. **Konten verbinden:** Auf der MyWhoosh-Website unter *Connections / Settings* einmalig mit **Intervals.icu** verknüpfen. Geplante Rad-Workouts der nächsten ~7 Tage erscheinen danach automatisch im MyWhoosh-Kalender.
2. **Watt / FTP aktivieren:** In GarminPulse die Rad-Steuerung auf **Watt / FTP** stellen und denselben **FTP-Wert** in GarminPulse, Intervals.icu und MyWhoosh eintragen.
3. **Automatischer Export:** Im Watt-Modus senden App und Web-Server saubere **`%FTP`-Zielwerte** inkl. progressiver Warmup-/Cooldown-Rampen (`ramp 50-65%`, `ramp 60-45%`) und nativer `rpm`-Kadenz-Tags – ohne störende Zahlen in Schritt-Titeln. Das funktioniert zuverlässig in **MyWhoosh (ERG)** und in **Garmin Connect**.

## Optionale Erweiterung: Raspberry Pi Sync & Web-Dashboard (`web-server/`)

Die Android-App funktioniert vollständig eigenständig ohne eigenen Server. Optional enthält `web-server/` einen schlanken, selbstgehosteten **FastAPI + SQLite**-Server (z. B. für einen Raspberry Pi oder Docker), mit dem sich Smartphone, Tablet und Browser synchronisieren lassen.

- **5-Tab Web-Dashboard** im Stil der App: *Gesundheit* (inkl. echter Intraday-Verläufe & KI-Tagesrückblick), *Leistung* (Readiness-Gauge, 4-Wochen-Belastungsfokus & Z1–Z5-Zonen), *Aktivitäten* (Master-Detail inkl. Splits), *Historie & Trends* (`7T / 30T / 90T`) und *AI Coach* (*Trainingsplan* mit Drag & Drop, 4-Wege-Modal inkl. Tastatur-Dauer, Krafttrainings-Timer & optionalem Gemini-Chat).
- **Multi-Device-Sync:** Synchronisiert Trainingsplan, geplante Einheiten, Ruhetage, Rad-Einstellungen sowie bis zu 90 Tage Gesundheitsdaten (Intraday der letzten 7 Tage), KI-Tagesrückblicke und 60 Aktivitäten.

### Schnellstart (Raspberry Pi / Linux)

```bash
cd web-server
python3 -m venv .venv
.venv/bin/pip install -r requirements.txt
cp .env.example .env   # SYNC_TOKEN (und optional INTERVALS_*/GEMINI_*) eintragen
.venv/bin/uvicorn app:app --host 127.0.0.1 --port 8088
```

Alternativ per **Docker Compose**:

```bash
cd web-server
cp .env.example .env   # SYNC_TOKEN eintragen
docker compose up -d --build
```

Für den Dauerbetrieb liegt eine fertige `systemd`-Unit unter [`web-server/garminpulse-web.service`](web-server/garminpulse-web.service) bei.

### App verbinden

In der Android-App unter **Einstellungen → Webserver & Tablet-Sync** die eigene Server-URL und den `SYNC_TOKEN` aus der `.env` eintragen. Beim ersten Sync auf dem Hauptgerät **„Lokal → Server erzwingen“** tippen.

## Datenschutz

Alle API-Keys, Aktivitäten und Gesundheitsdaten werden ausschließlich lokal auf deinem Android-Gerät gespeichert (`SharedPreferences` und lokale SQLite-Datenbank). Bei aktivierter optionaler Server-Erweiterung liegen die synchronisierten Daten ausschließlich in deiner eigenen, per `SYNC_TOKEN` geschützten SQLite-Datenbank auf deinem Server. Dieses Repository enthält keine persönlichen Keys, Domains oder Trainingsdaten.

# GarminPulse

Ein privates Android-Fitness-Dashboard (Jetpack Compose / Material 3) mit **Garmin Connect Personal API**-Integration, strukturierter Trainingsplanung, **Google Gemini KI-Coach** und direktem Workout-Sync über **Intervals.icu**.

## Features

- **Gesundheit & Leistung:** Sync von Schlaf (inkl. Phasen), HRV, Ruhepuls, Body Battery, Stress und Aktivitäten direkt aus Garmin Connect – ausschließlich echte Messwerte ohne synthetische Kurven.
- **Trainingsbereitschaft & Akutlast:** 10-Tage-Akutlast-Gewichtung, Erholungsstatus und transparenter 6-Faktoren-Readiness-Überblick.
- **Strukturierte Trainingspläne:** Wissenschaftlich aufgebaute Pläne für **Laufen**, **Rennrad** (HF mit −5 bpm Offset oder Wattmeter/FTP nach Coggan-Zonen) und **Krafttraining** (detaillierte Übungen mit Wiederholungs-Schleifenblöcken).
- **Workout-Details & Tracking:**
  - Erwartete Gesamtdistanz sowie Distanzen für **einzelne Abschnitte und Wiederholungsblöcke**.
  - Automatischer Sportarten-Abgleich mit erkannten Garmin-Aktivitäten (`Absolviert`-Badge & Wochenfortschritt).
  - Manuelle **Erledigt-Markierung** für Krafttrainings direkt im Kalender und in der Detailkarte.
  - Strenger **GAP-Soll-Ist-Abgleich** für geplante Lauf-Workouts zur dynamischen Schwellenpace-Anpassung.
- **KI-Coach (Google Gemini):** Tägliches Briefing, Chat-Analyse und direkte Workout-Erstellung inkl. wählbarem Gemini-Modell per Dropdown.
- **Uhr-Sync:** Direkter Push geplanter Workouts in Garmin Connect über **Intervals.icu** oder Export als `.FIT`-Datei.
- **Design:** Auto / Hell / Dunkel-Modus, ruhiges Material-Rounded-Design.

## Voraussetzungen & Build

- Android Studio (oder Kommandozeile mit JDK 17)
- Android SDK 36 (`minSdk 26`, `targetSdk 36`)

```bash
./gradlew assembleDebug
```

## API-Keys einrichten

Eine Schritt-für-Schritt-Anleitung für die eigenen Zugangsdaten (Garmin Personal API Key, Google Gemini API Key, Intervals.icu) findest du in [API_SETUP_GUIDE.md](API_SETUP_GUIDE.md).

## Datenschutz

Alle API-Keys, Aktivitäten und Gesundheitsdaten werden ausschließlich lokal auf deinem Android-Gerät gespeichert (`SharedPreferences` und lokale SQLite-Datenbank). Dieses Repository enthält keine persönlichen Keys oder Trainingsdaten.

# API-Keys einrichten – GarminPulse

Diese Anleitung erklärt, wie jede:r Nutzer:in die eigenen API-Zugangsdaten für **GarminPulse** besorgt und in der App einträgt.

---

## Überblick

| Dienst | Zweck | Pflicht? |
| :--- | :--- | :--- |
| **Garmin Personal API Key** | Lädt Gesundheitsdaten (Schlaf, HRV, Body Battery, Stress) & Aktivitäten direkt aus Garmin Connect | **Ja** (für echte Daten) |
| **Google Gemini API Key** | Aktiviert den KI-Coach-Chat und KI-Tagesrückblicke | Optional (Kostenloses Kontingent verfügbar) |
| **Intervals.icu (Athleten-ID & API Key)** | Sendet geplante Trainings direkt in deinen Garmin-Connect-Kalender & auf die Uhr | Optional (Alternativ ist `.FIT`-Export möglich) |

---

## 1. Garmin Personal API Key (`GCDC_...`)

Garmin bietet einen offiziellen, nur-lesenden **Personal API Key** direkt in den Kontoeinstellungen an.

1. Öffne [https://connect.garmin.com](https://connect.garmin.com) im Browser und melde dich mit deinem Garmin-Konto an.
2. Klicke oben rechts auf dein **Profilbild** → **Kontoeinstellungen** (*Account Settings*).
3. Wähle den Punkt **Personal API Key** (bzw. *API-Schlüssel*).
4. Klicke auf **Schlüssel erstellen** (*Create Key*).
5. Akzeptiere die Nutzungsbedingungen und wähle eine **Gültigkeitsdauer** (z. B. 30 Tage bis 1 Jahr).
6. **Wichtig:** Kopiere den generierten Schlüssel (beginnt mit `GCDC_...`) sofort! Er wird aus Sicherheitsgründen nur **einmalig** vollständig angezeigt.

**Hinweise:**
- Der Schlüssel hat **ausschließlich Lesezugriff** auf deine eigenen Daten.
- Wenn der Schlüssel abläuft, erstelle einfach einen neuen und ersetze ihn in den App-Einstellungen.

---

## 2. Google Gemini API Key (für KI-Coach)

1. Öffne [https://aistudio.google.com/apikey](https://aistudio.google.com/apikey) und melde dich mit einem Google-Konto an.
2. Klicke auf **API-Schlüssel erstellen** (*Create API key*).
3. Kopiere den angezeigten Schlüssel (beginnt mit `AIza...`).
4. In GarminPulse kannst du nach dem Eintragen des Keys in den Einstellungen auf **Modelle laden** tippen und das gewünschte Gemini-Modell bequem per Dropdown auswählen.

**Hinweis:** Für den normalen privaten Gebrauch reicht in der Regel das kostenlose Kontingent von Google AI Studio aus.

---

## 3. Intervals.icu (Athleten-ID & API Key – für direkten Uhr-Sync)

Damit geplante Trainings ohne manuelles Kopieren von `.FIT`-Dateien automatisch auf deiner Garmin-Uhr landen, nutzt die App den kostenlosen Sync über Intervals.icu.

1. Erstelle ein Konto unter [https://intervals.icu](https://intervals.icu) (oder melde dich an).
2. Öffne **Einstellungen** (*Settings*).
3. Verknüpfe im Bereich **Garmin Connect** dein Garmin-Konto und aktiviere unbedingt die Option **„Geplante Trainings hochladen“** (*Upload planned workouts*).
4. Scrolle ganz nach unten zum Bereich **Developer Settings**.
5. Notiere dir dort zwei Werte:
   - **Athleten-ID** (Format: `i123456`)
   - **API Key** (Button *API Key anzeigen / erstellen*)

---

## 4. Keys in der App eintragen

1. Öffne GarminPulse.
2. Tippe oben rechts auf das **Zahnrad-Icon** (*Einstellungen*).
3. Trage deine Werte in die entsprechenden Abschnitte ein:
   - **Garmin Connect Personal API Key** → `GCDC_...`
   - **Google Gemini KI-Coach** → API Key & Modell per Dropdown
   - **Intervals.icu Uhr-Sync** → Athleten-ID (`i...`) & API Key
4. Tippe auf **Speichern & Sync**, um die Verbindung zu prüfen und die ersten Daten abzurufen.

---

## Datenschutz & Sicherheit

- Alle API-Keys und Zugangsdaten werden **ausschließlich lokal auf dem Gerät** in Android `SharedPreferences` gespeichert.
- Im Repository sind keine persönlichen API-Keys oder Nutzerdaten enthalten.
- Teile niemals deine eigenen Schlüssel (`GCDC_...`, `AIza...`, Intervals.icu API Key) öffentlich oder in Screenshots.

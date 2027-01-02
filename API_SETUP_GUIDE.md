# API Key Setup Guide – GarminPulse

This guide explains how to obtain and configure your own API credentials for **GarminPulse**.

---

## Overview

| Service | Purpose | Required? |
| :--- | :--- | :--- |
| **Garmin Personal API Key** | Fetches health metrics (sleep, HRV, Body Battery, stress) and activities directly from Garmin Connect | **Yes** (for real data) |
| **Google Gemini API Key** | Enables the AI Coach chat, flexible rescheduling, and daily briefings | Optional (free tier available) |
| **Intervals.icu (Athlete ID & API Key)** | Pushes planned workouts directly to your Garmin Connect calendar, watch, and MyWhoosh | Optional (`.FIT` export is available as an alternative) |

---

## 1. Garmin Personal API Key (`GCDC_...`)

Garmin provides an official, read-only **Personal API Key** directly in your account settings.

1. Open [https://connect.garmin.com](https://connect.garmin.com) in your browser and sign in to your Garmin account.
2. Click your **profile picture** in the top right → **Account Settings**.
3. Select **Personal API Key**.
4. Click **Create Key**.
5. Accept the terms and choose an **expiration period** (e.g., 30 days to 1 year).
6. **Important:** Copy the generated key (starts with `GCDC_...`) immediately — for security reasons, it is only shown in full **once**.

**Notes:**
- The key grants **read-only access** to your own data.
- When the key expires, simply create a new one and replace it in the app settings.

---

## 2. Google Gemini API Key (for AI Coach)

1. Open [https://aistudio.google.com/apikey](https://aistudio.google.com/apikey) and sign in with a Google account.
2. Click **Create API key**.
3. Copy the displayed key (starts with `AIza...`).
4. After entering the key in GarminPulse settings, tap **Load Models** (*Modelle laden*) and choose your preferred Gemini model from the dropdown.

**Note:** For normal personal use, the free tier of Google AI Studio is typically sufficient.

---

## 3. Intervals.icu (Athlete ID & API Key – for Direct Watch Sync)

To send planned workouts directly to your Garmin watch without manually copying `.FIT` files, GarminPulse uses free synchronization via Intervals.icu.

1. Create an account at [https://intervals.icu](https://intervals.icu) (or sign in).
2. Open **Settings**.
3. In the **Garmin Connect** section, connect your Garmin account and make sure to enable **Upload planned workouts**.
4. Scroll to the bottom to **Developer Settings**.
5. Note down two values:
   - **Athlete ID** (format: `i123456`)
   - **API Key** (click *Show / Create API Key*)

---

## 4. Enter Your Keys in the App

1. Open GarminPulse.
2. Tap the **gear icon** in the top right (*Einstellungen*).
3. Enter your credentials in the corresponding sections:
   - **Garmin Connect Personal API Key** → `GCDC_...`
   - **Google Gemini KI-Coach** → API Key & model dropdown
   - **Intervals.icu Uhr-Sync** → Athlete ID (`i...`) & API Key
4. Tap **Speichern & Sync** (Save & Sync) to verify the connection and fetch your initial data.

---

## Privacy & Security

- All API keys and credentials are stored **exclusively locally on your device** in Android `SharedPreferences`.
- This repository contains no personal API keys or user data.
- Never share your personal keys (`GCDC_...`, `AIza...`, Intervals.icu API Key) publicly or in screenshots.

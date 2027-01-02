# GarminPulse Web Server – Raspberry Pi & Cloudflare Tunnel Guide

This folder contains the lightweight companion web server (**FastAPI + SQLite**) and the **web dashboard** styled after GarminPulse (Light/Dark/Auto theme, `NavigationRail`, repeat-loop workout blocks, guided strength timer with audio cues, and cross-week drag & drop).

It runs locally on your **Raspberry Pi** at **`127.0.0.1:8088`**, alongside any existing services.

---

## 1. Run on a Raspberry Pi

### Option A: `systemd` + Python venv (recommended, very lightweight)

```bash
# 1. Copy the web-server directory to /home/pi/garminpulse-web
cd /home/pi/garminpulse-web

# 2. Create a virtual environment and install dependencies
python3 -m venv .venv
.venv/bin/pip install --upgrade pip
.venv/bin/pip install -r requirements.txt

# 3. Create .env and generate a strong sync token
cp .env.example .env
python3 -c "import secrets; print(secrets.token_urlsafe(32))"
# Paste this value as SYNC_TOKEN in .env (optionally also set INTERVALS_* and GEMINI_*)
nano .env

# 4. Enable and start the service
sudo cp garminpulse-web.service /etc/systemd/system/
sudo systemctl daemon-reload
sudo systemctl enable --now garminpulse-web
sudo systemctl status garminpulse-web
```

### Option B: Docker Compose

```bash
cd /home/pi/garminpulse-web
cp .env.example .env
nano .env   # Set SYNC_TOKEN
docker compose up -d --build
```

### Quick Local Health Check

```bash
curl http://127.0.0.1:8088/api/health
# Expected: {"status":"ok","version":"1.0.0"}
```

---

## 2. Cloudflare Tunnel Configuration

### Step A: Add a Public Hostname to Your Existing Tunnel
1. Open the **Cloudflare Zero Trust Dashboard** (`one.dash.cloudflare.com`).
2. Navigate to **Networks → Tunnels**, select your **Raspberry Pi tunnel**, and click **Configure**.
3. Open the **Public Hostname** tab → **Add a public hostname**:
   - **Subdomain:** e.g., `fitness` (creates `https://fitness.<yourdomain>`)
   - **Domain:** your domain
   - **Path:** leave blank
   - **Service Type:** `HTTP`
   - **URL:** `127.0.0.1:8088`
4. Click **Save hostname** — Cloudflare automatically creates the matching DNS `CNAME` record.

*(If you manage your tunnel via `config.yml` on the Pi instead of the dashboard, add the entry below under `ingress:` above the catch-all `- service: http_status:404`:)*
```yaml
  - hostname: fitness.yourdomain.tld
    service: http://127.0.0.1:8088
```
*(then run `sudo systemctl restart cloudflared`.)*

---

### Step B: Verify SSL/TLS
In the standard **Cloudflare Dashboard** (your domain) → **SSL/TLS → Overview**:
- Ensure **Full (strict)** is selected (the tunnel already encrypts traffic end-to-end to the Pi).

---

### Step C: Add a Cache Rule for `/api/*` (Important)
To prevent Cloudflare from caching stale training plan responses:
1. Your domain → **Caching → Cache Rules → Create rule**.
2. Name: `GarminPulse API Bypass`.
3. Matching condition:
   - `Hostname` **equals** `fitness.<yourdomain>`
   - **AND** `URI Path` **starts with** `/api/`
4. Action: **Bypass cache**.
5. Click **Deploy**.

---

### Step D: Cloudflare Access (Zero Trust) – Avoid Locking Out the App
All `/api/*` endpoints are already protected by a strong **`SYNC_TOKEN`** (`X-Sync-Token` header).

- **Option 1 (Simple & recommended for Android + Browser):**
  - Do **not** place a Cloudflare Access login gate on `fitness.<yourdomain>`.
  - Traffic is protected by **HTTPS (Cloudflare)** plus your long random **`SYNC_TOKEN`**. You enter it once in the browser (`localStorage`) and once in the Android app settings.
- **Option 2 (Extra Cloudflare Access login for the Web UI only):**
  - If you still want Cloudflare Access (email OTP / Google login) in front of the Web UI, you **must bypass `/api/*`** so the login screen does not block Android app sync.
  - Under **Zero Trust → Access → Applications**, create a **second, more specific application** for `fitness.<yourdomain>/api/*` with Policy **Action: `Bypass` / Include: `Everyone`** (the API itself remains protected by `SYNC_TOKEN`).

---

## 3. Connect Your Android Phone & Tablet

1. Open GarminPulse → **Settings** (*Einstellungen* / gear icon).
2. Scroll to **Webserver & Tablet-Sync (Raspberry Pi)**.
3. Enter:
   - **Server URL:** `https://fitness.<yourdomain>`
   - **Sync Token:** the same value as `SYNC_TOKEN` in the Pi's `.env` file
4. Tap **Speichern & Syncen** (Save & Sync).
   - On the first sync from your primary phone, tap **"Lokal → Server erzwingen"** (Force Local → Server) to upload your current plan, workouts, and health metrics.
   - Afterwards, your Android phone, tablet, and web dashboard stay in sync automatically.

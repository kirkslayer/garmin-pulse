# GarminPulse Webserver – Raspberry Pi & Cloudflare Anleitung

Dieser Ordner enthält den schlanken Companion-Webserver (**FastAPI + SQLite**) und die **Trainingsplan-Web-App** im Design von GarminPulse (Hell/Dunkel/Auto, NavigationRail, Wiederholungs-Schleifenblöcke, Krafttrainings-Timer mit Audio, Drag & Drop).

Er läuft auf deinem **Raspberry Pi** lokal auf **`127.0.0.1:8088`** – problemlos neben deinem bestehenden ABMRP-Projekt.

---

## 1. Auf dem Raspberry Pi starten

### Option A: Mit `systemd` + Python venv (empfohlen, sehr leichtgewichtig)

```bash
# 1. Projektordner web-server nach /home/pi/garminpulse-web kopieren
cd /home/pi/garminpulse-web

# 2. Virtuelle Umgebung & Pakete installieren
python3 -m venv .venv
.venv/bin/pip install --upgrade pip
.venv/bin/pip install -r requirements.txt

# 3. .env anlegen und starken Sync-Token erzeugen
cp .env.example .env
python3 -c "import secrets; print(secrets.token_urlsafe(32))"
# Diesen Wert als SYNC_TOKEN in .env eintragen (optional auch INTERVALS_ATHLETE_ID & INTERVALS_API_KEY)
nano .env

# 4. Dienst aktivieren & starten
sudo cp garminpulse-web.service /etc/systemd/system/
sudo systemctl daemon-reload
sudo systemctl enable --now garminpulse-web
sudo systemctl status garminpulse-web
```

### Option B: Mit Docker Compose

```bash
cd /home/pi/garminpulse-web
cp .env.example .env
nano .env   # SYNC_TOKEN eintragen
docker compose up -d --build
```

### Kurzer Lokal-Test am Pi

```bash
curl http://127.0.0.1:8088/api/health
# Erwartet: {"status":"ok","version":"1.0.0"}
```

---

## 2. Was bei Cloudflare geändert werden muss

### Schritt A: Public Hostname im bestehenden Cloudflare Tunnel hinzufügen
1. Öffne **Cloudflare Zero Trust Dashboard** (`one.dash.cloudflare.com`).
2. Gehe zu **Networks → Tunnels** und wähle den **Tunnel deines Raspberry Pis** (z. B. den bestehenden ABMRP-Tunnel) → **Configure**.
3. Wechsle zum Tab **Public Hostname** → **Add a public hostname**:
   - **Subdomain:** z. B. `fitness` (ergibt `https://fitness.<deinedomain>`)
   - **Domain:** deine bestehende Domain
   - **Path:** leer lassen
   - **Service Type:** `HTTP`
   - **URL:** `127.0.0.1:8088`
4. **Save hostname** – Cloudflare legt den passenden DNS-`CNAME`-Eintrag auf den Tunnel automatisch an.

*(Falls du den Tunnel per `config.yml` auf dem Pi statt im Dashboard verwaltest, füge unter `ingress:` vor dem Catch-all `- service: http_status:404` ein:)*
```yaml
  - hostname: fitness.deinedomain.tld
    service: http://127.0.0.1:8088
```
*(danach `sudo systemctl restart cloudflared`.)*

---

### Schritt B: SSL/TLS prüfen
Im normalen **Cloudflare Dashboard** (deine Domain) → **SSL/TLS → Overview**:
- Stelle sicher, dass **Full (strict)** aktiviert ist (der Tunnel verschlüsselt die Verbindung ohnehin Ende-zu-Ende bis zum Pi).

---

### Schritt C: Cache Rule für `/api/*` anlegen (wichtig!)
Damit Cloudflare keine veralteten Trainingsplan-Stände zwischenspeichert:
1. Deine Domain → **Caching → Cache Rules → Create rule**.
2. Name: `GarminPulse API Bypass`.
3. Bedingung:
   - `Hostname` **equals** `fitness.<deinedomain>`
   - **AND** `URI Path` **starts with** `/api/`
4. Aktion: **Bypass cache**.
5. **Deploy**.

---

### Schritt D: Cloudflare Access (Zero Trust) – wichtige Falle vermeiden!
Der Server schützt alle `/api/*`-Endpunkte bereits per starkem **`SYNC_TOKEN`** (Header `X-Sync-Token`).

- **Variante 1 (Einfach & empfohlen für Android-App + Browser):**
  - **Keine** Cloudflare-Access-Login-Seite auf `fitness.<deinedomain>` legen.
  - Der Zugriff ist durch **HTTPS (Cloudflare)** + deinen langen, zufälligen **`SYNC_TOKEN`** geschützt. Im Browser gibst du ihn einmalig ein (`localStorage`), in der Android-App ebenfalls einmalig in den Einstellungen.
- **Variante 2 (Zusätzliches Cloudflare Access Login nur für die Web-UI):**
  - Wenn du die Weboberfläche trotzdem per Cloudflare Access (E-Mail-OTP / Google Login) absichern willst, **musst** du für die Android-App den Pfad **`/api/*` ausnehmen** — sonst blockiert die Cloudflare-Login-Seite die Synchronisation deiner Android-App!
  - Dafür in **Zero Trust → Access → Applications** eine **zweite, spezifischere App** für `fitness.<deinedomain>/api/*` mit Policy **Action: `Bypass` / Include: `Everyone`** anlegen (die API selbst bleibt weiterhin durch deinen `SYNC_TOKEN` gesichert).

---

## 3. Android-App (Pixel & Tablet) verbinden

1. Öffne GarminPulse → **Einstellungen** (Zahnrad / *Setup* links am Tablet).
2. Scrolle zu **Webserver & Tablet-Sync (Raspberry Pi)**.
3. Trage ein:
   - **Server-URL:** `https://fitness.<deinedomain>`
   - **Sync-Token:** derselbe Wert wie `SYNC_TOKEN` in der `.env` auf dem Pi
4. Tippe auf **Speichern & Syncen**.
   - Beim ersten Sync kannst du am Hauptgerät (Pixel) **„Lokal → Server erzwingen“** tippen, um deinen aktuellen Plan, Workouts und Gesundheitswerte direkt hochzuladen.
   - Danach gleichen sich Pixel, Tablet und Web-App automatisch ab.

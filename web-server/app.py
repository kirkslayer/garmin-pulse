"""GarminPulse companion sync server & Training Plan Web App."""

from __future__ import annotations

import base64
import hmac
import os
from pathlib import Path
from typing import Any

import httpx
from fastapi import Depends, FastAPI, Header, HTTPException, Request
from fastapi.responses import FileResponse, JSONResponse
from fastapi.staticfiles import StaticFiles
from pydantic import BaseModel

from storage import SyncStorage

BASE_DIR = Path(__file__).resolve().parent
STATIC_DIR = BASE_DIR / "static"


def _load_dotenv_if_present() -> None:
    env_file = BASE_DIR / ".env"
    if not env_file.exists():
        return
    for raw in env_file.read_text(encoding="utf-8").splitlines():
        line = raw.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        k, v = line.split("=", 1)
        os.environ.setdefault(k.strip(), v.strip().strip('"').strip("'"))


_load_dotenv_if_present()

SYNC_TOKEN = os.environ.get("SYNC_TOKEN", "").strip()
DB_PATH = os.environ.get("DB_PATH", str(BASE_DIR / "data" / "garminpulse_sync.db"))
INTERVALS_ATHLETE_ID = os.environ.get("INTERVALS_ATHLETE_ID", "").strip()
INTERVALS_API_KEY = os.environ.get("INTERVALS_API_KEY", "").strip()
GEMINI_API_KEY = os.environ.get("GEMINI_API_KEY", "").strip()
GEMINI_MODEL = os.environ.get("GEMINI_MODEL", "gemini-3.5-flash-lite").strip() or "gemini-3.5-flash-lite"

storage = SyncStorage(DB_PATH)
app = FastAPI(title="GarminPulse Sync & Web Planer", version="1.0.0")


@app.middleware("http")
async def no_cache_api_middleware(request: Request, call_next):
    response = await call_next(request)
    if request.url.path.startswith("/api/"):
        response.headers["Cache-Control"] = "no-store, no-cache, must-revalidate"
        response.headers["Pragma"] = "no-cache"
    return response


def require_token(
    authorization: str | None = Header(default=None),
    x_sync_token: str | None = Header(default=None, alias="X-Sync-Token"),
) -> None:
    if not SYNC_TOKEN:
        return
    candidate = ""
    if x_sync_token:
        candidate = x_sync_token.strip()
    elif authorization and authorization.lower().startswith("bearer "):
        candidate = authorization[7:].strip()
    if not candidate or not hmac.compare_digest(candidate, SYNC_TOKEN):
        raise HTTPException(status_code=401, detail="Ungültiger oder fehlender Sync-Token.")


def _enrich_state(state: dict[str, Any]) -> dict[str, Any]:
    out = dict(state)
    out["intervalsConfigured"] = bool(INTERVALS_ATHLETE_ID and INTERVALS_API_KEY)
    out["geminiConfigured"] = bool(GEMINI_API_KEY)
    out["authRequired"] = bool(SYNC_TOKEN)
    return out


class CreateWorkoutBody(BaseModel):
    date: str
    template: str
    durationMinutes: int | None = None


class MoveWorkoutBody(BaseModel):
    targetDate: str


class CyclingSettingsBody(BaseModel):
    cyclingGuidanceMode: str = "HEART_RATE"
    cyclingFtpWatts: int = 220


class CoachChatBody(BaseModel):
    message: str
    history: list[dict[str, str]] = []


@app.get("/api/health")
def health_check() -> dict[str, str]:
    return {"status": "ok", "version": "1.1.0"}


@app.get("/api/state", dependencies=[Depends(require_token)])
def get_state() -> dict[str, Any]:
    return _enrich_state(storage.get_state())


@app.put("/api/state", dependencies=[Depends(require_token)])
def put_state(payload: dict[str, Any]) -> dict[str, Any]:
    updated_by = str(payload.get("updatedBy") or "android")
    saved = storage.save_state(payload, updated_by=updated_by)
    return _enrich_state(saved)


@app.put("/api/telemetry", dependencies=[Depends(require_token)])
def put_telemetry(payload: dict[str, Any]) -> dict[str, str]:
    storage.save_telemetry(payload)
    return {"status": "ok"}


def _build_coach_system_prompt(state: dict[str, Any]) -> str:
    h = state.get("healthSnapshot") or {}
    hist = (state.get("healthHistory") or [])[:7]
    acts = (state.get("recentActivities") or [])[:8]
    plan = state.get("activeTrainingPlan")
    upcoming = [w for w in (state.get("plannedWorkouts") or []) if not w.get("isCompleted")][:7]

    lines = [
        "Du bist ein erfahrener, direkter und motivierender Lauf-, Radsport- und Krafttraining-Coach auf Deutsch (duzt den Athleten).",
        "Antworte präzise, praxisnah und wissenschaftlich fundiert mit konkreten Bezug zu den aktuellen Garmin-Daten des Athleten.",
        "Keine Floskeln wie 'Als KI-Assistent...'. Formatiere übersichtlich mit **Fettdruck** und kurzen Aufzählungen.",
        "GELÄNDE-, HÖHENMETER- & WETTER-REGEL: Bewerte Lauf-Pace bei relevanten Höhenmetern (>15 hm/km) oder echtem Open-Meteo-Wetter (<3 °C, >22 °C, Wind >25 km/h) IMMER anhand von **GAP (steigungsbereinigter Pace) + Herzfrequenz + Höhenmeter + Open-Meteo-Außentemperatur** – werte eine langsamere Roh-Pace bergauf oder bei Kälte/Hitze/Wind NIEMALS als Tempo-Defizit.",
    ]
    if h:
        lines.append("\n### Aktueller Garmin-Status (" + str(h.get("date") or "heute") + ")")
        lines.append(
            f"- Readiness: {h.get('trainingReadinessScore', 0)}/100 | Schlaf: {h.get('sleepScore', 0)}/100 ({h.get('sleepDurationMinutes', 0)} Min.)"
        )
        lines.append(
            f"- HRV: Nacht {h.get('hrvNightlyAvg', 0)} ms, 7T-Ø {h.get('hrvWeeklyAvg', 0)} ms ({h.get('hrvStatus', '')}, Korridor {h.get('hrvBaselineBalancedLow', 0)}–{h.get('hrvBaselineBalancedUpper', 0)} ms)"
        )
        lines.append(
            f"- Ruhepuls: {h.get('restingHeartRate', 0)} bpm | Max-HF: {h.get('maxHeartRateConfigured') or h.get('maxHrConfigured', 187)} bpm | HF-Zonen-Untergrenzen: {h.get('hrZoneFloors', [])}"
        )
        lines.append(
            f"- Body Battery: {h.get('bodyBatteryCurrent', 0)}/100 (+{h.get('bodyBatteryCharged', 0)}/-{h.get('bodyBatteryDrained', 0)}) | Stress Ø: {h.get('stressAvg', 0)}/100"
        )
        lines.append(
            f"- Akutlast: {h.get('acuteLoad', 0)} | Chronische Last: {h.get('chronicLoad', 0)} | VO2Max: {h.get('vo2MaxRunning', 0)} | LTHR: {h.get('lactateThresholdHr', 0)} bpm | LT-Pace: {h.get('lactateThresholdPaceSecKm', 0)} s/km"
        )
    if hist:
        rhr_vals = [x.get("restingHeartRate") for x in hist if x.get("restingHeartRate")]
        hrv_vals = [x.get("hrvNightlyAvg") for x in hist if x.get("hrvNightlyAvg")]
        slp_vals = [x.get("sleepScore") for x in hist if x.get("sleepScore")]
        lines.append(
            f"- 7-Tage-Ø: RHR {round(sum(rhr_vals)/len(rhr_vals),1) if rhr_vals else '-'} bpm, HRV {round(sum(hrv_vals)/len(hrv_vals),1) if hrv_vals else '-'} ms, Schlafscore {round(sum(slp_vals)/len(slp_vals),1) if slp_vals else '-'}"
        )
    if acts:
        lines.append("\n### Letzte Aktivitäten (inkl. Höhenmeter & GAP)")
        for a in acts:
            sport = str(a.get("sportType") or "").upper()
            is_cyc = "CYCL" in sport or "BIKE" in sport
            is_str = "STRENGTH" in sport
            dist_m = float(a.get("distanceMeters") or 0)
            km = round(dist_m / 1000.0, 1)
            mins = max(1, round((a.get("durationSeconds") or 0) / 60))
            parts = [f"{mins} Min."]
            if dist_m >= 100:
                parts.append(f"{km} km")
            up_hm = int(a.get("elevationGainMeters") or 0)
            dn_hm = int(a.get("elevationLossMeters") or 0)
            if up_hm > 0 or dn_hm > 0:
                hm_s = f"+{up_hm} hm" + (f"/−{dn_hm} hm" if dn_hm > 0 else "")
                if dist_m >= 1000 and up_hm >= 15:
                    hm_s += f" (~{int(up_hm / (dist_m / 1000.0))} hm/km)"
                parts.append(hm_s)
            if not is_str:
                if is_cyc and (a.get("avgSpeedKmh") or 0) > 0:
                    parts.append(f"Ø {round(float(a['avgSpeedKmh']), 1)} km/h")
                elif (a.get("avgPaceSecPerKm") or 0) > 0:
                    p_sec = int(a["avgPaceSecPerKm"])
                    pace_s = f"Pace {p_sec // 60}:{p_sec % 60:02d} /km"
                    if up_hm >= 20 and dist_m >= 1000:
                        grade = min(0.08, max(0.0, up_hm / dist_m))
                        gap_sec = max(180, min(720, int(p_sec / (1.0 + grade * 3.3))))
                        pace_s += f" (GAP {gap_sec // 60}:{gap_sec % 60:02d} /km)"
                    parts.append(pace_s)
            avg_hr = int(a.get("avgHeartRate") or 0)
            max_hr = int(a.get("maxHeartRate") or 0)
            if avg_hr > 0:
                parts.append(f"HF Ø {avg_hr}" + (f"/Max {max_hr}" if max_hr > 0 else "") + " bpm")
            if a.get("weatherTempC") is not None:
                wt = float(a["weatherTempC"])
                wa = a.get("weatherApparentTempC")
                w_parts = [f"{wt:.1f} °C"]
                if wa is not None and abs(float(wa) - wt) >= 1.0:
                    w_parts[0] += f" (gefühlt {float(wa):.1f} °C)"
                if (a.get("weatherWindKmh") or 0) >= 1:
                    w_parts.append(f"Wind {round(float(a['weatherWindKmh']))} km/h")
                if (a.get("weatherPrecipitationMm") or 0) >= 0.2:
                    w_parts.append(f"Niederschlag {float(a['weatherPrecipitationMm']):.1f} mm")
                w_code_map = {0: "Klar", 1: "Meist klar", 2: "Leicht bewölkt", 3: "Bedeckt", 45: "Nebel", 48: "Nebel", 51: "Nieselregen", 53: "Nieselregen", 55: "Nieselregen", 61: "Leichter Regen", 63: "Regen", 65: "Starker Regen", 71: "Leichter Schnee", 73: "Schnee", 75: "Starker Schnee", 80: "Regenschauer", 81: "Regenschauer", 82: "Regenschauer", 85: "Schneeschauer", 86: "Schneeschauer", 95: "Gewitter"}
                wc_lbl = w_code_map.get(a.get("weatherCode"))
                if wc_lbl:
                    w_parts.append(wc_lbl)
                parts.append("Wetter (Open-Meteo): " + " · ".join(w_parts))
            avg_w = int(a.get("avgPowerWatts") or 0)
            if avg_w > 0:
                np_w = int(a.get("normPowerWatts") or 0)
                parts.append(f"{avg_w} W" + (f" (NP {np_w} W)" if np_w > 0 else ""))
            cad = int(a.get("avgCadence") or 0)
            if cad > 0:
                parts.append(f"{cad} {'rpm' if is_cyc else 'spm'}")
            te_a = float(a.get("aerobicTrainingEffect") or 0)
            te_an = float(a.get("anaerobicTrainingEffect") or 0)
            te_s = f"TE aerob {te_a:.1f}" + (f", anaerob {te_an:.1f}" if te_an >= 0.5 else "")
            parts.append(f"Load {a.get('trainingLoad', 0)}, {te_s}")
            lines.append(f"- {a.get('date')}: {a.get('name')} [{a.get('sportType')}] – " + ", ".join(parts))
        rd_runs = sorted(
            [a for a in (state.get("recentActivities") or []) if "RUN" in str(a.get("sportType") or "").upper() and ((a.get("avgCadence") or 0) > 0 or (a.get("avgGroundContactTimeMs") or 0) > 0 or (a.get("avgVerticalRatioPct") or 0) > 0)],
            key=lambda x: str(x.get("date") or ""),
        )
        if len(rd_runs) >= 3:
            recent_n = max(1, min(5, len(rd_runs) // 2))
            rec_r = rd_runs[-recent_n:]
            ear_r = rd_runs[:-recent_n]
            rd_parts = []
            for lbl, key, unit, dec, scale in [
                ("Kadenz", "avgCadence", "spm", 0, 1.0),
                ("BKZ", "avgGroundContactTimeMs", "ms", 0, 1.0),
                ("Balance", "avgGroundContactBalanceLeft", "% L", 1, 1.0),
                ("Vert. Verhältnis", "avgVerticalRatioPct", "%", 1, 1.0),
                ("Vert. Bewegung", "avgVerticalOscillationCm", "cm", 1, 1.0),
                ("Schrittlänge", "avgStrideLengthCm", "m", 2, 0.01),
            ]:
                rv = [float(x[key]) * scale for x in rec_r if (x.get(key) or 0) > 0]
                ev = [float(x[key]) * scale for x in ear_r if (x.get(key) or 0) > 0]
                if rv:
                    s_cur = f"{lbl}: {sum(rv)/len(rv):.{dec}f} {unit}"
                    if ev:
                        s_cur += f" (davor Ø {sum(ev)/len(ev):.{dec}f} {unit})"
                    rd_parts.append(s_cur)
            if rd_parts:
                lines.append(f"\n### Laufdynamik-Trend (Laufökonomie – letzte {recent_n} Läufe vs. davor aus {len(rd_runs)} Läufen)")
                lines.extend(f"- {p}" for p in rd_parts)
    if plan:
        lines.append(f"\n### Aktiver Trainingsplan: {plan.get('title', 'Plan')} ({plan.get('goalDistance', '')}, {plan.get('totalWeeks', '')} Wochen)")
    if upcoming:
        lines.append("\n### Nächste geplante Einheiten")
        for item in upcoming:
            w = item.get("workout") or {}
            lines.append(
                f"- {item.get('scheduledDate')}: {w.get('title')} ({w.get('sportType')}, {w.get('estimatedDurationMinutes')} Min., Load {w.get('estimatedTrainingLoad')})"
            )
    return "\n".join(lines)


@app.post("/api/coach/chat", dependencies=[Depends(require_token)])
async def coach_chat(body: CoachChatBody) -> dict[str, Any]:
    if not GEMINI_API_KEY:
        raise HTTPException(
            status_code=400,
            detail="KI-Chat ist am Pi-Server noch nicht aktiviert. Trage GEMINI_API_KEY in /home/pi/garminpulse-web/.env ein und starte garminpulse-web neu.",
        )
    msg = body.message.strip()
    if not msg:
        raise HTTPException(status_code=400, detail="Leere Nachricht.")

    state = storage.get_state()
    sys_prompt = _build_coach_system_prompt(state)

    contents: list[dict[str, Any]] = []
    for h in body.history[-12:]:
        role = "model" if h.get("role") == "model" else "user"
        text = str(h.get("text") or "").strip()
        if text:
            contents.append({"role": role, "parts": [{"text": text}]})
    contents.append({"role": "user", "parts": [{"text": msg}]})

    payload = {
        "system_instruction": {"parts": [{"text": sys_prompt}]},
        "contents": contents,
        "generationConfig": {"temperature": 0.65, "maxOutputTokens": 1200},
    }
    url = f"https://generativelanguage.googleapis.com/v1beta/models/{GEMINI_MODEL}:generateContent?key={GEMINI_API_KEY}"
    async with httpx.AsyncClient(timeout=30.0) as client:
        resp = await client.post(url, json=payload)
    if resp.status_code not in range(200, 300):
        raise HTTPException(status_code=502, detail=f"Gemini API HTTP {resp.status_code}: {resp.text[:300]}")
    data = resp.json()
    try:
        reply = data["candidates"][0]["content"]["parts"][0]["text"]
    except (KeyError, IndexError, TypeError) as exc:
        raise HTTPException(status_code=502, detail="Unerwartete Antwort der Gemini API.") from exc
    return {"reply": reply, "model": GEMINI_MODEL}


@app.post("/api/workouts", dependencies=[Depends(require_token)])
def create_workout(body: CreateWorkoutBody) -> dict[str, Any]:
    saved = storage.add_manual_workout(body.date, body.template, body.durationMinutes)
    return _enrich_state(saved)


@app.post("/api/workouts/{workout_id}/move", dependencies=[Depends(require_token)])
def move_workout(workout_id: str, body: MoveWorkoutBody) -> dict[str, Any]:
    try:
        saved = storage.move_or_swap_workout(workout_id, body.targetDate)
    except KeyError as exc:
        raise HTTPException(status_code=404, detail=str(exc)) from exc
    return _enrich_state(saved)


@app.post("/api/workouts/{workout_id}/toggle-complete", dependencies=[Depends(require_token)])
def toggle_complete(workout_id: str) -> dict[str, Any]:
    try:
        saved = storage.toggle_workout_completed(workout_id)
    except KeyError as exc:
        raise HTTPException(status_code=404, detail=str(exc)) from exc
    return _enrich_state(saved)


@app.delete("/api/workouts/{workout_id}", dependencies=[Depends(require_token)])
def delete_workout(workout_id: str) -> dict[str, Any]:
    try:
        saved = storage.delete_workout(workout_id)
    except KeyError as exc:
        raise HTTPException(status_code=404, detail=str(exc)) from exc
    return _enrich_state(saved)


@app.put("/api/settings/cycling", dependencies=[Depends(require_token)])
def update_cycling_settings(body: CyclingSettingsBody) -> dict[str, Any]:
    saved = storage.update_cycling_settings(body.cyclingGuidanceMode, body.cyclingFtpWatts)
    return _enrich_state(saved)


def _power_zone_range(zone: int, ftp: int) -> tuple[int, int]:
    f = max(100, min(500, ftp))
    m = {1: (0.45, 0.55), 2: (0.56, 0.75), 3: (0.76, 0.90), 4: (0.91, 1.05)}.get(zone, (1.06, 1.20))
    return round(f * m[0]), round(f * m[1])


def _cycling_ftp_target_dsl(step: dict[str, Any]) -> str:
    phase = (step.get("phase") or "MAIN").upper()
    if phase == "WARMUP":
        return "ramp 50-65%"
    if phase == "COOLDOWN":
        return "ramp 60-45%"
    if phase == "RECOVERY":
        return "55%"
    haystack = f"{step.get('title') or ''} {step.get('notes') or ''}".lower()
    if "sweet" in haystack:
        return "88%"
    z = max(1, min(5, int(step.get("targetHrZone") or 2)))
    return {1: "55%", 2: "68%", 3: "82%", 4: "96%", 5: "112%"}[z]


def _extract_cadence_dsl(step: dict[str, Any]) -> str:
    import re
    text = f"{step.get('targetPaceOrPower') or ''} {step.get('notes') or ''}"
    m = re.search(r"(\d{2,3})\s*(?:[-–]\s*(\d{2,3}))?\s*rpm", text, flags=re.IGNORECASE)
    if not m:
        return ""
    lo = int(m.group(1))
    if not (50 <= lo <= 130):
        return ""
    if m.group(2):
        hi = int(m.group(2))
        if 50 <= hi <= 130 and hi != lo:
            return f" {min(lo, hi)}-{max(lo, hi)}rpm"
    return f" {lo}rpm"


def _clean_cycling_header(step: dict[str, Any]) -> str:
    import re
    phase = (step.get("phase") or "MAIN").upper()
    if phase == "WARMUP":
        return "Warmup"
    if phase == "COOLDOWN":
        return "Cooldown"
    if phase == "RECOVERY":
        return "Erholung"
    cleaned = re.sub(r"\s*\d+\s*/\s*\d+", "", str(step.get("title") or ""))
    cleaned = re.sub(r"\d+", "", cleaned)
    cleaned = re.sub(r"\s{2,}", " ", cleaned).strip()
    return cleaned or "Intervall"


def _build_intervals_dsl(workout: dict[str, Any], cycling_mode: str, ftp: int) -> str:
    lines: list[str] = []
    reasoning = (workout.get("coachReasoning") or "").strip()
    if reasoning:
        lines.append(reasoning)
        lines.append("")

    sport = (workout.get("sportType") or "RUNNING").upper()
    is_strength = "STRENGTH" in sport
    is_cycling = any(k in sport for k in ("CYCL", "BIKE", "RIDE"))

    for step in workout.get("steps") or []:
        sec = int(step.get("durationSeconds") or 0)
        if sec >= 60 and sec % 60 == 0:
            dur = f"{sec // 60}m"
        elif sec >= 60:
            dur = f"{sec // 60}m {sec % 60}s"
        else:
            dur = f"{sec}s"

        if is_cycling and cycling_mode == "POWER":
            lines.append(_clean_cycling_header(step))
            lines.append(f"- {dur} {_cycling_ftp_target_dsl(step)}{_extract_cadence_dsl(step)}")
            lines.append("")
            continue

        phase = (step.get("phase") or "MAIN").upper()
        header = {"WARMUP": "Warmup", "COOLDOWN": "Cooldown", "INTERVAL": "Intervall", "RECOVERY": "Erholung / Trab"}.get(phase, step.get("title") or "Schritt")
        lines.append(header)
        notes = (step.get("notes") or "").strip()
        title = (step.get("title") or "").strip()
        target_text = (step.get("targetPaceOrPower") or "").strip()

        if is_strength:
            rep = f" ({target_text})" if target_text else ""
            note_s = f" - {notes}" if notes else ""
            lines.append(f"- {dur} {title}{rep}{note_s}")
            lines.append("")
            continue

        z = int(step.get("targetHrZone") or 2)
        lo = int(step.get("targetHrBpmMin") or 120)
        hi = int(step.get("targetHrBpmMax") or 150)
        target = f"Z{z} HR {lo}-{hi}bpm"

        if step.get("waitForLapPress"):
            prefix = title.replace("-", " ").strip()
            lines.append(f"- {prefix} {dur} {target} press lap")
        else:
            note_s = f" - {notes}" if notes else ""
            lines.append(f"- {dur} {target}{note_s}")
        lines.append("")

    return "\n".join(lines).strip()


@app.post("/api/workouts/{workout_id}/push-intervals", dependencies=[Depends(require_token)])
async def push_intervals(workout_id: str) -> dict[str, Any]:
    if not INTERVALS_ATHLETE_ID or not INTERVALS_API_KEY:
        raise HTTPException(
            status_code=400,
            detail="Intervals.icu ist am Server nicht konfiguriert (INTERVALS_ATHLETE_ID / INTERVALS_API_KEY in .env).",
        )
    state = storage.get_state()
    planned = next((w for w in state["plannedWorkouts"] if w["id"] == workout_id), None)
    if planned is None:
        raise HTTPException(status_code=404, detail=f"Workout {workout_id} nicht gefunden")
    wk = planned["workout"]
    sport = (wk.get("sportType") or "RUNNING").upper()
    i_type = "Ride" if any(k in sport for k in ("CYCL", "BIKE", "RIDE")) else ("WeightTraining" if "STRENGTH" in sport else "Run")
    dsl = _build_intervals_dsl(wk, state["cyclingGuidanceMode"], state["cyclingFtpWatts"])
    body = {
        "category": "WORKOUT",
        "start_date_local": f"{planned['scheduledDate']}T08:00:00",
        "type": i_type,
        "name": wk.get("title") or "Training",
        "description": dsl,
        "moving_time": sum(int(s.get("durationSeconds") or 0) for s in wk.get("steps") or []),
    }
    auth = base64.b64encode(f"API_KEY:{INTERVALS_API_KEY}".encode("utf-8")).decode("ascii")
    async with httpx.AsyncClient(timeout=15.0) as client:
        resp = await client.post(
            f"https://intervals.icu/api/v1/athlete/{INTERVALS_ATHLETE_ID}/events",
            json=body,
            headers={"Authorization": f"Basic {auth}", "Accept": "application/json"},
        )
    if resp.status_code not in range(200, 300):
        raise HTTPException(status_code=502, detail=f"Intervals.icu HTTP {resp.status_code}: {resp.text[:300]}")
    saved = storage.mark_workout_synced(workout_id)
    is_cycling_power = any(k in sport for k in ("CYCL", "BIKE", "RIDE")) and state["cyclingGuidanceMode"] == "POWER"
    msg = (
        f"Workout „{wk.get('title')}“ an Intervals.icu gesendet! Garmin Connect & MyWhoosh synchronisieren es automatisch."
        if is_cycling_power
        else f"Workout „{wk.get('title')}“ an Intervals.icu gesendet!"
    )
    return {
        "message": msg,
        "state": _enrich_state(saved),
    }


if STATIC_DIR.exists():
    app.mount("/static", StaticFiles(directory=STATIC_DIR), name="static")


@app.get("/")
def serve_index():
    index_file = STATIC_DIR / "index.html"
    if not index_file.exists():
        return JSONResponse({"status": "ok", "message": "Static frontend not found"}, status_code=200)
    return FileResponse(index_file)

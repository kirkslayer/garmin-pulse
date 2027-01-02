"""Lightweight SQLite persistence & workout builder for GarminPulse Web/Sync server."""

from __future__ import annotations

import json
import sqlite3
import time
import uuid
from datetime import datetime, date
from pathlib import Path
from typing import Any


def _now_ms() -> int:
    return int(time.time() * 1000)


def _now_str() -> str:
    return datetime.now().strftime("%Y-%m-%d %H:%M")


def _hr_range(zone: int, floors: list[int] | None = None, max_hr: int = 187, offset: int = 0) -> tuple[int, int]:
    f = floors if floors and len(floors) >= 5 else [111, 133, 151, 159, 163]
    mx = max_hr if max_hr > 100 else 187
    z = max(1, min(5, zone))
    if z == 1:
        lo, hi = f[0], max(f[0], f[1] - 1)
    elif z == 2:
        lo, hi = f[1], max(f[1], f[2] - 1)
    elif z == 3:
        lo, hi = f[2], max(f[2], f[3] - 1)
    elif z == 4:
        lo, hi = f[3], max(f[3], f[4] - 1)
    else:
        lo, hi = f[4], mx
    return max(85, lo - offset), max(95, hi - offset)


def _build_strength_steps(
    template: str,
    rounds: int,
    floors: list[int] | None = None,
    max_hr: int = 187,
) -> list[dict[str, Any]]:
    safe_rounds = max(2, min(4, rounds))
    z1_min, z1_max = _hr_range(1, floors, max_hr)
    z2_min, z2_max = _hr_range(2, floors, max_hr)

    if template == "STRENGTH_LEGS":
        warm = ("Gelenk-Warmup & Glutes", 240, "Körpergewicht", "Fußgelenk-Kreisen (10×/Seite), Beinpendel (10×/Seite), 10 leichte Kniebeugen und 10× Beckenheben.")
        exercises = [
            ("Split Squats", 100, "10 Wdh./Bein", "Aufrechter Oberkörper, Tempo 3s tief / 1s hoch. Vorderes Knie stabil über dem Mittelfuß führen, Druck über die vordere Ferse."),
            ("Single-Leg RDL", 100, "8–10 Wdh./Bein", "Standbein leicht gebeugt, Hüfte wie ein Scharnier nach hinten kippen, Rücken lang & gerade (optional mit Wandkontakt für Balance)."),
            ("Einbeiniges Wadenheben", 80, "12–15 Wdh./Bein", "Vorfuß auf Stufe/Kante, Ferse kontrolliert 3 Sek. absenken (exzentrisch für Achillessehne), kraftvoll hochdrücken."),
            ("Clamshells (Hüftabduktion)", 80, "15 Wdh./Seite", "Seitenlage, Knie 45° gebeugt, Fersen bleiben zusammen. Oberes Knie ohne Beckenrotation öffnen, 1 Sek. halten (optional mit Miniband)."),
        ]
        pause = ("Rundenpause", 60, "60s Pause", "Beine kurz ausschütteln, Puls beruhigen, Fokus auf saubere Technik.")
        cool = ("Waden- & Hüftdehnung", 240, "30–45s / Seite", "Waden an der Wand (gestrecktes & gebeugtes Knie), Oberschenkelvorderseite und Gesäß sanft ohne Wippen dehnen.")
        main_zone = 2
    elif template == "STRENGTH_MOBILITY":
        warm = ("Atem- & Wirbelsäulen-Reset", 180, "Locker atmen", "6 ruhige Atemzüge in Rückenlage (4s ein, 6s aus), sanftes Kniependeln links/rechts und Schulterkreisen.")
        exercises = [
            ("90/90 Hüft-Wechsel", 90, "8 Wdh./Seite", "Aufrecht sitzen, beide Knie im 90°-Winkel. Knie langsam von links nach rechts wechseln (Hände bei Bedarf hinten abstützen), Hüfte kontrolliert öffnen."),
            ("Ausfallschritt-Rotation", 90, "6 Wdh./Seite", "Tiefer Ausfallschritt, innere Hand neben dem Fuß absetzen, Ellbogen Richtung Boden führen und Brustkorb weit zur Decke aufdrehen."),
            ("Copenhagen Plank", 75, "20–30s / Seite", "Seitenlage am Unterarm, oberes Knie/Unterschenkel auf Bank/Sofa, Becken gerade heben. Kräftigt Adduktoren & Leiste (leichter am Knie)."),
            ("Einbeinstand & Fußkontrolle", 90, "40s / Seite", "Barfuß auf festem Boden, Großzehen-, Kleinzehenballen & Ferse verankern. Spielbein langsam heben (optional kurz Augen schließen)."),
        ]
        pause = ("Lockerungspause", 45, "45s Pause", "Hüfte und Schultern locker kreisen, ruhig durchatmen.")
        cool = ("Entspannung & Nachspüren", 180, "45s / Position", "Sanfte Rückseiten-Dehnung im Liegen (mit Band/Handtuch) und 1 Min. ruhige Bauchatmung.")
        main_zone = 1
    else:
        warm = ("Mobilisation & Rumpf-Aktivierung", 240, "Körpergewicht", "Beckenkippung im Stand (10×), Katze-Kuh im Atemrhythmus (8×), BWS-Rotation in Seitenlage (6×/Seite).")
        exercises = [
            ("Deadbug (langsam)", 90, "10 Wdh./Seite", "Rückenlage, Knie 90° über Hüfte. LWS sanft in die Matte drücken, gegengleich Arm & Bein strecken und ausatmen – kein Hohlkreuz zulassen."),
            ("Bird-Dog (2s Halten)", 90, "10 Wdh./Seite", "Vierfüßlerstand, Blick zur Matte. Gegenarm und -bein waagerecht strecken, Becken parallel halten, 2 Sek. oben stabilisieren."),
            ("Glute Bridge", 75, "12–15 Wdh.", "Fersen nah am Gesäß, Becken über Gesäßmuskulatur hochdrücken (2 Sek. halten), langsam abrollen. Kein Überstrecken im unteren Rücken."),
            ("Seitstütz (Side Plank)", 90, "30–40s / Seite", "Ellbogen unter Schulter, Körper gerade (Knie angewinkelt als leichtere Option). Becken aktiv hochhalten und ruhig weiteratmen."),
        ]
        pause = ("Rundenpause", 60, "60s Pause", "Kurz lockern, tief durch die Nase ein- und langsam ausatmen.")
        cool = ("Auslockern & Hüft-Stretch", 240, "30–45s / Seite", "Kniender Hüftbeuger-Stretch, Gesäßdehnung in Rückenlage (Figure-4) und ruhiges Ausatmen in der Kindhaltung.")
        main_zone = 2

    m_lo, m_hi = (z1_min, z1_max) if main_zone == 1 else (z2_min, z2_max)
    steps: list[dict[str, Any]] = []
    order = 1

    def add(phase: str, title: str, dur: int, zone: int, lo: int, hi: int, target: str, notes: str) -> None:
        nonlocal order
        steps.append({
            "stepOrder": order,
            "phase": phase,
            "title": title,
            "durationSeconds": dur,
            "targetHrZone": zone,
            "targetHrBpmMin": lo,
            "targetHrBpmMax": hi,
            "targetPaceOrPower": target,
            "notes": notes,
            "waitForLapPress": False,
        })
        order += 1

    add("WARMUP", warm[0], warm[1], 1, z1_min, z1_max, warm[2], warm[3])
    for r in range(safe_rounds):
        for ex_title, ex_dur, ex_presc, ex_notes in exercises:
            add("MAIN", ex_title, ex_dur, main_zone, m_lo, m_hi, ex_presc, ex_notes)
        if r < safe_rounds - 1:
            add("RECOVERY", pause[0], pause[1], 1, z1_min, z1_max, pause[2], pause[3])
    add("COOLDOWN", cool[0], cool[1], 1, z1_min, z1_max, cool[2], cool[3])
    return steps


def build_manual_workout(
    target_date: str,
    template: str,
    duration_minutes: int | None = None,
    floors: list[int] | None = None,
    max_hr: int = 187,
    ftp_watts: int = 220,
) -> dict[str, Any]:
    """Builds a PlannedWorkout dict matching GarminPulse's Kotlin kotlinx.serialization schema."""
    safe_date = target_date or date.today().isoformat()
    wid = f"web-{uuid.uuid4().hex[:8]}"
    now_str = _now_str()

    if template.startswith("STRENGTH_"):
        if duration_minutes is not None:
            safe_dur = max(10, min(300, duration_minutes))
            if safe_dur <= 22:
                rounds = 2
            elif safe_dur >= 38:
                rounds = 4
            else:
                rounds = 3
        else:
            rounds = 2 if template == "STRENGTH_MOBILITY" else 3
        meta = {
            "STRENGTH_CORE": ("Core & LWS-Stabilität", "Kraft · Core", 30, "Kräftigt die tiefe Rumpfmuskulatur, stabilisiert Becken und Lendenwirbelsäule."),
            "STRENGTH_LEGS": ("Einbein-Kraft", "Kraft · Beine", 36, "Einbeinige Kraft- und Sehnenroutine für Vortrieb und Verletzungsprophylaxe."),
            "STRENGTH_MOBILITY": ("Hüft-Mobility", "Mobility & Stabi", 20, "Löst feste Hüftbeuger, verbessert die BWS-Rotation und aktiviert Adduktoren & Fußkontrolle."),
        }.get(template, ("Core & LWS-Stabilität", "Kraft · Core", 30, "Strukturierte Krafteinheit."))
        steps = _build_strength_steps(template, rounds=rounds, floors=floors, max_hr=max_hr)
        actual_min = max(10, sum(s["durationSeconds"] for s in steps) // 60)
        return {
            "id": f"planned-{wid}",
            "scheduledDate": safe_date,
            "isCompleted": False,
            "planId": None,
            "planWeekNumber": 0,
            "planPhase": "",
            "isDeloadWeek": False,
            "isRaceDay": False,
            "workout": {
                "id": wid,
                "createdAt": now_str,
                "targetDate": safe_date,
                "title": meta[0],
                "sportType": "STRENGTH_TRAINING",
                "focusCategory": meta[1],
                "readinessAssessment": "Manuell im Web-Planer erstellt",
                "coachReasoning": meta[3],
                "estimatedTrainingLoad": round(meta[2] * (rounds / 3.0)),
                "estimatedDurationMinutes": actual_min,
                "steps": steps,
                "syncedToWatch": False,
            },
        }

    is_cycling = template.startswith("BIKE_")
    is_hill = template.startswith("HILL_")
    offset = 5 if is_cycling else 0
    z1_lo, z1_hi = _hr_range(1, floors, max_hr, offset)
    z2_lo, z2_hi = _hr_range(2, floors, max_hr, offset)
    z3_lo, z3_hi = _hr_range(3, floors, max_hr, offset)
    z4_lo, z4_hi = _hr_range(4, floors, max_hr, offset)
    z5_lo, z5_hi = _hr_range(5, floors, max_hr, offset)

    dur = max(10, min(300, duration_minutes if duration_minutes is not None else (75 if is_cycling else 45)))

    if is_cycling:
        warm = min(15, max(5, dur // 6))
        cool = min(12, max(5, dur // 7))
        main = max(5, dur - warm - cool)
        if template == "BIKE_CADENCE":
            title, focus, zone, load = "Kadenz-Spiel", "Rad · Kadenz (Zone 2)", 2, round(dur * 0.9)
            steps = [
                {"stepOrder": 1, "phase": "WARMUP", "title": "Einfahren", "durationSeconds": warm * 60, "targetHrZone": 1, "targetHrBpmMin": z1_lo, "targetHrBpmMax": z1_hi, "targetPaceOrPower": "90 rpm locker", "notes": "Locker einfahren.", "waitForLapPress": False},
            ]
            order = 2
            reps = 4
            for r in range(reps):
                steps.append({"stepOrder": order, "phase": "INTERVAL", "title": f"Frequenz {r + 1}/{reps}", "durationSeconds": 180, "targetHrZone": 2, "targetHrBpmMin": z2_lo, "targetHrBpmMax": z2_hi, "targetPaceOrPower": "98–105 rpm rund", "notes": "Hohe Trittfrequenz ohne Hüpfen im Sattel.", "waitForLapPress": False})
                order += 1
                if r < reps - 1:
                    steps.append({"stepOrder": order, "phase": "RECOVERY", "title": "Locker rollen", "durationSeconds": 120, "targetHrZone": 1, "targetHrBpmMin": z1_lo, "targetHrBpmMax": z1_hi, "targetPaceOrPower": "85 rpm locker", "notes": "Puls senken und rund weiterkurbeln.", "waitForLapPress": False})
                    order += 1
            remaining_sec = max(0, main * 60 - (reps * 180 + (reps - 1) * 120))
            if remaining_sec >= 180:
                steps.append({"stepOrder": order, "phase": "MAIN", "title": "Rennrad GA1 Ausrollen", "durationSeconds": remaining_sec, "targetHrZone": 2, "targetHrBpmMin": z2_lo, "targetHrBpmMax": z2_hi, "targetPaceOrPower": "88–92 rpm GA1", "notes": f"Gleichmäßig in Zone 2 ({z2_lo}–{z2_hi} bpm).", "waitForLapPress": False})
                order += 1
            steps.append({"stepOrder": order, "phase": "COOLDOWN", "title": "Ausfahren", "durationSeconds": cool * 60, "targetHrZone": 1, "targetHrBpmMin": z1_lo, "targetHrBpmMax": z1_hi, "targetPaceOrPower": "Locker rollen", "notes": "Entspannt ausrollen.", "waitForLapPress": False})
        elif template == "BIKE_SWEETSPOT":
            title, focus, zone, load = "Sweet-Spot", "Rad · Sweet-Spot (Zone 3)", 3, round(dur * 1.1)
            pace_lbl = f"{round(ftp_watts * 0.76)}–{round(ftp_watts * 0.90)} W"
            rep_min = max(6, min(20, (main - 5) // 2))
            steps = [
                {"stepOrder": 1, "phase": "WARMUP", "title": "Einfahren", "durationSeconds": warm * 60, "targetHrZone": 1, "targetHrBpmMin": z1_lo, "targetHrBpmMax": z1_hi, "targetPaceOrPower": "90 rpm locker", "notes": "Locker einfahren.", "waitForLapPress": False},
                {"stepOrder": 2, "phase": "INTERVAL", "title": "Sweet-Spot 1/2", "durationSeconds": rep_min * 60, "targetHrZone": 3, "targetHrBpmMin": z3_lo, "targetHrBpmMax": z3_hi, "targetPaceOrPower": pace_lbl, "notes": f"Kontrollierter Druck ({z3_lo}–{z3_hi} bpm, −5 bpm Rad-Offset).", "waitForLapPress": False},
                {"stepOrder": 3, "phase": "RECOVERY", "title": "Locker rollen", "durationSeconds": 300, "targetHrZone": 1, "targetHrBpmMin": z1_lo, "targetHrBpmMax": z1_hi, "targetPaceOrPower": "85 rpm locker", "notes": "Beine lockern, tief durchatmen.", "waitForLapPress": False},
                {"stepOrder": 4, "phase": "INTERVAL", "title": "Sweet-Spot 2/2", "durationSeconds": rep_min * 60, "targetHrZone": 3, "targetHrBpmMin": z3_lo, "targetHrBpmMax": z3_hi, "targetPaceOrPower": pace_lbl, "notes": f"Kontrollierter Druck ({z3_lo}–{z3_hi} bpm, −5 bpm Rad-Offset).", "waitForLapPress": False},
                {"stepOrder": 5, "phase": "COOLDOWN", "title": "Ausfahren", "durationSeconds": cool * 60, "targetHrZone": 1, "targetHrBpmMin": z1_lo, "targetHrBpmMax": z1_hi, "targetPaceOrPower": "Locker rollen", "notes": "Entspannt ausrollen.", "waitForLapPress": False},
            ]
        else:
            if template == "BIKE_RECOVERY":
                title, focus, zone, lo, hi, load = "Coffee Ride (Z1)", "Rad · Erholung (Zone 1)", 1, z1_lo, z1_hi, round(dur * 0.65)
                pace_lbl = "85–90 rpm locker"
            else:
                title, focus, zone, lo, hi, load = "Rennrad GA1 Ausfahrt", "Rad · Grundlagen (Zone 2)", 2, z2_lo, z2_hi, round(dur * 0.85)
                pace_lbl = "85–95 rpm GA1"
            steps = [
                {"stepOrder": 1, "phase": "WARMUP", "title": "Einfahren", "durationSeconds": warm * 60, "targetHrZone": 1, "targetHrBpmMin": z1_lo, "targetHrBpmMax": z1_hi, "targetPaceOrPower": "90 rpm locker", "notes": "Locker einfahren.", "waitForLapPress": False},
                {"stepOrder": 2, "phase": "MAIN", "title": title, "durationSeconds": main * 60, "targetHrZone": zone, "targetHrBpmMin": lo, "targetHrBpmMax": hi, "targetPaceOrPower": pace_lbl, "notes": f"Konstant im Zielbereich ({lo}–{hi} bpm, −5 bpm Rad-Offset).", "waitForLapPress": False},
                {"stepOrder": 3, "phase": "COOLDOWN", "title": "Ausfahren", "durationSeconds": cool * 60, "targetHrZone": 1, "targetHrBpmMin": z1_lo, "targetHrBpmMax": z1_hi, "targetPaceOrPower": "Locker rollen", "notes": "Entspannt ausrollen.", "waitForLapPress": False},
            ]
        dur = max(10, sum(s["durationSeconds"] for s in steps) // 60)
        sport_type = "CYCLING"
        reasoning = "Manuell im Web-Planer eingetragene Rennrad-Einheit."
    elif is_hill:
        warm_min = min(10, max(5, dur // 5))
        if template == "HILL_SPRINTS":
            reps = 6 if dur <= 32 else (8 if dur <= 42 else 10)
            sprint_sec, rec_sec = 20, 60
            step_title = "Hügel-Sprint"
            title, focus, load_f = "Hügel-Sprints", "Hügel-Sprints (Zone 4)", 1.95
            reasoning = "Kurze, explosive Bergaufsprints mit Back/Lap-Start am Fuß des Hügels."
        elif template == "HILL_FARTLEK":
            reps = 5 if dur <= 35 else (6 if dur <= 50 else 8)
            sprint_sec, rec_sec = 90, 120
            step_title = "Hügel-Fahrtspiel"
            title, focus, load_f = "Hügel-Fahrtspiel", "Hügel-Training (Zone 3-4)", 1.85
            reasoning = "Abwechslungsreiches Fahrtspiel am Hügel zur Kräftigung und Tempohärte."
        else:
            reps = 6 if dur <= 40 else 8
            sprint_sec, rec_sec = 45, 90
            step_title = "Bergintervall"
            title, focus, load_f = "Bergintervalle", "Hügelkraft (Zone 4)", 1.9
            reasoning = "Kräftige Bergintervalle mit Back/Lap-Start am Fuß des Hügels."
        steps = [
            {"stepOrder": 1, "phase": "WARMUP", "title": "Einlaufen bis Hügel", "durationSeconds": warm_min * 60, "targetHrZone": 1, "targetHrBpmMin": z1_lo, "targetHrBpmMax": z1_hi, "targetPaceOrPower": "6:00 - 6:30 /km", "notes": "Am Fuß des Hügels Back/Lap drücken.", "waitForLapPress": True},
        ]
        order = 2
        for i in range(1, reps + 1):
            steps.append({"stepOrder": order, "phase": "INTERVAL", "title": f"{step_title} {i}/{reps}", "durationSeconds": sprint_sec, "targetHrZone": 4, "targetHrBpmMin": z4_lo, "targetHrBpmMax": z4_hi, "targetPaceOrPower": "Kraftvoll bergauf", "notes": "Kürzere Schritte, aktiver Armeinsatz.", "waitForLapPress": False})
            order += 1
            if i < reps:
                steps.append({"stepOrder": order, "phase": "RECOVERY", "title": "Zurück zum Fuß des Hügels", "durationSeconds": rec_sec, "targetHrZone": 1, "targetHrBpmMin": z1_lo, "targetHrBpmMax": z1_hi, "targetPaceOrPower": "Gehen / locker traben", "notes": "Unten angekommen Back/Lap drücken.", "waitForLapPress": True})
                order += 1
        cool_min = max(5, dur - warm_min - round((reps * sprint_sec + (reps - 1) * rec_sec) / 60))
        steps.append({"stepOrder": order, "phase": "COOLDOWN", "title": "Auslaufen", "durationSeconds": cool_min * 60, "targetHrZone": 1, "targetHrBpmMin": z1_lo, "targetHrBpmMax": z1_hi, "targetPaceOrPower": "6:00 - 6:30 /km", "notes": "Locker auslaufen.", "waitForLapPress": False})
        dur = max(10, sum(s["durationSeconds"] for s in steps) // 60)
        load, sport_type = round(dur * load_f), "RUNNING"
    else:
        warm = min(10, max(5, dur // 5))
        cool = min(8, max(5, dur // 6))
        if dur <= 14:
            warm, cool = 3, 3
        main = max(4, dur - warm - cool)
        if template == "RUN_THRESHOLD":
            reps = 4 if main >= 34 else 3
            rep_min = 8 if main >= 32 else max(3, (main - (reps - 1) * 2) // reps)
            steps = [
                {"stepOrder": 1, "phase": "WARMUP", "title": "Einlaufen", "durationSeconds": warm * 60, "targetHrZone": 1, "targetHrBpmMin": z1_lo, "targetHrBpmMax": z1_hi, "targetPaceOrPower": "6:00 - 6:30 /km", "notes": "Locker anlaufen.", "waitForLapPress": False},
            ]
            order = 2
            for r in range(reps):
                steps.append({"stepOrder": order, "phase": "INTERVAL", "title": f"Schwelle {r + 1}/{reps}", "durationSeconds": rep_min * 60, "targetHrZone": 4, "targetHrBpmMin": z4_lo, "targetHrBpmMax": z4_hi, "targetPaceOrPower": "4:45 - 5:05 /km", "notes": f"Kontrolliert hart ({z4_lo}–{z4_hi} bpm).", "waitForLapPress": False})
                order += 1
                if r < reps - 1:
                    steps.append({"stepOrder": order, "phase": "RECOVERY", "title": "Trabpause", "durationSeconds": 120, "targetHrZone": 1, "targetHrBpmMin": z1_lo, "targetHrBpmMax": z1_hi, "targetPaceOrPower": "6:00 - 6:30 /km", "notes": "Puls senken.", "waitForLapPress": False})
                    order += 1
            steps.append({"stepOrder": order, "phase": "COOLDOWN", "title": "Auslaufen", "durationSeconds": cool * 60, "targetHrZone": 1, "targetHrBpmMin": z1_lo, "targetHrBpmMax": z1_hi, "targetPaceOrPower": "6:00 - 6:30 /km", "notes": "Locker ausrollen.", "waitForLapPress": False})
            dur = max(10, sum(s["durationSeconds"] for s in steps) // 60)
            title, focus, load = "Schwellenintervalle", "Laktatschwelle (Zone 4)", round(dur * 2.1)
            sport_type = "RUNNING"
            reasoning = "Strukturierte Schwellenintervalle mit Trabpause."
        elif template == "RUN_VO2MAX":
            reps = 5 if main >= 29 else 4
            rep_min = 4 if main >= 24 else 3
            rec_min = 3 if main >= 26 else 2
            steps = [
                {"stepOrder": 1, "phase": "WARMUP", "title": "Einlaufen", "durationSeconds": warm * 60, "targetHrZone": 1, "targetHrBpmMin": z1_lo, "targetHrBpmMax": z1_hi, "targetPaceOrPower": "6:00 - 6:30 /km", "notes": "Locker anlaufen.", "waitForLapPress": False},
            ]
            order = 2
            for r in range(reps):
                steps.append({"stepOrder": order, "phase": "INTERVAL", "title": f"VO2max {r + 1}/{reps}", "durationSeconds": rep_min * 60, "targetHrZone": 5, "targetHrBpmMin": z5_lo, "targetHrBpmMax": z5_hi, "targetPaceOrPower": "4:20 - 4:40 /km", "notes": f"Hohe Frequenz ({z5_lo}–{z5_hi} bpm).", "waitForLapPress": False})
                order += 1
                if r < reps - 1:
                    steps.append({"stepOrder": order, "phase": "RECOVERY", "title": "Trabpause", "durationSeconds": rec_min * 60, "targetHrZone": 1, "targetHrBpmMin": z1_lo, "targetHrBpmMax": z1_hi, "targetPaceOrPower": "6:00 - 6:30 /km", "notes": "Tief durchatmen.", "waitForLapPress": False})
                    order += 1
            steps.append({"stepOrder": order, "phase": "COOLDOWN", "title": "Auslaufen", "durationSeconds": cool * 60, "targetHrZone": 1, "targetHrBpmMin": z1_lo, "targetHrBpmMax": z1_hi, "targetPaceOrPower": "6:00 - 6:30 /km", "notes": "Locker ausrollen.", "waitForLapPress": False})
            dur = max(10, sum(s["durationSeconds"] for s in steps) // 60)
            title, focus, load = "VO2max Intervalle", "VO2max (Zone 5)", round(dur * 2.3)
            sport_type = "RUNNING"
            reasoning = "Hochintensive VO2max-Intervalle mit Trabpause."
        else:
            run_meta = {
                "RUN_RECOVERY": ("Regeneration & Flush", "Regeneration (Zone 1)", 1, z1_lo, z1_hi, "6:00 - 6:30 /km", 0.9),
                "RUN_EASY": ("GA1 Grundlagenlauf", "Aerobe Basis (Zone 2)", 2, z2_lo, z2_hi, "5:30 - 6:00 /km", 1.55),
                "RUN_TEMPO": ("GA2 Tempolauf", "Tempo (Zone 3)", 3, z3_lo, z3_hi, "5:05 - 5:30 /km", 1.85),
                "RUN_LONG": ("Langer Dauerlauf", "Long Run (Zone 2)", 2, z2_lo, z2_hi, "5:30 - 6:00 /km", 1.65),
            }
            title, focus, zone, lo, hi, pace_lbl, load_f = run_meta.get(template, run_meta["RUN_EASY"])
            steps = [
                {"stepOrder": 1, "phase": "WARMUP", "title": "Einlaufen", "durationSeconds": warm * 60, "targetHrZone": 1, "targetHrBpmMin": z1_lo, "targetHrBpmMax": z1_hi, "targetPaceOrPower": "6:00 - 6:30 /km", "notes": "Entspannt starten.", "waitForLapPress": False},
                {"stepOrder": 2, "phase": "MAIN", "title": title, "durationSeconds": main * 60, "targetHrZone": zone, "targetHrBpmMin": lo, "targetHrBpmMax": hi, "targetPaceOrPower": pace_lbl, "notes": f"Gleichmäßig im Zielbereich ({lo}–{hi} bpm).", "waitForLapPress": False},
                {"stepOrder": 3, "phase": "COOLDOWN", "title": "Auslaufen", "durationSeconds": cool * 60, "targetHrZone": 1, "targetHrBpmMin": z1_lo, "targetHrBpmMax": z1_hi, "targetPaceOrPower": "6:00 - 6:30 /km", "notes": "Locker ausrollen.", "waitForLapPress": False},
            ]
            load = round(dur * load_f)
            sport_type = "RUNNING"
            reasoning = "Manuell im Web-Planer eingetragene Laufeinheit."

    return {
        "id": f"planned-{wid}",
        "scheduledDate": safe_date,
        "isCompleted": False,
        "planId": None,
        "planWeekNumber": 0,
        "planPhase": "",
        "isDeloadWeek": False,
        "isRaceDay": False,
        "workout": {
            "id": wid,
            "createdAt": now_str,
            "targetDate": safe_date,
            "title": title,
            "sportType": sport_type,
            "focusCategory": focus,
            "readinessAssessment": "Manuell im Web-Planer erstellt",
            "coachReasoning": reasoning,
            "estimatedTrainingLoad": load,
            "estimatedDurationMinutes": dur,
            "steps": steps,
            "syncedToWatch": False,
        },
    }


class SyncStorage:
    def __init__(self, db_path: str) -> None:
        self.db_path = Path(db_path)
        self.db_path.parent.mkdir(parents=True, exist_ok=True)
        self._init_db()

    def _connect(self) -> sqlite3.Connection:
        conn = sqlite3.connect(self.db_path, timeout=15)
        conn.row_factory = sqlite3.Row
        return conn

    def _init_db(self) -> None:
        with self._connect() as conn:
            conn.execute(
                """
                CREATE TABLE IF NOT EXISTS sync_state (
                    id INTEGER PRIMARY KEY CHECK (id = 1),
                    active_training_plan_json TEXT,
                    planned_workouts_json TEXT NOT NULL DEFAULT '[]',
                    rest_days_json TEXT NOT NULL DEFAULT '[]',
                    cycling_guidance_mode TEXT NOT NULL DEFAULT 'HEART_RATE',
                    cycling_ftp_watts INTEGER NOT NULL DEFAULT 220,
                    health_snapshot_json TEXT,
                    health_history_json TEXT NOT NULL DEFAULT '[]',
                    daily_briefings_json TEXT NOT NULL DEFAULT '{}',
                    recent_activities_json TEXT NOT NULL DEFAULT '[]',
                    updated_at INTEGER NOT NULL DEFAULT 0,
                    updated_by TEXT NOT NULL DEFAULT ''
                )
                """
            )
            cols = {r["name"] for r in conn.execute("PRAGMA table_info(sync_state)").fetchall()}
            if "health_history_json" not in cols:
                conn.execute("ALTER TABLE sync_state ADD COLUMN health_history_json TEXT NOT NULL DEFAULT '[]'")
            if "daily_briefings_json" not in cols:
                conn.execute("ALTER TABLE sync_state ADD COLUMN daily_briefings_json TEXT NOT NULL DEFAULT '{}'")
            conn.execute(
                """
                INSERT OR IGNORE INTO sync_state (
                    id, active_training_plan_json, planned_workouts_json, rest_days_json,
                    cycling_guidance_mode, cycling_ftp_watts, health_snapshot_json,
                    health_history_json, daily_briefings_json,
                    recent_activities_json, updated_at, updated_by
                ) VALUES (1, NULL, '[]', '[]', 'HEART_RATE', 220, NULL, '[]', '{}', '[]', 0, '')
                """
            )
            conn.commit()

    def get_state(self) -> dict[str, Any]:
        with self._connect() as conn:
            row = conn.execute("SELECT * FROM sync_state WHERE id = 1").fetchone()
        snapshot = json.loads(row["health_snapshot_json"]) if row["health_snapshot_json"] else None
        history = json.loads(row["health_history_json"] or "[]")
        if not history and snapshot:
            history = [snapshot]
        return {
            "activeTrainingPlan": json.loads(row["active_training_plan_json"]) if row["active_training_plan_json"] else None,
            "plannedWorkouts": json.loads(row["planned_workouts_json"] or "[]"),
            "restDays": json.loads(row["rest_days_json"] or "[]"),
            "cyclingGuidanceMode": row["cycling_guidance_mode"] or "HEART_RATE",
            "cyclingFtpWatts": int(row["cycling_ftp_watts"] or 220),
            "healthSnapshot": snapshot,
            "healthHistory": history,
            "dailyBriefings": json.loads(row["daily_briefings_json"] or "{}"),
            "recentActivities": json.loads(row["recent_activities_json"] or "[]"),
            "updatedAt": int(row["updated_at"] or 0),
            "updatedBy": row["updated_by"] or "",
        }

    def save_state(self, payload: dict[str, Any], updated_by: str = "client") -> dict[str, Any]:
        ts = max(_now_ms(), int(payload.get("updatedAt") or 0))
        plan_json = json.dumps(payload["activeTrainingPlan"], ensure_ascii=False) if payload.get("activeTrainingPlan") is not None else None
        workouts_json = json.dumps(payload.get("plannedWorkouts") or [], ensure_ascii=False)
        rest_json = json.dumps(sorted(set(payload.get("restDays") or [])), ensure_ascii=False)
        cycling_mode = payload.get("cyclingGuidanceMode") or "HEART_RATE"
        ftp = max(100, min(500, int(payload.get("cyclingFtpWatts") or 220)))
        health_json = json.dumps(payload["healthSnapshot"], ensure_ascii=False) if payload.get("healthSnapshot") is not None else None
        history_list = payload.get("healthHistory")
        history_json = json.dumps(history_list, ensure_ascii=False) if history_list else "[]"
        briefings_dict = payload.get("dailyBriefings")
        briefings_json = json.dumps(briefings_dict, ensure_ascii=False) if briefings_dict else "{}"
        acts_json = json.dumps(payload.get("recentActivities") or [], ensure_ascii=False)

        with self._connect() as conn:
            conn.execute(
                """
                UPDATE sync_state SET
                    active_training_plan_json = ?,
                    planned_workouts_json = ?,
                    rest_days_json = ?,
                    cycling_guidance_mode = ?,
                    cycling_ftp_watts = ?,
                    health_snapshot_json = COALESCE(?, health_snapshot_json),
                    health_history_json = CASE WHEN ? = '[]' AND health_history_json != '[]' AND (? = 'web' OR ? = '') THEN health_history_json WHEN ? = '[]' THEN health_history_json ELSE ? END,
                    daily_briefings_json = CASE WHEN ? = '{}' AND daily_briefings_json != '{}' THEN daily_briefings_json ELSE ? END,
                    recent_activities_json = CASE WHEN ? = '[]' AND recent_activities_json != '[]' AND ? = 'web' THEN recent_activities_json ELSE ? END,
                    updated_at = ?,
                    updated_by = ?
                WHERE id = 1
                """,
                (
                    plan_json,
                    workouts_json,
                    rest_json,
                    cycling_mode,
                    ftp,
                    health_json,
                    history_json,
                    updated_by,
                    updated_by,
                    history_json,
                    history_json,
                    briefings_json,
                    briefings_json,
                    acts_json,
                    updated_by,
                    acts_json,
                    ts,
                    updated_by,
                ),
            )
            conn.commit()
        return self.get_state()

    def save_telemetry(self, payload: dict[str, Any]) -> None:
        health_json = json.dumps(payload["healthSnapshot"], ensure_ascii=False) if payload.get("healthSnapshot") is not None else None
        history_list = payload.get("healthHistory")
        history_json = json.dumps(history_list, ensure_ascii=False) if history_list else "[]"
        briefings_dict = payload.get("dailyBriefings")
        briefings_json = json.dumps(briefings_dict, ensure_ascii=False) if briefings_dict else "{}"
        acts_list = payload.get("recentActivities")
        acts_json = json.dumps(acts_list, ensure_ascii=False) if acts_list else "[]"

        with self._connect() as conn:
            conn.execute(
                """
                UPDATE sync_state SET
                    health_snapshot_json = COALESCE(?, health_snapshot_json),
                    health_history_json = CASE WHEN ? = '[]' THEN health_history_json ELSE ? END,
                    daily_briefings_json = CASE WHEN ? = '{}' THEN daily_briefings_json ELSE ? END,
                    recent_activities_json = CASE WHEN ? = '[]' THEN recent_activities_json ELSE ? END
                WHERE id = 1
                """,
                (
                    health_json,
                    history_json,
                    history_json,
                    briefings_json,
                    briefings_json,
                    acts_json,
                    acts_json,
                ),
            )
            conn.commit()

    def _mutate_plan(self, mutator) -> dict[str, Any]:
        state = self.get_state()
        mutator(state)
        state["updatedAt"] = _now_ms()
        return self.save_state(state, updated_by="web")

    def add_manual_workout(self, target_date: str, template: str, duration_minutes: int | None = None) -> dict[str, Any]:
        def mutate(state: dict[str, Any]) -> None:
            hs = state.get("healthSnapshot") or {}
            item = build_manual_workout(
                target_date=target_date,
                template=template,
                duration_minutes=duration_minutes,
                floors=hs.get("hrZoneFloors"),
                max_hr=int(hs.get("maxHrConfigured") or 187),
                ftp_watts=int(state.get("cyclingFtpWatts") or 220),
            )
            state["plannedWorkouts"].append(item)
            state["plannedWorkouts"].sort(key=lambda x: (x.get("scheduledDate", ""), x.get("workout", {}).get("sportType", "")))
            state["restDays"] = [d for d in state["restDays"] if d != target_date]

        return self._mutate_plan(mutate)

    def move_or_swap_workout(self, workout_id: str, target_date: str) -> dict[str, Any]:
        def mutate(state: dict[str, Any]) -> None:
            workouts = state["plannedWorkouts"]
            src = next((w for w in workouts if w["id"] == workout_id), None)
            if src is None:
                raise KeyError(f"Workout {workout_id} nicht gefunden")
            old_date = src["scheduledDate"]
            if old_date == target_date:
                return
            existing_on_target = next((w for w in workouts if w["scheduledDate"] == target_date and w["id"] != workout_id), None)
            src["scheduledDate"] = target_date
            src["workout"]["targetDate"] = target_date
            if existing_on_target is not None:
                existing_on_target["scheduledDate"] = old_date
                existing_on_target["workout"]["targetDate"] = old_date
            else:
                if not any(w["scheduledDate"] == old_date for w in workouts):
                    if old_date not in state["restDays"]:
                        state["restDays"].append(old_date)
            state["restDays"] = [d for d in state["restDays"] if d != target_date]
            workouts.sort(key=lambda x: (x.get("scheduledDate", ""), x.get("workout", {}).get("sportType", "")))

        return self._mutate_plan(mutate)

    def toggle_workout_completed(self, workout_id: str) -> dict[str, Any]:
        def mutate(state: dict[str, Any]) -> None:
            target = next((w for w in state["plannedWorkouts"] if w["id"] == workout_id), None)
            if target is None:
                raise KeyError(f"Workout {workout_id} nicht gefunden")
            target["isCompleted"] = not bool(target.get("isCompleted", False))

        return self._mutate_plan(mutate)

    def delete_workout(self, workout_id: str) -> dict[str, Any]:
        def mutate(state: dict[str, Any]) -> None:
            target = next((w for w in state["plannedWorkouts"] if w["id"] == workout_id), None)
            if target is None:
                raise KeyError(f"Workout {workout_id} nicht gefunden")
            d = target["scheduledDate"]
            state["plannedWorkouts"] = [w for w in state["plannedWorkouts"] if w["id"] != workout_id]
            if not any(w["scheduledDate"] == d for w in state["plannedWorkouts"]):
                if d not in state["restDays"]:
                    state["restDays"].append(d)

        return self._mutate_plan(mutate)

    def mark_workout_synced(self, workout_id: str) -> dict[str, Any]:
        def mutate(state: dict[str, Any]) -> None:
            target = next((w for w in state["plannedWorkouts"] if w["id"] == workout_id), None)
            if target is None:
                raise KeyError(f"Workout {workout_id} nicht gefunden")
            target["workout"]["syncedToWatch"] = True

        return self._mutate_plan(mutate)

    def update_cycling_settings(self, mode: str, ftp_watts: int) -> dict[str, Any]:
        def mutate(state: dict[str, Any]) -> None:
            state["cyclingGuidanceMode"] = "POWER" if mode == "POWER" else "HEART_RATE"
            state["cyclingFtpWatts"] = max(100, min(500, int(ftp_watts)))

        return self._mutate_plan(mutate)

    def apply_coach_calendar_actions(
        self,
        moves: list[dict[str, str]],
        rest_days: list[str],
        workouts: list[dict[str, Any]],
    ) -> tuple[dict[str, Any], dict[str, int]]:
        counts = {"moved": 0, "restDays": 0, "added": 0}

        def mutate(state: dict[str, Any]) -> None:
            hs = state.get("healthSnapshot") or {}
            floors = hs.get("hrZoneFloors") or [111, 133, 151, 159, 163]
            max_hr = int(hs.get("maxHrConfigured") or 187)
            plan_id = (state.get("activeTrainingPlan") or {}).get("id")
            planned = list(state.get("plannedWorkouts") or [])
            rest_set = set(state.get("restDays") or [])

            # 1. Moves
            for mv in moves:
                src_d = str(mv.get("fromDate") or "").strip()
                dst_d = str(mv.get("toDate") or "").strip()
                if not src_d or not dst_d or src_d == dst_d:
                    continue
                moved_any = False
                for item in planned:
                    if item.get("scheduledDate") == src_d and not item.get("isCompleted"):
                        item["scheduledDate"] = dst_d
                        if isinstance(item.get("workout"), dict):
                            item["workout"]["targetDate"] = dst_d
                        counts["moved"] += 1
                        moved_any = True
                if moved_any:
                    rest_set.discard(dst_d)

            # 2. Rest days
            seen_rest: list[str] = []
            for d in rest_days:
                ds = str(d or "").strip()
                if len(ds) == 10 and ds not in seen_rest:
                    seen_rest.append(ds)
                    planned = [p for p in planned if not (p.get("scheduledDate") == ds and not p.get("isCompleted"))]
                    rest_set.add(ds)
                    counts["restDays"] += 1

            # 3. New / replacement workouts
            new_items: list[dict[str, Any]] = []
            now_str = datetime.now().strftime("%Y-%m-%d %H:%M")
            for w_raw in workouts:
                if not isinstance(w_raw, dict):
                    continue
                raw_steps = w_raw.get("steps") or []
                if not raw_steps:
                    continue
                target_date = str(w_raw.get("targetDate") or "").strip()
                if len(target_date) != 10:
                    target_date = datetime.now().strftime("%Y-%m-%d")
                sport = str(w_raw.get("sportType") or "RUNNING").upper()
                norm_steps = []
                for idx, st in enumerate(raw_steps):
                    if not isinstance(st, dict):
                        continue
                    z = max(1, min(5, int(st.get("targetHrZone") or 2)))
                    lo, hi = _hr_range(z, floors, max_hr)
                    raw_phase = str(st.get("phase") or ("WARMUP" if idx == 0 else ("COOLDOWN" if idx == len(raw_steps) - 1 else "INTERVAL"))).upper()
                    norm_phase = "INTERVAL" if raw_phase in ("WORK", "ACTIVE") else raw_phase
                    norm_steps.append({
                        "stepOrder": int(st.get("stepOrder") or (idx + 1)),
                        "phase": norm_phase,
                        "title": str(st.get("title") or f"Schritt {idx + 1}"),
                        "durationSeconds": max(10, int(st.get("durationSeconds") or 300)),
                        "targetHrZone": z,
                        "targetHrBpmMin": int(st.get("targetHrBpmMin") or lo),
                        "targetHrBpmMax": int(st.get("targetHrBpmMax") or hi),
                        "targetPaceOrPower": str(st.get("targetPaceOrPower") or ""),
                        "notes": str(st.get("notes") or ""),
                        "waitForLapPress": bool(st.get("waitForLapPress", False)),
                    })
                wid = f"coach-{uuid.uuid4().hex[:8]}"
                workout_obj = {
                    "id": wid,
                    "createdAt": now_str,
                    "targetDate": target_date,
                    "title": str(w_raw.get("title") or "Coach Workout"),
                    "sportType": sport,
                    "focusCategory": str(w_raw.get("focusCategory") or "Coach Training")[:25],
                    "coachReasoning": str(w_raw.get("coachReasoning") or "Vom KI-Coach eingeplant."),
                    "estimatedTrainingLoad": int(w_raw.get("estimatedTrainingLoad") or 40),
                    "estimatedDurationMinutes": int(w_raw.get("estimatedDurationMinutes") or max(10, sum(s["durationSeconds"] for s in norm_steps) // 60)),
                    "steps": norm_steps,
                    "syncedToWatch": False,
                }
                new_items.append({
                    "id": f"planned-{wid}",
                    "scheduledDate": target_date,
                    "workout": workout_obj,
                    "isCompleted": False,
                    "planId": plan_id,
                    "isRaceDay": False,
                })
                rest_set.discard(target_date)

            if new_items:
                incoming_ds = {(x["scheduledDate"], x["workout"]["sportType"].upper()) for x in new_items}
                planned = [
                    p for p in planned
                    if (p.get("scheduledDate"), str((p.get("workout") or {}).get("sportType") or "").upper()) not in incoming_ds
                ]
                planned.extend(new_items)
                counts["added"] = len(new_items)

            planned.sort(key=lambda x: (x.get("scheduledDate", ""), (x.get("workout") or {}).get("sportType", "")))
            state["plannedWorkouts"] = planned
            state["restDays"] = sorted(rest_set)

        saved = self._mutate_plan(mutate)
        return saved, counts

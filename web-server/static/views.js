// Full dashboard tab renderers for Gesundheit, Leistung, Aktivitäten & Historie
import {
  renderDonutRing,
  renderReadinessArc,
  renderTrendChart,
  renderBarChart,
  renderIntradayChart,
  bindChartTooltips,
} from "./charts.js?v=13";

function esc(s) {
  return String(s ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function fmtDec(v, d = 1) {
  if (v == null || Number.isNaN(Number(v))) return "–";
  return Number(v).toFixed(d).replace(".", ",");
}

function fmtMinHm(mins) {
  const m = Math.max(0, Math.round(Number(mins) || 0));
  return `${Math.floor(m / 60)}h ${String(m % 60).padStart(2, "0")}m`;
}

function fmtDurSec(sec) {
  const s = Math.max(0, Math.round(Number(sec) || 0));
  const h = Math.floor(s / 3600);
  const m = Math.floor((s % 3600) / 60);
  const r = s % 60;
  return h > 0
    ? `${h}:${String(m).padStart(2, "0")}:${String(r).padStart(2, "0")}`
    : `${m}:${String(r).padStart(2, "0")}`;
}

function fmtPace(secPerKm) {
  const s = Math.round(Number(secPerKm) || 0);
  if (s <= 0 || s > 1500) return "–";
  return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, "0")} /km`;
}

function fmtShortDay(iso) {
  if (!iso || iso.length < 10) return iso || "";
  const [y, m, d] = iso.slice(0, 10).split("-").map(Number);
  return `${d}.${m}.`;
}

function stressLabel(qualifier, avg) {
  const q = String(qualifier || "").trim().toUpperCase();
  if (q === "REST" || q === "CALM" || q === "CALM_AWAKE" || q === "RESTFUL") return "Entspannt";
  if (q === "VERY_LOW") return "Sehr niedrig";
  if (q === "LOW") return "Niedrig";
  if (q === "MEDIUM" || q === "MODERATE") return "Mittel";
  if (q === "BALANCED" || q === "BALANCED_DAY") return "Ausgeglichen";
  if (q === "STRESSFUL" || q === "STRESSFUL_DAY" || q === "HIGH") return "Hoch";
  if (q === "VERY_STRESSFUL" || q === "VERY_STRESSFUL_DAY" || q === "VERY_HIGH") return "Sehr hoch";
  if (avg >= 1 && avg <= 25) return "Entspannt";
  if (avg >= 26 && avg <= 50) return "Niedrig";
  if (avg >= 51 && avg <= 75) return "Mäßig";
  if (avg > 75) return "Hoch";
  return "Normal";
}

function hrvStatusMeta(status) {
  const s = String(status || "").toUpperCase();
  if (s === "BALANCED" || s === "HIGH") return { label: s === "HIGH" ? "Hoch" : "Ausgewogen", color: "var(--emerald)" };
  if (s === "UNBALANCED") return { label: "Unbalanced", color: "var(--amber)" };
  if (s === "LOW") return { label: "Niedrig", color: "var(--crimson)" };
  return { label: status || "Unbekannt", color: "var(--text-secondary)" };
}

function sportInfo(sportType) {
  const s = String(sportType || "").toUpperCase();
  if (s.includes("CYCL") || s.includes("BIKE") || s.includes("RIDE")) return { key: "CYCLING", label: "Rennrad", icon: "directions_bike", color: "var(--emerald)" };
  if (s.includes("STRENGTH") || s.includes("GYM") || s.includes("WEIGHT")) return { key: "STRENGTH", label: "Kraft", icon: "fitness_center", color: "var(--violet)" };
  if (s.includes("TRAIL")) return { key: "RUNNING", label: "Trailrun", icon: "terrain", color: "var(--orange)" };
  if (s.includes("RUN")) return { key: "RUNNING", label: "Laufen", icon: "directions_run", color: "var(--cyan)" };
  if (s.includes("SWIM")) return { key: "OTHER", label: "Schwimmen", icon: "pool", color: "var(--indigo)" };
  if (s.includes("WALK") || s.includes("HIK")) return { key: "OTHER", label: "Gehen / Wandern", icon: "hiking", color: "var(--amber)" };
  return { key: "OTHER", label: sportType || "Training", icon: "exercise", color: "var(--text-secondary)" };
}

function getSortedHistory(data) {
  const arr = (data.healthHistory && data.healthHistory.length ? data.healthHistory : (data.healthSnapshot ? [data.healthSnapshot] : []));
  return [...arr].sort((a, b) => String(b.date || "").localeCompare(String(a.date || "")));
}

function getActiveDay(data, selectedDate) {
  const hist = getSortedHistory(data);
  if (!hist.length) return { day: null, hist, idx: -1 };
  const idx = selectedDate ? hist.findIndex((h) => h.date === selectedDate) : 0;
  return { day: idx >= 0 ? hist[idx] : hist[0], hist, idx: idx >= 0 ? idx : 0 };
}

function renderDateNavigator(day, hist, idx) {
  const hasOlder = idx < hist.length - 1;
  const hasNewer = idx > 0;
  const isLatest = idx === 0;
  return `
    <div class="date-nav-bar">
      <button type="button" class="week-nav-btn" id="dayOlderBtn" ${hasOlder ? "" : "disabled"}>
        <span class="material-symbols-rounded" style="font-size:16px">chevron_left</span> Älter
      </button>
      <div class="date-nav-label tnum">
        <span class="material-symbols-rounded" style="font-size:15px;color:var(--cyan)">calendar_today</span>
        ${isLatest ? "Aktuell · " : ""}${esc(day.date)}
      </div>
      <button type="button" class="week-nav-btn" id="dayNewerBtn" ${hasNewer ? "" : "disabled"}>
        Neuer <span class="material-symbols-rounded" style="font-size:16px">chevron_right</span>
      </button>
    </div>
  `;
}

function wireDateNavigator(el, hist, idx, onSelectDate) {
  el.querySelector("#dayOlderBtn")?.addEventListener("click", () => {
    if (idx < hist.length - 1) onSelectDate(hist[idx + 1].date);
  });
  el.querySelector("#dayNewerBtn")?.addEventListener("click", () => {
    if (idx > 0) onSelectDate(hist[idx - 1].date);
  });
}

function renderEmptySyncCard() {
  return `
    <div class="card empty-state-card">
      <span class="material-symbols-rounded" style="font-size:42px;color:var(--cyan)">sync</span>
      <h2 class="card-title">Noch keine Garmin-Daten synchronisiert</h2>
      <p class="card-sub" style="max-width:460px;">Öffne auf deinem Smartphone <strong>Einstellungen → Webserver &amp; Tablet-Sync</strong> und tippe einmal auf <strong>„Lokal → Server erzwingen“</strong>, um 90 Tage Gesundheitsdaten, Intraday-Kurven, KI-Rückblicke und bis zu 60 Aktivitäten hierher zu synchronisieren.</p>
    </div>
  `;
}

function renderFactorBar(label, valueText, pct, color) {
  const safe = Math.max(0, Math.min(100, Number(pct) || 0));
  return `
    <div class="factor-row">
      <div class="factor-head">
        <span>${esc(label)}</span>
        <strong class="tnum" style="color:${color}">${esc(valueText)}</strong>
      </div>
      <div class="bar-track">
        <div class="bar-fill" style="width:${safe}%;background:${color}"></div>
      </div>
    </div>
  `;
}

function renderLoadFocusBar(label, value, targetMin, targetMax, maxScale, color) {
  const scale = Math.max(1, maxScale, targetMax * 1.15, value * 1.1);
  const valPct = Math.min(100, (value / scale) * 100);
  const minPct = Math.min(100, (targetMin / scale) * 100);
  const maxPct = Math.min(100, (targetMax / scale) * 100);
  const inZone = value >= targetMin && value <= targetMax;
  const statusTxt = value < targetMin ? "Zu niedrig" : value > targetMax ? "Über Ziel" : "Im Zielbereich";
  return `
    <div class="load-focus-item">
      <div class="factor-head">
        <span>${esc(label)}</span>
        <span class="tnum"><strong style="color:${color}">${value}</strong> <span style="color:var(--text-muted);font-size:11px;">(Ziel ${targetMin}–${targetMax} · ${statusTxt})</span></span>
      </div>
      <div class="corridor-track">
        <div class="corridor-band" style="left:${minPct}%;width:${Math.max(2, maxPct - minPct)}%;border-color:${color};background:color-mix(in srgb,${color} 15%,transparent);"></div>
        <div class="corridor-fill" style="width:${valPct}%;background:${inZone ? color : color};opacity:${inZone ? 1 : 0.72};"></div>
      </div>
    </div>
  `;
}

function getDynamicPaceZoneRanges(day) {
  const lt = Number(day?.lactateThresholdPaceSecKm) || 295;
  const zones = [
    [1, lt * 1.24, lt * 1.38],
    [2, lt * 1.12, lt * 1.23],
    [3, lt * 1.03, lt * 1.11],
    [4, lt * 0.96, lt * 1.02],
    [5, lt * 0.85, lt * 0.95],
  ];
  return zones.map(([z, fast, slow]) => ({
    z,
    label: `${fmtPace(fast).replace(" /km", "")}–${fmtPace(slow)}`,
  }));
}

function getHrZoneRanges(day) {
  const floors = day?.hrZoneFloors?.length >= 5 ? day.hrZoneFloors : [111, 133, 151, 159, 163];
  const maxHr = Number(day?.maxHrConfigured) || 187;
  return [
    { z: 1, label: `${floors[0]}–${Math.max(floors[0], floors[1] - 1)} bpm` },
    { z: 2, label: `${floors[1]}–${Math.max(floors[1], floors[2] - 1)} bpm` },
    { z: 3, label: `${floors[2]}–${Math.max(floors[2], floors[3] - 1)} bpm` },
    { z: 4, label: `${floors[3]}–${Math.max(floors[3], floors[4] - 1)} bpm` },
    { z: 5, label: `${floors[4]}–${maxHr} bpm` },
  ];
}

// ============================================================
// TAB 1: GESUNDHEIT
// ============================================================
export function renderHealthTab(el, state, actions) {
  const { day, hist, idx } = getActiveDay(state.data, state.selectedHealthDate);
  if (!day) {
    el.innerHTML = renderEmptySyncCard();
    return;
  }

  const stepGoal = day.stepGoal || 10000;
  const stepPct = Math.round((day.steps / stepGoal) * 100);
  const stepKm = fmtDec((day.dailyDistanceMeters || 0) / 1000, 1);

  const briefings = state.data.dailyBriefings || {};
  const briefing = briefings[day.date] || Object.values(briefings).sort((a, b) => String(b.date || "").localeCompare(String(a.date || "")))[0] || null;

  const sleepTotal = Math.max(1, day.sleepDurationMinutes || (day.deepSleepMinutes + day.lightSleepMinutes + day.remSleepMinutes));
  const deepPct = Math.round(((day.deepSleepMinutes || 0) / sleepTotal) * 100);
  const lightPct = Math.round(((day.lightSleepMinutes || 0) / sleepTotal) * 100);
  const remPct = Math.round(((day.remSleepMinutes || 0) / sleepTotal) * 100);
  const awakePct = Math.max(0, 100 - deepPct - lightPct - remPct);

  const hrvMeta = hrvStatusMeta(day.hrvStatus);
  const hrvLo = day.hrvBaselineBalancedLow || 37;
  const hrvHi = day.hrvBaselineBalancedUpper || 56;
  const hrvSpanMin = Math.max(10, hrvLo - 15);
  const hrvSpanMax = hrvHi + 15;
  const hrvVal = day.hrvWeeklyAvg || day.hrvNightlyAvg || 0;
  const hrvDotPct = Math.max(2, Math.min(98, ((hrvVal - hrvSpanMin) / Math.max(1, hrvSpanMax - hrvSpanMin)) * 100));
  const hrvBandStart = ((hrvLo - hrvSpanMin) / Math.max(1, hrvSpanMax - hrvSpanMin)) * 100;
  const hrvBandWidth = ((hrvHi - hrvLo) / Math.max(1, hrvSpanMax - hrvSpanMin)) * 100;

  const totalIntMin = (day.moderateIntensityMinutes || 0) + (day.vigorousIntensityMinutes || 0) * 2;
  const intGoal = day.intensityMinutesGoal || 150;

  const hasBb = (day.intradayBodyBatteryValues?.length || 0) >= 2 && (day.intradayBodyBatteryTimes?.length || 0) >= 2;
  const hasStress = (day.intradayStressValues?.length || 0) >= 2 && (day.intradayStressTimes?.length || 0) >= 2;
  const hasHr = (day.intradayHeartRateValues?.length || 0) >= 2 && (day.intradayHeartRateTimes?.length || 0) >= 2;
  const hasAnyIntraday = hasBb || hasStress || hasHr;

  const dayActs = (state.data.recentActivities || []).filter((a) => String(a.date || "").startsWith(day.date));
  const dayPlanned = (state.data.plannedWorkouts || []).filter((p) => p.scheduledDate === day.date);
  const visiblePlanned = dayPlanned.filter((p) => !dayActs.some((a) => sportInfo(a.sportType).key === sportInfo((p.workout || {}).sportType).key));
  const completedCount = dayActs.length + visiblePlanned.filter((p) => p.isCompleted).length;
  const openPlannedCount = visiblePlanned.filter((p) => !p.isCompleted).length;
  const trainingTitle = idx === 0 ? "Training heute" : `Training · ${fmtShortDay(day.date)}`;
  const todayTrainingHtml = (dayActs.length || visiblePlanned.length) ? `
    <div class="card stack-sm">
      <div class="section-head" style="margin-bottom:2px;">
        <h2 class="card-title">${esc(trainingTitle)}</h2>
        <div class="badge-row">
          ${completedCount ? `<span class="badge" style="background:color-mix(in srgb,var(--emerald) 15%,transparent);color:var(--emerald)">${completedCount} absolviert</span>` : ""}
          ${openPlannedCount ? `<span class="badge" style="background:color-mix(in srgb,var(--cyan) 14%,transparent);color:var(--cyan)">${openPlannedCount} geplant</span>` : ""}
        </div>
      </div>
      ${dayActs.map((a) => {
        const info = sportInfo(a.sportType);
        const km = (a.distanceMeters || 0) / 1000;
        const mins = Math.round((a.durationSeconds || 0) / 60);
        const parts = [];
        if (km >= 0.1) parts.push(`${fmtDec(km, 1)} km`);
        parts.push(`${mins} Min.`);
        if ((a.elevationGainMeters || 0) > 0) parts.push(`+${a.elevationGainMeters} hm`);
        if (info.key === "CYCLING" && (a.avgSpeedKmh || 0) > 0) parts.push(`${fmtDec(a.avgSpeedKmh, 1)} km/h`);
        else if (info.key !== "STRENGTH" && (a.avgPaceSecPerKm || 0) > 0) parts.push(fmtPace(a.avgPaceSecPerKm));
        if ((a.avgHeartRate || 0) > 0) parts.push(`Ø ${a.avgHeartRate} bpm`);
        parts.push(`Load ${a.trainingLoad || a.cardioLoadGoogle || 0}`);
        return `
          <button type="button" class="act-list-item" data-health-act="${a.activityId}" style="--act-c:${info.color}">
            <div class="sport-icon-box" style="background:color-mix(in srgb,${info.color} 16%,transparent);color:${info.color}">
              <span class="material-symbols-rounded">${info.icon}</span>
            </div>
            <div class="day-info">
              <div class="w-title">${esc(a.name)}</div>
              <div class="w-meta tnum">${esc(parts.join(" · "))}</div>
            </div>
            <span class="badge" style="background:color-mix(in srgb,var(--emerald) 16%,transparent);color:var(--emerald)">Absolviert</span>
          </button>
        `;
      }).join("")}
      ${visiblePlanned.map((p) => {
        const w = p.workout || {};
        const info = sportInfo(w.sportType);
        const isDone = Boolean(p.isCompleted) || dayActs.some((a) => sportInfo(a.sportType).key === info.key);
        const parts = [`${w.estimatedDurationMinutes || 0} Min.`, `Load ${w.estimatedTrainingLoad || 0}`];
        if (w.focusCategory) parts.push(w.focusCategory);
        return `
          <button type="button" class="act-list-item" data-health-plan-date="${esc(p.scheduledDate)}" data-health-plan-id="${esc(p.id)}" style="--act-c:${info.color}">
            <div class="sport-icon-box" style="background:color-mix(in srgb,${info.color} 16%,transparent);color:${info.color}">
              <span class="material-symbols-rounded">${info.icon}</span>
            </div>
            <div class="day-info">
              <div class="w-title">${esc(w.title || "Training")}</div>
              <div class="w-meta tnum">${esc(parts.join(" · "))}</div>
            </div>
            <span class="badge" style="background:color-mix(in srgb,${isDone ? "var(--emerald)" : info.color} 16%,transparent);color:${isDone ? "var(--emerald)" : info.color}">${isDone ? "Absolviert" : "Geplant"}</span>
          </button>
        `;
      }).join("")}
    </div>
  ` : "";

  el.innerHTML = `
    <div class="stack-lg">
      ${renderDateNavigator(day, hist, idx)}

      <!-- Hero 2-pane -->
      <div class="grid-2">
        <div class="card hero-card">
          <div class="hero-left">
            ${renderDonutRing({
              value: day.steps || 0,
              max: stepGoal,
              size: 168,
              stroke: 14,
              color: "var(--emerald)",
              centerHtml: `
                <div class="card-sub">Schritte</div>
                <div class="hero-ring-val tnum">${(day.steps || 0).toLocaleString("de-DE")}</div>
                <div class="card-sub tnum">von ${stepGoal.toLocaleString("de-DE")} (${stepPct}%)</div>
                <div class="card-sub tnum" style="color:var(--cyan);font-weight:600;margin-top:2px;">${stepKm} km</div>
              `,
            })}
          </div>
          <div class="hero-pills">
            <div class="stat-pill" style="--pill-c:var(--crimson)">
              <span class="stat-pill-icon"><span class="material-symbols-rounded">favorite</span></span>
              <div>
                <div class="stat-pill-lbl">Herzfrequenz · RHR ${day.restingHeartRate || "–"} bpm</div>
                <div class="stat-pill-val tnum">${day.minHeartRate || "–"} – ${day.maxHeartRate || "–"} bpm</div>
              </div>
            </div>
            <div class="stat-pill" style="--pill-c:var(--cyan)">
              <span class="stat-pill-icon"><span class="material-symbols-rounded">battery_charging_full</span></span>
              <div>
                <div class="stat-pill-lbl">Body Battery · ${fmtDec(day.floorsAscended, 0)} Etagen</div>
                <div class="stat-pill-val tnum">${day.bodyBatteryCurrent ?? "–"} / 100 <span class="stat-pill-sub">(+${day.bodyBatteryCharged || 0} / −${day.bodyBatteryDrained || 0})</span></div>
              </div>
            </div>
            <div class="stat-pill" style="--pill-c:var(--orange)">
              <span class="stat-pill-icon"><span class="material-symbols-rounded">self_improvement</span></span>
              <div>
                <div class="stat-pill-lbl">Stresslevel (${esc(stressLabel(day.stressQualifier, day.stressAvg))})</div>
                <div class="stat-pill-val tnum">${day.stressAvg ?? "–"} / 100 Ø <span class="stat-pill-sub">Max ${day.stressMax || "–"}</span></div>
              </div>
            </div>
          </div>
        </div>

        <div class="card briefing-card">
          <div class="badge-row" style="justify-content:space-between;">
            <span class="badge" style="background:color-mix(in srgb,var(--cyan) 14%,transparent);color:var(--cyan)">
              <span class="material-symbols-rounded" style="font-size:13px">auto_awesome</span>
              KI-Tagesrückblick${briefing ? ` · ${esc(briefing.date)}` : ""}
            </span>
            <span class="badge badge-muted tnum">Bereitschaft ${day.trainingReadinessScore || 0}/100</span>
          </div>
          ${briefing ? `
            <h2 class="briefing-headline">${esc(briefing.headline)}</h2>
            <p class="briefing-text">${esc(briefing.summary)}</p>
            ${briefing.actionTip ? `<div class="briefing-tip"><strong>Fokus heute:</strong> ${esc(briefing.actionTip)}</div>` : ""}
          ` : `
            <h2 class="briefing-headline">Tagesstatus: ${esc(day.trainingReadinessScore >= 75 ? "Sehr gut erholt" : day.trainingReadinessScore >= 50 ? "Solide bereit" : "Erholung priorisieren")}</h2>
            <p class="briefing-text">Schlaf ${fmtMinHm(day.sleepDurationMinutes)} (Score ${day.sleepScore || 0}/100), HRV ${day.hrvNightlyAvg || "–"} ms (${esc(hrvMeta.label)}), Ruhepuls ${day.restingHeartRate || "–"} bpm und Body Battery ${day.bodyBatteryCurrent ?? "–"}/100.</p>
          `}
          <div style="margin-top:auto;display:flex;justify-content:flex-end;">
            <button type="button" class="btn btn-tonal" id="askCoachFromBriefing">
              <span class="material-symbols-rounded" style="font-size:16px;color:var(--cyan)">forum</span>
              Coach fragen
            </button>
          </div>
        </div>
      </div>

      <!-- Today's Training / Planned Workouts -->
      ${todayTrainingHtml}

      <!-- Sleep Card -->
      <div class="card">
        <div class="section-head">
          <div>
            <h2 class="card-title">Schlaf-Analyse</h2>
            <div class="card-sub tnum">${esc(day.sleepStartTimeLocal || "–")} – ${esc(day.sleepEndTimeLocal || "–")}${day.napMinutes > 0 ? ` · Nickerchen ${day.napMinutes} Min.` : ""}</div>
          </div>
          <span class="badge badge-muted tnum">Bedarf: ${fmtMinHm(day.nextSleepNeedMinutes || day.sleepNeedMinutes)}</span>
        </div>
        <div class="sleep-layout">
          ${renderDonutRing({
            value: day.sleepScore || 0,
            max: 100,
            size: 132,
            stroke: 12,
            color: "var(--indigo)",
            centerHtml: `
              <div class="tnum" style="font-size:28px;font-weight:700;color:var(--indigo);line-height:1">${day.sleepScore || 0}</div>
              <div class="card-sub">/ 100</div>
              <div class="tnum" style="font-size:11px;font-weight:600;margin-top:2px;">${fmtMinHm(day.sleepDurationMinutes)}</div>
            `,
          })}
          <div class="sleep-bars">
            <div class="sleep-stack">
              <div style="width:${deepPct}%;background:var(--indigo)" title="Tiefschlaf ${day.deepSleepMinutes} Min."></div>
              <div style="width:${lightPct}%;background:var(--cyan)" title="Leichtschlaf ${day.lightSleepMinutes} Min."></div>
              <div style="width:${remPct}%;background:var(--violet)" title="REM ${day.remSleepMinutes} Min."></div>
              <div style="width:${awakePct}%;background:var(--orange)" title="Wach ${day.awakeMinutes} Min."></div>
            </div>
            <div class="sleep-legend-grid tnum">
              <div class="sleep-pill"><i style="background:var(--indigo)"></i><span>Tief</span><strong>${fmtMinHm(day.deepSleepMinutes)} (${deepPct}%)</strong></div>
              <div class="sleep-pill"><i style="background:var(--cyan)"></i><span>Leicht</span><strong>${fmtMinHm(day.lightSleepMinutes)} (${lightPct}%)</strong></div>
              <div class="sleep-pill"><i style="background:var(--violet)"></i><span>REM</span><strong>${fmtMinHm(day.remSleepMinutes)} (${remPct}%)</strong></div>
              <div class="sleep-pill"><i style="background:var(--orange)"></i><span>Wach</span><strong>${day.awakeMinutes || 0}m · ${day.awakeCount || 0}×</strong></div>
            </div>
            <div class="mini-kpi-row tnum">
              <span>Schlafstress Ø: <strong>${fmtDec(day.avgSleepStress, 1)}</strong></span>
              <span>Atmung: <strong>${fmtDec(day.respirationAvg, 1)} /min</strong></span>
              <span>SpO₂: <strong>${day.spo2Avg || "–"}%</strong></span>
            </div>
          </div>
        </div>
      </div>

      ${hasAnyIntraday ? `
        <div class="card">
          <div class="section-head">
            <h2 class="card-title">Intraday-Verläufe (Messwerte)</h2>
            <span class="badge badge-muted">${esc(day.date)}</span>
          </div>
          <div class="grid-3-auto">
            ${hasBb ? `
              <div class="intraday-card">
                <div class="card-sub" style="font-weight:600;color:var(--cyan);margin-bottom:4px;">Body Battery</div>
                ${renderIntradayChart({ id: "intra-bb", times: day.intradayBodyBatteryTimes, values: day.intradayBodyBatteryValues, color: "var(--cyan)", unit: "/100", yMin: 0, yMax: 100 })}
              </div>
            ` : ""}
            ${hasStress ? `
              <div class="intraday-card">
                <div class="card-sub" style="font-weight:600;color:var(--orange);margin-bottom:4px;">Stress-Verlauf</div>
                ${renderIntradayChart({ id: "intra-stress", times: day.intradayStressTimes, values: day.intradayStressValues, color: "var(--orange)", unit: "/100", barMode: true, yMin: 0, yMax: 100 })}
              </div>
            ` : ""}
            ${hasHr ? `
              <div class="intraday-card">
                <div class="card-sub" style="font-weight:600;color:var(--crimson);margin-bottom:4px;">Herzfrequenz</div>
                ${renderIntradayChart({ id: "intra-hr", times: day.intradayHeartRateTimes, values: day.intradayHeartRateValues, color: "var(--crimson)", unit: "bpm" })}
              </div>
            ` : ""}
          </div>
        </div>
      ` : ""}

      <!-- 2-col Regeneration & Biometrie -->
      <div class="grid-2">
        <div class="card stack-sm">
          <div class="section-head">
            <h2 class="card-title">HRV-Status</h2>
            <span class="badge" style="background:color-mix(in srgb,${hrvMeta.color} 15%,transparent);color:${hrvMeta.color}">${esc(hrvMeta.label)}</span>
          </div>
          <div class="kpi-grid-3 tnum">
            <div class="kpi-box"><div class="kpi-label">Nacht-Ø</div><div class="kpi-val" style="color:var(--violet)">${day.hrvNightlyAvg || "–"} ms</div></div>
            <div class="kpi-box"><div class="kpi-label">7-Tage-Ø</div><div class="kpi-val" style="color:${hrvMeta.color}">${day.hrvWeeklyAvg || "–"} ms</div></div>
            <div class="kpi-box"><div class="kpi-label">5-Min-Hoch</div><div class="kpi-val">${day.hrv5MinHigh || "–"} ms</div></div>
          </div>
          <div style="margin-top:6px;">
            <div class="factor-head">
              <span class="card-sub">Baseline-Korridor</span>
              <strong class="tnum" style="font-size:12px;">${hrvLo} – ${hrvHi} ms</strong>
            </div>
            <div class="corridor-track" style="height:12px;margin-top:6px;">
              <div class="corridor-band" style="left:${hrvBandStart}%;width:${Math.max(4, hrvBandWidth)}%;border-color:var(--emerald);background:color-mix(in srgb,var(--emerald) 22%,transparent);"></div>
              ${hrvVal > 0 ? `<div class="corridor-dot" style="left:${hrvDotPct}%;background:${hrvMeta.color}"></div>` : ""}
            </div>
          </div>
        </div>

        <div class="card stack-sm">
          <div class="section-head">
            <h2 class="card-title">Körperkomposition &amp; Energie</h2>
            <span class="badge badge-muted tnum">BMI ${fmtDec(day.bmi, 1)}</span>
          </div>
          <div class="kpi-grid-3 tnum">
            <div class="kpi-box"><div class="kpi-label">Gewicht</div><div class="kpi-val">${fmtDec(day.weightKg, 1)} kg</div><div class="kpi-sub">${day.weightDeltaKg > 0 ? "+" : ""}${fmtDec(day.weightDeltaKg, 1)} kg</div></div>
            <div class="kpi-box"><div class="kpi-label">Körperfett</div><div class="kpi-val" style="color:var(--amber)">${fmtDec(day.bodyFatPct, 1)}%</div></div>
            <div class="kpi-box"><div class="kpi-label">Muskelmasse</div><div class="kpi-val" style="color:var(--emerald)">${fmtDec(day.muscleMassKg, 1)} kg</div></div>
            <div class="kpi-box"><div class="kpi-label">Wasser</div><div class="kpi-val" style="color:var(--cyan)">${fmtDec(day.bodyWaterPct, 1)}%</div></div>
            <div class="kpi-box"><div class="kpi-label">Knochen</div><div class="kpi-val">${fmtDec(day.boneMassKg, 2)} kg</div></div>
            <div class="kpi-box"><div class="kpi-label">Viszeralfett</div><div class="kpi-val">${day.visceralFatRating || "–"}</div></div>
          </div>
          <div class="factor-row" style="margin-top:4px;">
            <div class="factor-head">
              <span>Kalorien: <strong class="tnum">${day.activeCalories || 0}</strong> aktiv / <strong class="tnum">${day.totalCalories || 0}</strong> gesamt kcal</span>
              <span class="tnum">Intensiv: <strong>${totalIntMin}</strong> / ${intGoal} Min.</span>
            </div>
            <div class="bar-track"><div class="bar-fill" style="width:${Math.min(100, (totalIntMin / Math.max(1, intGoal)) * 100)}%;background:var(--emerald)"></div></div>
          </div>
        </div>
      </div>
    </div>
  `;

  wireDateNavigator(el, hist, idx, actions.onSelectHealthDate);
  el.querySelector("#askCoachFromBriefing")?.addEventListener("click", () => actions.onOpenCoachChat("Wie schätzt du meine heutige Tagesform und das ideale Training ein?"));
  el.querySelectorAll("[data-health-act]").forEach((btn) => {
    btn.addEventListener("click", () => actions.onOpenActivity(Number(btn.dataset.healthAct)));
  });
  el.querySelectorAll("[data-health-plan-date]").forEach((btn) => {
    btn.addEventListener("click", () => actions.onOpenPlannedWorkout(btn.dataset.healthPlanDate, btn.dataset.healthPlanId));
  });
  bindChartTooltips(el);
}

// ============================================================
// TAB 2: LEISTUNG
// ============================================================
export function renderPerformanceTab(el, state, actions) {
  const { day, hist, idx } = getActiveDay(state.data, state.selectedHealthDate);
  if (!day) {
    el.innerHTML = renderEmptySyncCard();
    return;
  }

  const acwr = day.chronicLoad > 0 ? day.acuteLoad / day.chronicLoad : 1.0;
  const acwrColor = acwr > 1.5 ? "var(--crimson)" : acwr >= 1.25 ? "var(--amber)" : acwr >= 0.8 ? "var(--emerald)" : "var(--cyan)";
  const acwrStatus = acwr > 1.5 ? "Überlastung (>1,5)" : acwr >= 1.25 ? "Hoch / Formaufbau" : acwr >= 0.8 ? "Optimal (0,8–1,3)" : "Erhaltung";

  const low = day.loadFocusLowAerobic || 0;
  const high = day.loadFocusHighAerobic || 0;
  const ana = day.loadFocusAnaerobic || 0;
  const tot4w = low + high + ana;
  const lowMin = Math.round(tot4w * 0.28), lowMax = Math.round(tot4w * 0.55);
  const highMin = Math.round(tot4w * 0.45), highMax = Math.round(tot4w * 0.76);
  const anaMin = Math.round(tot4w * 0.13), anaMax = Math.round(tot4w * 0.28);
  const focusMax = Math.max(100, low, high, ana, highMax);

  let focusHead = "Ausgewogener Belastungsfokus";
  let focusAdvice = "Deine 4-Wochen-Trainingsbelastung ist optimal über alle drei Intensitätsbereiche verteilt.";
  if (tot4w === 0) {
    focusHead = "Keine 4-Wochen-Daten";
    focusAdvice = "Sobald Aktivitäten der letzten 28 Tage synchronisiert sind, erscheint hier die genaue Firstbeat-Aufteilung.";
  } else if (ana < anaMin) {
    focusHead = "Anaerob zu gering";
    focusAdvice = "Ergänze kurze, intensive Intervalle oder Hügel-Sprints, um den anaeroben Bereich anzuheben.";
  } else if (low < lowMin) {
    focusHead = "Leicht Aerob zu gering";
    focusAdvice = "Baue lockere Grundlagenläufe oder GA1-Ausfahrten in Zone 1–2 ein.";
  } else if (high < highMin) {
    focusHead = "Hoch Aerob zu gering";
    focusAdvice = "Gezielte Schwellen- oder Tempoläufe (Zone 3–4) stärken deine aerobe Kapazität.";
  }

  const hrZones = getHrZoneRanges(day);
  const paceZones = getDynamicPaceZoneRanges(day);
  const ftp = state.data.cyclingFtpWatts || 220;
  const powMul = [[0.45, 0.55], [0.56, 0.75], [0.76, 0.90], [0.91, 1.05], [1.06, 1.20]];
  const zColors = ["var(--zone-1)", "var(--zone-2)", "var(--zone-3)", "var(--zone-4)", "var(--zone-5)"];

  // Last 7 days activity strip
  const acts = state.data.recentActivities || [];
  const todayRef = new Date();
  const stripDays = Array.from({ length: 7 }, (_, i) => {
    const d = new Date(todayRef.getFullYear(), todayRef.getMonth(), todayRef.getDate() - (6 - i));
    const iso = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
    const dow = ["So", "Mo", "Di", "Mi", "Do", "Fr", "Sa"][d.getDay()];
    const dayActs = acts.filter((a) => String(a.date || "").startsWith(iso));
    return { iso, dow, dayActs };
  });

  el.innerHTML = `
    <div class="stack-lg">
      ${renderDateNavigator(day, hist, idx)}

      <div class="grid-2">
        <!-- Readiness Card -->
        <div class="card">
          <div class="section-head">
            <h2 class="card-title">Trainingsbereitschaft</h2>
            <span class="badge" style="background:color-mix(in srgb,${day.trainingReadinessScore >= 75 ? "var(--emerald)" : day.trainingReadinessScore >= 50 ? "var(--cyan)" : "var(--amber)"} 16%,transparent);color:${day.trainingReadinessScore >= 75 ? "var(--emerald)" : day.trainingReadinessScore >= 50 ? "var(--cyan)" : "var(--amber)"}">
              ${day.estimatedRecoveryHours > 0 ? `Erholung ~${day.estimatedRecoveryHours}h` : "Vollständig erholt"}
            </span>
          </div>
          <div class="readiness-layout">
            ${renderReadinessArc({ score: day.trainingReadinessScore || 0, size: 192 })}
            <div class="stack-sm" style="flex:1;min-width:220px;">
              ${renderFactorBar("Schlafscore", `${day.sleepScore || 0}/100`, day.readinessSleepFactorPct ?? day.sleepScore, "var(--indigo)")}
              ${renderFactorBar("Erholungszeit", `~${day.estimatedRecoveryHours || 0} Std.`, day.readinessRecoveryFactorPct, "var(--emerald)")}
              ${renderFactorBar("HRV-Status", `${day.hrvWeeklyAvg || day.hrvNightlyAvg || 0} ms`, day.readinessHrvFactorPct, "var(--violet)")}
              ${renderFactorBar("Akutlast (ACWR)", fmtDec(acwr, 2), day.readinessAcuteLoadFactorPct, "var(--amber)")}
              ${renderFactorBar("Schlafbedarf", fmtMinHm(day.nextSleepNeedMinutes || day.sleepNeedMinutes), day.readinessSleepHistoryFactorPct, "var(--cyan)")}
              ${renderFactorBar("Stress-Historie", `Ø ${day.stressAvg || 0}/100`, day.readinessStressHistoryFactorPct, "var(--orange)")}
            </div>
          </div>
        </div>

        <!-- Load & 4-Week Focus Card -->
        <div class="card stack-sm">
          <div class="section-head">
            <h2 class="card-title">Trainingsbelastung &amp; Fokus</h2>
            <span class="badge" style="background:color-mix(in srgb,${acwrColor} 15%,transparent);color:${acwrColor}">${acwrStatus}</span>
          </div>
          <div class="kpi-grid-3 tnum">
            <div class="kpi-box"><div class="kpi-label">Akutlast (7T)</div><div class="kpi-val" style="color:var(--cyan)">${day.acuteLoad || 0}</div></div>
            <div class="kpi-box"><div class="kpi-label">Chronisch (28T)</div><div class="kpi-val">${day.chronicLoad || 0}</div></div>
            <div class="kpi-box"><div class="kpi-label">ACWR</div><div class="kpi-val" style="color:${acwrColor}">${fmtDec(acwr, 2)}</div></div>
          </div>
          <div class="card-elevated stack-sm" style="margin-top:4px;">
            <div style="font-size:13px;font-weight:700;">${esc(focusHead)}</div>
            <div class="card-sub">${esc(focusAdvice)}</div>
            ${renderLoadFocusBar("Leicht Aerob (Z1–Z2)", low, lowMin, lowMax, focusMax, "var(--cyan)")}
            ${renderLoadFocusBar("Hoch Aerob (Z3–Z4)", high, highMin, highMax, focusMax, "var(--orange)")}
            ${renderLoadFocusBar("Anaerob (Z5 / Sprints)", ana, anaMin, anaMax, focusMax, "var(--violet)")}
          </div>
        </div>
      </div>

      <!-- VO2Max, Threshold & Zones -->
      <div class="card stack-sm">
        <div class="section-head">
          <h2 class="card-title">VO₂max, Schwelle &amp; Trainingszonen</h2>
          <span class="badge badge-muted tnum">Max-HF ${day.maxHrConfigured || 187} bpm · FTP ${ftp} W</span>
        </div>
        <div class="kpi-grid-5 tnum">
          <div class="kpi-box"><div class="kpi-label">VO₂max (Lauf)</div><div class="kpi-val" style="color:var(--emerald)">${fmtDec(day.vo2MaxRunning, 1)}</div><div class="kpi-sub">ml/kg/min</div></div>
          <div class="kpi-box"><div class="kpi-label">Fitness-Alter</div><div class="kpi-val" style="color:var(--cyan)">${fmtDec(day.fitnessAge, 1)} J.</div><div class="kpi-sub">Ziel ${fmtDec(day.achievableFitnessAge, 1)} J.</div></div>
          <div class="kpi-box"><div class="kpi-label">LTHR</div><div class="kpi-val" style="color:var(--orange)">${day.lactateThresholdHr || "–"} bpm</div></div>
          <div class="kpi-box"><div class="kpi-label">Schwellenpace</div><div class="kpi-val" style="color:var(--violet)">${fmtPace(day.lactateThresholdPaceSecKm)}</div></div>
          <div class="kpi-box"><div class="kpi-label">Schwellenleistung</div><div class="kpi-val">${day.lactateThresholdPowerWatts || "–"} W</div></div>
        </div>
        <div class="zones-table-wrap">
          <table class="data-table tnum">
            <thead>
              <tr><th>Zone</th><th>Herzfrequenz</th><th>Lauf-Pace</th><th>Rad-Leistung (FTP ${ftp} W)</th></tr>
            </thead>
            <tbody>
              ${hrZones.map((hz, i) => `
                <tr>
                  <td><span class="zone-chip" style="--zc:${zColors[i]}">Z${hz.z}</span></td>
                  <td><strong>${esc(hz.label)}</strong></td>
                  <td>${esc(paceZones[i].label)}</td>
                  <td>${Math.round(ftp * powMul[i][0])}–${Math.round(ftp * powMul[i][1])} W</td>
                </tr>
              `).join("")}
            </tbody>
          </table>
        </div>
      </div>

      <!-- Last 7 days strip -->
      <div class="card">
        <div class="section-head">
          <h2 class="card-title">Letzte 7 Tage</h2>
          <button type="button" class="btn btn-tonal" id="openActivitiesFromPerf" style="padding:6px 12px;font-size:11.5px;">Alle Aktivitäten</button>
        </div>
        <div class="activity-strip">
          ${stripDays.map((sd) => {
            const first = sd.dayActs[0];
            const info = first ? sportInfo(first.sportType) : null;
            return `
              <button type="button" class="strip-day ${first ? "has-act" : ""}" ${first ? `data-act-id="${first.activityId}"` : "disabled"}>
                <div class="strip-dot" style="${info ? `background:color-mix(in srgb,${info.color} 18%,transparent);color:${info.color}` : ""}">
                  ${info ? `<span class="material-symbols-rounded" style="font-size:19px">${info.icon}</span>` : ""}
                </div>
                <span class="strip-dow">${sd.dow}</span>
                ${sd.dayActs.length > 1 ? `<span class="strip-count">${sd.dayActs.length}×</span>` : ""}
              </button>
            `;
          }).join("")}
        </div>
      </div>
    </div>
  `;

  wireDateNavigator(el, hist, idx, actions.onSelectHealthDate);
  el.querySelector("#openActivitiesFromPerf")?.addEventListener("click", () => actions.onSwitchTab("activities"));
  el.querySelectorAll("[data-act-id]").forEach((btn) => {
    btn.addEventListener("click", () => actions.onOpenActivity(Number(btn.dataset.actId)));
  });
}

// ============================================================
// ROUTE MAP HELPERS (Leaflet, AMBRP-style with Pace/GAP/HF/Kadenz)
// ============================================================
const WMO_DE = {
  0: "Klar", 1: "Meist klar", 2: "Leicht bewölkt", 3: "Bedeckt",
  45: "Nebel", 48: "Nebel", 51: "Nieselregen", 53: "Nieselregen", 55: "Nieselregen",
  61: "Leichter Regen", 63: "Regen", 65: "Starker Regen",
  71: "Leichter Schnee", 73: "Schnee", 75: "Starker Schnee",
  80: "Regenschauer", 81: "Regenschauer", 82: "Regenschauer",
  85: "Schneeschauer", 86: "Schneeschauer", 95: "Gewitter",
};

function fmtOpenMeteoSummary(a) {
  if (a.weatherTempC == null) return null;
  const parts = [];
  let t = `${fmtDec(a.weatherTempC, 1)} °C`;
  if (a.weatherApparentTempC != null && Math.abs(a.weatherApparentTempC - a.weatherTempC) >= 1.0) {
    t += ` (gefühlt ${fmtDec(a.weatherApparentTempC, 1)} °C)`;
  }
  parts.push(t);
  if ((a.weatherWindKmh || 0) >= 1) parts.push(`Wind ${Math.round(a.weatherWindKmh)} km/h`);
  if ((a.weatherPrecipitationMm || 0) >= 0.2) parts.push(`Niederschlag ${fmtDec(a.weatherPrecipitationMm, 1)} mm`);
  if (WMO_DE[a.weatherCode]) parts.push(WMO_DE[a.weatherCode]);
  return parts.join(" · ");
}

function haversineM(a, b) {
  const R = 6371000;
  const dLat = ((b.lat - a.lat) * Math.PI) / 180;
  const dLon = ((b.lon - a.lon) * Math.PI) / 180;
  const lat1 = (a.lat * Math.PI) / 180;
  const lat2 = (b.lat * Math.PI) / 180;
  const s = Math.sin(dLat / 2) ** 2 + Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLon / 2) ** 2;
  return 2 * R * Math.asin(Math.min(1, Math.sqrt(s)));
}

function computeGapSeries(pts) {
  const cum = [0];
  for (let i = 1; i < pts.length; i++) cum.push(cum[i - 1] + haversineM(pts[i - 1], pts[i]));
  return pts.map((p, i) => {
    const raw = Number(p.paceSecKm) || 0;
    if (raw <= 0) return 0;
    let lo = i, hi = i;
    while (lo > 0 && cum[i] - cum[lo] < 35) lo--;
    while (hi < pts.length - 1 && cum[hi] - cum[i] < 35) hi++;
    const dDist = Math.max(1, cum[hi] - cum[lo]);
    const dElev = (Number(pts[hi].elevation) || 0) - (Number(pts[lo].elevation) || 0);
    const grade = dDist >= 15 && (pts[lo].elevation || pts[hi].elevation) ? Math.max(-0.15, Math.min(0.25, dElev / dDist)) : 0;
    const factor = Math.max(0.84, Math.min(1.85, 1 + Math.max(grade, -0.05) * 3.3));
    return Math.max(160, Math.min(900, raw / factor));
  });
}

function pctile(sorted, p) {
  if (!sorted.length) return 0;
  return sorted[Math.max(0, Math.min(sorted.length - 1, Math.round((sorted.length - 1) * p)))];
}

function lerpHex(c1, c2, t) {
  const f = Math.max(0, Math.min(1, t));
  const p = (h, s) => parseInt(h.slice(s, s + 2), 16);
  const r = Math.round(p(c1, 1) + (p(c2, 1) - p(c1, 1)) * f);
  const g = Math.round(p(c1, 3) + (p(c2, 3) - p(c1, 3)) * f);
  const b = Math.round(p(c1, 5) + (p(c2, 5) - p(c1, 5)) * f);
  return `#${r.toString(16).padStart(2, "0")}${g.toString(16).padStart(2, "0")}${b.toString(16).padStart(2, "0")}`;
}

function rampFastSlow(norm) {
  const f = Math.max(0, Math.min(1, norm));
  if (f < 0.33) return lerpHex("#00B0FF", "#00E676", f / 0.33);
  if (f < 0.67) return lerpHex("#00E676", "#FFB300", (f - 0.33) / 0.34);
  return lerpHex("#FFB300", "#EF5350", (f - 0.67) / 0.33);
}

function hrZoneColorHex(hr, floors) {
  if (!hr || hr <= 40) return "#78909C";
  const f = floors && floors.length >= 5 ? floors : [111, 133, 151, 159, 163];
  if (hr < f[1]) return "#90A4AE";
  if (hr < f[2]) return "#29B6F6";
  if (hr < f[3]) return "#66BB6A";
  if (hr < f[4]) return "#FFA726";
  return "#EF5350";
}

function computeLeafletColors(pts, metric, isCycling, floors) {
  const n = Math.max(0, pts.length - 1);
  if (metric === "HR") {
    const valid = pts.map((p) => Number(p.heartRate) || 0).filter((v) => v > 40).sort((a, b) => a - b);
    return {
      colors: Array.from({ length: n }, (_, i) => hrZoneColorHex(((pts[i].heartRate || 0) + (pts[i + 1].heartRate || 0)) / 2, floors)),
      minLbl: valid.length ? `Z1 ${Math.round(valid[0])} bpm` : "Z1",
      midLbl: "Z3",
      maxLbl: valid.length ? `Z5 ${Math.round(valid[valid.length - 1])} bpm` : "Z5",
      grad: "linear-gradient(90deg, #90A4AE, #29B6F6, #66BB6A, #FFA726, #EF5350)",
    };
  }
  if (metric === "CADENCE") {
    const unit = isCycling ? "rpm" : "spm";
    const valid = pts.map((p) => Number(p.cadenceSpm) || 0).filter((v) => v > 40).sort((a, b) => a - b);
    if (valid.length < 2) return { colors: Array(n).fill("#78909C"), minLbl: "–", midLbl: "–", maxLbl: "–", grad: "#78909C" };
    const lo = pctile(valid, 0.08), hi = Math.max(lo + 5, pctile(valid, 0.92));
    return {
      colors: Array.from({ length: n }, (_, i) => {
        const c = ((pts[i].cadenceSpm || 0) + (pts[i + 1].cadenceSpm || 0)) / 2;
        return c <= 40 ? "#78909C" : rampFastSlow(1 - Math.max(0, Math.min(1, (c - lo) / (hi - lo))));
      }),
      minLbl: `${Math.round(lo)} ${unit}`,
      midLbl: `${Math.round((lo + hi) / 2)} ${unit}`,
      maxLbl: `${Math.round(hi)} ${unit}`,
      grad: "linear-gradient(90deg, #EF5350, #FFB300, #00E676, #00B0FF)",
    };
  }
  const series = metric === "GAP" ? computeGapSeries(pts) : pts.map((p) => Number(p.paceSecKm) || 0);
  const valid = series.filter((v) => v >= 150 && v <= 900).sort((a, b) => a - b);
  if (valid.length < 2) {
    return { colors: Array(n).fill("#00B0FF"), minLbl: "–", midLbl: "–", maxLbl: "–", grad: "#00B0FF" };
  }
  const fast = pctile(valid, 0.08), slow = Math.max(fast + 15, pctile(valid, 0.92));
  const fmt = isCycling ? (s) => `${fmtDec(3600 / s, 1)} km/h` : fmtPace;
  return {
    colors: Array.from({ length: n }, (_, i) => {
      const p = series[i] > 0 && series[i + 1] > 0 ? (series[i] + series[i + 1]) / 2 : (series[i] || series[i + 1]);
      return p <= 0 ? "#78909C" : rampFastSlow((p - fast) / (slow - fast));
    }),
    minLbl: fmt(fast),
    midLbl: fmt((fast + slow) / 2),
    maxLbl: fmt(slow),
    grad: "linear-gradient(90deg, #00B0FF, #00E676, #FFB300, #EF5350)",
    gapSeries: metric === "GAP" ? series : null,
  };
}

function mountLeafletRouteMap(container, pts, metric, isCycling, floors) {
  if (window.__gpActMap) {
    try { window.__gpActMap.remove(); } catch {}
    window.__gpActMap = null;
  }
  if (!container || !window.L || pts.length < 2) return;
  const L = window.L;
  const map = L.map(container, { zoomControl: true });
  window.__gpActMap = map;

  const osmDe = L.tileLayer("https://tile.openstreetmap.de/{z}/{x}/{y}.png", { maxZoom: 19, attribution: "© OpenStreetMap" });
  const osm = L.tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png", { maxZoom: 19, attribution: "© OpenStreetMap" });
  const at = L.tileLayer("https://mapsneu.wien.gv.at/basemap/geolandbasemap/normal/google3857/{z}/{y}/{x}.png", { maxZoom: 19, attribution: "© basemap.at" });
  const esri = L.tileLayer("https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}", { maxZoom: 19, attribution: "© Esri" });
  osmDe.addTo(map);
  L.control.layers({ "OpenStreetMap (DE)": osmDe, "OpenStreetMap": osm, "basemap.at (AT)": at, "Esri Straße": esri }, null, { collapsed: true }).addTo(map);

  const info = computeLeafletColors(pts, metric, isCycling, floors);
  const latLngs = pts.map((p) => [p.lat, p.lon]);
  L.polyline(latLngs, { color: "rgba(15,23,42,0.55)", weight: 8, lineCap: "round", lineJoin: "round" }).addTo(map);

  const gapSeries = computeGapSeries(pts);
  for (let i = 0; i < pts.length - 1; i++) {
    const a = pts[i], b = pts[i + 1];
    const seg = L.polyline([[a.lat, a.lon], [b.lat, b.lon]], {
      color: info.colors[i] || "#00B0FF",
      weight: 5,
      lineCap: "round",
      lineJoin: "round",
    }).addTo(map);
    const tipParts = [];
    if (a.paceSecKm > 0) tipParts.push(isCycling ? `${fmtDec(3600 / a.paceSecKm, 1)} km/h` : `Pace ${fmtPace(a.paceSecKm)}`);
    if (!isCycling && gapSeries[i] > 0) tipParts.push(`GAP ${fmtPace(gapSeries[i])}`);
    if (a.heartRate > 40) tipParts.push(`${Math.round(a.heartRate)} bpm`);
    if (a.cadenceSpm > 40) tipParts.push(`${Math.round(a.cadenceSpm)} ${isCycling ? "rpm" : "spm"}`);
    if (a.elevation) tipParts.push(`${Math.round(a.elevation)} m`);
    if (tipParts.length) seg.bindTooltip(tipParts.join(" · "), { sticky: true });
  }

  L.circleMarker(latLngs[0], { radius: 7, color: "#fff", weight: 2.5, fillColor: "#00C853", fillOpacity: 1 }).addTo(map).bindTooltip("Start");
  L.circleMarker(latLngs[latLngs.length - 1], { radius: 7, color: "#fff", weight: 2.5, fillColor: "#EF5350", fillOpacity: 1 }).addTo(map).bindTooltip("Ziel");
  map.fitBounds(L.latLngBounds(latLngs), { padding: [26, 26] });
  setTimeout(() => map.invalidateSize(), 60);
}

// ============================================================
// TAB 3: AKTIVITÄTEN (Master-Detail)
// ============================================================
export function renderActivitiesTab(el, state, actions) {
  const all = state.data.recentActivities || [];
  if (!all.length) {
    el.innerHTML = renderEmptySyncCard();
    return;
  }

  const filter = state.activityFilter || "ALL";
  const query = String(state.activitySearch || "").trim().toLowerCase();
  const filtered = all.filter((a) => {
    const info = sportInfo(a.sportType);
    if (filter !== "ALL" && info.key !== filter) return false;
    if (query && !`${a.name} ${a.date} ${info.label}`.toLowerCase().includes(query)) return false;
    return true;
  });

  const selected = filtered.find((a) => a.activityId === state.selectedActivityId) || filtered[0] || null;
  const zColors = ["var(--zone-1)", "var(--zone-2)", "var(--zone-3)", "var(--zone-4)", "var(--zone-5)"];

  let detailHtml = `<div class="card empty-state-card"><p class="card-sub">Keine Aktivitäten für diesen Filter gefunden.</p></div>`;
  if (selected) {
    const info = sportInfo(selected.sportType);
    const isCycling = info.key === "CYCLING";
    const isStrength = info.key === "STRENGTH";
    const km = (selected.distanceMeters || 0) / 1000;
    const hrMins = selected.hrZoneMinutes || [];
    const hrTot = Math.max(1, hrMins.reduce((a, b) => a + (Number(b) || 0), 0));

    const validGps = (selected.gpsTrack || []).filter((p) => p.lat && p.lon && (p.lat !== 0 || p.lon !== 0));
    const hasMap = validGps.length >= 2;
    const hasHrGps = validGps.some((p) => (p.heartRate || 0) > 40);
    const hasCadGps = validGps.some((p) => (p.cadenceSpm || 0) > 40);
    const hasElevGps = validGps.some((p) => p.elevation && p.elevation !== 0);
    const mapMetrics = [
      ["PACE", "Pace"],
      ...(hasElevGps ? [["GAP", "GAP"]] : []),
      ...(hasHrGps ? [["HR", "HF"]] : []),
      ...(hasCadGps ? [["CADENCE", "Kadenz"]] : []),
    ];
    const activeMapMetric = mapMetrics.some(([k]) => k === state.routeColorMetric) ? state.routeColorMetric : "PACE";
    const latestHealth = state.data.healthSnapshot || {};
    const legendInfo = hasMap ? computeLeafletColors(validGps, activeMapMetric, isCycling, latestHealth.hrZoneFloors) : null;
    const weatherStr = fmtOpenMeteoSummary(selected);

    const extraMetrics = [
      selected.avgCadence > 0 ? { lbl: "Schrittfrequenz / Kadenz", val: `${selected.avgCadence} ${isCycling ? "rpm" : "spm"}` } : null,
      selected.avgPowerWatts > 0 ? { lbl: "Ø Leistung", val: `${selected.avgPowerWatts} W${selected.normPowerWatts > 0 ? ` (NP ${selected.normPowerWatts} W)` : ""}` } : null,
      selected.avgGroundContactTimeMs > 0 ? { lbl: "Bodenkontaktzeit", val: `${selected.avgGroundContactTimeMs} ms` } : null,
      selected.avgGroundContactBalanceLeft > 0 ? { lbl: "Balance (L/R)", val: `${fmtDec(selected.avgGroundContactBalanceLeft, 1)}% / ${fmtDec(100 - selected.avgGroundContactBalanceLeft, 1)}%` } : null,
      selected.avgStrideLengthCm > 0 ? { lbl: "Schrittlänge", val: `${fmtDec(selected.avgStrideLengthCm / 100, 2)} m` } : null,
      selected.avgVerticalOscillationCm > 0 ? { lbl: "Vertikale Bewegung", val: `${fmtDec(selected.avgVerticalOscillationCm, 1)} cm` } : null,
      selected.avgRespirationRate > 0 ? { lbl: "Atmung Ø", val: `${fmtDec(selected.avgRespirationRate, 1)} /min` } : null,
      selected.bodyBatteryImpact !== 0 ? { lbl: "Body Battery", val: `${selected.bodyBatteryImpact > 0 ? "+" : ""}${selected.bodyBatteryImpact}` } : null,
      weatherStr ? { lbl: "Wetter (Open-Meteo)", val: weatherStr } : null,
      selected.vo2MaxValue > 0 ? { lbl: "VO₂max (Einheit)", val: fmtDec(selected.vo2MaxValue, 1) } : null,
    ].filter(Boolean);

    detailHtml = `
      <div class="card details-card stack-sm" style="border-color:color-mix(in srgb,${info.color} 40%,transparent)">
        <div class="badge-row">
          <span class="badge" style="background:color-mix(in srgb,${info.color} 15%,transparent);color:${info.color}">
            <span class="material-symbols-rounded" style="font-size:13px">${info.icon}</span>${esc(info.label.toUpperCase())}
          </span>
          <span class="badge badge-muted tnum">${esc(selected.startTimeLocal || selected.date)}</span>
          ${selected.trainingEffectLabel ? `<span class="badge badge-muted">${esc(selected.trainingEffectLabel)}</span>` : ""}
        </div>
        <h2 class="details-title" style="margin-top:2px;">${esc(selected.name)}</h2>

        ${hasMap ? `
          <div class="route-map-card">
            <div class="map-controls-row">
              ${mapMetrics.map(([k, lbl]) => `
                <button type="button" class="chip-pill ${activeMapMetric === k ? "active" : ""}" data-map-metric="${k}">${lbl}</button>
              `).join("")}
            </div>
            <div id="activityLeafletMap" class="route-map-box"></div>
            <div class="map-legend-bar" style="background:${legendInfo.grad}"></div>
            <div class="map-legend-labels tnum">
              <span>${esc(legendInfo.minLbl)}</span>
              <span>${esc(legendInfo.midLbl)}</span>
              <span>${esc(legendInfo.maxLbl)}</span>
            </div>
          </div>
        ` : ""}

        <div class="kpi-grid-4 tnum" style="margin-top:6px;">
          ${!isStrength && km >= 0.1 ? `<div class="kpi-box"><div class="kpi-label">Distanz</div><div class="kpi-val">${fmtDec(km, 2)} km</div></div>` : ""}
          <div class="kpi-box"><div class="kpi-label">Dauer</div><div class="kpi-val">${fmtDurSec(selected.durationSeconds)}</div>${selected.movingDurationSeconds > 0 && selected.movingDurationSeconds !== selected.durationSeconds ? `<div class="kpi-sub">Bew. ${fmtDurSec(selected.movingDurationSeconds)}</div>` : ""}</div>
          ${!isStrength ? `<div class="kpi-box"><div class="kpi-label">${isCycling ? "Ø Tempo" : "Ø Pace"}</div><div class="kpi-val" style="color:${info.color}">${isCycling ? `${fmtDec(selected.avgSpeedKmh, 1)} km/h` : fmtPace(selected.avgPaceSecPerKm)}</div></div>` : ""}
          <div class="kpi-box"><div class="kpi-label">Herzfrequenz</div><div class="kpi-val" style="color:var(--crimson)">${selected.avgHeartRate || "–"} bpm</div><div class="kpi-sub">Max ${selected.maxHeartRate || "–"} bpm</div></div>
          <div class="kpi-box"><div class="kpi-label">Training Load</div><div class="kpi-val" style="color:var(--amber)">${selected.trainingLoad || selected.cardioLoadGoogle || 0}</div></div>
          ${selected.elevationGainMeters > 0 || selected.elevationLossMeters > 0 ? `<div class="kpi-box"><div class="kpi-label">Höhenmeter</div><div class="kpi-val">+${selected.elevationGainMeters || 0} m</div><div class="kpi-sub">−${selected.elevationLossMeters || 0} m</div></div>` : ""}
          <div class="kpi-box"><div class="kpi-label">Kalorien</div><div class="kpi-val">${selected.calories || 0} kcal</div></div>
          ${selected.fastestSplit1000Sec > 0 && !isCycling && !isStrength ? `<div class="kpi-box"><div class="kpi-label">Schnellster km</div><div class="kpi-val">${fmtDurSec(selected.fastestSplit1000Sec)}</div></div>` : ""}
        </div>

        ${selected.aerobicTrainingEffect > 0 || selected.anaerobicTrainingEffect > 0 ? `
          <div class="grid-2" style="gap:10px;margin-top:4px;">
            ${renderFactorBar("Aerob Training Effect", fmtDec(selected.aerobicTrainingEffect, 1), (selected.aerobicTrainingEffect / 5) * 100, "var(--cyan)")}
            ${renderFactorBar("Anaerob Training Effect", fmtDec(selected.anaerobicTrainingEffect, 1), (selected.anaerobicTrainingEffect / 5) * 100, "var(--violet)")}
          </div>
        ` : ""}

        ${hrMins.some((m) => Number(m) > 0) ? `
          <div class="card-elevated stack-sm">
            <div class="card-sub" style="font-weight:700;">Herzfrequenz-Zonen</div>
            ${hrMins.slice(0, 5).map((m, i) => {
              const pct = Math.round(((Number(m) || 0) / hrTot) * 100);
              return `
                <div class="zone-bar-row tnum">
                  <span class="zone-chip" style="--zc:${zColors[i]}">Z${i + 1}</span>
                  <div class="bar-track" style="flex:1"><div class="bar-fill" style="width:${pct}%;background:${zColors[i]}"></div></div>
                  <span class="zone-bar-val">${m}m (${pct}%)</span>
                </div>
              `;
            }).join("")}
          </div>
        ` : ""}

        ${extraMetrics.length ? `
          <div>
            <div class="card-sub" style="font-weight:700;margin-bottom:6px;">Laufökonomie &amp; Details</div>
            <div class="kpi-grid-3 tnum">
              ${extraMetrics.map((m) => `<div class="kpi-box"><div class="kpi-label">${esc(m.lbl)}</div><div class="kpi-val" style="font-size:15px;">${esc(m.val)}</div></div>`).join("")}
            </div>
          </div>
        ` : ""}

        ${selected.splits?.length ? `
          <div>
            <div class="card-sub" style="font-weight:700;margin-bottom:6px;">Kilometer- &amp; Runden-Splits (${selected.splits.length})</div>
            <div class="zones-table-wrap">
              <table class="data-table tnum">
                <thead>
                  <tr><th>#</th><th>Distanz</th><th>Zeit</th><th>${isCycling ? "Leistung" : "Pace"}</th><th>Ø HF</th><th>HM</th></tr>
                </thead>
                <tbody>
                  ${selected.splits.map((sp) => `
                    <tr>
                      <td>${sp.splitNumber}</td>
                      <td>${fmtDec((sp.distanceMeters || 0) / 1000, 2)} km</td>
                      <td>${fmtDurSec(sp.durationSeconds)}</td>
                      <td><strong>${isCycling ? `${sp.avgPowerWatts || "–"} W` : fmtPace(sp.avgPaceSecPerKm)}</strong></td>
                      <td>${sp.avgHeartRate || "–"}</td>
                      <td>${sp.elevationDeltaMeters > 0 ? "+" : ""}${sp.elevationDeltaMeters || 0} m</td>
                    </tr>
                  `).join("")}
                </tbody>
              </table>
            </div>
          </div>
        ` : ""}
      </div>
    `;
  }

  el.innerHTML = `
    <div class="activities-grid">
      <div class="card stack-sm activities-list-card">
        <input type="search" class="field-input" id="actSearchInput" placeholder="Aktivität suchen…" value="${esc(state.activitySearch || "")}" />
        <div class="filter-chips">
          ${[["ALL", "Alle"], ["RUNNING", "Laufen"], ["CYCLING", "Rad"], ["STRENGTH", "Kraft"], ["OTHER", "Sonstige"]].map(([k, lbl]) => `
            <button type="button" class="chip-pill ${filter === k ? "active" : ""}" data-act-filter="${k}">${lbl}</button>
          `).join("")}
        </div>
        <div class="act-scroll-list">
          ${filtered.map((a) => {
            const info = sportInfo(a.sportType);
            const km = (a.distanceMeters || 0) / 1000;
            const isSel = selected && a.activityId === selected.activityId;
            return `
              <button type="button" class="act-list-item ${isSel ? "active" : ""}" data-select-act="${a.activityId}" style="--act-c:${info.color}">
                <div class="sport-icon-box" style="background:color-mix(in srgb,${info.color} 16%,transparent);color:${info.color}">
                  <span class="material-symbols-rounded">${info.icon}</span>
                </div>
                <div class="day-info">
                  <div class="w-title">${esc(a.name)}</div>
                  <div class="w-meta tnum">${esc(a.date)} · ${Math.round((a.durationSeconds || 0) / 60)}m${km >= 0.1 ? ` · ${fmtDec(km, 1)} km` : ""}${a.avgHeartRate > 0 ? ` · ${a.avgHeartRate} bpm` : ""}</div>
                </div>
                <span class="badge badge-muted tnum">${a.trainingLoad || a.cardioLoadGoogle || 0}</span>
              </button>
            `;
          }).join("")}
        </div>
      </div>
      <div>${detailHtml}</div>
    </div>
  `;

  el.querySelector("#actSearchInput")?.addEventListener("input", (e) => {
    actions.onActivitySearch(e.target.value);
  });
  el.querySelectorAll("[data-act-filter]").forEach((btn) => {
    btn.addEventListener("click", () => actions.onActivityFilter(btn.dataset.actFilter));
  });
  el.querySelectorAll("[data-select-act]").forEach((btn) => {
    btn.addEventListener("click", () => actions.onSelectActivity(Number(btn.dataset.selectAct)));
  });

  if (selected) {
    const validGps = (selected.gpsTrack || []).filter((p) => p.lat && p.lon && (p.lat !== 0 || p.lon !== 0));
    if (validGps.length >= 2) {
      const info = sportInfo(selected.sportType);
      const mapEl = el.querySelector("#activityLeafletMap");
      const activeMetric = state.routeColorMetric || "PACE";
      const floors = (state.data.healthSnapshot || {}).hrZoneFloors;
      mountLeafletRouteMap(mapEl, validGps, activeMetric, info.key === "CYCLING", floors);
      el.querySelectorAll("[data-map-metric]").forEach((btn) => {
        btn.addEventListener("click", () => {
          state.routeColorMetric = btn.dataset.mapMetric;
          renderActivitiesTab(el, state, actions);
        });
      });
    } else if (window.__gpActMap) {
      try { window.__gpActMap.remove(); } catch {}
      window.__gpActMap = null;
    }
  }
}

// ============================================================
// RUNNING DYNAMICS LONGITUDINAL EVALUATION HELPERS
// ============================================================
function rdAvg(vals) {
  return vals.length ? vals.reduce((a, b) => a + b, 0) / vals.length : null;
}

function rdDelta(vals) {
  if (vals.length < 4) return null;
  const recentN = Math.min(5, Math.floor(vals.length / 2));
  const recent = vals.slice(-recentN);
  const earlier = vals.slice(0, -recentN);
  if (!earlier.length) return null;
  return rdAvg(recent) - rdAvg(earlier);
}

function rdCadenceRating(v) {
  if (v >= 183) return ["Elite", "var(--violet)"];
  if (v >= 174) return ["Gut", "var(--emerald)"];
  if (v >= 164) return ["Mittel", "var(--orange)"];
  return ["Niedrig", "var(--crimson)"];
}

function rdGctRating(v) {
  if (v < 208) return ["Elite", "var(--violet)"];
  if (v < 240) return ["Gut", "var(--cyan)"];
  if (v < 272) return ["Mittel", "var(--emerald)"];
  if (v < 305) return ["Hoch", "var(--orange)"];
  return ["Lang", "var(--crimson)"];
}

function rdBalanceRating(v) {
  const d = Math.abs(v - 50);
  if (d <= 0.7) return ["Symmetrisch", "var(--emerald)"];
  if (d <= 1.5) return [v > 50 ? "Leicht L" : "Leicht R", "var(--amber)"];
  return ["Asymmetrisch", "var(--crimson)"];
}

function rdVrRating(v) {
  if (v < 6.1) return ["Exzellent", "var(--violet)"];
  if (v < 7.4) return ["Gut", "var(--cyan)"];
  if (v < 8.6) return ["Mittel", "var(--emerald)"];
  if (v < 10.1) return ["Hoch", "var(--orange)"];
  return ["Niedr. Eff.", "var(--crimson)"];
}

function rdVoRating(v) {
  if (v < 6.7) return ["Elite", "var(--violet)"];
  if (v < 8.3) return ["Gut", "var(--cyan)"];
  if (v < 10.0) return ["Mittel", "var(--emerald)"];
  if (v < 11.5) return ["Hoch", "var(--orange)"];
  return ["Stark", "var(--crimson)"];
}

function computeRunningDynamicsWeb(acts, rangeDays) {
  const allRuns = (acts || [])
    .filter((a) => String(a.sportType || "").toUpperCase().includes("RUN") && (a.avgCadence > 0 || a.avgGroundContactTimeMs > 0 || a.avgVerticalRatioPct > 0))
    .sort((a, b) => String(a.date || "").localeCompare(String(b.date || "")));
  if (allRuns.length < 2) return null;

  let usedFallbackAll = false;
  let runs = allRuns;
  if (rangeDays > 0) {
    const latestIso = allRuns[allRuns.length - 1].date;
    const latestMs = Date.parse(latestIso);
    if (Number.isFinite(latestMs)) {
      const cutoffMs = latestMs - rangeDays * 86400000;
      const inRange = allRuns.filter((r) => Date.parse(r.date) >= cutoffMs);
      if (inRange.length >= 2) runs = inRange;
      else usedFallbackAll = true;
    }
  }

  const pickPos = (fn) => runs.map(fn).map(Number).filter((v) => Number.isFinite(v) && v > 0);
  const cadVals = pickPos((r) => r.avgCadence);
  const gctVals = pickPos((r) => r.avgGroundContactTimeMs);
  const balVals = pickPos((r) => r.avgGroundContactBalanceLeft);
  const vrVals = pickPos((r) => r.avgVerticalRatioPct);
  const voVals = pickPos((r) => r.avgVerticalOscillationCm);
  const strideVals = pickPos((r) => (r.avgStrideLengthCm || 0) / 100);

  const avgCad = rdAvg(cadVals), dCad = rdDelta(cadVals);
  const avgGct = rdAvg(gctVals), dGct = rdDelta(gctVals);
  const avgBal = rdAvg(balVals), dBal = rdDelta(balVals);
  const avgVr = rdAvg(vrVals), dVr = rdDelta(vrVals);
  const avgVo = rdAvg(voVals), dVo = rdDelta(voVals);
  const avgStride = rdAvg(strideVals), dStride = rdDelta(strideVals);

  const tiles = [];
  if (avgCad != null) {
    const [lbl, col] = rdCadenceRating(avgCad);
    const dt = dCad == null ? null : Math.abs(dCad) < 1 ? "stabil" : `${dCad > 0 ? "+" : "−"}${Math.round(Math.abs(dCad))} spm`;
    const dc = dCad == null || Math.abs(dCad) < 1 ? "var(--text-muted)" : dCad > 0 ? "var(--emerald)" : "var(--amber)";
    tiles.push({ label: "Ø Kadenz", val: `${Math.round(avgCad)} spm`, rating: lbl, rColor: col, delta: dt, dColor: dc });
  }
  if (avgGct != null) {
    const [lbl, col] = rdGctRating(avgGct);
    const dt = dGct == null ? null : Math.abs(dGct) < 2 ? "stabil" : `${dGct > 0 ? "+" : "−"}${Math.round(Math.abs(dGct))} ms`;
    const dc = dGct == null || Math.abs(dGct) < 2 ? "var(--text-muted)" : dGct < 0 ? "var(--emerald)" : "var(--amber)";
    tiles.push({ label: "Ø BKZ", val: `${Math.round(avgGct)} ms`, rating: lbl, rColor: col, delta: dt, dColor: dc });
  }
  if (avgBal != null) {
    const [lbl, col] = rdBalanceRating(avgBal);
    let dt = null, dc = "var(--text-muted)";
    if (dBal != null && balVals.length >= 4) {
      const n = Math.min(5, Math.floor(balVals.length / 2));
      const imp = Math.abs(rdAvg(balVals.slice(0, -n)) - 50) - Math.abs(rdAvg(balVals.slice(-n)) - 50);
      if (Math.abs(imp) < 0.2) dt = `Δ ${fmtDec(Math.abs(avgBal - 50), 1)}%`;
      else if (imp > 0) { dt = "symmetrischer"; dc = "var(--emerald)"; }
      else { dt = "unrunder"; dc = "var(--amber)"; }
    }
    tiles.push({ label: "Ø Balance", val: `${fmtDec(avgBal, 1)}% L`, rating: lbl, rColor: col, delta: dt, dColor: dc });
  }
  if (avgVr != null) {
    const [lbl, col] = rdVrRating(avgVr);
    const dt = dVr == null ? null : Math.abs(dVr) < 0.15 ? "stabil" : `${dVr > 0 ? "+" : "−"}${fmtDec(Math.abs(dVr), 1)}%`;
    const dc = dVr == null || Math.abs(dVr) < 0.15 ? "var(--text-muted)" : dVr < 0 ? "var(--emerald)" : "var(--amber)";
    tiles.push({ label: "Vert. Verhältnis", val: `${fmtDec(avgVr, 1)}%`, rating: lbl, rColor: col, delta: dt, dColor: dc });
  }
  if (avgVo != null) {
    const [lbl, col] = rdVoRating(avgVo);
    const dt = dVo == null ? null : Math.abs(dVo) < 0.15 ? "stabil" : `${dVo > 0 ? "+" : "−"}${fmtDec(Math.abs(dVo), 1)} cm`;
    const dc = dVo == null || Math.abs(dVo) < 0.15 ? "var(--text-muted)" : dVo < 0 ? "var(--emerald)" : "var(--amber)";
    tiles.push({ label: "Vert. Bewegung", val: `${fmtDec(avgVo, 1)} cm`, rating: lbl, rColor: col, delta: dt, dColor: dc });
  }
  if (avgStride != null) {
    const dt = dStride == null ? null : Math.abs(dStride) < 0.02 ? "stabil" : `${dStride > 0 ? "+" : "−"}${fmtDec(Math.abs(dStride), 2)} m`;
    const dc = dStride == null || Math.abs(dStride) < 0.02 ? "var(--text-muted)" : dStride > 0 ? "var(--cyan)" : "var(--text-secondary)";
    tiles.push({ label: "Schrittlänge", val: `${fmtDec(avgStride, 2)} m`, rating: "Ø Distanz", rColor: "var(--cyan)", delta: dt, dColor: dc });
  }

  let strength = null;
  if (avgBal != null && Math.abs(avgBal - 50) <= 0.7) strength = `Deine Links/Rechts-Symmetrie ist mit ${fmtDec(avgBal, 1)}% L sehr sauber ausbalanciert`;
  else if (avgVr != null && avgVr < 7.4) strength = `Dein vertikales Verhältnis (${fmtDec(avgVr, 1)}%) zeigt eine starke Laufökonomie`;
  else if (avgCad != null && avgCad >= 174) strength = `Deine Schrittfrequenz (${Math.round(avgCad)} spm) liegt bereits im effizienten Bereich`;
  else if (avgGct != null && avgGct < 272) strength = `Deine Bodenkontaktzeit (${Math.round(avgGct)} ms) ist auf gutem Niveau`;

  let lever = "alle zentralen Laufdynamik-Werte bewegen sich in einem soliden Bereich";
  if (avgCad != null && avgCad < 164) lever = `größter Hebel ist die Kadenz (${Math.round(avgCad)} spm) – leicht kürzere, schnellere Schritte reduzieren meist auch BKZ und vertikale Belastung`;
  else if (avgGct != null && avgGct >= 305) lever = `größter Hebel ist die Bodenkontaktzeit (${Math.round(avgGct)} ms) – mehr Fußgelenks-Steifigkeit und eine etwas höhere Kadenz sparen Energie`;
  else if (avgVr != null && avgVr >= 9.0) lever = `das vertikale Verhältnis (${fmtDec(avgVr, 1)}%) hat noch Potenzial – weniger Auf- und Abbewegung bringt mehr Vortrieb`;
  else if (avgBal != null && Math.abs(avgBal - 50) > 1.5) lever = `die Balance (${fmtDec(avgBal, 1)}% L) zeigt eine leichte Einseitigkeit – einbeinige Stabilität kann helfen`;

  const trends = [];
  if (dCad != null && Math.abs(dCad) >= 2) trends.push(`Kadenz ${dCad > 0 ? "+" : "−"}${Math.round(Math.abs(dCad))} spm`);
  if (dGct != null && Math.abs(dGct) >= 5) trends.push(`BKZ ${dGct > 0 ? "+" : "−"}${Math.round(Math.abs(dGct))} ms`);
  if (dVr != null && Math.abs(dVr) >= 0.3) trends.push(`Vert. Verhältnis ${dVr > 0 ? "+" : "−"}${fmtDec(Math.abs(dVr), 1)}%`);

  let insight = strength ? `${strength}; ${lever}.` : `${lever[0].toUpperCase()}${lever.slice(1)}.`;
  if (trends.length) insight += ` Zuletzt vs. davor: ${trends.join(" · ")}.`;

  return {
    runs,
    usedFallbackAll,
    firstLbl: fmtShortDay(runs[0].date),
    lastLbl: fmtShortDay(runs[runs.length - 1].date),
    tiles,
    insight,
  };
}

// ============================================================
// TAB 4: HISTORIE & TRENDS
// ============================================================
export function renderHistoryTab(el, state, actions) {
  const allHist = getSortedHistory(state.data);
  if (!allHist.length) {
    el.innerHTML = renderEmptySyncCard();
    return;
  }

  const rangeDays = state.historyRangeDays || 30;
  const rdRangeDays = state.rdRangeDays != null ? state.rdRangeDays : 90;
  const slice = [...allHist].slice(0, rangeDays).reverse(); // chronological
  const latest = allHist[0];

  const mkPts = (fn) => slice.map((d) => ({ label: fmtShortDay(d.date), v: fn(d) }));

  // Weekly volume from recentActivities (last 8 weeks)
  const acts = state.data.recentActivities || [];
  const rd = computeRunningDynamicsWeb(acts, rdRangeDays);
  const weekBuckets = new Map();
  const now = new Date();
  for (let w = 7; w >= 0; w--) {
    const mon = new Date(now.getFullYear(), now.getMonth(), now.getDate() - (((now.getDay() + 6) % 7) + w * 7));
    const key = `${mon.getFullYear()}-${String(mon.getMonth() + 1).padStart(2, "0")}-${String(mon.getDate()).padStart(2, "0")}`;
    weekBuckets.set(key, { label: `${mon.getDate()}.${mon.getMonth() + 1}.`, runKm: 0, bikeKm: 0, load: 0 });
  }
  acts.forEach((a) => {
    if (!a.date || a.date.length < 10) return;
    const [y, m, d] = a.date.slice(0, 10).split("-").map(Number);
    const dt = new Date(y, m - 1, d);
    const mon = new Date(dt.getFullYear(), dt.getMonth(), dt.getDate() - ((dt.getDay() + 6) % 7));
    const key = `${mon.getFullYear()}-${String(mon.getMonth() + 1).padStart(2, "0")}-${String(mon.getDate()).padStart(2, "0")}`;
    const b = weekBuckets.get(key);
    if (!b) return;
    const sp = sportInfo(a.sportType).key;
    const km = (a.distanceMeters || 0) / 1000;
    if (sp === "RUNNING") b.runKm += km;
    else if (sp === "CYCLING") b.bikeKm += km;
    b.load += (a.trainingLoad || a.cardioLoadGoogle || 0);
  });
  const weekArr = Array.from(weekBuckets.values());

  el.innerHTML = `
    <div class="stack-lg">
      <div class="card history-toolbar">
        <div>
          <h2 class="card-title">Trends &amp; Langzeitverlauf</h2>
          <div class="card-sub">${slice.length} Tage · ${acts.length} synchronisierte Aktivitäten</div>
        </div>
        <div class="range-switch">
          ${[7, 30, 90].map((r) => `<button type="button" class="range-btn ${rangeDays === r ? "active" : ""}" data-range="${r}">${r}T</button>`).join("")}
        </div>
      </div>

      <div class="grid-2">
        <div class="card">
          <h3 class="chart-title">Trainingsbereitschaft</h3>
          ${renderTrendChart({ id: "t-ready", points: mkPts((d) => d.trainingReadinessScore > 0 ? d.trainingReadinessScore : null), color: "var(--emerald)", unit: "/100", forceMin: 0, forceMax: 100 })}
        </div>
        <div class="card">
          <h3 class="chart-title">HRV-Status &amp; Baseline-Korridor</h3>
          ${renderTrendChart({
            id: "t-hrv",
            points: mkPts((d) => d.hrvNightlyAvg > 0 ? d.hrvNightlyAvg : null),
            color: "var(--violet)",
            unit: "ms",
            corridor: { low: latest.hrvBaselineBalancedLow || 37, high: latest.hrvBaselineBalancedUpper || 56 },
          })}
        </div>
        <div class="card">
          <h3 class="chart-title">Schlafscore</h3>
          ${renderTrendChart({ id: "t-sleep", points: mkPts((d) => d.sleepScore > 0 ? d.sleepScore : null), color: "var(--indigo)", unit: "/100", forceMin: 0, forceMax: 100 })}
        </div>
        <div class="card">
          <h3 class="chart-title">Ruhepuls</h3>
          ${renderTrendChart({ id: "t-rhr", points: mkPts((d) => d.restingHeartRate > 0 ? d.restingHeartRate : null), color: "var(--crimson)", unit: "bpm" })}
        </div>
        <div class="card">
          <h3 class="chart-title">Akutlast vs. Chronische Last</h3>
          ${renderTrendChart({
            id: "t-load",
            points: mkPts((d) => (d.acuteLoad != null && Number.isFinite(Number(d.acuteLoad)) && Number(d.acuteLoad) >= 0) ? Number(d.acuteLoad) : null),
            primaryLabel: "Akut (7T)",
            secondaryPoints: mkPts((d) => (d.chronicLoad != null && Number.isFinite(Number(d.chronicLoad)) && Number(d.chronicLoad) > 0) ? Number(d.chronicLoad) : null),
            secondaryLabel: "Chronisch (28T)",
            color: "var(--cyan)",
            secondaryColor: "var(--amber)",
            unit: "Load",
            forceMin: 0,
          })}
        </div>
        <div class="card">
          <h3 class="chart-title">VO₂max Trend</h3>
          ${renderTrendChart({ id: "t-vo2", points: mkPts((d) => d.vo2MaxRunning > 0 ? d.vo2MaxRunning : null), color: "var(--emerald)", unit: "ml/kg", decimals: 1 })}
        </div>
        <div class="card">
          <h3 class="chart-title">Körpergewicht</h3>
          ${renderTrendChart({ id: "t-weight", points: mkPts((d) => d.weightKg > 0 ? d.weightKg : null), color: "var(--amber)", unit: "kg", decimals: 1 })}
        </div>
        <div class="card">
          <h3 class="chart-title">Wochenvolumen (Lauf-km · 8 Wochen)</h3>
          ${renderBarChart({
            id: "b-week-run",
            bars: weekArr.map((b) => ({ label: b.label, v: Number(b.runKm.toFixed(1)), extra: `Load ${b.load}` })),
            color: "var(--cyan)",
            unit: "km",
            decimals: 1,
          })}
        </div>
      </div>

      ${rd ? `
        <div class="card history-toolbar">
          <div>
            <h2 class="card-title">Laufdynamik-Auswertung &amp; Verlauf</h2>
            <div class="card-sub">${rd.runs.length} Läufe · ${esc(rd.firstLbl)} – ${esc(rd.lastLbl)}${rd.usedFallbackAll ? " (alle verfügbaren)" : ""}</div>
          </div>
          <div class="range-switch">
            ${[[30, "30T"], [90, "90T"], [0, "Alle"]].map(([r, lbl]) => `<button type="button" class="range-btn ${rdRangeDays === r ? "active" : ""}" data-rd-range="${r}">${lbl}</button>`).join("")}
          </div>
        </div>

        <div class="card stack-sm">
          <div class="kpi-grid-3 tnum">
            ${rd.tiles.map((t) => `
              <div class="kpi-box">
                <div class="kpi-label">${esc(t.label)}</div>
                <div class="kpi-val" style="font-size:16px;">${esc(t.val)}</div>
                <div class="kpi-sub" style="display:flex;gap:8px;align-items:center;flex-wrap:wrap;margin-top:2px;">
                  <strong style="color:${t.rColor}">${esc(t.rating)}</strong>
                  ${t.delta ? `<span style="color:${t.dColor}">${esc(t.delta)}</span>` : ""}
                </div>
              </div>
            `).join("")}
          </div>
          <div class="briefing-tip">${esc(rd.insight)}</div>
        </div>

        <div class="grid-2">
          ${rd.runs.filter((r) => r.avgCadence > 0).length >= 2 ? `
            <div class="card">
              <h3 class="chart-title">Kadenz-Verlauf (spm)</h3>
              ${renderTrendChart({
                id: "t-rd-cad",
                points: rd.runs.filter((r) => r.avgCadence > 0).map((r) => ({ label: fmtShortDay(r.date), v: Number(r.avgCadence) })),
                color: "var(--violet)",
                unit: "spm",
                corridor: { low: 174, high: 183 },
              })}
            </div>
          ` : ""}
          ${rd.runs.filter((r) => r.avgGroundContactTimeMs > 0).length >= 2 ? `
            <div class="card">
              <h3 class="chart-title">Bodenkontaktzeit (BKZ, ms)</h3>
              ${renderTrendChart({
                id: "t-rd-gct",
                points: rd.runs.filter((r) => r.avgGroundContactTimeMs > 0).map((r) => ({ label: fmtShortDay(r.date), v: Number(r.avgGroundContactTimeMs) })),
                color: "var(--orange)",
                unit: "ms",
                corridor: { low: 208, high: 272 },
              })}
            </div>
          ` : ""}
          ${rd.runs.filter((r) => r.avgGroundContactBalanceLeft > 0).length >= 2 ? `
            <div class="card">
              <h3 class="chart-title">BKZ-Balance (% Links)</h3>
              ${renderTrendChart({
                id: "t-rd-bal",
                points: rd.runs.filter((r) => r.avgGroundContactBalanceLeft > 0).map((r) => ({ label: fmtShortDay(r.date), v: Number(r.avgGroundContactBalanceLeft) })),
                primaryLabel: "Balance",
                secondaryPoints: rd.runs.filter((r) => r.avgGroundContactBalanceLeft > 0).map((r) => ({ label: fmtShortDay(r.date), v: 50.0 })),
                secondaryLabel: "Ideal 50%",
                color: "var(--emerald)",
                secondaryColor: "var(--text-muted)",
                unit: "% L",
                decimals: 1,
                corridor: { low: 49.3, high: 50.7 },
              })}
            </div>
          ` : ""}
          ${rd.runs.filter((r) => r.avgVerticalRatioPct > 0).length >= 2 ? `
            <div class="card">
              <h3 class="chart-title">Vertikales Verhältnis (%)</h3>
              ${renderTrendChart({
                id: "t-rd-vr",
                points: rd.runs.filter((r) => r.avgVerticalRatioPct > 0).map((r) => ({ label: fmtShortDay(r.date), v: Number(r.avgVerticalRatioPct) })),
                color: "var(--emerald)",
                unit: "%",
                decimals: 1,
                corridor: { low: 6.1, high: 8.6 },
              })}
            </div>
          ` : ""}
          ${rd.runs.filter((r) => r.avgVerticalOscillationCm > 0).length >= 2 ? `
            <div class="card">
              <h3 class="chart-title">Vertikale Bewegung (cm)</h3>
              ${renderTrendChart({
                id: "t-rd-vo",
                points: rd.runs.filter((r) => r.avgVerticalOscillationCm > 0).map((r) => ({ label: fmtShortDay(r.date), v: Number(r.avgVerticalOscillationCm) })),
                color: "var(--indigo)",
                unit: "cm",
                decimals: 1,
                corridor: { low: 6.7, high: 10.0 },
              })}
            </div>
          ` : ""}
          ${rd.runs.filter((r) => r.avgStrideLengthCm > 0).length >= 2 ? `
            <div class="card">
              <h3 class="chart-title">Schrittlänge-Verlauf (m)</h3>
              ${renderTrendChart({
                id: "t-rd-stride",
                points: rd.runs.filter((r) => r.avgStrideLengthCm > 0).map((r) => ({ label: fmtShortDay(r.date), v: Number((r.avgStrideLengthCm / 100).toFixed(2)) })),
                color: "var(--cyan)",
                unit: "m",
                decimals: 2,
              })}
            </div>
          ` : ""}
        </div>
      ` : ""}
    </div>
  `;

  el.querySelectorAll("[data-range]").forEach((btn) => {
    btn.addEventListener("click", () => actions.onHistoryRange(Number(btn.dataset.range)));
  });
  el.querySelectorAll("[data-rd-range]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.rdRangeDays = Number(btn.dataset.rdRange);
      renderHistoryTab(el, state, actions);
    });
  });
  bindChartTooltips(el);
}

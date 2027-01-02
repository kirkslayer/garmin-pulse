import {
  renderHealthTab,
  renderPerformanceTab,
  renderActivitiesTab,
  renderHistoryTab,
} from "./views.js?v=13";

let weekDragHoverTimer = null;
let globalDragEndBound = false;
function clearWeekDragHoverTimer() {
  if (weekDragHoverTimer) {
    clearTimeout(weekDragHoverTimer);
    weekDragHoverTimer = null;
  }
}

const STORAGE_TOKEN_KEY = "garminpulse_sync_token";
const STORAGE_THEME_KEY = "garminpulse_theme_mode";
const STORAGE_TAB_KEY = "garminpulse_active_tab";

const THEMES = ["auto", "light", "dark"];
const THEME_META = {
  auto: { icon: "brightness_auto", label: "Auto" },
  light: { icon: "light_mode", label: "Hell" },
  dark: { icon: "dark_mode", label: "Dunkel" },
};

const SPORT_GROUPS = [
  { id: "RUNNING", label: "Laufen", icon: "directions_run", accent: "var(--cyan)", presets: [30, 45, 60, 75] },
  { id: "HILLS", label: "Berg", icon: "terrain", accent: "var(--orange)", presets: [30, 40, 45, 60] },
  { id: "CYCLING", label: "Rennrad", icon: "directions_bike", accent: "var(--emerald)", presets: [45, 60, 75, 90, 120] },
  { id: "STRENGTH_TRAINING", label: "Kraft", icon: "fitness_center", accent: "var(--violet)", presets: [20, 30, 45] },
];

const MANUAL_TEMPLATES = [
  { id: "RUN_EASY", sport: "RUNNING", label: "GA1 Grundlagenlauf", defaultMin: 45 },
  { id: "RUN_RECOVERY", sport: "RUNNING", label: "Regeneration & Flush", defaultMin: 30 },
  { id: "RUN_TEMPO", sport: "RUNNING", label: "GA2 Tempolauf", defaultMin: 45 },
  { id: "RUN_THRESHOLD", sport: "RUNNING", label: "Schwellenintervalle", defaultMin: 50 },
  { id: "RUN_VO2MAX", sport: "RUNNING", label: "VO2max Intervalle", defaultMin: 45 },
  { id: "RUN_LONG", sport: "RUNNING", label: "Langer Dauerlauf", defaultMin: 75 },
  { id: "HILL_SPRINTS", sport: "HILLS", label: "Hügel-Sprints", defaultMin: 35 },
  { id: "HILL_INTERVALS", sport: "HILLS", label: "Bergintervalle", defaultMin: 42 },
  { id: "HILL_FARTLEK", sport: "HILLS", label: "Hügel-Fahrtspiel", defaultMin: 45 },
  { id: "BIKE_RECOVERY", sport: "CYCLING", label: "Coffee Ride (Z1)", defaultMin: 45 },
  { id: "BIKE_GA1", sport: "CYCLING", label: "Rennrad GA1 Ausfahrt", defaultMin: 75 },
  { id: "BIKE_CADENCE", sport: "CYCLING", label: "Kadenz-Spiel", defaultMin: 60 },
  { id: "BIKE_SWEETSPOT", sport: "CYCLING", label: "Sweet-Spot", defaultMin: 70 },
  { id: "STRENGTH_CORE", sport: "STRENGTH_TRAINING", label: "Core & LWS-Stabilität", defaultMin: 30 },
  { id: "STRENGTH_LEGS", sport: "STRENGTH_TRAINING", label: "Einbein-Kraft", defaultMin: 30 },
  { id: "STRENGTH_MOBILITY", sport: "STRENGTH_TRAINING", label: "Hüft-Mobility", defaultMin: 25 },
];

const appState = {
  activeTab: localStorage.getItem(STORAGE_TAB_KEY) || "health",
  data: null,
  selectedDate: toIsoDate(new Date()),
  selectedHealthDate: null,
  selectedWorkoutId: null,
  currentMonday: getMonday(new Date()),
  draggingWorkoutId: null,
  addDate: null,
  addSport: "RUNNING",
  addTemplate: "RUN_EASY",
  addDuration: 45,
  historyRangeDays: 30,
  activityFilter: "ALL",
  activitySearch: "",
  selectedActivityId: null,
  coachSubTab: "plan",
  suggestionsOpen: false,
  suggestionSport: "RUNNING",
  chatMessages: [],
  chatBusy: false,
};

const timerState = {
  active: false,
  plannedItem: null,
  steps: [],
  idx: 0,
  stepTotal: 0,
  remaining: 0,
  isReady: true,
  readyRemaining: 3,
  isPaused: false,
  isFinished: false,
  elapsed: 0,
  soundEnabled: true,
  intervalId: null,
};

// ---------------- Utilities ----------------
function toIsoDate(d) {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}

function parseIsoDate(s) {
  const [y, m, d] = s.split("-").map(Number);
  return new Date(y, m - 1, d);
}

function addDays(d, days) {
  const copy = new Date(d.getTime());
  copy.setDate(copy.getDate() + days);
  return copy;
}

function getMonday(d) {
  const copy = new Date(d.getFullYear(), d.getMonth(), d.getDate());
  const day = copy.getDay();
  const diff = day === 0 ? -6 : 1 - day;
  copy.setDate(copy.getDate() + diff);
  return copy;
}

function shortDow(d) {
  return ["So", "Mo", "Di", "Mi", "Do", "Fr", "Sa"][d.getDay()];
}

function fmtShortDate(iso) {
  if (!iso) return "";
  const d = parseIsoDate(iso);
  return `${shortDow(d)} ${d.getDate()}.${d.getMonth() + 1}.`;
}

function fmtMonthRange(mon) {
  const sun = addDays(mon, 6);
  const f = (dt) => dt.toLocaleDateString("de-AT", { day: "numeric", month: "short" });
  return `${f(mon)} – ${f(sun)}`;
}

function fmtMmSs(sec) {
  const s = Math.max(0, Math.round(sec));
  return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, "0")}`;
}

function fmtHoursMin(min) {
  if (min < 60) return `${min} Min`;
  const h = Math.floor(min / 60);
  const m = min % 60;
  return m === 0 ? `${h}h` : `${h}h ${m}m`;
}

function esc(str) {
  return String(str ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;");
}

// ---------------- Sport, Color & Distance Parity with Android ----------------
function matchesPlannedSport(actSport, planSport) {
  const act = (actSport || "").toUpperCase();
  const plan = (planSport || "").toUpperCase();
  if (plan.includes("CYCL") || plan.includes("BIKE") || plan.includes("RIDE")) {
    return ["CYCL", "BIKE", "BIKING", "RIDE", "GRAVEL"].some((k) => act.includes(k));
  }
  if (plan.includes("STRENGTH") || plan.includes("CORE") || plan.includes("MOBILITY")) {
    return ["STRENGTH", "WEIGHT", "YOGA", "PILATES", "CORE", "FITNESS_EQUIPMENT", "MOBILITY"].some((k) => act.includes(k));
  }
  if (plan.includes("RUN")) {
    return act.includes("RUN") && !act.includes("WALK") && !act.includes("HIKE");
  }
  return plan.length >= 4 ? act.includes(plan.slice(0, 4)) : act === plan;
}

function sportMeta(sportType) {
  const s = (sportType || "").toUpperCase();
  if (s.includes("CYCL") || s.includes("BIKE") || s.includes("RIDE")) {
    return { icon: "directions_bike", label: "Rad" };
  }
  if (s.includes("STRENGTH") || s.includes("WEIGHT")) {
    return { icon: "fitness_center", label: "Kraft" };
  }
  return { icon: "directions_run", label: "Lauf" };
}

function workoutCategoryColor(workout, isRaceDay = false) {
  const sport = (workout.sportType || "").toUpperCase();
  const focus = (workout.focusCategory || "").toLowerCase();
  const title = (workout.title || "").toLowerCase();
  const isStrength = sport.includes("STRENGTH") || sport.includes("WEIGHT");
  const isCycling = sport.includes("CYCL") || sport.includes("BIKE") || sport.includes("RIDE");
  if (isStrength) return "var(--violet)";
  if (isRaceDay || ["wettkampf", "vo2", "anaerob"].some((k) => focus.includes(k)) || title.includes("vo2")) return "var(--crimson)";
  if (isCycling) {
    if (["schwelle", "over-under", "berg", "intervall"].some((k) => focus.includes(k))) return "var(--orange)";
    if (["kraftausdauer", "sweet", "tempo", "ga2"].some((k) => focus.includes(k))) return "var(--amber)";
    if (["regeneration", "erholung", "taper"].some((k) => focus.includes(k)) || title.includes("coffee")) return "var(--zone-1)";
    return "var(--readiness)";
  }
  if (focus.includes("long run") || title.includes("langer dauerlauf") || title.includes("sandwich")) return "var(--indigo)";
  if (["kraftausdauer", "schwelle", "intervall", "fahrtspiel", "over-under", "hügel"].some((k) => focus.includes(k)) || title.includes("pyramide")) return "var(--orange)";
  if (["tempo", "ga2", "ökonomie", "progression", "wechseltempo"].some((k) => focus.includes(k))) return "var(--emerald)";
  if (["regeneration", "recovery", "erholung", "flush", "entlastung", "taper"].some((k) => focus.includes(k)) || title.includes("shakeout")) return "var(--zone-1)";
  return "var(--cyan)";
}

function phaseColor(phase) {
  switch (phase) {
    case "BUILD": return "var(--zone-3)";
    case "PEAK": return "var(--zone-4)";
    case "TAPER": return "var(--violet)";
    default: return "var(--zone-2)";
  }
}

function zoneColor(zone, phase, isStrength) {
  if (isStrength) {
    const p = (phase || "").toUpperCase();
    if (p === "WARMUP" || p === "COOLDOWN") return "var(--zone-2)";
    if (p === "RECOVERY") return "var(--zone-1)";
    return "var(--violet)";
  }
  return ["var(--zone-1)", "var(--zone-1)", "var(--zone-2)", "var(--zone-3)", "var(--zone-4)", "var(--zone-5)"][Math.min(5, Math.max(1, zone || 1))];
}

function estimateCyclingSpeedKmh(activities) {
  const speeds = (activities || [])
    .filter((a) => {
      const st = (a.sportType || "").toUpperCase();
      return (st.includes("CYCL") || st.includes("BIKE") || st.includes("RIDE")) && a.distanceMeters >= 5000 && a.avgSpeedKmh >= 14 && a.avgSpeedKmh <= 45;
    })
    .slice(0, 15)
    .map((a) => a.avgSpeedKmh)
    .sort((a, b) => a - b);
  if (!speeds.length) return 27.0;
  const mid = Math.floor(speeds.length / 2);
  const med = speeds.length % 2 === 1 ? speeds[mid] : (speeds[mid - 1] + speeds[mid]) / 2;
  return Math.min(38, Math.max(18, med));
}

function estimateStepDistanceKm(step, sportType, activities) {
  const s = (sportType || "").toUpperCase();
  if (s.includes("STRENGTH") || !step.durationSeconds) return null;
  if (s.includes("CYCL") || s.includes("BIKE") || s.includes("RIDE")) {
    const base = estimateCyclingSpeedKmh(activities);
    const mul = { 1: 0.88, 2: 1.0, 3: 1.08, 4: 1.14 }[step.targetHrZone] ?? 1.18;
    const km = (step.durationSeconds / 3600) * base * mul;
    return km >= 0.03 ? km : null;
  }
  const paceText = step.targetPaceOrPower || "";
  let paceSec = { 1: 375, 2: 345, 3: 315, 4: 295 }[step.targetHrZone] ?? 270;
  if (/gehen|walk/i.test(paceText)) {
    paceSec = 630;
  } else {
    const matches = [...paceText.matchAll(/(\d+):(\d{2})/g)];
    if (matches.length) {
      paceSec = matches.reduce((acc, m) => acc + Number(m[1]) * 60 + Number(m[2]), 0) / matches.length;
      paceSec = Math.min(900, Math.max(180, paceSec));
    }
  }
  const km = step.durationSeconds / paceSec;
  return km >= 0.03 ? km : null;
}

function formatDistLabel(km, isCycling) {
  if (km == null) return null;
  if (km < 1.0) {
    const step = isCycling ? 50 : 10;
    const meters = Math.max(1, Math.round((km * 1000) / step)) * step;
    return `~${meters} m`;
  }
  if ((isCycling && km >= 10) || km >= 25) return `~${Math.round(km)} km`;
  return `~${km.toFixed(1).replace(".", ",")} km`;
}

function formatWorkoutDist(workout, activities) {
  const s = (workout.sportType || "").toUpperCase();
  if (s.includes("STRENGTH")) return null;
  const isCycling = s.includes("CYCL") || s.includes("BIKE") || s.includes("RIDE");
  const total = (workout.steps || []).reduce((acc, stp) => acc + (estimateStepDistanceKm(stp, s, activities) || 0), 0);
  if (total < (isCycling ? 0.5 : 0.3)) return null;
  return formatDistLabel(total, isCycling);
}

// Repeat-loop grouping (exact parity with Kotlin groupWorkoutStepsIntoBlocks)
function normalizeRepeatTitle(title) {
  const raw = (title || "").trim();
  let cleaned = raw
    .replace(/\s*\((\d+)\/(\d+)\)/g, (m, aStr, bStr) => {
      const a = Number(aStr), b = Number(bStr);
      return (a >= 1 && a <= b && b <= 30) ? "" : m;
    })
    .replace(/\s*\b(\d+)\/(\d+)\b/g, (m, aStr, bStr) => {
      const a = Number(aStr), b = Number(bStr);
      return (a >= 1 && a <= b && b <= 30) ? "" : m;
    })
    .replace(/\s*(?:#\d+|Nr\.?\s*\d+|Satz\s+\d+|Wdh\.?\s*\d+|Runde\s+\d+|Set\s+\d+|Rep\s+\d+)\s*$/i, "")
    .replace(/\s{2,}/g, " ")
    .replace(/[-·:\s]+$/, "")
    .trim();

  const trailingMatch = cleaned.match(/^(.+?)\s+(?:\(\d{1,2}\)|\d{1,2}\.?)\s*$/);
  if (trailingMatch) {
    const prefix = trailingMatch[1].trimEnd();
    const letterCount = (prefix.match(/[A-Za-zÄÖÜäöüß]/g) || []).length;
    const isProtectedWord = /(?:^|[\s(])(?:zone|z|ga|typ|phase|stufe|level|rpe|grad|teil)$/i.test(prefix);
    const isTrailingOp = /(?:[-–/×]|(?:^|\s)x)$/i.test(prefix);
    if (letterCount >= 2 && !isProtectedWord && !isTrailingOp) {
      cleaned = prefix.replace(/[-·:\s]+$/, "").trim();
    }
  }

  return cleaned.replace(/\s{2,}/g, " ").replace(/[-·:\s]+$/, "").trim() || raw;
}

function stepSig(s) {
  return [
    (s.phase || "").toUpperCase(),
    normalizeRepeatTitle(s.title).toLowerCase(),
    s.durationSeconds,
    s.targetHrZone,
    s.targetHrBpmMin,
    s.targetHrBpmMax,
    (s.targetPaceOrPower || "").trim(),
    Boolean(s.waitForLapPress),
  ].join("|");
}

function groupStepsIntoBlocks(steps) {
  if (!steps || !steps.length) return [];
  const sigs = steps.map(stepSig);
  const out = [];
  let i = 0;
  while (i < steps.length) {
    const ph = (steps[i].phase || "").toUpperCase();
    if (ph === "WARMUP" || ph === "COOLDOWN") {
      out.push({ type: "single", step: steps[i], idx: i });
      i++;
      continue;
    }
    let bestPat = 0, bestReps = 0, bestConsumed = 0, bestOmit = false;
    const maxPat = Math.min(6, steps.length - i - 1);
    for (let pat = 1; pat <= maxPat; pat++) {
      let hasBoundary = false;
      for (let k = 0; k < pat; k++) {
        const kp = (steps[i + k].phase || "").toUpperCase();
        if (kp === "WARMUP" || kp === "COOLDOWN") { hasBoundary = true; break; }
      }
      if (hasBoundary) continue;
      let full = 1;
      while (i + (full + 1) * pat <= steps.length) {
        let ok = true;
        for (let k = 0; k < pat; k++) {
          if (sigs[i + full * pat + k] !== sigs[i + k]) { ok = false; break; }
        }
        if (ok) full++; else break;
      }
      let reps = full, consumed = full * pat, omit = false;
      if (pat >= 2 && (steps[i + pat - 1].phase || "").toUpperCase() === "RECOVERY" && i + full * pat + (pat - 1) <= steps.length) {
        let ok = true;
        for (let k = 0; k < pat - 1; k++) {
          if (sigs[i + full * pat + k] !== sigs[i + k]) { ok = false; break; }
        }
        if (ok) { reps = full + 1; consumed = full * pat + (pat - 1); omit = true; }
      }
      if (reps >= 2 && (consumed > bestConsumed || (consumed === bestConsumed && pat < bestPat))) {
        bestPat = pat; bestReps = reps; bestConsumed = consumed; bestOmit = omit;
      }
    }
    if (bestReps >= 2 && bestConsumed > 0) {
      const indices = Array.from({ length: bestConsumed }, (_, k) => i + k);
      out.push({
        type: "loop",
        repeatCount: bestReps,
        patternSteps: steps.slice(i, i + bestPat).map((s) => ({ ...s, title: normalizeRepeatTitle(s.title) })),
        indices,
        totalDurationSeconds: indices.reduce((a, idx) => a + (steps[idx].durationSeconds || 0), 0),
        omitLast: bestOmit,
      });
      i += bestConsumed;
    } else {
      out.push({ type: "single", step: steps[i], idx: i });
      i++;
    }
  }
  return out;
}

// ---------------- Theme ----------------
function applyTheme(mode) {
  document.documentElement.setAttribute("data-theme", mode);
  localStorage.setItem(STORAGE_THEME_KEY, mode);
  const meta = THEME_META[mode] || THEME_META.auto;
  document.getElementById("themeIconRail").textContent = meta.icon;
  document.getElementById("themeLabelRail").textContent = meta.label;
  document.getElementById("themeIconTop").textContent = meta.icon;
}

function cycleTheme() {
  const cur = localStorage.getItem(STORAGE_THEME_KEY) || "auto";
  const next = THEMES[(THEMES.indexOf(cur) + 1) % THEMES.length];
  applyTheme(next);
}

// ---------------- API ----------------
function getToken() {
  return localStorage.getItem(STORAGE_TOKEN_KEY) || "";
}

function showBanner(text) {
  document.getElementById("statusBannerText").textContent = text;
  document.getElementById("statusBanner").classList.remove("hidden");
}

async function apiFetch(path, options = {}) {
  const headers = { "Content-Type": "application/json", ...(options.headers || {}) };
  const token = getToken();
  if (token) headers["X-Sync-Token"] = token;
  const resp = await fetch(path, { ...options, headers });
  if (resp.status === 401) {
    document.getElementById("tokenModal").classList.remove("hidden");
    throw new Error("Bitte Sync-Token eingeben.");
  }
  if (!resp.ok) {
    const errText = await resp.text();
    let detail = errText;
    try { detail = JSON.parse(errText).detail || errText; } catch {}
    throw new Error(detail || `HTTP ${resp.status}`);
  }
  return resp.json();
}

async function loadState() {
  const btn = document.getElementById("refreshBtn");
  btn.classList.add("spinning");
  try {
    appState.data = await apiFetch("/api/state");
    if (!appState.selectedWorkoutId) {
      const todayW = (appState.data.plannedWorkouts || []).find((w) => w.scheduledDate === appState.selectedDate);
      if (todayW) appState.selectedWorkoutId = todayW.id;
    }
    render();
  } catch (err) {
    showBanner(err.message);
  } finally {
    btn.classList.remove("spinning");
  }
}

// ---------------- Render ----------------
const TAB_TITLES = {
  health: "Heute & Gesundheit",
  performance: "Fitness & Leistung",
  activities: "Aktivitäten",
  history: "Historie & Trends",
  coach: "KI-Coach & Trainingsplan",
};

function render() {
  const d = appState.data;
  if (!d) return;
  if (!TAB_TITLES[appState.activeTab]) appState.activeTab = "health";
  localStorage.setItem(STORAGE_TAB_KEY, appState.activeTab);

  const sub = document.getElementById("syncSubtitle");
  const histCount = (d.healthHistory || []).length;
  const actCount = (d.recentActivities || []).length;
  if (d.updatedAt > 0) {
    const dt = new Date(d.updatedAt);
    sub.textContent = `Sync: ${dt.toLocaleDateString("de-AT")} ${dt.toLocaleTimeString("de-AT", { hour: "2-digit", minute: "2-digit" })} (${d.updatedBy || "Server"})${histCount ? ` · ${histCount} Tage · ${actCount} Aktiv.` : ""}`;
  } else {
    sub.textContent = "Bereit · Warte auf ersten App-Sync";
  }

  document.getElementById("tabHealth").classList.toggle("hidden", appState.activeTab !== "health");
  document.getElementById("tabPerformance").classList.toggle("hidden", appState.activeTab !== "performance");
  document.getElementById("tabActivities").classList.toggle("hidden", appState.activeTab !== "activities");
  document.getElementById("tabHistory").classList.toggle("hidden", appState.activeTab !== "history");
  document.getElementById("tabCoach").classList.toggle("hidden", appState.activeTab !== "coach");
  document.getElementById("pageTitle").textContent = TAB_TITLES[appState.activeTab] || "GarminPulse";
  document.querySelectorAll("[data-tab]").forEach((el) => {
    el.classList.toggle("active", el.getAttribute("data-tab") === appState.activeTab);
  });

  const viewActions = {
    onSelectHealthDate: (dateStr) => { appState.selectedHealthDate = dateStr; render(); },
    onSwitchTab: (tab) => { appState.activeTab = tab; render(); },
    onOpenActivity: (actId) => { appState.selectedActivityId = actId; appState.activeTab = "activities"; render(); },
    onOpenPlannedWorkout: (dateStr, workoutId) => {
      appState.selectedDate = dateStr;
      appState.selectedWorkoutId = workoutId || null;
      appState.currentMonday = getMonday(parseIsoDate(dateStr));
      appState.activeTab = "coach";
      appState.coachSubTab = "plan";
      render();
    },
    onActivitySearch: (q) => {
      appState.activitySearch = q;
      renderActivitiesTab(document.getElementById("tabActivities"), appState, viewActions);
      const inp = document.getElementById("actSearchInput");
      if (inp) { inp.focus(); inp.setSelectionRange(q.length, q.length); }
    },
    onActivityFilter: (f) => { appState.activityFilter = f; render(); },
    onSelectActivity: (id) => { appState.selectedActivityId = id; render(); },
    onHistoryRange: (r) => { appState.historyRangeDays = r; render(); },
    onOpenCoachChat: (prompt) => {
      appState.activeTab = "coach";
      appState.coachSubTab = "chat";
      render();
      if (prompt) sendCoachMessage(prompt);
    },
  };

  if (appState.activeTab === "health") {
    renderHealthTab(document.getElementById("tabHealth"), appState, viewActions);
  } else if (appState.activeTab === "performance") {
    renderPerformanceTab(document.getElementById("tabPerformance"), appState, viewActions);
  } else if (appState.activeTab === "activities") {
    renderActivitiesTab(document.getElementById("tabActivities"), appState, viewActions);
  } else if (appState.activeTab === "history") {
    renderHistoryTab(document.getElementById("tabHistory"), appState, viewActions);
  } else {
    document.querySelectorAll("[data-coach-tab]").forEach((b) => {
      b.classList.toggle("active", b.dataset.coachTab === appState.coachSubTab);
    });
    document.getElementById("planSubView").classList.toggle("hidden", appState.coachSubTab !== "plan");
    document.getElementById("chatSubView").classList.toggle("hidden", appState.coachSubTab !== "chat");
    if (appState.coachSubTab === "plan") {
      renderPlanStatus();
      renderCalendar();
      renderCyclingSettings();
      renderDetails();
      renderSuggestions();
    } else {
      renderCoachChat();
    }
  }
}

function renderCyclingSettings() {
  const el = document.getElementById("cyclingSettingsCard");
  if (!el) return;
  const d = appState.data;
  const mode = d.cyclingGuidanceMode || "HEART_RATE";
  const ftp = d.cyclingFtpWatts || 220;
  el.innerHTML = `
    <div class="section-head" style="margin-bottom:8px;">
      <div>
        <div class="card-title" style="font-size:14px;">Rennrad-Steuerung</div>
        <div class="card-sub">Zielvorgabe für Rad-Workouts</div>
      </div>
      <span class="badge badge-muted tnum">FTP ${ftp} W</span>
    </div>
    <div style="display:flex;gap:8px;flex-wrap:wrap;align-items:center;">
      <div class="range-switch" style="flex:1;min-width:170px;">
        <button type="button" class="range-btn ${mode === "HEART_RATE" ? "active" : ""}" id="cycModeHr">Herzfrequenz</button>
        <button type="button" class="range-btn ${mode === "POWER" ? "active" : ""}" id="cycModePow">Watt (FTP)</button>
      </div>
      <div class="dur-input-wrap" style="padding:3px 10px;">
        <input type="number" class="dur-input tnum" id="ftpInput" min="100" max="500" value="${ftp}" style="width:52px;font-size:14px;" />
        <span style="font-size:11px;">W</span>
      </div>
      <button type="button" class="btn btn-tonal" id="saveCycBtn" style="padding:7px 12px;font-size:11.5px;">Speichern</button>
    </div>
  `;
  let nextMode = mode;
  el.querySelector("#cycModeHr")?.addEventListener("click", () => {
    nextMode = "HEART_RATE";
    el.querySelector("#cycModeHr").classList.add("active");
    el.querySelector("#cycModePow").classList.remove("active");
  });
  el.querySelector("#cycModePow")?.addEventListener("click", () => {
    nextMode = "POWER";
    el.querySelector("#cycModePow").classList.add("active");
    el.querySelector("#cycModeHr").classList.remove("active");
  });
  el.querySelector("#saveCycBtn")?.addEventListener("click", async () => {
    const ftpVal = Math.max(100, Math.min(500, parseInt(el.querySelector("#ftpInput").value, 10) || 220));
    try {
      appState.data = await apiFetch("/api/settings/cycling", {
        method: "PUT",
        body: JSON.stringify({ cyclingGuidanceMode: nextMode, cyclingFtpWatts: ftpVal }),
      });
      showBanner(`Rad-Einstellungen gespeichert (${nextMode === "POWER" ? `Watt · FTP ${ftpVal} W` : "Herzfrequenz"}).`);
      render();
    } catch (err) { showBanner(err.message); }
  });
}

function renderSuggestions() {
  const el = document.getElementById("suggestionsContainer");
  if (!el) return;
  const d = appState.data;
  const ready = d.healthSnapshot?.trainingReadinessScore ?? 65;
  const todayIso = toIsoDate(new Date());
  const bySport = {
    RUNNING: ready < 45
      ? [
          { tpl: "RUN_RECOVERY", title: "Regenerationslauf", meta: "30 Min · Zone 1 · Schonend", dur: 30 },
          { tpl: "RUN_EASY", title: "Kurzer GA1 Lauf", meta: "35 Min · Zone 2 · Locker", dur: 35 },
          { tpl: "STRENGTH_MOBILITY", title: "Hüft-Mobility", meta: "20 Min · Stabi & Lockern", dur: 20 },
        ]
      : [
          { tpl: "RUN_EASY", title: "GA1 Grundlagenlauf", meta: "45 Min · Zone 2 · Empfohlen", dur: 45 },
          { tpl: "RUN_THRESHOLD", title: "Schwellenintervalle", meta: "50 Min · Zone 4 · Reiz", dur: 50 },
          { tpl: "HILL_INTERVALS", title: "Bergintervalle", meta: "42 Min · Hügelkraft", dur: 42 },
        ],
    CYCLING: [
      { tpl: "BIKE_RECOVERY", title: "Coffee Ride (Z1)", meta: "45 Min · Locker rollen", dur: 45 },
      { tpl: "BIKE_GA1", title: "Rennrad GA1 Ausfahrt", meta: "75 Min · Zone 2", dur: 75 },
      { tpl: "BIKE_SWEETSPOT", title: "Sweet-Spot", meta: "70 Min · Zone 3", dur: 70 },
    ],
    STRENGTH_TRAINING: [
      { tpl: "STRENGTH_CORE", title: "Core & LWS-Stabilität", meta: "30 Min · 3 Runden", dur: 30 },
      { tpl: "STRENGTH_LEGS", title: "Einbein-Kraft", meta: "30 Min · 3 Runden", dur: 30 },
      { tpl: "STRENGTH_MOBILITY", title: "Hüft-Mobility", meta: "25 Min · 2–3 Runden", dur: 25 },
    ],
  };
  const opts = bySport[appState.suggestionSport] || bySport.RUNNING;

  el.innerHTML = `
    <div class="card">
      <button type="button" class="collapse-head" id="toggleSuggestionsBtn">
        <div style="text-align:left;">
          <div class="card-title" style="font-size:14px;">Alternative Tagesvorschläge</div>
          <div class="card-sub">3 Optionen passend zur Bereitschaft (${ready}/100)</div>
        </div>
        <span class="material-symbols-rounded">${appState.suggestionsOpen ? "expand_less" : "expand_more"}</span>
      </button>
      ${appState.suggestionsOpen ? `
        <div style="margin-top:10px;display:flex;flex-direction:column;gap:8px;">
          <div class="range-switch">
            ${[["RUNNING", "Laufen"], ["CYCLING", "Rennrad"], ["STRENGTH_TRAINING", "Kraft"]].map(([k, lbl]) => `
              <button type="button" class="range-btn ${appState.suggestionSport === k ? "active" : ""}" data-sug-sport="${k}">${lbl}</button>
            `).join("")}
          </div>
          ${opts.map((o) => `
            <div class="act-row">
              <div>
                <div style="font-size:13px;font-weight:600;">${esc(o.title)}</div>
                <div class="card-sub">${esc(o.meta)}</div>
              </div>
              <button type="button" class="btn btn-tonal" data-apply-sug="${o.tpl}" data-apply-dur="${o.dur}" style="padding:6px 10px;font-size:11.5px;">Für heute</button>
            </div>
          `).join("")}
        </div>
      ` : ""}
    </div>
  `;

  el.querySelector("#toggleSuggestionsBtn")?.addEventListener("click", () => {
    appState.suggestionsOpen = !appState.suggestionsOpen;
    renderSuggestions();
  });
  el.querySelectorAll("[data-sug-sport]").forEach((b) => {
    b.addEventListener("click", () => {
      appState.suggestionSport = b.dataset.sugSport;
      renderSuggestions();
    });
  });
  el.querySelectorAll("[data-apply-sug]").forEach((b) => {
    b.addEventListener("click", async () => {
      try {
        appState.data = await apiFetch("/api/workouts", {
          method: "POST",
          body: JSON.stringify({ date: todayIso, template: b.dataset.applySug, durationMinutes: Number(b.dataset.applyDur) }),
        });
        appState.selectedDate = todayIso;
        appState.selectedWorkoutId = null;
        showBanner("Tagesvorschlag für heute übernommen.");
        render();
      } catch (err) { showBanner(err.message); }
    });
  });
}

function fmtChatMarkdown(raw) {
  let s = esc(raw);
  s = s.replace(/\*\*([^*]+)\*\*/g, "<strong>$1</strong>");
  s = s.replace(/`([^`]+)`/g, "<code>$1</code>");
  s = s.replace(/^\s*[-*]\s+(.+)$/gm, "<li>$1</li>");
  s = s.replace(/(<li>.*<\/li>\n?)+/g, (m) => `<ul>${m}</ul>`);
  s = s.replace(/\n{2,}/g, "</p><p>").replace(/\n/g, "<br>");
  return `<p>${s}</p>`;
}

async function sendCoachMessage(text) {
  const clean = String(text || "").trim();
  if (!clean || appState.chatBusy) return;
  appState.chatMessages.push({ role: "user", text: clean });
  appState.chatBusy = true;
  renderCoachChat();

  try {
    const res = await apiFetch("/api/coach/chat", {
      method: "POST",
      body: JSON.stringify({
        message: clean,
        history: appState.chatMessages.slice(-12, -1),
      }),
    });
    let replyText = res.reply;
    if (res.state) {
      appState.data = res.state;
      const cc = res.calendarChanges || {};
      const parts = [];
      if (cc.restDays > 0) parts.push(`${cc.restDays} Ruhetag${cc.restDays === 1 ? "" : "e"}`);
      if (cc.moved > 0) parts.push(`${cc.moved} verschoben`);
      if (cc.added > 0) parts.push(`${cc.added} Einheit${cc.added === 1 ? "" : "en"} geplant`);
      if (parts.length) {
        const msg = `Kalender aktualisiert: ${parts.join(" · ")}`;
        replyText += `\n\n✓ *${msg}*`;
        showBanner(msg);
      }
      renderPlanStatus();
      renderCalendar();
      renderDetails();
    }
    appState.chatMessages.push({ role: "model", text: replyText, model: res.model });
  } catch (err) {
    appState.chatMessages.push({ role: "model", text: `⚠️ ${err.message}` });
  } finally {
    appState.chatBusy = false;
    renderCoachChat();
  }
}

function renderCoachChat() {
  const el = document.getElementById("chatSubView");
  if (!el) return;
  const gemOk = Boolean(appState.data?.geminiConfigured);
  const quickPrompts = [
    "Wie ist meine heutige Tagesform?",
    "Ich bin krank – plane meine Woche um",
    "Schlag mir ein passendes Training für morgen vor",
    "Analysiere meine letzten 7 Tage Belastung",
  ];

  el.innerHTML = `
    <div class="card chat-shell">
      <div class="section-head">
        <div>
          <h2 class="card-title">KI-Coach</h2>
          <div class="card-sub">${gemOk ? "Verbunden mit Gemini · Kennt deine aktuellen Garmin-Daten & deinen Plan" : "Noch nicht aktiviert: GEMINI_API_KEY auf dem Pi hinterlegen"}</div>
        </div>
        ${appState.chatMessages.length ? `<button type="button" class="btn btn-tonal" id="clearChatBtn" style="padding:6px 10px;font-size:11.5px;">Leeren</button>` : ""}
      </div>

      ${!gemOk ? `
        <div class="card-elevated" style="font-size:12.5px;line-height:1.5;border-left:3px solid var(--amber);">
          <strong>Einrichtung (1×):</strong> Trage in <code>/home/pi/garminpulse-web/.env</code> deine Zeile <code>GEMINI_API_KEY=...</code> ein und starte <code>systemctl --user restart garminpulse-web</code>. Dein Key bleibt damit sicher auf dem Pi.
        </div>
      ` : ""}

      <div class="chat-messages" id="chatMessagesBox">
        ${appState.chatMessages.length ? appState.chatMessages.map((m) => `
          <div class="chat-bubble ${m.role === "user" ? "user" : "model"}">
            <div class="chat-meta">${m.role === "user" ? "Du" : `Coach${m.model ? ` · ${esc(m.model)}` : ""}`}</div>
            <div class="chat-body">${fmtChatMarkdown(m.text)}</div>
          </div>
        `).join("") : `
          <div class="empty-state-card" style="padding:24px 12px;">
            <span class="material-symbols-rounded" style="font-size:36px;color:var(--cyan)">auto_awesome</span>
            <p class="card-sub">Stell eine Frage zu Schlaf, HRV, Trainingssteuerung oder deinen letzten Einheiten.</p>
          </div>
        `}
        ${appState.chatBusy ? `<div class="chat-bubble model"><div class="chat-body">Denke nach…</div></div>` : ""}
      </div>

      <div class="filter-chips">
        ${quickPrompts.map((p) => `<button type="button" class="chip-pill" data-quick-prompt="${esc(p)}">${esc(p)}</button>`).join("")}
      </div>

      <form class="chat-input-row" id="chatForm">
        <input type="text" class="field-input" id="chatInput" placeholder="Frage an deinen Coach…" autocomplete="off" ${appState.chatBusy ? "disabled" : ""} />
        <button type="submit" class="btn btn-cyan" ${appState.chatBusy ? "disabled" : ""}>
          <span class="material-symbols-rounded" style="font-size:18px">send</span>
        </button>
      </form>
    </div>
  `;

  const box = el.querySelector("#chatMessagesBox");
  if (box) box.scrollTop = box.scrollHeight;
  el.querySelector("#clearChatBtn")?.addEventListener("click", () => {
    appState.chatMessages = [];
    renderCoachChat();
  });
  el.querySelectorAll("[data-quick-prompt]").forEach((b) => {
    b.addEventListener("click", () => sendCoachMessage(b.dataset.quickPrompt));
  });
  el.querySelector("#chatForm")?.addEventListener("submit", (e) => {
    e.preventDefault();
    const inp = el.querySelector("#chatInput");
    const val = inp?.value || "";
    if (inp) inp.value = "";
    sendCoachMessage(val);
  });
}

function renderPlanStatus() {
  const el = document.getElementById("planStatusCard");
  const d = appState.data;
  const plan = d.activeTrainingPlan;
  const planned = d.plannedWorkouts || [];
  const acts = d.recentActivities || [];

  if (!plan) {
    el.innerHTML = `
      <div style="display:flex;align-items:center;gap:8px;margin-bottom:6px;">
        <span style="width:8px;height:8px;border-radius:50%;background:var(--emerald);display:inline-block;"></span>
        <span class="card-title">Day-to-Day Modus</span>
      </div>
      <p class="card-sub">${planned.length ? `${planned.length} geplante Einheiten im Kalender` : "Erstelle in der Android-App einen Trainingsplan oder trage hier über + einzelne Trainings ein."}</p>
    `;
    return;
  }

  const todayIso = toIsoDate(new Date());
  const curWk = (plan.weeks || []).find((w) => todayIso >= w.startDate && todayIso <= w.endDate) || plan.weeks?.[0];
  const wkPlanned = curWk ? planned.filter((p) => p.scheduledDate >= curWk.startDate && p.scheduledDate <= curWk.endDate) : [];
  const wkDone = wkPlanned.filter((p) => p.isCompleted || acts.some((a) => a.date === p.scheduledDate && matchesPlannedSport(a.sportType, p.workout.sportType))).length;

  const segs = (plan.weeks || []).map((w) => {
    const c = phaseColor(w.phase);
    const active = curWk && w.weekNumber === curWk.weekNumber;
    const opacity = active ? 1 : w.isDeload ? 0.25 : 0.42;
    return `<div class="phase-seg" data-jump="${esc(w.startDate)}" title="W${w.weekNumber}: ${esc(w.phase)}" style="background:${c};opacity:${opacity}"></div>`;
  }).join("");

  el.innerHTML = `
    <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;">
      <div>
        <div class="badge-row" style="margin-bottom:4px;">
          <span class="badge" style="background:color-mix(in srgb,var(--cyan) 14%,transparent);color:var(--cyan);">${esc(plan.primarySport === "CYCLING" ? "RENNRAD" : "LAUFEN")}</span>
          ${curWk ? `<span class="badge badge-muted">Woche ${curWk.weekNumber}/${plan.totalWeeks}</span>` : ""}
        </div>
        <div class="card-title">${esc(plan.name)}</div>
        <div class="card-sub">${plan.isOpenEnd ? "Offener Plan" : `Ziel: ${fmtShortDate(plan.raceDate)}`}</div>
      </div>
      ${wkPlanned.length ? `<span class="badge badge-muted tnum">${wkDone}/${wkPlanned.length} diese Wo.</span>` : ""}
    </div>
    ${segs ? `<div class="phase-bar">${segs}</div>` : ""}
  `;
  el.querySelectorAll("[data-jump]").forEach((seg) => {
    seg.onclick = () => {
      appState.currentMonday = getMonday(parseIsoDate(seg.dataset.jump));
      renderCalendar();
    };
  });
}

function getWeekMondays() {
  const thisMon = getMonday(new Date());
  const plan = appState.data?.activeTrainingPlan;
  if (plan?.weeks?.length) {
    const start = getMonday(parseIsoDate(plan.weeks[0].startDate));
    const end = getMonday(parseIsoDate(plan.weeks[plan.weeks.length - 1].startDate));
    const first = start < thisMon ? start : thisMon;
    const last = end > addDays(thisMon, 28) ? end : addDays(thisMon, 28);
    const list = [];
    for (let d = new Date(first); d <= last; d = addDays(d, 7)) list.push(new Date(d));
    return list;
  }
  const list = [];
  for (let i = -2; i <= 12; i++) list.push(addDays(thisMon, i * 7));
  return list;
}

function renderCalendar() {
  const el = document.getElementById("calendarCard");
  const d = appState.data;
  const mondays = getWeekMondays();
  const monIso = toIsoDate(appState.currentMonday);
  const thisMonIso = toIsoDate(getMonday(new Date()));
  const todayIso = toIsoDate(new Date());
  const plan = d.activeTrainingPlan;
  const acts = d.recentActivities || [];
  const planned = d.plannedWorkouts || [];
  const restSet = new Set(d.restDays || []);

  const pillsHtml = mondays.map((m) => {
    const iso = toIsoDate(m);
    const wk = plan?.weeks?.find((w) => w.startDate === iso);
    const lbl = wk ? `W${wk.weekNumber}${wk.isDeload ? "·D" : ""}` : iso === thisMonIso ? "Heute" : `${m.getDate()}.${m.getMonth() + 1}.`;
    return `<button class="week-pill ${iso === monIso ? "active" : ""}" data-mon="${iso}">${esc(lbl)}</button>`;
  }).join("");

  const curWk = plan?.weeks?.find((w) => w.startDate === monIso);
  let daysHtml = "";
  for (let i = 0; i < 7; i++) {
    const dt = addDays(appState.currentMonday, i);
    const iso = toIsoDate(dt);
    const isToday = iso === todayIso;
    const isPast = iso < todayIso;
    const isDaySel = iso === appState.selectedDate;
    const dayActs = acts.filter((a) => a.date === iso);
    const dayWorkouts = restSet.has(iso) ? [] : planned.filter((p) => p.scheduledDate === iso);

    let inner = "";
    if (!dayWorkouts.length) {
      const doneAct = dayActs[0];
      inner = `
        <div class="day-row rest ${isDaySel ? "selected" : ""}" style="${isDaySel ? "border-color:var(--cyan)" : ""}" data-select-date="${iso}">
          <div class="day-left">
            <div class="day-badge">
              <div class="dow" style="color:${isToday || isDaySel ? "var(--cyan)" : "var(--text-primary)"}">${shortDow(dt)}</div>
              <div class="dom">${dt.getDate()}.</div>
              ${isToday ? `<span class="today-tag">HEUTE</span>` : ""}
            </div>
            ${doneAct ? `
              <div class="day-info">
                <div class="badge" style="background:color-mix(in srgb,var(--emerald) 15%,transparent);color:var(--emerald);margin-bottom:2px;">Absolviert</div>
                <div class="w-title">${esc(doneAct.name)}</div>
                <div class="w-meta tnum">${(doneAct.distanceMeters / 1000).toFixed(1).replace(".", ",")} km · ${Math.round(doneAct.durationSeconds / 60)} Min</div>
              </div>
            ` : `<span style="font-size:12px;color:var(--text-muted)">Ruhetag</span>`}
          </div>
          ${!isPast ? `<button class="add-btn" data-add-date="${iso}" title="Training hinzufügen"><span class="material-symbols-rounded" style="font-size:18px">add</span></button>` : ""}
        </div>
      `;
    } else {
      inner = dayWorkouts.map((dw, wIdx) => {
        const w = dw.workout;
        const meta = sportMeta(w.sportType);
        const catColor = workoutCategoryColor(w, dw.isRaceDay);
        const matched = dayActs.find((a) => matchesPlannedSport(a.sportType, w.sportType));
        const isStrength = (w.sportType || "").toUpperCase().includes("STRENGTH");
        const isDone = Boolean(matched) || Boolean(dw.isCompleted);
        const isSel = isDaySel && (appState.selectedWorkoutId === dw.id || (!appState.selectedWorkoutId && wIdx === 0));
        const distLbl = formatWorkoutDist(w, acts);
        const pillColor = isDone ? "var(--emerald)" : catColor;

        return `
          <div class="day-row ${isSel ? "selected" : ""}" draggable="${!isDone}" data-drag-id="${esc(dw.id)}" data-select-date="${iso}" data-select-wid="${esc(dw.id)}" style="background:color-mix(in srgb,${catColor} ${isSel ? "14%" : "7%"},var(--surface));border-color:${isSel ? catColor : `color-mix(in srgb,${catColor} 32%,transparent)`}">
            <div class="day-left">
              <div class="day-accent-bar" style="background:${catColor}"></div>
              ${wIdx === 0 ? `
                <div class="day-badge">
                  <div class="dow" style="color:${isToday || isSel ? "var(--cyan)" : "var(--text-primary)"}">${shortDow(dt)}</div>
                  <div class="dom">${dt.getDate()}.</div>
                  ${isToday ? `<span class="today-tag">HEUTE</span>` : ""}
                </div>
              ` : `<div class="day-badge"><span style="width:7px;height:7px;border-radius:50%;background:${catColor};display:inline-block;"></span></div>`}
              <div class="sport-icon-box" style="background:color-mix(in srgb,${catColor} 16%,transparent);color:${catColor}">
                <span class="material-symbols-rounded">${meta.icon}</span>
              </div>
              <div class="day-info">
                <div class="badge-row" style="margin-bottom:2px;">
                  <span class="badge" style="background:color-mix(in srgb,${pillColor} 16%,transparent);color:${pillColor}">${isDone ? "Absolviert" : esc(w.focusCategory || meta.label)}</span>
                  ${w.syncedToWatch || isDone ? `<span class="material-symbols-rounded" style="font-size:13px;color:var(--emerald)">check_circle</span>` : ""}
                </div>
                <div class="w-title">${esc(w.title)}</div>
                <div class="w-meta tnum">${w.estimatedDurationMinutes} Min${distLbl ? ` • ${distLbl}` : ""} • Load ${w.estimatedTrainingLoad}</div>
              </div>
            </div>
            <div class="row-actions">
              ${isStrength && !matched ? `<button class="mini-icon-btn" data-toggle-id="${esc(dw.id)}" title="${dw.isCompleted ? "Markierung entfernen" : "Als erledigt markieren"}" style="color:${dw.isCompleted ? "var(--emerald)" : "var(--violet)"}"><span class="material-symbols-rounded" style="font-size:19px">${dw.isCompleted ? "check_circle" : "radio_button_unchecked"}</span></button>` : ""}
              ${!isDone ? `<button class="mini-icon-btn" data-delete-id="${esc(dw.id)}" title="Entfernen"><span class="material-symbols-rounded" style="font-size:17px">close</span></button>` : ""}
            </div>
          </div>
        `;
      }).join("");
    }
    daysHtml += `<div class="day-slot" data-drop-date="${iso}">${inner}</div>`;
  }

  el.innerHTML = `
    <div class="week-header">
      <button class="week-nav-btn" id="prevWeekBtn"><span class="material-symbols-rounded">chevron_left</span></button>
      <div style="text-align:center;">
        <div style="font-size:11px;font-weight:600;color:${curWk ? phaseColor(curWk.phase) : "var(--text-secondary)"}">${curWk ? `Woche ${curWk.weekNumber}/${plan.totalWeeks}` : "Trainingswoche"}</div>
        <div style="font-size:14px;font-weight:700;">${fmtMonthRange(appState.currentMonday)}</div>
      </div>
      <button class="week-nav-btn" id="nextWeekBtn"><span class="material-symbols-rounded">chevron_right</span></button>
    </div>
    <div class="week-pills">${pillsHtml}</div>
    <div class="day-list">${daysHtml}</div>
    <div style="font-size:10.5px;color:var(--text-muted);margin-top:8px;">Tipp: Einheit ziehen – über ‹ / › oder eine Wochen-Pille ziehen wechselt die Woche.</div>
  `;

  if (!globalDragEndBound) {
    globalDragEndBound = true;
    window.addEventListener("dragend", () => {
      appState.draggingWorkoutId = null;
      clearWeekDragHoverTimer();
      document.querySelectorAll(".drag-hover,.drop-over").forEach((n) => n.classList.remove("drag-hover", "drop-over"));
    });
  }

  const bindWeekJumpTarget = (node, delayMs, jumpFn) => {
    if (!node) return;
    node.ondragover = (e) => {
      if (!appState.draggingWorkoutId) return;
      e.preventDefault();
      if (!node.classList.contains("drag-hover")) {
        node.classList.add("drag-hover");
        clearWeekDragHoverTimer();
        weekDragHoverTimer = setTimeout(() => {
          weekDragHoverTimer = null;
          if (!appState.draggingWorkoutId) return;
          jumpFn();
          renderCalendar();
        }, delayMs);
      }
    };
    node.ondragleave = () => {
      node.classList.remove("drag-hover");
      clearWeekDragHoverTimer();
    };
    node.ondrop = (e) => {
      e.preventDefault();
      node.classList.remove("drag-hover");
      clearWeekDragHoverTimer();
      if (appState.draggingWorkoutId) {
        jumpFn();
        renderCalendar();
      }
    };
  };

  const prevBtn = document.getElementById("prevWeekBtn");
  const nextBtn = document.getElementById("nextWeekBtn");
  prevBtn.onclick = () => { appState.currentMonday = addDays(appState.currentMonday, -7); renderCalendar(); };
  nextBtn.onclick = () => { appState.currentMonday = addDays(appState.currentMonday, 7); renderCalendar(); };
  bindWeekJumpTarget(prevBtn, 450, () => { appState.currentMonday = addDays(appState.currentMonday, -7); });
  bindWeekJumpTarget(nextBtn, 450, () => { appState.currentMonday = addDays(appState.currentMonday, 7); });
  el.querySelectorAll("[data-mon]").forEach((b) => {
    b.onclick = () => { appState.currentMonday = parseIsoDate(b.dataset.mon); renderCalendar(); };
    bindWeekJumpTarget(b, 350, () => { appState.currentMonday = parseIsoDate(b.dataset.mon); });
  });
  el.querySelectorAll("[data-select-date]").forEach((row) => {
    row.onclick = (e) => {
      if (e.target.closest("button")) return;
      appState.selectedDate = row.dataset.selectDate;
      appState.selectedWorkoutId = row.dataset.selectWid || null;
      renderCalendar();
      renderDetails();
    };
  });
  el.querySelectorAll("[data-add-date]").forEach((b) => {
    b.onclick = (e) => {
      e.stopPropagation();
      openAddModal(b.dataset.addDate);
    };
  });
  el.querySelectorAll("[data-toggle-id]").forEach((b) => {
    b.onclick = async (e) => {
      e.stopPropagation();
      try {
        appState.data = await apiFetch(`/api/workouts/${encodeURIComponent(b.dataset.toggleId)}/toggle-complete`, { method: "POST" });
        showBanner("Status aktualisiert.");
        render();
      } catch (err) { showBanner(err.message); }
    };
  });
  el.querySelectorAll("[data-delete-id]").forEach((b) => {
    b.onclick = async (e) => {
      e.stopPropagation();
      try {
        appState.data = await apiFetch(`/api/workouts/${encodeURIComponent(b.dataset.deleteId)}`, { method: "DELETE" });
        appState.selectedWorkoutId = null;
        showBanner("Einheit entfernt – Ruhetag eingetragen.");
        render();
      } catch (err) { showBanner(err.message); }
    };
  });

  // Drag & Drop (move / swap, including cross-week via ‹ / › or week pills)
  el.querySelectorAll("[draggable='true']").forEach((row) => {
    row.ondragstart = (e) => {
      appState.draggingWorkoutId = row.dataset.dragId;
      row.classList.add("dragging");
      e.dataTransfer.effectAllowed = "move";
      e.dataTransfer.setData("text/plain", row.dataset.dragId);
    };
    row.ondragend = () => {
      appState.draggingWorkoutId = null;
      clearWeekDragHoverTimer();
      row.classList.remove("dragging");
      el.querySelectorAll(".drop-over,.drag-hover").forEach((s) => s.classList.remove("drop-over", "drag-hover"));
    };
  });
  el.querySelectorAll("[data-drop-date]").forEach((slot) => {
    slot.ondragover = (e) => {
      if (!appState.draggingWorkoutId) return;
      e.preventDefault();
      slot.classList.add("drop-over");
    };
    slot.ondragleave = () => slot.classList.remove("drop-over");
    slot.ondrop = async (e) => {
      e.preventDefault();
      clearWeekDragHoverTimer();
      slot.classList.remove("drop-over");
      const wid = appState.draggingWorkoutId || e.dataTransfer.getData("text/plain");
      const targetDate = slot.dataset.dropDate;
      if (!wid || !targetDate) return;
      try {
        appState.data = await apiFetch(`/api/workouts/${encodeURIComponent(wid)}/move`, {
          method: "POST",
          body: JSON.stringify({ targetDate }),
        });
        appState.selectedDate = targetDate;
        appState.selectedWorkoutId = wid;
        showBanner(`Einheit auf ${fmtShortDate(targetDate)} verschoben / getauscht.`);
        render();
      } catch (err) { showBanner(err.message); }
    };
  });
}

function renderStepRow(step, prefix, workout, acts) {
  const s = (workout.sportType || "").toUpperCase();
  const isStrength = s.includes("STRENGTH");
  const isCycling = s.includes("CYCL") || s.includes("BIKE") || s.includes("RIDE");
  const zCol = zoneColor(step.targetHrZone, step.phase, isStrength);
  const min = Math.floor(step.durationSeconds / 60);
  const sec = step.durationSeconds % 60;
  const rawDur = sec === 0 ? `${min}:00 min` : `${min}:${String(sec).padStart(2, "0")} min`;
  const durText = step.waitForLapPress ? `~${rawDur}` : rawDur;
  const distKm = !isStrength ? estimateStepDistanceKm(step, s, acts) : null;
  const distStr = formatDistLabel(distKm, isCycling);

  const rightHtml = isStrength
    ? `<div class="step-primary" style="color:${["WARMUP", "RECOVERY", "COOLDOWN"].includes((step.phase || "").toUpperCase()) ? "var(--text-secondary)" : "var(--violet)"}">${esc(step.targetPaceOrPower || durText)}</div>
       <div class="step-secondary tnum">${durText}</div>`
    : `<div class="step-primary tnum">${durText}${distStr ? ` <span style="font-weight:500;font-size:11px;color:var(--text-secondary)">· ${distStr}</span>` : ""}</div>
       <div class="step-secondary" style="color:${zCol};font-weight:600">${step.targetHrBpmMin}–${step.targetHrBpmMax} bpm</div>
       <div class="step-secondary">${esc(step.targetPaceOrPower)}</div>`;

  return `
    <div class="step-card">
      <div class="step-left">
        <div class="step-bar" style="background:${zCol}"></div>
        <div style="min-width:0;flex:1;">
          <div class="step-title-row">
            <span class="step-title">${esc(prefix)}${esc(step.title)}</span>
            ${!isStrength ? `<span class="step-zone" style="color:${zCol}">Z${step.targetHrZone}</span>` : ""}
            ${step.waitForLapPress ? `<span class="step-lap">Back/Lap</span>` : ""}
          </div>
          ${step.notes ? `<div class="step-notes">${esc(step.notes)}</div>` : ""}
        </div>
      </div>
      <div class="step-right">${rightHtml}</div>
    </div>
  `;
}

function renderDetails() {
  const el = document.getElementById("detailsContainer");
  const d = appState.data;
  const acts = d.recentActivities || [];
  const planned = (d.plannedWorkouts || []).filter((p) => p.scheduledDate === appState.selectedDate);
  const item = planned.find((p) => p.id === appState.selectedWorkoutId) || planned[0];

  if (!item) {
    el.innerHTML = `
      <div class="card details-card" style="text-align:center;padding:38px 24px;">
        <span class="material-symbols-rounded" style="font-size:32px;color:var(--text-muted)">calendar_today</span>
        <div class="card-title" style="margin-top:8px;">Ruhetag · ${fmtShortDate(appState.selectedDate)}</div>
        <p class="card-sub" style="margin-top:4px;">Wähle links eine geplante Einheit oder trage über + ein Training ein.</p>
      </div>
    `;
    return;
  }

  const w = item.workout;
  const meta = sportMeta(w.sportType);
  const catColor = workoutCategoryColor(w, item.isRaceDay);
  const isStrength = (w.sportType || "").toUpperCase().includes("STRENGTH");
  const isCycling = (w.sportType || "").toUpperCase().includes("CYCL") || (w.sportType || "").toUpperCase().includes("BIKE");
  const matched = acts.find((a) => a.date === item.scheduledDate && matchesPlannedSport(a.sportType, w.sportType));
  const isDone = Boolean(matched) || Boolean(item.isCompleted);
  const distLbl = formatWorkoutDist(w, acts);

  const blocks = groupStepsIntoBlocks(w.steps || []);
  const stepsHtml = blocks.map((b, bIdx) => {
    if (b.type === "single") return renderStepRow(b.step, `${bIdx + 1}. `, w, acts);
    const accent = isStrength ? "var(--violet)" : isCycling ? "var(--readiness)" : "var(--cyan)";
    const totalDur = fmtMmSs(b.totalDurationSeconds) + " min";
    const loopKm = !isStrength ? b.indices.reduce((acc, idx) => acc + (estimateStepDistanceKm(w.steps[idx], w.sportType, acts) || 0), 0) : 0;
    const loopDist = loopKm >= 0.05 ? formatDistLabel(loopKm, isCycling) : null;
    return `
      <div class="loop-box" style="background:color-mix(in srgb,${accent} 7%,transparent);border-color:color-mix(in srgb,${accent} 40%,transparent)">
        <div class="loop-header">
          <div style="display:flex;align-items:center;gap:6px;">
            <span style="font-size:12px;font-weight:700">${bIdx + 1}.</span>
            <span class="loop-pill" style="background:color-mix(in srgb,${accent} 16%,transparent);color:${accent}">
              <span class="material-symbols-rounded" style="font-size:15px">repeat</span>${b.repeatCount}× Wiederholen
            </span>
          </div>
          <span class="tnum" style="font-size:11px;font-weight:600;color:var(--text-secondary)">${totalDur}${loopDist ? ` · ${loopDist}` : ""}</span>
        </div>
        <div class="loop-body">
          <div class="loop-rail" style="background:color-mix(in srgb,${accent} 45%,transparent)"></div>
          <div class="loop-steps">${b.patternSteps.map((s) => renderStepRow(s, "", w, acts)).join("")}</div>
        </div>
        ${b.omitLast ? `<div class="loop-footer">Nach der letzten Wiederholung ohne abschließende Pause weiter.</div>` : ""}
      </div>
    `;
  }).join("");

  el.innerHTML = `
    <div class="card details-card" style="border-color:color-mix(in srgb,${catColor} 45%,transparent)">
      <div class="badge-row">
        <span class="badge" style="background:color-mix(in srgb,${catColor} 15%,transparent);color:${catColor}">
          <span class="material-symbols-rounded" style="font-size:12px">${meta.icon}</span>${esc((w.focusCategory || meta.label).toUpperCase())}
        </span>
        <span class="badge badge-muted">${fmtShortDate(item.scheduledDate)}</span>
        <span class="badge badge-muted tnum">${w.estimatedDurationMinutes} Min${distLbl ? ` • ${distLbl}` : ""} • Load ${w.estimatedTrainingLoad}</span>
        ${isDone ? `<span class="badge" style="background:color-mix(in srgb,var(--emerald) 16%,transparent);color:var(--emerald)">Absolviert</span>` : ""}
      </div>

      ${matched ? `
        <div class="card-elevated" style="margin-top:10px;border:0.5px solid color-mix(in srgb,var(--emerald) 45%,transparent);background:color-mix(in srgb,var(--emerald) 10%,transparent);">
          <div style="font-size:12px;font-weight:600;">Garmin-Aktivität erkannt: ${esc(matched.name)}</div>
          <div class="tnum" style="font-size:11px;color:var(--emerald);margin-top:2px;">${Math.round(matched.durationSeconds / 60)} Min${matched.distanceMeters >= 100 ? ` · ${(matched.distanceMeters / 1000).toFixed(1).replace(".", ",")} km` : ""}${matched.avgHeartRate > 0 ? ` · Ø ${matched.avgHeartRate} bpm` : ""}</div>
        </div>
      ` : ""}

      <div class="details-title">${esc(w.title)}</div>
      <div class="details-reason">${esc(w.coachReasoning)}</div>

      ${isStrength && w.steps?.length ? `
        <button class="btn btn-violet btn-full" id="startTimerBtn" style="margin-top:14px;height:46px;font-size:13.5px;">
          <span class="material-symbols-rounded" style="font-size:20px">play_arrow</span>Workout starten
        </button>
      ` : ""}

      <div class="btn-row">
        <button class="btn ${d.intervalsConfigured ? "btn-emerald" : "btn-tonal"}" id="pushWatchBtn" ${d.intervalsConfigured ? "" : "title='Intervals.icu in .env hinterlegen'"}>
          <span class="material-symbols-rounded" style="font-size:16px">bolt</span>${d.intervalsConfigured ? "An Uhr senden" : "Intervals nicht konfig."}
        </button>
        ${isStrength && !matched ? `
          <button class="btn ${item.isCompleted ? "btn-outline-emerald" : "btn-outline-violet"}" id="toggleDoneBtn">
            <span class="material-symbols-rounded" style="font-size:16px">${item.isCompleted ? "check_circle" : "radio_button_unchecked"}</span>${item.isCompleted ? "Erledigt" : "Abhaken"}
          </button>
        ` : ""}
      </div>

      <div class="steps-header">
        <span>Workout-Schritte (${blocks.length} Blöcke · ${w.steps?.length || 0} Schritte)</span>
        ${w.syncedToWatch ? `<span style="color:var(--emerald);font-size:11px;display:inline-flex;align-items:center;gap:3px;"><span class="material-symbols-rounded" style="font-size:14px">check_circle</span>Synchronisiert</span>` : ""}
      </div>
      <div class="steps-list">${stepsHtml}</div>
    </div>
  `;

  document.getElementById("startTimerBtn")?.addEventListener("click", () => startStrengthTimer(item));
  document.getElementById("toggleDoneBtn")?.addEventListener("click", async () => {
    try {
      appState.data = await apiFetch(`/api/workouts/${encodeURIComponent(item.id)}/toggle-complete`, { method: "POST" });
      showBanner(item.isCompleted ? "Markierung entfernt." : "Krafttraining als erledigt markiert.");
      render();
    } catch (err) { showBanner(err.message); }
  });
  document.getElementById("pushWatchBtn")?.addEventListener("click", async () => {
    if (!d.intervalsConfigured) {
      showBanner("Trage INTERVALS_ATHLETE_ID & INTERVALS_API_KEY in web-server/.env ein.");
      return;
    }
    try {
      const res = await apiFetch(`/api/workouts/${encodeURIComponent(item.id)}/push-intervals`, { method: "POST" });
      appState.data = res.state;
      showBanner(res.message);
      render();
    } catch (err) { showBanner(err.message); }
  });
}

function renderOverview() {
  const el = document.getElementById("tabOverview");
  const d = appState.data;
  const h = d.healthSnapshot;
  const acts = d.recentActivities || [];

  const healthHtml = h ? `
    <div class="card">
      <div class="badge-row" style="justify-content:space-between;margin-bottom:4px;">
        <span class="card-title">Gesundheit &amp; Bereitschaft</span>
        <span class="badge badge-muted">${esc(h.date)}</span>
      </div>
      <div class="kpi-grid">
        <div class="kpi-box"><div class="kpi-label">Readiness</div><div class="kpi-val tnum" style="color:var(--emerald)">${h.trainingReadinessScore}/100</div></div>
        <div class="kpi-box"><div class="kpi-label">Schlaf</div><div class="kpi-val tnum" style="color:var(--indigo)">${h.sleepScore}/100</div></div>
        <div class="kpi-box"><div class="kpi-label">HRV (7T-Ø)</div><div class="kpi-val tnum" style="color:var(--violet)">${h.hrvWeeklyAvg || h.hrvNightlyAvg} ms</div></div>
        <div class="kpi-box"><div class="kpi-label">Ruhepuls</div><div class="kpi-val tnum" style="color:var(--crimson)">${h.restingHeartRate} bpm</div></div>
        <div class="kpi-box"><div class="kpi-label">Body Battery</div><div class="kpi-val tnum" style="color:var(--cyan)">${h.bodyBatteryCurrent}/100</div></div>
        <div class="kpi-box"><div class="kpi-label">Akutlast</div><div class="kpi-val tnum" style="color:var(--amber)">${h.acuteLoad}</div></div>
      </div>
    </div>
  ` : `<div class="card"><div class="card-title">Noch keine Garmin-Daten</div><p class="card-sub" style="margin-top:6px;">Sobald du in der Android-App den Pi-Sync aktivierst, erscheinen hier deine aktuellen Biomarker.</p></div>`;

  const actsHtml = `
    <div class="card">
      <div class="card-title" style="margin-bottom:10px;">Letzte Aktivitäten</div>
      <div class="stack" style="gap:8px;">
        ${acts.length ? acts.slice(0, 8).map((a) => `
          <div class="act-row">
            <div style="min-width:0;flex:1;">
              <div style="font-size:13px;font-weight:600;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${esc(a.name)}</div>
              <div class="tnum" style="font-size:11px;color:var(--text-secondary)">${esc(a.date)} · ${Math.round(a.durationSeconds / 60)} Min${a.distanceMeters >= 100 ? ` · ${(a.distanceMeters / 1000).toFixed(1).replace(".", ",")} km` : ""}</div>
            </div>
            <span class="badge badge-muted tnum">Load ${a.trainingLoad || a.cardioLoadGoogle || 0}</span>
          </div>
        `).join("") : `<p class="card-sub">Noch keine Aktivitäten synchronisiert.</p>`}
      </div>
    </div>
  `;

  el.innerHTML = `<div class="overview-grid">${healthHtml}${actsHtml}</div>`;
}

// ---------------- Add Manual Workout Modal ----------------
function clampDuration(val, fallback = 45) {
  const n = parseInt(val, 10);
  if (Number.isNaN(n)) return fallback;
  return Math.max(10, Math.min(300, n));
}

function openAddModal(dateStr) {
  appState.addDate = dateStr;
  document.getElementById("addWorkoutTitle").textContent = `Training für ${fmtShortDate(dateStr)}`;
  renderAddModal();
  document.getElementById("addWorkoutModal").classList.remove("hidden");
}

function updateDurPresetHighlight() {
  document.querySelectorAll("#durPresets [data-min]").forEach((btn) => {
    btn.classList.toggle("active", Number(btn.dataset.min) === appState.addDuration);
  });
}

function renderAddModal() {
  const group = SPORT_GROUPS.find((g) => g.id === appState.addSport) || SPORT_GROUPS[0];
  const modalCard = document.querySelector("#addWorkoutModal .modal-card");
  if (modalCard) modalCard.style.setProperty("--sport-accent", group.accent);

  const confirmBtn = document.getElementById("addConfirmBtn");
  if (confirmBtn) {
    confirmBtn.style.background = group.accent;
    confirmBtn.style.color = group.id === "CYCLING" ? "#00210e" : "#ffffff";
  }

  const switchEl = document.getElementById("sportSwitch");
  switchEl.innerHTML = SPORT_GROUPS.map((g) => `
    <button type="button" role="tab" aria-selected="${g.id === appState.addSport}" class="sport-tab ${g.id === appState.addSport ? "active" : ""}" data-sport="${g.id}">
      <span class="material-symbols-rounded">${g.icon}</span>
      <span>${esc(g.label)}</span>
    </button>
  `).join("");
  switchEl.querySelectorAll("[data-sport]").forEach((b) => {
    b.onclick = () => {
      const nextSport = b.dataset.sport;
      if (nextSport === appState.addSport) return;
      appState.addSport = nextSport;
      const firstTpl = MANUAL_TEMPLATES.find((t) => t.sport === nextSport);
      if (firstTpl) {
        appState.addTemplate = firstTpl.id;
        appState.addDuration = firstTpl.defaultMin;
      }
      renderAddModal();
    };
  });

  const grid = document.getElementById("templateGrid");
  const templates = MANUAL_TEMPLATES.filter((t) => t.sport === appState.addSport);
  grid.innerHTML = templates.map((t) => `
    <button type="button" class="chip-btn ${t.id === appState.addTemplate ? "active" : ""}" data-tpl="${t.id}">${esc(t.label)}</button>
  `).join("");
  grid.querySelectorAll("[data-tpl]").forEach((b) => {
    b.onclick = () => {
      appState.addTemplate = b.dataset.tpl;
      const found = MANUAL_TEMPLATES.find((x) => x.id === b.dataset.tpl);
      if (found) appState.addDuration = found.defaultMin;
      renderAddModal();
    };
  });

  const durInput = document.getElementById("durInput");
  durInput.value = String(appState.addDuration);

  const presetsEl = document.getElementById("durPresets");
  presetsEl.innerHTML = group.presets.map((m) => `
    <button type="button" class="dur-preset-btn tnum ${m === appState.addDuration ? "active" : ""}" data-min="${m}">${m >= 60 && m % 60 === 0 ? `${m / 60}h` : `${m}m`}</button>
  `).join("");
  presetsEl.querySelectorAll("[data-min]").forEach((b) => {
    b.onclick = () => {
      appState.addDuration = Number(b.dataset.min);
      durInput.value = String(appState.addDuration);
      updateDurPresetHighlight();
    };
  });
}

// ---------------- Strength Workout Timer (Web Audio API) ----------------
function beep(freq = 880, durationMs = 110) {
  if (!timerState.soundEnabled) return;
  try {
    const ctx = new (window.AudioContext || window.webkitAudioContext)();
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();
    osc.type = "sine";
    osc.frequency.value = freq;
    gain.gain.value = 0.08;
    osc.connect(gain);
    gain.connect(ctx.destination);
    osc.start();
    setTimeout(() => { osc.stop(); ctx.close(); }, durationMs);
  } catch {}
}

function startStrengthTimer(item) {
  const steps = item.workout.steps || [];
  if (!steps.length) return;
  clearInterval(timerState.intervalId);
  Object.assign(timerState, {
    active: true,
    plannedItem: item,
    steps,
    idx: 0,
    stepTotal: Math.max(5, steps[0].durationSeconds),
    remaining: Math.max(5, steps[0].durationSeconds),
    isReady: true,
    readyRemaining: 3,
    isPaused: false,
    isFinished: false,
    elapsed: 0,
  });
  document.getElementById("timerOverlay").classList.remove("hidden");
  renderTimer();
  timerState.intervalId = setInterval(tickTimer, 1000);
}

function stopStrengthTimer() {
  clearInterval(timerState.intervalId);
  timerState.active = false;
  document.getElementById("timerOverlay").classList.add("hidden");
}

function timerJump(target) {
  if (target >= timerState.steps.length) {
    timerState.isFinished = true;
    timerState.isPaused = true;
    beep(1046, 260);
    renderTimer();
    return;
  }
  const safe = Math.max(0, Math.min(timerState.steps.length - 1, target));
  const dur = Math.max(5, timerState.steps[safe].durationSeconds);
  timerState.isReady = false;
  timerState.idx = safe;
  timerState.stepTotal = dur;
  timerState.remaining = dur;
  beep(1046, 170);
  renderTimer();
}

function tickTimer() {
  if (!timerState.active || timerState.isPaused || timerState.isFinished) return;
  if (timerState.isReady) {
    if (timerState.readyRemaining > 1) {
      timerState.readyRemaining -= 1;
      beep(660, 90);
    } else {
      timerState.isReady = false;
      beep(1046, 180);
    }
    renderTimer();
    return;
  }
  const step = timerState.steps[timerState.idx];
  const isUni = (step.phase || "").toUpperCase() === "MAIN" && step.durationSeconds >= 30 && /seite|bein/i.test(step.targetPaceOrPower || "");
  const half = Math.floor(timerState.stepTotal / 2);

  timerState.elapsed += 1;
  if (timerState.remaining > 1) {
    timerState.remaining -= 1;
    if (isUni && timerState.remaining === half) {
      beep(880, 100);
      setTimeout(() => beep(1174, 140), 140);
    } else if (timerState.remaining <= 3) {
      beep(660, 90);
    }
    renderTimer();
  } else {
    timerJump(timerState.idx + 1);
  }
}

function renderTimer() {
  const el = document.getElementById("timerInner");
  const w = timerState.plannedItem.workout;
  if (timerState.isFinished) {
    el.innerHTML = `
      <div style="flex:1;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:16px;text-align:center;max-width:480px;margin:0 auto;">
        <div style="width:92px;height:92px;border-radius:50%;background:color-mix(in srgb,var(--emerald) 16%,transparent);display:flex;align-items:center;justify-content:center;color:var(--emerald);">
          <span class="material-symbols-rounded" style="font-size:56px;font-variation-settings:'FILL' 1">check_circle</span>
        </div>
        <h2 style="font-size:26px;font-weight:700;">Workout abgeschlossen!</h2>
        <div style="color:var(--violet);font-weight:600;">${esc(w.title)}</div>
        <div class="card" style="width:100%;display:flex;justify-content:space-around;">
          <div><div class="tnum" style="font-size:22px;font-weight:700">${timerState.steps.length}</div><div class="card-sub">Schritte</div></div>
          <div><div class="tnum" style="font-size:22px;font-weight:700">${fmtMmSs(timerState.elapsed)}</div><div class="card-sub">Trainingszeit</div></div>
        </div>
        <button class="btn btn-emerald btn-full" id="timerFinishDoneBtn" style="height:48px;font-size:14px;">Als erledigt markieren &amp; schließen</button>
        <button class="btn btn-tonal btn-full" id="timerFinishCloseBtn">Nur schließen</button>
      </div>
    `;
    document.getElementById("timerFinishDoneBtn").onclick = async () => {
      if (!timerState.plannedItem.isCompleted) {
        try {
          appState.data = await apiFetch(`/api/workouts/${encodeURIComponent(timerState.plannedItem.id)}/toggle-complete`, { method: "POST" });
          showBanner("Krafttraining abgeschlossen & als erledigt markiert.");
        } catch (err) { showBanner(err.message); }
      }
      stopStrengthTimer();
      render();
    };
    document.getElementById("timerFinishCloseBtn").onclick = stopStrengthTimer;
    return;
  }

  const step = timerState.steps[timerState.idx];
  const next = timerState.steps[timerState.idx + 1];
  const ph = (step.phase || "").toUpperCase();
  const totalRounds = timerState.steps.filter((s) => (s.phase || "").toUpperCase() === "RECOVERY").length + 1;
  const curRound = timerState.steps.slice(0, timerState.idx).filter((s) => (s.phase || "").toUpperCase() === "RECOVERY").length + 1;
  const isUni = ph === "MAIN" && step.durationSeconds >= 30 && /seite|bein/i.test(step.targetPaceOrPower || "");
  const half = Math.floor(timerState.stepTotal / 2);
  const showSwap = !timerState.isReady && isUni && timerState.remaining <= half && timerState.remaining >= Math.max(1, half - 3);

  const accent = timerState.isReady || showSwap ? "var(--amber)" : ph === "RECOVERY" ? "var(--emerald)" : ph === "WARMUP" || ph === "COOLDOWN" ? "var(--zone-2)" : "var(--violet)";
  const phaseLabel = timerState.isReady ? "BEREIT MACHEN" : ph === "WARMUP" ? "AUFWÄRMEN" : ph === "COOLDOWN" ? "COOLDOWN" : ph === "RECOVERY" ? "PAUSE" : totalRounds > 1 ? `ÜBUNG · RUNDE ${curRound}/${totalRounds}` : "ÜBUNG";

  const prog = timerState.isReady ? timerState.readyRemaining / 3 : timerState.remaining / timerState.stepTotal;
  const r = 112;
  const circ = 2 * Math.PI * r;
  const dashOffset = circ * (1 - Math.max(0, Math.min(1, prog)));

  const segs = timerState.steps.map((_, i) => `<div class="timer-seg" style="background:${i < timerState.idx ? "var(--emerald)" : i === timerState.idx ? accent : "var(--border)"}"></div>`).join("");

  el.innerHTML = `
    <div>
      <div class="timer-top">
        <button class="icon-circle-btn" id="timerCloseBtn"><span class="material-symbols-rounded">close</span></button>
        <div style="text-align:center;">
          <div style="font-size:14px;font-weight:700">${esc(w.title)}</div>
          <div class="tnum" style="font-size:11px;color:var(--text-secondary)">Schritt ${timerState.idx + 1}/${timerState.steps.length}${ph === "MAIN" && totalRounds > 1 ? ` · Runde ${curRound}/${totalRounds}` : ""}</div>
        </div>
        <button class="icon-circle-btn" id="timerSoundBtn"><span class="material-symbols-rounded">${timerState.soundEnabled ? "volume_up" : "volume_off"}</span></button>
      </div>
      <div class="timer-segs">${segs}</div>
    </div>

    <div class="timer-body">
      <div class="timer-ring-col">
        <span class="badge" style="background:color-mix(in srgb,${accent} 16%,transparent);color:${accent};font-size:11px;padding:5px 12px;">${phaseLabel}</span>
        <div class="timer-ring-wrap">
          <svg viewBox="0 0 260 260">
            <circle cx="130" cy="130" r="${r}" fill="none" stroke="var(--border)" stroke-width="14" />
            <circle cx="130" cy="130" r="${r}" fill="none" stroke="${accent}" stroke-width="14" stroke-linecap="round" stroke-dasharray="${circ}" stroke-dashoffset="${dashOffset}" style="transition:stroke-dashoffset 0.7s linear" />
          </svg>
          <div class="timer-ring-center">
            <div class="timer-digits tnum">${timerState.isReady ? timerState.readyRemaining : fmtMmSs(timerState.remaining)}</div>
            <div class="timer-sub tnum" style="color:${showSwap || timerState.isPaused ? "var(--amber)" : "var(--text-secondary)"};font-weight:${showSwap || timerState.isPaused ? "700" : "400"}">
              ${timerState.isPaused ? "PAUSIERT" : showSwap ? "SEITENWECHSEL!" : timerState.isReady ? "Gleich geht’s los" : `von ${fmtMmSs(timerState.stepTotal)}${isUni ? " · 2 Seiten" : ""}`}
            </div>
          </div>
        </div>
      </div>

      <div class="stack">
        <h2 style="font-size:26px;font-weight:700;">${esc(step.title)}</h2>
        ${step.targetPaceOrPower ? `<div><span class="badge" style="background:var(--surface-elevated);color:${ph === "MAIN" ? "var(--violet)" : "var(--text-primary)"};font-size:13px;padding:6px 12px;">${esc(step.targetPaceOrPower)}</span></div>` : ""}
        ${step.notes ? `<div class="card"><div style="font-size:10px;font-weight:700;color:var(--text-secondary);letter-spacing:0.6px;margin-bottom:5px;">AUSFÜHRUNG</div><div style="font-size:14px;line-height:1.5;">${esc(step.notes)}</div></div>` : ""}
        <div class="card-elevated" style="display:flex;justify-content:space-between;align-items:center;">
          <div>
            <div style="font-size:9px;font-weight:700;color:var(--text-muted);letter-spacing:0.6px;">${next ? "ALS NÄCHSTES" : "FINALE"}</div>
            <div style="font-size:13px;font-weight:600;">${next ? esc(next.title) : "Letzter Schritt — gleich geschafft!"}</div>
          </div>
          ${next ? `<span style="font-size:12px;color:var(--text-secondary);font-weight:600">${esc(next.targetPaceOrPower || fmtMmSs(next.durationSeconds))}</span>` : ""}
        </div>
        <div class="timer-controls">
          <button class="icon-circle-btn" id="timerPrevBtn" style="width:48px;height:48px"><span class="material-symbols-rounded">skip_previous</span></button>
          <button class="btn btn-tonal tnum" id="timerPlusBtn">+15s</button>
          <button class="timer-play-btn" id="timerPlayBtn" style="background:${accent}"><span class="material-symbols-rounded">${timerState.isPaused || timerState.isReady ? "play_arrow" : "pause"}</span></button>
          <button class="icon-circle-btn" id="timerNextBtn" style="width:48px;height:48px"><span class="material-symbols-rounded">skip_next</span></button>
        </div>
      </div>
    </div>
  `;

  document.getElementById("timerCloseBtn").onclick = () => {
    if (confirm("Training wirklich abbrechen?")) stopStrengthTimer();
  };
  document.getElementById("timerSoundBtn").onclick = () => { timerState.soundEnabled = !timerState.soundEnabled; renderTimer(); };
  document.getElementById("timerPrevBtn").onclick = () => {
    if (!timerState.isReady && timerState.stepTotal - timerState.remaining > 5) {
      timerState.remaining = timerState.stepTotal;
      renderTimer();
    } else timerJump(timerState.idx - 1);
  };
  document.getElementById("timerPlusBtn").onclick = () => {
    if (timerState.isReady) timerState.isReady = false;
    else { timerState.remaining += 15; timerState.stepTotal += 15; }
    renderTimer();
  };
  document.getElementById("timerPlayBtn").onclick = () => {
    if (timerState.isReady) { timerState.isReady = false; timerState.isPaused = false; beep(1046, 150); }
    else timerState.isPaused = !timerState.isPaused;
    renderTimer();
  };
  document.getElementById("timerNextBtn").onclick = () => timerJump(timerState.idx + 1);
}

// ---------------- Wire Static Events ----------------
document.querySelectorAll("[data-tab]").forEach((btn) => {
  btn.onclick = () => {
    appState.activeTab = btn.getAttribute("data-tab");
    render();
  };
});
document.querySelectorAll("[data-coach-tab]").forEach((btn) => {
  btn.onclick = () => {
    appState.coachSubTab = btn.dataset.coachTab;
    render();
  };
});
document.getElementById("refreshBtn").onclick = loadState;
document.getElementById("themeBtnRail").onclick = cycleTheme;
document.getElementById("themeBtnTop").onclick = cycleTheme;
document.getElementById("statusBannerClose").onclick = () => document.getElementById("statusBanner").classList.add("hidden");
document.getElementById("tokenBtn").onclick = () => {
  document.getElementById("tokenInput").value = getToken();
  document.getElementById("tokenModal").classList.remove("hidden");
};
document.getElementById("tokenCancelBtn").onclick = () => document.getElementById("tokenModal").classList.add("hidden");
document.getElementById("tokenSaveBtn").onclick = () => {
  localStorage.setItem(STORAGE_TOKEN_KEY, document.getElementById("tokenInput").value.trim());
  document.getElementById("tokenModal").classList.add("hidden");
  loadState();
};
const durInputEl = document.getElementById("durInput");
durInputEl.addEventListener("input", () => {
  const parsed = parseInt(durInputEl.value, 10);
  if (!Number.isNaN(parsed) && parsed >= 1 && parsed <= 999) {
    appState.addDuration = parsed;
    updateDurPresetHighlight();
  }
});
durInputEl.addEventListener("blur", () => {
  appState.addDuration = clampDuration(durInputEl.value, appState.addDuration);
  durInputEl.value = String(appState.addDuration);
  updateDurPresetHighlight();
});
durInputEl.addEventListener("keydown", (e) => {
  if (e.key === "Enter") {
    e.preventDefault();
    document.getElementById("addConfirmBtn").click();
  }
});
document.getElementById("addWorkoutModal").addEventListener("keydown", (e) => {
  if (e.key === "Escape") {
    document.getElementById("addWorkoutModal").classList.add("hidden");
  }
});
document.getElementById("durMinusBtn").onclick = () => {
  appState.addDuration = clampDuration(appState.addDuration - 5);
  durInputEl.value = String(appState.addDuration);
  updateDurPresetHighlight();
};
document.getElementById("durPlusBtn").onclick = () => {
  appState.addDuration = clampDuration(appState.addDuration + 5);
  durInputEl.value = String(appState.addDuration);
  updateDurPresetHighlight();
};
document.getElementById("addCancelBtn").onclick = () => document.getElementById("addWorkoutModal").classList.add("hidden");
document.getElementById("addConfirmBtn").onclick = async () => {
  appState.addDuration = clampDuration(durInputEl.value, appState.addDuration);
  durInputEl.value = String(appState.addDuration);
  try {
    appState.data = await apiFetch("/api/workouts", {
      method: "POST",
      body: JSON.stringify({
        date: appState.addDate,
        template: appState.addTemplate,
        durationMinutes: appState.addDuration,
      }),
    });
    appState.selectedDate = appState.addDate;
    appState.selectedWorkoutId = null;
    document.getElementById("addWorkoutModal").classList.add("hidden");
    showBanner("Training eingetragen.");
    render();
  } catch (err) { showBanner(err.message); }
};

// Init
applyTheme(localStorage.getItem(STORAGE_THEME_KEY) || "auto");
loadState();

// Reusable pure-SVG charts for GarminPulse Web Dashboard (zero dependencies)

function esc(s) {
  return String(s ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function fmtNum(val, decimals = 0) {
  if (val == null || Number.isNaN(val)) return "–";
  return Number(val).toFixed(decimals).replace(".", ",");
}

function pickEvenTickIndices(count, maxTicks = 5) {
  if (count <= 0) return [];
  if (count <= maxTicks) return Array.from({ length: count }, (_, i) => i);
  const seen = new Set();
  for (let k = 0; k < maxTicks; k++) {
    seen.add(Math.round((k * (count - 1)) / (maxTicks - 1)));
  }
  return Array.from(seen).sort((a, b) => a - b);
}

export function renderDonutRing({ value = 0, max = 100, size = 164, stroke = 14, color = "var(--cyan)", centerHtml = "" }) {
  const r = (size - stroke) / 2;
  const circ = 2 * Math.PI * r;
  const pct = max > 0 ? Math.max(0, Math.min(1, value / max)) : 0;
  const offset = circ * (1 - pct);
  return `
    <div class="donut-wrap" style="width:${size}px;height:${size}px;">
      <svg viewBox="0 0 ${size} ${size}" width="${size}" height="${size}">
        <circle cx="${size / 2}" cy="${size / 2}" r="${r}" fill="none" stroke="var(--surface-elevated)" stroke-width="${stroke}" />
        <circle cx="${size / 2}" cy="${size / 2}" r="${r}" fill="none" stroke="${color}" stroke-width="${stroke}"
          stroke-linecap="round" stroke-dasharray="${circ.toFixed(2)}" stroke-dashoffset="${offset.toFixed(2)}" />
      </svg>
      <div class="donut-center">${centerHtml}</div>
    </div>
  `;
}

export function renderReadinessArc({ score = 0, size = 188 }) {
  const clamped = Math.max(0, Math.min(100, Number(score) || 0));
  const color = clamped >= 75 ? "var(--emerald)" : clamped >= 50 ? "var(--cyan)" : clamped >= 25 ? "var(--amber)" : "var(--crimson)";
  const cx = size / 2;
  const cy = size / 2 + 8;
  const r = size / 2 - 18;
  const startDeg = 150;
  const sweepDeg = 240;

  const pt = (deg) => {
    const rad = (deg * Math.PI) / 180;
    return [cx + r * Math.cos(rad), cy + r * Math.sin(rad)];
  };
  const arcPath = (d0, d1) => {
    const [x0, y0] = pt(d0);
    const [x1, y1] = pt(d1);
    const large = d1 - d0 > 180 ? 1 : 0;
    return `M ${x0.toFixed(2)} ${y0.toFixed(2)} A ${r} ${r} 0 ${large} 1 ${x1.toFixed(2)} ${y1.toFixed(2)}`;
  };
  const endDeg = startDeg + (sweepDeg * clamped) / 100;
  const levelLabel = clamped >= 95 ? "Prime" : clamped >= 75 ? "Hoch" : clamped >= 50 ? "Moderat" : clamped >= 25 ? "Niedrig" : "Erholung";

  return `
    <div class="readiness-arc-wrap" style="width:${size}px;height:${Math.round(size * 0.88)}px;">
      <svg viewBox="0 0 ${size} ${Math.round(size * 0.92)}" width="${size}" height="${Math.round(size * 0.88)}">
        <path d="${arcPath(startDeg, startDeg + sweepDeg)}" fill="none" stroke="var(--surface-elevated)" stroke-width="14" stroke-linecap="round" />
        ${clamped > 0 ? `<path d="${arcPath(startDeg, endDeg)}" fill="none" stroke="${color}" stroke-width="14" stroke-linecap="round" />` : ""}
      </svg>
      <div class="readiness-arc-center">
        <div class="readiness-score tnum" style="color:${color}">${Math.round(clamped)}</div>
        <div class="readiness-kicker">READINESS</div>
        <div class="readiness-sub">${levelLabel}</div>
      </div>
    </div>
  `;
}

export function renderTrendChart({
  id,
  points = [],
  secondaryPoints = null,
  color = "var(--cyan)",
  secondaryColor = "var(--text-muted)",
  secondaryLabel = "",
  primaryLabel = "",
  unit = "",
  corridor = null,
  decimals = 0,
  height = 190,
  forceMin = null,
  forceMax = null,
}) {
  const valid = points.filter((p) => p && p.v != null && Number.isFinite(Number(p.v)));
  if (valid.length < 2) {
    return `<div class="chart-empty">Zu wenige Messpunkte im gewählten Zeitraum.</div>`;
  }

  const w = 520;
  const h = height;
  const padL = 44;
  const padR = 14;
  const padT = 16;
  const padB = 26;
  const innerW = w - padL - padR;
  const innerH = h - padT - padB;

  const allVals = valid.map((p) => Number(p.v));
  const secValid = (secondaryPoints || []).filter((p) => p && p.v != null && Number.isFinite(Number(p.v)));
  secValid.forEach((p) => allVals.push(Number(p.v)));
  if (corridor) {
    allVals.push(corridor.low, corridor.high);
  }

  let yMin = forceMin != null ? forceMin : Math.min(...allVals);
  let yMax = forceMax != null ? forceMax : Math.max(...allVals);
  if (yMax <= yMin) {
    yMin -= 1;
    yMax += 1;
  } else {
    const pad = (yMax - yMin) * 0.12;
    if (forceMin == null) yMin = Math.floor((yMin - pad) * 10) / 10;
    if (forceMax == null) yMax = Math.ceil((yMax + pad) * 10) / 10;
  }

  const xOf = (idx, total) => (total <= 1 ? padL + innerW / 2 : padL + (idx / (total - 1)) * innerW);
  const yOf = (val) => padT + innerH - ((Number(val) - yMin) / (yMax - yMin)) * innerH;

  const coords = valid.map((p, i) => ({ x: xOf(i, valid.length), y: yOf(p.v), label: p.label, v: Number(p.v) }));
  const lineD = coords.map((c, i) => `${i === 0 ? "M" : "L"} ${c.x.toFixed(1)} ${c.y.toFixed(1)}`).join(" ");
  const areaD = `${lineD} L ${coords[coords.length - 1].x.toFixed(1)} ${(padT + innerH).toFixed(1)} L ${coords[0].x.toFixed(1)} ${(padT + innerH).toFixed(1)} Z`;

  let secPath = "";
  let secMap = new Map();
  if (secValid.length >= 2) {
    secValid.forEach((p) => secMap.set(p.label, Number(p.v)));
    const sCoords = secValid.map((p) => {
      const idx = valid.findIndex((vp) => vp.label === p.label);
      const x = idx >= 0 ? xOf(idx, valid.length) : padL;
      return { x, y: yOf(p.v) };
    });
    secPath = sCoords.map((c, i) => `${i === 0 ? "M" : "L"} ${c.x.toFixed(1)} ${c.y.toFixed(1)}`).join(" ");
  }

  const gridTicks = [0, 0.33, 0.67, 1].map((t) => {
    const val = yMin + (yMax - yMin) * (1 - t);
    const y = padT + innerH * t;
    return `
      <line x1="${padL}" y1="${y.toFixed(1)}" x2="${w - padR}" y2="${y.toFixed(1)}" stroke="var(--border)" stroke-width="0.8" stroke-dasharray="3 3" />
      <text x="${padL - 6}" y="${(y + 3.5).toFixed(1)}" text-anchor="end" fill="var(--text-muted)" font-size="10" class="tnum">${fmtNum(val, decimals)}</text>
    `;
  }).join("");

  const tickIdxs = pickEvenTickIndices(coords.length, 5);
  const xLabels = tickIdxs
    .map((idx) => {
      const c = coords[idx];
      const anchor = idx === 0 ? "start" : idx === coords.length - 1 ? "end" : "middle";
      const tx = idx === 0 ? padL : idx === coords.length - 1 ? w - padR : c.x;
      return `<text x="${tx.toFixed(1)}" y="${h - 7}" text-anchor="${anchor}" fill="var(--text-muted)" font-size="9.5" class="tnum">${esc(c.label)}</text>`;
    })
    .join("");

  let corridorSvg = "";
  if (corridor) {
    const cy1 = yOf(corridor.high);
    const cy2 = yOf(corridor.low);
    corridorSvg = `<rect x="${padL}" y="${cy1.toFixed(1)}" width="${innerW}" height="${Math.max(1, cy2 - cy1).toFixed(1)}" fill="var(--emerald)" opacity="0.11" rx="2" />`;
  }

  const ptsPayload = coords.map((c) => {
    const secVal = secMap.has(c.label) ? secMap.get(c.label) : null;
    const text = secVal != null && secondaryLabel
      ? `${c.label} · ${primaryLabel || "Wert"}: ${fmtNum(c.v, decimals)} ${unit} · ${secondaryLabel}: ${fmtNum(secVal, decimals)} ${unit}`
      : `${c.label} · ${fmtNum(c.v, decimals)} ${unit}`;
    return { xPct: (c.x / w) * 100, x: c.x, y: c.y, text };
  });

  const avg = valid.reduce((a, p) => a + Number(p.v), 0) / valid.length;
  const mn = Math.min(...valid.map((p) => Number(p.v)));
  const mx = Math.max(...valid.map((p) => Number(p.v)));
  const last = Number(valid[valid.length - 1].v);

  return `
    <div class="chart-stats tnum">
      <span>Letzter: <strong style="color:${color}">${fmtNum(last, decimals)} ${esc(unit)}</strong></span>
      <span>Ø ${fmtNum(avg, decimals)}</span>
      <span>Min ${fmtNum(mn, decimals)} · Max ${fmtNum(mx, decimals)}</span>
    </div>
    ${secPath && secondaryLabel ? `
      <div class="chart-legend">
        <span><i style="background:${color}"></i>${esc(primaryLabel)}</span>
        <span><i style="background:${secondaryColor};border-top:2px dashed ${secondaryColor};height:0"></i>${esc(secondaryLabel)}</span>
      </div>
    ` : ""}
    <div class="chart-box" data-chart-id="${esc(id)}" data-points='${esc(JSON.stringify(ptsPayload))}'>
      <svg viewBox="0 0 ${w} ${h}" class="chart-svg" preserveAspectRatio="none">
        <defs>
          <linearGradient id="grad-${esc(id)}" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stop-color="${color}" stop-opacity="0.26" />
            <stop offset="100%" stop-color="${color}" stop-opacity="0.01" />
          </linearGradient>
        </defs>
        ${gridTicks}
        ${corridorSvg}
        <path d="${areaD}" fill="url(#grad-${esc(id)})" />
        ${secPath ? `<path d="${secPath}" fill="none" stroke="${secondaryColor}" stroke-width="1.8" stroke-dasharray="5 4" />` : ""}
        <path d="${lineD}" fill="none" stroke="${color}" stroke-width="2.4" stroke-linejoin="round" stroke-linecap="round" />
        ${coords.length <= 35 ? coords.map((c) => `<circle cx="${c.x.toFixed(1)}" cy="${c.y.toFixed(1)}" r="2.6" fill="${color}" />`).join("") : ""}
        <line class="chart-crosshair hidden" x1="0" y1="${padT}" x2="0" y2="${padT + innerH}" stroke="var(--text-muted)" stroke-width="1" stroke-dasharray="2 2" />
        <circle class="chart-dot hidden" cx="0" cy="0" r="4.5" fill="${color}" stroke="var(--surface)" stroke-width="2" />
        ${xLabels}
      </svg>
      <div class="chart-tooltip hidden"></div>
    </div>
  `;
}

export function renderBarChart({ id, bars = [], color = "var(--cyan)", unit = "", decimals = 0, height = 185 }) {
  if (!bars.length) return `<div class="chart-empty">Noch keine Daten vorhanden.</div>`;
  const w = 520;
  const h = height;
  const padL = 40;
  const padR = 12;
  const padT = 14;
  const padB = 26;
  const innerW = w - padL - padR;
  const innerH = h - padT - padB;
  const maxVal = Math.max(1, ...bars.map((b) => Number(b.v) || 0)) * 1.15;

  const slotW = innerW / bars.length;
  const barW = Math.max(8, Math.min(36, slotW * 0.62));

  const gridTicks = [0, 0.5, 1].map((t) => {
    const val = maxVal * (1 - t);
    const y = padT + innerH * t;
    return `
      <line x1="${padL}" y1="${y.toFixed(1)}" x2="${w - padR}" y2="${y.toFixed(1)}" stroke="var(--border)" stroke-width="0.8" stroke-dasharray="3 3" />
      <text x="${padL - 5}" y="${(y + 3.5).toFixed(1)}" text-anchor="end" fill="var(--text-muted)" font-size="10" class="tnum">${fmtNum(val, decimals)}</text>
    `;
  }).join("");

  const ptsPayload = [];
  const barSvgs = bars.map((b, i) => {
    const val = Math.max(0, Number(b.v) || 0);
    const bh = (val / maxVal) * innerH;
    const x = padL + slotW * i + (slotW - barW) / 2;
    const y = padT + innerH - bh;
    const fill = b.color || color;
    ptsPayload.push({
      xPct: ((x + barW / 2) / w) * 100,
      x: x + barW / 2,
      y,
      text: `${b.label} · ${fmtNum(val, decimals)} ${unit}${b.extra ? ` · ${b.extra}` : ""}`,
    });
    return `
      <rect x="${x.toFixed(1)}" y="${y.toFixed(1)}" width="${barW.toFixed(1)}" height="${Math.max(1, bh).toFixed(1)}" rx="5" fill="${fill}" opacity="0.9" />
      <text x="${(x + barW / 2).toFixed(1)}" y="${h - 8}" text-anchor="middle" fill="var(--text-muted)" font-size="9.5" class="tnum">${esc(b.label)}</text>
    `;
  }).join("");

  return `
    <div class="chart-box" data-chart-id="${esc(id)}" data-points='${esc(JSON.stringify(ptsPayload))}'>
      <svg viewBox="0 0 ${w} ${h}" class="chart-svg" preserveAspectRatio="none">
        ${gridTicks}
        ${barSvgs}
        <circle class="chart-dot hidden" cx="0" cy="0" r="4" fill="${color}" stroke="var(--surface)" stroke-width="2" />
      </svg>
      <div class="chart-tooltip hidden"></div>
    </div>
  `;
}

export function renderIntradayChart({
  id,
  times = [],
  values = [],
  color = "var(--cyan)",
  unit = "",
  barMode = false,
  yMin = null,
  yMax = null,
  height = 150,
}) {
  const count = Math.min(times.length, values.length);
  if (count < 2) return "";
  const pts = [];
  for (let i = 0; i < count; i++) {
    const v = Number(values[i]);
    if (Number.isFinite(v) && v >= 0) {
      pts.push({ label: times[i], v });
    }
  }
  if (pts.length < 2) return "";

  const w = 520;
  const h = height;
  const padL = 36;
  const padR = 10;
  const padT = 12;
  const padB = 24;
  const innerW = w - padL - padR;
  const innerH = h - padT - padB;

  const lo = yMin != null ? yMin : Math.floor(Math.min(...pts.map((p) => p.v)) * 0.92);
  const hi = yMax != null ? yMax : Math.ceil(Math.max(lo + 1, ...pts.map((p) => p.v)) * 1.05);
  const xOf = (i) => padL + (i / (pts.length - 1)) * innerW;
  const yOf = (v) => padT + innerH - ((v - lo) / (hi - lo)) * innerH;

  const gridTicks = [0, 0.5, 1].map((t) => {
    const val = lo + (hi - lo) * (1 - t);
    const y = padT + innerH * t;
    return `
      <line x1="${padL}" y1="${y.toFixed(1)}" x2="${w - padR}" y2="${y.toFixed(1)}" stroke="var(--border)" stroke-width="0.7" stroke-dasharray="3 3" />
      <text x="${padL - 5}" y="${(y + 3.5).toFixed(1)}" text-anchor="end" fill="var(--text-muted)" font-size="9.5" class="tnum">${Math.round(val)}</text>
    `;
  }).join("");

  const tickIdxs = pickEvenTickIndices(pts.length, 5);
  const xLabels = tickIdxs
    .map((idx) => {
      const p = pts[idx];
      const anchor = idx === 0 ? "start" : idx === pts.length - 1 ? "end" : "middle";
      const tx = idx === 0 ? padL : idx === pts.length - 1 ? w - padR : xOf(idx);
      return `<text x="${tx.toFixed(1)}" y="${h - 6}" text-anchor="${anchor}" fill="var(--text-muted)" font-size="9.5" class="tnum">${esc(p.label)}</text>`;
    })
    .join("");

  let bodySvg = "";
  const ptsPayload = pts.map((p, i) => ({
    xPct: (xOf(i) / w) * 100,
    x: xOf(i),
    y: yOf(p.v),
    text: `${p.label} Uhr · ${Math.round(p.v)} ${unit}`,
  }));

  if (barMode) {
    const bw = Math.max(1.5, innerW / pts.length - 0.5);
    bodySvg = pts.map((p, i) => {
      const x = xOf(i) - bw / 2;
      const y = yOf(p.v);
      const bh = Math.max(1, padT + innerH - y);
      const barColor = p.v <= 25 ? "var(--cyan)" : p.v <= 50 ? "var(--amber)" : "var(--orange)";
      return `<rect x="${x.toFixed(1)}" y="${y.toFixed(1)}" width="${bw.toFixed(1)}" height="${bh.toFixed(1)}" fill="${barColor}" opacity="0.85" />`;
    }).join("");
  } else {
    const d = pts.map((p, i) => `${i === 0 ? "M" : "L"} ${xOf(i).toFixed(1)} ${yOf(p.v).toFixed(1)}`).join(" ");
    const areaD = `${d} L ${xOf(pts.length - 1).toFixed(1)} ${(padT + innerH).toFixed(1)} L ${xOf(0).toFixed(1)} ${(padT + innerH).toFixed(1)} Z`;
    bodySvg = `
      <defs>
        <linearGradient id="ig-${esc(id)}" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stop-color="${color}" stop-opacity="0.24" />
          <stop offset="100%" stop-color="${color}" stop-opacity="0.02" />
        </linearGradient>
      </defs>
      <path d="${areaD}" fill="url(#ig-${esc(id)})" />
      <path d="${d}" fill="none" stroke="${color}" stroke-width="2" stroke-linejoin="round" />
    `;
  }

  return `
    <div class="chart-box" data-chart-id="${esc(id)}" data-points='${esc(JSON.stringify(ptsPayload))}'>
      <svg viewBox="0 0 ${w} ${h}" class="chart-svg" preserveAspectRatio="none">
        ${gridTicks}
        ${bodySvg}
        <line class="chart-crosshair hidden" x1="0" y1="${padT}" x2="0" y2="${padT + innerH}" stroke="var(--text-muted)" stroke-width="1" stroke-dasharray="2 2" />
        <circle class="chart-dot hidden" cx="0" cy="0" r="4" fill="${color}" stroke="var(--surface)" stroke-width="2" />
        ${xLabels}
      </svg>
      <div class="chart-tooltip hidden"></div>
    </div>
  `;
}

export function bindChartTooltips(root) {
  if (!root) return;
  root.querySelectorAll(".chart-box[data-points]").forEach((box) => {
    let pts = [];
    try { pts = JSON.parse(box.dataset.points || "[]"); } catch { return; }
    if (!pts.length) return;
    const tip = box.querySelector(".chart-tooltip");
    const line = box.querySelector(".chart-crosshair");
    const dot = box.querySelector(".chart-dot");

    const showAt = (clientX) => {
      const rect = box.getBoundingClientRect();
      const rel = Math.max(0, Math.min(1, (clientX - rect.left) / Math.max(1, rect.width)));
      const targetPct = rel * 100;
      let best = pts[0];
      let bestDist = Infinity;
      for (const p of pts) {
        const d = Math.abs(p.xPct - targetPct);
        if (d < bestDist) { bestDist = d; best = p; }
      }
      if (line) {
        line.setAttribute("x1", best.x);
        line.setAttribute("x2", best.x);
        line.classList.remove("hidden");
      }
      if (dot) {
        dot.setAttribute("cx", best.x);
        dot.setAttribute("cy", best.y);
        dot.classList.remove("hidden");
      }
      if (tip) {
        tip.textContent = best.text;
        tip.style.left = `${Math.max(12, Math.min(88, best.xPct))}%`;
        tip.classList.remove("hidden");
      }
    };

    const hide = () => {
      line?.classList.add("hidden");
      dot?.classList.add("hidden");
      tip?.classList.add("hidden");
    };

    box.addEventListener("pointermove", (e) => showAt(e.clientX));
    box.addEventListener("pointerdown", (e) => showAt(e.clientX));
    box.addEventListener("pointerleave", hide);
  });
}

/* FitPace 网页端：与 Android Compose 版同一套交互与视觉规格。 */

const scrollEl = document.getElementById('scroll');
const barEl = document.getElementById('bottombar');
const overlayEl = document.getElementById('overlay');

/* ---------- 通用工具 ---------- */

const clamp = (v, lo, hi) => Math.min(hi, Math.max(lo, v));
const fmt1 = v => Number(v || 0).toFixed(1);
const fmt0 = v => String(Math.round(Number(v || 0)));
const fmtGoal = v => (v == null || v <= 0 ? '--' : String(Math.round(v)));
const signed1 = v => (v >= 0 ? '+' : '') + Number(v).toFixed(1);

function durationText(seconds) {
  const s = Math.max(0, Math.floor(seconds));
  const h = Math.floor(s / 3600);
  const m = Math.floor((s % 3600) / 60);
  const sec = s % 60;
  const pad = n => String(n).padStart(2, '0');
  return h > 0 ? `${h}:${pad(m)}:${pad(sec)}` : `${m}:${pad(sec)}`;
}

function monthDayText(date) {
  const d = new Date(`${date}T00:00:00`);
  return Number.isNaN(d.getTime()) ? date : `${d.getMonth() + 1}月${d.getDate()}日`;
}

function weekdayText(date) {
  const d = new Date(`${date}T00:00:00`);
  if (Number.isNaN(d.getTime())) return '';
  return ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][d.getDay()];
}

const esc = s => String(s ?? '').replace(/[&<>"']/g, c => (
  { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]
));

async function req(method, url, body) {
  const res = await fetch(url, {
    method,
    headers: body ? { 'Content-Type': 'application/json' } : undefined,
    body: body ? JSON.stringify(body) : undefined,
  });
  if (!res.ok) {
    let detail = res.statusText;
    try { detail = (await res.json()).detail || detail; } catch { /* 保留状态文本 */ }
    throw new Error(detail);
  }
  return res.status === 204 ? null : res.json();
}

const api = {
  get: url => req('GET', url),
  post: (url, body) => req('POST', url, body ?? {}),
  put: (url, body) => req('PUT', url, body),
  del: url => req('DELETE', url),
};

let toastTimer = null;
function toast(text) {
  const old = document.querySelector('.toast');
  if (old) old.remove();
  const el = document.createElement('div');
  el.className = 'toast';
  el.textContent = text;
  document.getElementById('phone').appendChild(el);
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => el.remove(), 1800);
}

/* ---------- 图标（极简线稿，对应 Compose 的 Material 图标位） ---------- */

const svg = (inner, size = 20, sw = 1.8) => `<svg width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="${sw}" stroke-linecap="round" stroke-linejoin="round">${inner}</svg>`;

const ICON = {
  event: svg('<rect x="4" y="5" width="16" height="16" rx="2.5"/><path d="M8.5 3v4M15.5 3v4M4 10.5h16M8 14h3"/>', 21),
  star: svg('<path d="M12 3.8l2.5 5.1 5.6.8-4 3.9.9 5.6-5-2.6-5 2.6.9-5.6-4-3.9 5.6-.8z"/>', 21),
  run: svg('<circle cx="14.5" cy="4.8" r="1.7"/><path d="M6.5 21l3.2-5.2 1.3-3.4L8 9.6 5 11.8"/><path d="M11 9.6L14.6 11l1.9 3 3 .6"/><path d="M12.6 13.2L11 17"/>', 21),
  clock: svg('<circle cx="12" cy="12" r="8.4"/><path d="M12 7.4V12l3.1 2"/>', 21),
  person: svg('<circle cx="12" cy="8" r="3.5"/><path d="M5.2 20c0-3.5 3-5.5 6.8-5.5s6.8 2 6.8 5.5"/>', 21),
  personAdd: svg('<circle cx="10" cy="8" r="3.2"/><path d="M4 19.5c0-3.2 2.7-5 6-5 1 0 2 .2 2.8.5"/><path d="M17.5 13v6M14.5 16h6"/>', 18),
  apps: svg('<rect x="4" y="4" width="4.4" height="4.4" rx="1"/><rect x="9.8" y="4" width="4.4" height="4.4" rx="1"/><rect x="15.6" y="4" width="4.4" height="4.4" rx="1"/><rect x="4" y="9.8" width="4.4" height="4.4" rx="1"/><rect x="9.8" y="9.8" width="4.4" height="4.4" rx="1"/><rect x="15.6" y="9.8" width="4.4" height="4.4" rx="1"/><rect x="4" y="15.6" width="4.4" height="4.4" rx="1"/><rect x="9.8" y="15.6" width="4.4" height="4.4" rx="1"/><rect x="15.6" y="15.6" width="4.4" height="4.4" rx="1"/>', 22),
  chevronRight: svg('<path d="M9.5 5.5l6.5 6.5-6.5 6.5"/>', 20),
  expandMore: svg('<path d="M5.5 9.5l6.5 6.5 6.5-6.5"/>', 20),
  expandLess: svg('<path d="M5.5 14.5l6.5-6.5 6.5 6.5"/>', 18),
  breakfast: svg('<path d="M5 9h11v4.5a5.5 5.5 0 0 1-11 0z"/><path d="M16 10.5h1.8a2 2 0 0 1 0 4H16"/><path d="M4 20h14"/>', 23),
  lunch: svg('<path d="M7 3v8M5 3v5a2 2 0 0 0 4 0V3"/><path d="M7 11v10"/><path d="M16 3c-1.6 1.4-2.4 3.4-2.4 5.6 0 1.7.9 2.9 2.4 3.2V21"/>', 23),
  dinner: svg('<path d="M4 14h12a6 6 0 0 0-12 0z"/><path d="M3 17.5h14"/><path d="M19 5v14M16.5 7.5h5"/>', 23),
  snack: svg('<path d="M4.5 15c1.5-4.5 5-7 9-7 3 0 5.5 1.6 6 4-4 .6-7.5 2.4-10 5.5-2 .4-4-.6-5-2.5z"/><path d="M8 13.5l2 2M11.5 11l2 2"/>', 23),
  drink: svg('<path d="M6 4h12l-1.4 15.2a1.6 1.6 0 0 1-1.6 1.4h-6a1.6 1.6 0 0 1-1.6-1.4z"/><path d="M6.8 10.5h10.4"/>', 23),
  scale: svg('<rect x="3.5" y="6" width="17" height="12" rx="2.5"/><path d="M8.5 12h7M12 9.5v5"/>', 23),
  folder: svg('<path d="M3.5 7.5A1.5 1.5 0 0 1 5 6h4l2 2.5h8a1.5 1.5 0 0 1 1.5 1.5v7A1.5 1.5 0 0 1 19 18.5H5A1.5 1.5 0 0 1 3.5 17z"/>', 18),
  folderOpen: svg('<path d="M3.5 7.5A1.5 1.5 0 0 1 5 6h4l2 2.5h8a1.5 1.5 0 0 1 1.5 1.5v1H3.5z"/><path d="M3.5 11h17l-2 7.5H5.5z"/>', 20),
  refresh: svg('<path d="M20 12a8 8 0 1 1-2.6-5.9"/><path d="M20 4v4.5h-4.5"/>', 18),
  play: svg('<path d="M8 5.5l10 6.5-10 6.5z"/>', 18),
  add: svg('<path d="M12 5.5v13M5.5 12h13"/>', 18),
  search: svg('<circle cx="11" cy="11" r="6.4"/><path d="M15.8 15.8L20 20"/>', 18),
  camera: svg('<path d="M4 8.5h3l1.5-2h7L17 8.5h3v10H4z"/><circle cx="12" cy="13" r="3.2"/>', 18),
  close: svg('<path d="M6 6l12 12M18 6L6 18"/>', 20),
  trash: svg('<path d="M5 7.5h14M9.5 7.5V5.8h5v1.7M7 7.5l.8 11.2h8.4L17 7.5"/><path d="M10.5 11v5M13.5 11v5"/>', 19),
  back: svg('<path d="M15 5l-7 7 7 7"/>', 22),
  check: svg('<path d="M5 12.5l4.5 4.5L19 7"/>', 14),
};

/* ---------- 器械线稿（对应 EquipmentGlyph） ---------- */

function glyph(equipment, size = 30, color = 'var(--glyph)', sw = 2) {
  const w = size;
  const h = size;
  const cx = w / 2;
  const cy = h / 2;
  const L = (x1, y1, x2, y2, width = sw) => `<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}" stroke="${color}" stroke-width="${width}" stroke-linecap="round"/>`;
  const C = (x, y, r, width = sw) => `<circle cx="${x}" cy="${y}" r="${r}" fill="none" stroke="${color}" stroke-width="${width}"/>`;
  let inner = '';

  if (equipment === '杠铃' || equipment === '史密斯') {
    inner += L(w * 0.1, cy, w * 0.9, cy);
    [0.22, 0.31, 0.69, 0.78].forEach(x => { inner += L(w * x, cy - h * 0.2, w * x, cy + h * 0.2); });
  } else if (equipment === '哑铃') {
    inner += L(w * 0.32, cy, w * 0.68, cy);
    [0.3, 0.7].forEach(x => { inner += L(w * x, cy - h * 0.2, w * x, cy + h * 0.2, sw + 2); });
  } else if (equipment === '壶铃') {
    inner += C(cx, cy + h * 0.08, w * 0.2);
    const rx = w * 0.14;
    const ry = h * 0.16;
    const acy = cy - h * 0.18;
    const sx = cx + rx * Math.cos((200 * Math.PI) / 180);
    const sy = acy + ry * Math.sin((200 * Math.PI) / 180);
    const ex = cx + rx * Math.cos((340 * Math.PI) / 180);
    const ey = acy + ry * Math.sin((340 * Math.PI) / 180);
    inner += `<path d="M${sx} ${sy} A${rx} ${ry} 0 0 1 ${ex} ${ey}" fill="none" stroke="${color}" stroke-width="${sw}" stroke-linecap="round"/>`;
  } else if (equipment === '绳索') {
    inner += C(w * 0.66, h * 0.2, w * 0.07);
    inner += L(w * 0.66, h * 0.27, w * 0.66, h * 0.68);
    inner += L(w * 0.52, h * 0.7, w * 0.8, h * 0.7, sw + 1);
  } else if (equipment === '器械') {
    inner += L(w * 0.3, h * 0.14, w * 0.3, h * 0.86);
    inner += L(w * 0.7, h * 0.3, w * 0.7, h * 0.86);
    inner += L(w * 0.3, h * 0.3, w * 0.7, h * 0.3);
    inner += L(w * 0.3, h * 0.62, w * 0.62, h * 0.62);
  } else if (equipment === '自重') {
    inner += C(cx, h * 0.24, w * 0.09);
    inner += L(cx, h * 0.34, cx, h * 0.66);
    inner += L(cx, h * 0.44, cx - w * 0.18, h * 0.58);
    inner += L(cx, h * 0.44, cx + w * 0.18, h * 0.58);
    inner += L(cx, h * 0.66, cx - w * 0.14, h * 0.86);
    inner += L(cx, h * 0.66, cx + w * 0.14, h * 0.86);
  } else {
    inner += L(w * 0.22, cy, w * 0.78, cy);
    inner += C(cx, cy, w * 0.14);
  }
  return `<svg width="${w}" height="${h}" viewBox="0 0 ${w} ${h}">${inner}</svg>`;
}

/* ---------- 圆环 ---------- */

function ring(progress, color, size, stroke, inner) {
  const r = (size - stroke) / 2;
  const c = 2 * Math.PI * r;
  const p = clamp(progress, 0, 1);
  return `<div style="position:relative;width:${size}px;height:${size}px;display:flex;align-items:center;justify-content:center;">
    <svg width="${size}" height="${size}" style="position:absolute;inset:0;">
      <circle cx="${size / 2}" cy="${size / 2}" r="${r}" fill="none" stroke="${color}" stroke-opacity="0.16" stroke-width="${stroke}"/>
      <circle cx="${size / 2}" cy="${size / 2}" r="${r}" fill="none" stroke="${color}" stroke-width="${stroke}" stroke-linecap="round"
        stroke-dasharray="${c.toFixed(2)}" stroke-dashoffset="${(c * (1 - p)).toFixed(2)}" transform="rotate(-90 ${size / 2} ${size / 2})"/>
    </svg>
    <div style="position:relative;">${inner}</div>
  </div>`;
}

/* ---------- 程序化矢量动作示范（与 Android PoseCanvas 同一套关节角度数据） ---------- */

const favStore = {
  all() { try { return JSON.parse(localStorage.getItem('fa_favorites') || '[]'); } catch { return []; } },
  has(n) { return favStore.all().includes(n); },
  toggle(n) {
    const a = favStore.all();
    const i = a.indexOf(n);
    if (i >= 0) a.splice(i, 1); else a.push(n);
    localStorage.setItem('fa_favorites', JSON.stringify(a));
    return i < 0;
  },
};

function poseSvg(poseKey, equipment, progress = 0.62, ghost = false, size = 240) {
  const poses = (S.guides && S.guides.poses) || {};
  const f = poses[poseKey] || poses.press_flat;
  if (!f) return '';
  const s = size;
  const line = Math.max(1.1, s * 0.009);
  const rad = d => d * Math.PI / 180;
  const polar = (p, len, deg) => [p[0] + len * Math.cos(rad(deg)), p[1] + len * Math.sin(rad(deg))];
  const mirror = d => 180 - d;
  const lerp = (a, b, t) => a.map((v, i) => v + (b[i] - v) * t);
  const L = (p, q, w) => `<line x1="${p[0].toFixed(1)}" y1="${p[1].toFixed(1)}" x2="${q[0].toFixed(1)}" y2="${q[1].toFixed(1)}" stroke-width="${w.toFixed(1)}"/>`;
  const sk = a => {
    const hip = [a[0] * s, a[1] * s];
    const shoulder = polar(hip, s * 0.20, a[2]);
    const head = polar(shoulder, s * 0.095, a[2]);
    const elbowL = polar(shoulder, s * 0.115, a[3]);
    const wristL = polar(elbowL, s * 0.10, a[4]);
    const elbowR = polar(shoulder, s * 0.115, mirror(a[3]));
    const wristR = polar(elbowR, s * 0.10, mirror(a[4]));
    const kneeL = polar(hip, s * 0.13, a[5]);
    const ankleL = polar(kneeL, s * 0.13, a[6]);
    const kneeR = polar(hip, s * 0.13, mirror(a[5]));
    const ankleR = polar(kneeR, s * 0.13, mirror(a[6]));
    return { hip, shoulder, head, elbowL, wristL, elbowR, wristR, kneeL, ankleL, kneeR, ankleR };
  };
  /* 肉感肢体：深灰描边 + 浅灰填充，关节靠圆头线帽自然衔接 */
  const body = k => {
    const segs = [
      [k.shoulder, k.elbowR, s * 0.055],
      [k.elbowR, k.wristR, s * 0.042],
      [k.hip, k.kneeR, s * 0.078],
      [k.kneeR, k.ankleR, s * 0.052],
      [k.shoulder, k.hip, s * 0.115],
      [k.shoulder, k.head, s * 0.036],
      [k.shoulder, k.elbowL, s * 0.058],
      [k.elbowL, k.wristL, s * 0.045],
      [k.hip, k.kneeL, s * 0.082],
      [k.kneeL, k.ankleL, s * 0.055],
    ];
    const limbs = segs.map(([a, b, w]) => {
      const inner = Math.max(1, w - line * 2.2);
      return `<line class="po" x1="${a[0].toFixed(1)}" y1="${a[1].toFixed(1)}" x2="${b[0].toFixed(1)}" y2="${b[1].toFixed(1)}" stroke-width="${w.toFixed(1)}"/>` +
             `<line class="pi" x1="${a[0].toFixed(1)}" y1="${a[1].toFixed(1)}" x2="${b[0].toFixed(1)}" y2="${b[1].toFixed(1)}" stroke-width="${inner.toFixed(1)}"/>`;
    }).join('');
    /* 头颈：填充圆先盖住脖子描边，再在下方补描边弧，避免出现断头球 */
    const h = k.head, hr = s * 0.05;
    const neck = segs[5];
    const nx = neck[0], ny = neck[1], nw = neck[2];
    return limbs +
      `<line class="pi" x1="${nx[0].toFixed(1)}" y1="${nx[1].toFixed(1)}" x2="${h[0].toFixed(1)}" y2="${h[1].toFixed(1)}" stroke-width="${Math.max(1, nw - line * 2.2).toFixed(1)}"/>` +
      `<circle class="ph" cx="${h[0].toFixed(1)}" cy="${h[1].toFixed(1)}" r="${hr.toFixed(1)}" stroke-width="${(line * 1.5).toFixed(1)}"/>`;
  };

  /* 躯干解剖分割线（腹线 + 胸线） */
  const detail = k => {
    const sh = k.shoulder, hip = k.hip;
    let d = L(sh, hip, line * 0.8);
    const dx = hip[0] - sh[0], dy = hip[1] - sh[1];
    const len = Math.hypot(dx, dy) || 1;
    const nx = -dy / len, ny = dx / len;
    const c = [sh[0] + dx * 0.28, sh[1] + dy * 0.28];
    d += L([c[0] + nx * s * 0.05, c[1] + ny * s * 0.05], [c[0] - nx * s * 0.05, c[1] - ny * s * 0.05], line * 0.7);
    return d;
  };

  let env = '';
  const P = (x, y) => [x * s, y * s];
  if (f.prop === 'floor') env += L(P(0.08, 0.90), P(0.92, 0.90), line * 1.3);
  else if (f.prop === 'bench') {
    env += L(P(0.22, 0.66), P(0.82, 0.66), line * 2.4);
    env += L(P(0.30, 0.67), P(0.30, 0.87), line * 1.5) + L(P(0.74, 0.67), P(0.74, 0.87), line * 1.5);
  } else if (f.prop === 'bar') env += L(P(0.18, 0.14), P(0.82, 0.14), line * 1.9);
  else if (f.prop === 'bars') env += L(P(0.32, 0.42), P(0.32, 0.88), line * 1.7) + L(P(0.68, 0.42), P(0.68, 0.88), line * 1.7);
  else if (f.prop === 'cable') {
    env += `<circle cx="${(0.72 * s).toFixed(1)}" cy="${(0.16 * s).toFixed(1)}" r="${(0.035 * s).toFixed(1)}" stroke-width="${line.toFixed(1)}"/>`;
    env += L(P(0.72, 0.20), P(0.72, 0.72), line * 1.1);
  } else if (f.prop === 'machine') env += L(P(0.16, 0.20), P(0.16, 0.88), line * 1.5) + L(P(0.84, 0.28), P(0.84, 0.88), line * 1.5);

  const current = sk(lerp(f.start, f.end, progress));
  let eq = '';
  const mid = p => [(p.wristL[0] + p.wristR[0]) / 2, (p.wristL[1] + p.wristR[1]) / 2];
  const w = mid(current);
  if (equipment === '杠铃' || equipment === '史密斯') {
    const dx = s * 0.30;
    eq += L([w[0] - dx, w[1]], [w[0] + dx, w[1]], line * 1.9);
    [-1, 1].forEach(sign => {
      const x = w[0] + sign * dx * 0.82;
      eq += L([x, w[1] - s * 0.055], [x, w[1] + s * 0.055], line * 2.1);
    });
  } else if (equipment === '哑铃') {
    [current.wristL, current.wristR].forEach(p => {
      eq += L([p[0] - s * 0.045, p[1]], [p[0] + s * 0.045, p[1]], line * 1.7);
      eq += L([p[0] - s * 0.045, p[1] - s * 0.035], [p[0] - s * 0.045, p[1] + s * 0.035], line * 2.1);
      eq += L([p[0] + s * 0.045, p[1] - s * 0.035], [p[0] + s * 0.045, p[1] + s * 0.035], line * 2.1);
    });
  } else if (equipment === '壶铃') {
    eq += `<circle cx="${w[0].toFixed(1)}" cy="${(w[1] + s * 0.06).toFixed(1)}" r="${(s * 0.055).toFixed(1)}" stroke-width="${(line * 1.7).toFixed(1)}"/>`;
  } else if (equipment === '绳索') eq += L(w, P(0.72, 0.20), line * 1.3);

  const from = mid(sk(f.start));
  const to = mid(sk(f.end));
  const dx = to[0] - from[0], dy = to[1] - from[1];
  const len = Math.hypot(dx, dy);
  let motion = '';
  if (len >= s * 0.04) {
    const ux = dx / len, uy = dy / len;
    const tip = [to[0] + ux * s * 0.02, to[1] + uy * s * 0.02];
    const wing = s * 0.035;
    motion += L(from, tip, line * 0.7);
    motion += L(tip, [tip[0] - ux * wing - uy * wing * 0.6, tip[1] - uy * wing + ux * wing * 0.6], line * 0.7);
    motion += L(tip, [tip[0] - ux * wing + uy * wing * 0.6, tip[1] - uy * wing - ux * wing * 0.6], line * 0.7);
  }
  const ghostHtml = ghost ? `<g class="pose-ghost" stroke-linecap="round">${body(sk(f.start))}</g>` : '';
  return `<svg viewBox="0 0 ${s} ${s}" width="100%" height="100%" role="img" aria-label="动作姿势示意">
    <g class="pose-env" fill="none" stroke-linecap="round">${env}</g>
    ${ghostHtml}
    <g class="pose-figure" stroke-linecap="round">${body(current)}</g>
    <g class="pose-detail" fill="none" stroke-linecap="round">${detail(current)}</g>
    <g class="pose-gear" fill="none" stroke-linecap="round">${eq}</g>
    <g class="pose-motion" fill="none" stroke-linecap="round">${motion}</g>
  </svg>`;
}

/* ---------- 全局状态 ---------- */

const TABS = [
  { label: '训练', icon: ICON.event },
  { label: '动作', icon: ICON.run },
  { label: '历史', icon: ICON.clock },
  { label: '我的', icon: ICON.person },
];

const S = {
  tab: 0,
  sessionOpen: false,
  demoOpen: false,
  demo: null,
  templatesOpen: false,
  guides: null,
  meta: null,
  home: null,
  history: null,
  profile: null,
  trend: { days: 7, metric: 'volume', data: [] },
  showAllPlans: false,
  lib: {
    query: '', groupIndex: 0, equipment: null, pinnedOnly: false, tab: 'all',
    limit: 60,
    exercises: [], usage: {}, groups: [], equipmentOrdered: [],
  },
  sess: null,
  selectedExercise: null,
  plannedTotalSets: null,
  isBodyweight: false,
  inputError: null,
  rest: { state: 'idle', set: null, targetSec: 0, endAt: 0, remainingSec: 0 },
  elapsedSec: 0,
  ui: {
    dietCollapsed: false,
    planTabIndex: 0,
    foldersOpen: true,
    expandedFolders: new Set(),
    sheet: null,
    dialog: null,
    libDetail: null,
    sessionExerciseExpanded: null,
    expandedPlan: null,
    mealQuery: '',
    mealSelected: null,
    mealAmount: '100',
    tplQuery: '',
    tplSelected: [],
    tplName: '',
    folderName: '',
  },
};

const restTimer = {
  setEntered(n) { S.rest = { state: 'waiting', set: n, targetSec: 0, endAt: 0, remainingSec: 0 }; },
  start(n, sec) {
    S.rest = { state: 'counting', set: n, targetSec: sec, endAt: Date.now() + sec * 1000, remainingSec: sec };
    notifyPermission();
  },
  end() { S.rest = { state: 'idle', set: null, targetSec: 0, endAt: 0, remainingSec: 0 }; },
};

let notifyReady = false;
function notifyPermission() {
  if (notifyReady || !('Notification' in window) || Notification.permission !== 'default') return;
  notifyReady = true;
  Notification.requestPermission();
}

function notifyRestDone(nextSet) {
  if (!('Notification' in window) || Notification.permission !== 'granted') return;
  try {
    new Notification('组间歇结束', { body: `可以开始第 ${nextSet} 组了`, tag: 'rest' });
  } catch { /* 部分浏览器需要 ServiceWorker，忽略即可 */ }
}

/* ---------- 渲染入口 ---------- */

function render() {
  if (S.templatesOpen) {
    barEl.style.display = 'none';
    scrollEl.className = 'scroll flush';
    scrollEl.innerHTML = renderTemplateHub();
  } else if (S.demoOpen) {
    barEl.style.display = 'none';
    scrollEl.className = 'scroll flush';
    scrollEl.innerHTML = renderDemo();
  } else if (S.sessionOpen) {
    barEl.style.display = 'none';
    scrollEl.className = 'scroll flush';
    scrollEl.innerHTML = renderSession();
  } else {
    barEl.style.display = 'flex';
    scrollEl.className = 'scroll';
    scrollEl.innerHTML = [renderHome, renderLibrary, renderHistory, renderProfile][S.tab]();
  }
  renderBar();
  renderOverlay();
  bindInputs();
}

function renderBar() {
  if (S.sessionOpen || S.demoOpen || S.templatesOpen) { barEl.innerHTML = ''; return; }
  barEl.innerHTML = `
    <div class="nav-capsule">
      ${TABS.map((t, i) => `<button class="nav-item ${i === S.tab ? 'on' : ''}" data-act="nav" data-i="${i}">
        ${t.icon}<span>${t.label}</span>
      </button>`).join('')}
    </div>
    <button class="fab" data-act="fab">训练</button>`;
}

function loading(label = '加载中…') {
  return `<div class="loading-wrap"><div class="spinner"></div><div>${label}</div></div>`;
}

/* ---------- 首页 ---------- */

function renderHome() {
  if (!S.home) return loading();
  const h = S.home;
  const today = h.date;
  return `
    <div class="home-top">
      <div class="home-date">${monthDayText(today)} ${weekdayText(today)}</div>
      <div class="grow"></div>
      <button class="text-btn" data-act="randomDemo" style="color:var(--ink)">${ICON.run}<span style="font-size:13px;color:var(--ink)">动作示范</span></button>
      <button class="icon-btn" data-act="goProfile">${ICON.apps}</button>
    </div>
    ${dietCard(h)}
    ${energyCard(h)}
    ${todayTraining(h)}
    ${templateEntryCard(h)}`;
}

function dietCard(h) {
  const collapsed = S.ui.dietCollapsed;
  const ringsHtml = collapsed ? '' : `
    <div class="row" style="align-items:flex-end;padding-top:2px;">
      <div class="kcal-now">${fmt0(h.intake.calories)}</div>
      <div class="kcal-target">&nbsp;/ 目标 ${fmtGoal(h.goal.calorieTarget)} 大卡</div>
    </div>
    <div class="rings">
      ${nutrientRing('蛋白(g)', h.intake.protein, h.goal.proteinTargetG, 'var(--protein)')}
      ${nutrientRing('碳水(g)', h.intake.carbs, h.goal.carbTargetG, 'var(--carb)')}
      ${nutrientRing('脂肪(g)', h.intake.fat, h.goal.fatTargetG, 'var(--fat)')}
      ${nutrientRing('饮水(ml)', h.waterMl, h.goal.waterTargetMl, 'var(--water)')}
    </div>`;
  return `<div class="card">
    <div class="row">
      <div style="font-size:20px;font-weight:700;">饮食记录</div>
      <div class="grow"></div>
      <button class="icon-btn" data-act="toggleDiet" style="color:var(--sub)">${collapsed ? ICON.chevronRight : ICON.expandMore}</button>
    </div>
    ${ringsHtml}
    <div class="divider" style="margin:12px 0;"></div>
    <div class="quick-actions">
      ${quickAction('早餐', ICON.breakfast, 'meal', 'breakfast')}
      ${quickAction('午餐', ICON.lunch, 'meal', 'lunch')}
      ${quickAction('晚餐', ICON.dinner, 'meal', 'dinner')}
      ${quickAction('加餐', ICON.snack, 'meal', 'snack')}
      ${quickAction('饮水', ICON.drink, 'water')}
      ${quickAction('记体重', ICON.scale, 'weight')}
    </div>
  </div>`;
}

/* 能量收支：左右分别展示「饮食吸收」与「运动消耗 + 静息消耗」，
   静息按全天固定估算，运动按当日累计；净平衡 = 摄入 − 总消耗。 */
function energyCard(h) {
  const r = h.resting || { kcal: 1680, weightKg: 70, weightEstimated: true, hours: 24 };
  const intake = h.intake.calories;
  const burn = h.totalBurnKcal ?? (h.burnedKcal + (r.kcal || 0));
  const net = h.netBalance ?? (intake - burn);
  const scale = Math.max(intake, burn, 1);
  const netPositive = net >= 0;
  return `<div class="card energy-card">
    <div class="row">
      <div style="font-size:17px;font-weight:700;">今日能量收支</div>
      <div class="grow"></div>
      <div style="font-size:11px;color:var(--faint);">全天估算 · 仅供参考</div>
    </div>
    <div class="energy-cols">
      <div class="energy-col in">
        <div class="energy-label">饮食吸收</div>
        <div class="energy-num">${fmt0(intake)}<span>kcal</span></div>
        <div class="energy-track"><div class="energy-fill" style="width:${clamp(intake / scale, 0, 1) * 100}%"></div></div>
        <div class="energy-sub">蛋白 ${fmt0(h.intake.protein)}g · 碳水 ${fmt0(h.intake.carbs)}g · 脂肪 ${fmt0(h.intake.fat)}g</div>
      </div>
      <div class="energy-col out">
        <div class="energy-label">能量消耗</div>
        <div class="energy-num">${fmt0(burn)}<span>kcal</span></div>
        <div class="energy-track"><div class="energy-fill" style="width:${clamp(burn / scale, 0, 1) * 100}%"></div></div>
        <div class="energy-sub">运动 ${fmt0(h.burnedKcal)} + 静息 ${fmt0(r.kcal)}</div>
      </div>
    </div>
    <div class="energy-burn-list">
      <div class="energy-burn-row"><span>运动消耗</span><b>${fmt1(h.burnedKcal)} kcal</b></div>
      <div class="energy-burn-row"><span>静息消耗</span><b>${fmt1(r.kcal)} kcal</b></div>
      <div class="energy-burn-row total"><span>合计消耗</span><b>${fmt1(burn)} kcal</b></div>
    </div>
    <div class="energy-net ${netPositive ? 'plus' : 'minus'}">
      <span>净平衡（摄入 − 合计消耗）</span>
      <b>${signed1(net)} kcal</b>
    </div>
  </div>`;
}

function nutrientRing(label, current, target, color) {
  const targetValue = target ?? 0;
  const progress = targetValue > 0 ? current / targetValue : 0;
  return `<div class="ring-cell">
    ${ring(progress, color, 66, 5, `<div class="ring-value">${fmt0(current)}</div>`)}
    <div class="ring-num">${fmt0(current)} / ${fmtGoal(target)}</div>
    <div class="ring-label">${label}</div>
    <div class="ring-pct">${Math.round(clamp(progress, 0, 1) * 100)}%</div>
  </div>`;
}

function quickAction(label, icon, act, meal) {
  return `<button class="quick-action" data-act="${act}" ${meal ? `data-meal="${meal}"` : ''}>
    ${icon}<span>${label}</span>
  </button>`;
}

function todayTraining(h) {
  const title = `<div class="section-title">今日训练</div>`;
  if (!h.sessions.length) {
    return `${title}<div class="card"><div class="row">
      <div class="grow col">
        <div style="font-size:15px;font-weight:600;">今天还没有训练</div>
        <div style="font-size:12px;color:var(--sub)">选好动作，逐组记录即可实时看到容量与消耗</div>
      </div>
      <button class="btn-outline" data-act="startTraining">开始</button>
    </div></div>`;
  }
  return title + [...h.sessions].reverse().map(summaryCard).join('');
}

function summaryCard(s) {
  const live = s.session.endedAt == null;
  const dur = durationText(((live ? Date.now() : s.session.endedAt) - s.session.startedAt) / 1000);
  return `<div class="card ${live ? 'clickable' : ''}" ${live ? 'data-act="openSession"' : ''}>
    <div class="row">
      <div class="grow col">
        <div class="row" style="gap:8px;">
          <div class="session-card-title">${esc(s.session.title)}</div>
          <div class="tag">${esc(s.session.planLabel)}</div>
        </div>
        <div class="row" style="gap:6px;margin-top:8px;">
          <div class="tag">动作 ${s.exerciseCount}</div>
          <div class="tag">组数 ${s.sets}</div>
          <div class="tag">容量 ${fmt0(s.totalVolume)}kg</div>
        </div>
      </div>
      <div class="col" style="align-items:flex-end;">
        <div class="session-dur">${dur}</div>
        <div class="session-state ${live ? 'live' : ''}">${live ? '进行中 · 点击继续' : '已完成'}</div>
      </div>
      <button class="icon-btn" data-act="askDelete" data-id="${s.session.id}" data-sets="${s.sets}"
        data-title="${esc(s.session.title)}" data-live="${live ? 1 : 0}"
        style="color:var(--faint);margin-left:2px;width:32px;height:32px;">${ICON.trash}</button>
    </div>
  </div>`;
}

/* ---------- 训练模版中心：官方计划 / 个人模版 两个选项集中选择 ---------- */

function templateEntryCard(h) {
  return `<div class="card template-entry" data-act="openTemplates">
    <div class="row" style="gap:12px;">
      <div class="plan-badge">模版</div>
      <div class="grow col">
        <div style="font-size:16px;font-weight:700;">训练模版</div>
      </div>
      <span style="color:var(--sub)">${ICON.chevronRight}</span>
    </div>
  </div>`;
}

function renderTemplateHub() {
  const h = S.home;
  if (!h) return loading();
  return `
    <div class="session-top">
      <button class="icon-btn" data-act="closeTemplates">${ICON.back}</button>
      <div class="grow col">
        <div class="title">训练模版</div>
        <div class="sub">两类模版集中选择 · 全部本地离线</div>
      </div>
    </div>
    <div style="padding:4px 16px 24px;">
      ${planTabs()}
      <div style="margin-top:14px;">${planBody(h)}</div>
      <div style="font-size:11px;color:var(--faint);margin-top:16px;line-height:1.6;">
        按 PRD F4，AI 生成个人计划暂缓；当前版本不引入 AI。模版启动后会自动带入动作清单，训练中可在「本场动作」窗口查看与切换。
      </div>
    </div>`;
}

function planTabs() {
  const h = S.home;
  const tplCount = h ? h.folders.reduce((n, f) => n + f.templates.length, 0) : 0;
  const opts = [
    { label: '官方计划', sub: `${h ? h.officialPlans.length : 13} 套内置计划`, icon: ICON.event },
    { label: '个人模版', sub: `${tplCount} 个自建模版`, icon: ICON.folderOpen },
  ];
  return `<div class="template-options">${opts.map((o, i) => `
    <button class="template-option ${i === S.ui.planTabIndex ? 'on' : ''}" data-act="planTab" data-i="${i}">
      <span class="to-icon">${o.icon}</span>
      <span class="grow col" style="align-items:flex-start;">
        <b>${o.label}</b><small>${o.sub}</small>
      </span>
      <span class="to-check">${i === S.ui.planTabIndex ? ICON.check : ''}</span>
    </button>`).join('')}</div>`;
}

function planBody(h) {
  if (S.ui.planTabIndex === 0) {
    const plans = h.officialPlans;
    return plans.map((p, i) => {
      const open = S.ui.expandedPlan === i;
      return `<div class="card">
        <div class="row" data-act="togglePlan" data-i="${i}" style="gap:12px;cursor:pointer;">
          <div class="plan-badge">计划</div>
          <div class="grow col">
            <div style="font-size:16px;font-weight:700;">${esc(p.name)}</div>
            <div style="font-size:11px;color:var(--sub)">${esc(p.focus)} · ${p.exerciseNames.length} 个动作</div>
          </div>
          <span style="color:var(--sub)">${open ? ICON.expandLess : ICON.expandMore}</span>
        </div>
        ${open ? `<div class="divider" style="margin:10px 0;"></div>
          <div class="chip-row">${p.exerciseNames.map((n, k) => `<div class="pill">${k + 1}. ${esc(n)}</div>`).join('')}</div>` : ''}
        <div class="row" style="margin-top:10px;gap:8px;">
          <button class="btn-outline grow" data-act="togglePlan" data-i="${i}">${open ? '收起动作' : '查看动作'}</button>
          <button class="btn grow" data-act="startPlanFromHub" data-i="${i}">${ICON.play}<span>用此计划开始</span></button>
        </div>
      </div>`;
    }).join('');
  }

  const foldersOpen = S.ui.foldersOpen;
  let html = `<div class="folder-header" data-act="toggleFolders">
    ${foldersOpen ? ICON.expandMore : ICON.chevronRight}
    <b>我的模版集 (${h.folders.length})</b>
  </div>`;
  if (foldersOpen) {
    if (!h.folders.length) html += `<div class="empty-tip">还没有模版集，先新建一个文件夹</div>`;
    html += h.folders.map(f => folderRow(f)).join('');
  }
  html += `<button class="add-folder" data-act="addFolder">
    <span style="color:var(--blue)">${ICON.folder}</span>
    <span class="grow" style="text-align:left;">新增文件夹</span>
    <span class="icon-btn" data-act="refreshHome" style="color:var(--sub)">${ICON.refresh}</span>
  </button>`;
  return html;
}

function folderRow(f) {
  const expanded = S.ui.expandedFolders.has(f.folder.id);
  const inner = expanded ? `
    <div class="divider" style="margin:10px 0;"></div>
    ${f.templates.length ? '' : `<div style="font-size:12px;color:var(--faint)">这个文件夹还没有模版</div>`}
    ${f.templates.map(t => `<div class="row" style="padding:6px 0;">
      <div class="grow col">
        <div style="font-size:14px;">${esc(t.template.name)}</div>
        <div style="font-size:11px;color:var(--sub);overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">
          ${t.exerciseNames.length ? esc(t.exerciseNames.join(' · ')) : '未预设动作'}
        </div>
      </div>
      <button class="text-btn" data-act="startTemplate" data-name="${esc(t.template.name)}"
        data-ex="${esc(t.exerciseNames.join('|'))}" style="font-size:12px;">开始</button>
    </div>`).join('')}
    <button class="text-btn" data-act="createTemplate" data-id="${f.folder.id}" data-name="${esc(f.folder.name)}" style="font-size:12px;margin-top:2px;">
      ${ICON.add}<span>新建模版</span>
    </button>` : '';
  return `<div class="card">
    <div class="row" data-act="toggleFolder" data-id="${f.folder.id}" style="cursor:pointer;">
      <span style="color:var(--blue)">${ICON.folderOpen}</span>
      <b style="flex:1;margin-left:10px;font-size:15px;font-weight:600;">${esc(f.folder.name)}</b>
      <span style="font-size:11px;color:var(--sub);margin-right:6px;">${f.templates.length} 个模版</span>
      <span style="color:var(--sub)">${expanded ? ICON.expandLess : ICON.expandMore}</span>
    </div>
    ${inner}
  </div>`;
}

/* ---------- 动作库 ---------- */

function guideMatch(e, q) {
  if (!q) return true;
  const m = S.guides && S.guides.byName ? S.guides.byName[e.name] : null;
  if (!m) return e.name.toLowerCase().includes(q);
  return [m.name, m.en, m.part, m.equipment, m.pattern, m.level,
    ...(m.aliases || []), ...(m.primary || []), ...(m.secondary || [])]
    .some(v => String(v || '').toLowerCase().includes(q));
}

function libCompute() {
  const g = S.lib.groups[S.lib.groupIndex] || { label: '全部', part: null, subPart: null };
  const q = S.lib.query.trim().toLowerCase();
  let items = S.lib.exercises.filter(e => {
    if (S.lib.tab === 'favorites' && !favStore.has(e.name)) return false;
    if (S.lib.tab === 'featured' && !e.isFeatured && !favStore.has(e.name)) return false;
    if (S.lib.pinnedOnly && !favStore.has(e.name)) return false;
    if (!q && g.part && e.bodyPart !== g.part) return false;
    if (!q && g.subPart && e.subBodyPart !== g.subPart) return false;
    if (S.lib.equipment && e.equipment !== S.lib.equipment) return false;
    return guideMatch(e, q);
  });
  if (S.lib.tab === 'common') {
    items = [...items].sort((a, b) => (S.lib.usage[b.name] || 0) - (S.lib.usage[a.name] || 0));
  }
  const total = items.length;
  const visible = items.slice(0, S.lib.limit);
  let sections;
  if (S.lib.tab === 'common') {
    sections = [{ title: '按使用次数', items: visible }];
  } else {
    const key = g.part && !q ? 'equipment' : 'bodyPart';
    const labels = key === 'equipment'
      ? S.lib.equipmentOrdered
      : S.lib.groups.filter(x => !x.subPart && x.part).map(x => x.part);
    sections = labels.map(l => ({ title: l, items: visible.filter(e => e[key] === l) }))
      .filter(s => s.items.length);
    const known = new Set(labels);
    const rest = visible.filter(e => !known.has(e[key]));
    if (rest.length) sections.push({ title: '其他', items: rest });
  }
  return {
    group: g, sections, total, shown: visible.length,
    featured: (S.lib.tab === 'featured' || S.lib.tab === 'all')
      ? items.filter(e => e.isFeatured).slice(0, 6) : [],
    hasMore: total > visible.length,
  };
}

function renderLibrary() {
  if (!S.lib.groups.length) return loading();
  const r = libCompute();
  const chips = [
    `<button class="pill ${S.lib.pinnedOnly ? 'on' : ''}" data-act="pinned">我的收藏</button>`,
    `<button class="pill ${!S.lib.equipment && !S.lib.pinnedOnly ? 'on' : ''}" data-act="equip" data-v="">全部</button>`,
    ...S.lib.equipmentOrdered.map(eq => `<button class="pill ${S.lib.equipment === eq ? 'on' : ''}" data-act="equip" data-v="${esc(eq)}">${esc(eq)}</button>`),
  ].join('');

  return `
    <div class="lib-search">
      <div class="lib-search-box">
        <span style="color:var(--sub)">${ICON.search}</span>
        <input id="lib-query" value="${esc(S.lib.query)}" placeholder="搜名称 / 英文名 / 肌群 / 器械" />
        <button class="icon-btn" data-act="randomDemo" title="随机看一个动作示范" style="color:var(--sub)">${ICON.refresh}</button>
      </div>
      <button class="lib-add" data-act="addExercise">${ICON.add}</button>
    </div>
    <div class="chips">${chips}</div>
    <div class="lib-count" id="lib-total" style="padding:2px 0 6px;">
      动作库 ${S.lib.exercises.length} 个 · 当前 ${r.total} 个结果 · ${S.guides ? S.guides.count : 0} 套完整示范 · 全部本地离线
    </div>
    <div class="lib-body">
      <div class="lib-side">
        ${S.lib.groups.map((g, i) => `<div class="side-item ${i === S.lib.groupIndex ? 'on' : ''} ${g.subPart ? 'sub' : ''}" data-act="group" data-i="${i}">
          <div class="bar"></div><div class="txt">${esc(g.label)}</div>
        </div>`).join('')}
      </div>
      <div class="lib-main" id="lib-main">${libMain()}</div>
    </div>`;
}

function libMain() {
  const r = libCompute();
  const tabs = [['all', '全部动作'], ['featured', '精选'], ['favorites', '收藏'], ['common', '常用']];
  const tabHtml = tabs.map(([v, text]) => `<button class="plan-tab ${S.lib.tab === v ? 'on' : ''}" data-act="libTab" data-v="${v}">
    <div class="label">${text}</div><div class="bar"></div></button>`).join('');

  const featured = r.featured.length ? `<div class="featured-row">
    ${r.featured.map(e => {
    const m = S.guides && S.guides.byName ? S.guides.byName[e.name] : null;
    return `<div class="featured-card" data-act="detail" data-name="${esc(e.name)}">
      <div class="featured-art">${poseSvg(m ? m.pose : 'press_flat', e.equipment, 0.62, false, 68)}</div>
      <div class="featured-name">${esc(e.name)}</div>
      <div class="featured-eq">${esc(e.equipment)}</div>
    </div>`;
  }).join('')}
  </div>` : '';

  const empty = r.sections.every(s => !s.items.length)
    ? `<div style="font-size:13px;color:var(--faint);padding:20px 0;">没有匹配的动作，换个关键词，或用右上角 + 新建</div>` : '';

  const sections = r.sections.map(s => `
    <div class="section-head">${esc(s.title)}</div>
    <div class="grid2">${s.items.map(e => exerciseCard(e)).join('')}</div>`).join('');

  const more = r.hasMore ? `<button class="btn-outline rect block" data-act="libMore" style="margin-top:14px;">
    继续显示（已显示 ${r.shown} / ${r.total}）</button>` : '';

  return `
    <div class="lib-tabs">${tabHtml}</div>
    <div class="lib-count">${esc(r.group.label)}部 · ${r.total} 个动作</div>
    ${featured}${empty}${sections}${more}`;
}

function exerciseCard(e) {
  const uses = S.lib.usage[e.name] || 0;
  const m = S.guides && S.guides.byName ? S.guides.byName[e.name] : null;
  const fav = favStore.has(e.name);
  return `<div class="ex-card" data-act="detail" data-name="${esc(e.name)}">
    <div class="ex-art">
      <div class="pose-thumb">${poseSvg(m ? m.pose : 'press_flat', e.equipment, 0.62, false, 100)}</div>
      <div class="ex-badge">示范</div>
      <button class="ex-fav ${fav ? 'on' : ''}" data-act="fav" data-name="${esc(e.name)}" title="收藏并置顶">${ICON.star}</button>
      ${uses > 0 ? `<div class="ex-uses">${uses}次</div>` : ''}
    </div>
    <div class="ex-card-name">${esc(e.name)}</div>
    <div class="ex-card-meta">${esc(e.bodyPart)} · ${esc(e.equipment)}</div>
  </div>`;
}

/* ---------- 动作示范页（与 Android ExerciseDemoScreen 对齐） ---------- */

const demoAnim = { timer: null, t: 0, dir: 1 };

function stopDemoAnim() {
  if (demoAnim.timer) clearInterval(demoAnim.timer);
  demoAnim.timer = null;
}

function startDemoAnim() {
  stopDemoAnim();
  if (!S.demoOpen || !S.demo) return;
  demoAnim.t = 0;
  demoAnim.dir = 1;
  const stage = document.getElementById('pose-stage');
  if (stage) stage.innerHTML = poseSvg(S.demo.poseKey, S.demo.equipment, 0, true, 240);
  demoAnim.timer = setInterval(() => {
    if (!S.demoOpen || !S.demo || !S.demo.playing) return;
    const el = document.getElementById('pose-stage');
    if (!el) return;
    demoAnim.t += 0.04 * demoAnim.dir;
    if (demoAnim.t >= 1) { demoAnim.t = 1; demoAnim.dir = -1; }
    if (demoAnim.t <= 0) { demoAnim.t = 0; demoAnim.dir = 1; }
    const eased = demoAnim.t * demoAnim.t * (3 - 2 * demoAnim.t);
    el.innerHTML = poseSvg(S.demo.poseKey, S.demo.equipment, eased, true, 240);
  }, 40);
}

function guideList(title, arr, numbered = false, tone = '') {
  if (!arr || !arr.length) return '';
  const tag = numbered ? 'ol' : 'ul';
  return `<div class="card guide-card ${tone}">
    <div class="guide-title">${title}</div>
    <${tag} class="guide-list">${arr.map(x => `<li>${esc(x)}</li>`).join('')}</${tag}>
  </div>`;
}

function guideTextCard(title, text, tone = '') {
  if (!text) return '';
  return `<div class="card guide-card ${tone}"><div class="guide-title">${title}</div>
    <div class="guide-text">${esc(text)}</div></div>`;
}

function renderDemo() {
  const d = S.demo;
  if (!d) return '';
  const fav = favStore.has(d.name);
  const head = `
    <div class="demo-top">
      <button class="icon-btn" data-act="closeDemo">${ICON.back}</button>
      <div class="grow col">
        <div class="title">动作示范</div>
        <div class="sub">${esc(d.part)} · ${esc(d.equipment)} · 本地离线</div>
      </div>
      <button class="icon-btn" data-act="toggleFavDemo" title="收藏">${ICON.star}</button>
    </div>
    <div class="demo-hero">
      <div class="demo-name">${esc(d.name)}</div>
      <div class="demo-en">${d.guide && d.guide.en ? esc(d.guide.en) : (d.custom ? '自建动作 · 通用要领' : '动作要领加载中')}</div>
    </div>`;
  const stage = `
    <div class="card demo-stage-card">
      <div class="pose-stage" id="pose-stage">${poseSvg(d.poseKey, d.equipment, 0.5, true, 240)}</div>
      <div class="pose-controls">
        <button class="btn-outline rect" data-act="togglePose">${d.playing ? '暂停动画' : '播放动画'}</button>
        <button class="btn-outline rect" data-act="poseFrame" data-v="0">起始</button>
        <button class="btn-outline rect" data-act="poseFrame" data-v="1">发力</button>
      </div>
      <div class="hint" style="text-align:center;margin-top:8px;">淡色为起始姿势，实色为当前姿势；箭头表示发力方向。纯矢量绘制，无需联网、无图片素材。</div>
    </div>`;
  if (!d.guide) return head + stage + loading('正在载入完整动作要领…');

  const g = d.guide;
  const meta = `
    <div class="card guide-card">
      <div class="guide-title">动作档案</div>
      <div class="guide-kv">
        <div><span>动作模式</span><b>${esc(g.pattern)}</b></div>
        <div><span>难度</span><b>${esc(g.level)}</b></div>
        <div><span>类型</span><b>${g.compound ? '复合' : '孤立'}</b></div>
        <div><span>建议间歇</span><b>${g.rest}s</b></div>
        <div><span>目标肌群</span><b>${esc((g.primary || []).join('、'))}</b></div>
        <div><span>协同肌群</span><b>${esc((g.secondary || []).join('、'))}</b></div>
      </div>
      ${(g.aliases || []).length ? `<div class="guide-aliases">别名 / 变式：${esc(g.aliases.join(' · '))}</div>` : ''}
    </div>`;
  const related = (d.related || []).length ? `<div class="card guide-card">
    <div class="guide-title">同模式 / 同部位动作</div>
    <div class="chip-row">${d.related.map(n => `<button class="pill" data-act="openDemo" data-name="${esc(n)}">${esc(n)}</button>`).join('')}</div>
  </div>` : '';

  return head + stage + `
    ${guideTextCard('动作概述', g.summary)}
    ${meta}
    ${guideList('动作步骤', g.steps, true)}
    ${guideList('关键要领', g.cues)}
    ${guideList('常见错误', g.mistakes, false, 'warn')}
    ${guideTextCard('呼吸节奏', g.breathing)}
    ${guideTextCard('安全提示', g.safety, 'warn')}
    ${guideTextCard('组次建议', g.prescription)}
    ${guideTextCard('进退阶路径', g.progress)}
    ${g.note ? guideTextCard('变式要点', g.note) : ''}
    ${related}
    <div class="row" style="gap:10px;padding:6px 16px 24px;">
      <button class="btn-outline rect" data-act="toggleFavDemo" style="min-width:110px;">${fav ? '取消收藏' : '收藏动作'}</button>
      <button class="btn grow" data-act="startFromDemo">${ICON.play}<span>用此动作开始训练</span></button>
    </div>
    <div class="net-note">全部内容由本地动作目录生成 · 当前版本不引入 AI、不依赖网络</div>`;
}

async function openDemo(name, fromSession = false) {
  const e = S.lib.exercises.find(x => x.name === name)
    || { name, bodyPart: '其他', equipment: '其他' };
  const m = S.guides && S.guides.byName ? S.guides.byName[name] : null;
  S.demo = {
    name, part: e.bodyPart, equipment: e.equipment,
    poseKey: m ? m.pose : 'press_flat',
    guide: null, related: [], custom: false, playing: true, fromSession,
  };
  S.demoOpen = true;
  if (fromSession) S.sessionOpen = false;
  S.ui.sheet = null;
  S.ui.dialog = { type: 'tanShi' };
  render();
  startDemoAnim();
  try {
    const d = await api.get(
      `/api/guide?name=${encodeURIComponent(name)}&part=${encodeURIComponent(e.bodyPart)}`
      + `&equipment=${encodeURIComponent(e.equipment)}`);
    if (!S.demo || S.demo.name !== name) return;
    S.demo.guide = d.guide;
    S.demo.related = d.related;
    S.demo.custom = d.custom;
    S.demo.poseKey = d.guide.pose;
    S.demo.equipment = d.guide.equipment;
    render();
    startDemoAnim();
  } catch (err) { toast(err.message); }
}

function closeDemo() {
  stopDemoAnim();
  const backToSession = !!(S.demo && S.demo.fromSession);
  S.demoOpen = false;
  S.demo = null;
  if (backToSession) S.sessionOpen = true;
  render();
}

/* ---------- 历史 ---------- */

function trendChart() {
  if (!S.trend.data.length) return '';
  const metrics = [
    ['volume', '训练容量', 'kg', 'var(--blue)'],
    ['kcal', '运动消耗', 'kcal', 'var(--protein)'],
    ['intake', '饮食摄入', 'kcal', 'var(--carb)'],
    ['weight', '体重', 'kg', 'var(--water)'],
  ];
  const [key, label, unit, color] = metrics.find(m => m[0] === S.trend.metric) || metrics[0];
  const rows = S.trend.data.slice(-S.trend.days);
  const vals = rows.map(r => Number(r[key] || 0));
  const max = Math.max(...vals, 1);
  const bars = rows.map((r, i) => {
    const v = vals[i];
    const h = v > 0 ? Math.max(3, Math.round((v / max) * 88)) : 0;
    const d = new Date(`${r.date}T00:00:00`);
    return `<div class="trend-col" title="${esc(r.date)} · ${fmt1(v)} ${unit}">
      <div class="trend-val">${v > 0 ? fmt0(v) : ''}</div>
      <div class="trend-bar" style="height:${h}px;background:${color};"></div>
      <div class="trend-day">${d.getMonth() + 1}/${d.getDate()}</div>
    </div>`;
  }).join('');
  const metricTabs = metrics.map(([k, l]) => `<button class="pill ${k === S.trend.metric ? 'on' : ''}" data-act="trendMetric" data-v="${k}">${l}</button>`).join('');
  const dayTabs = [7, 14, 30].map(n => `<button class="pill ${n === S.trend.days ? 'on' : ''}" data-act="trendDays" data-v="${n}">${n}天</button>`).join('');
  return `<div class="card trend-card">
    <div class="row"><div style="font-size:16px;font-weight:700;">趋势</div>
      <div class="grow"></div><div style="font-size:11px;color:var(--sub)">${label} (${unit})</div></div>
    <div class="trend-filters">
      <div class="trend-filter-row">
        <span class="trend-filter-label">指标</span>
        <div class="chips">${metricTabs}</div>
      </div>
      <div class="trend-filter-row">
        <span class="trend-filter-label">区间</span>
        <div class="chips">${dayTabs}</div>
      </div>
    </div>
    <div class="trend-bars">${bars}</div>
  </div>`;
}

function renderHistory() {
  if (!S.history) return loading();
  const h = S.history;
  if (!h.groups.length) {
    return `<div>
      <div class="header-title">历史</div>
    </div>${trendChart()}<div class="empty-tip">还没有训练记录，去「动作」页选个动作开始吧</div>`;
  }
  return `
    <div>
      <div class="header-title">历史</div>
    </div>
    ${trendChart()}
    ${h.groups.map(g => {
    return `<div class="day-head">
        <b>${monthDayText(g.date)}</b>
        <span class="wd">${weekdayText(g.date)}</span>
      </div>` + g.sessions.map(historyCard).join('');
  }).join('')}`;
}

function historyCard(s) {
  const dur = durationText(((s.session.endedAt ?? Date.now()) - s.session.startedAt) / 1000);
  return `<div class="card">
    <div class="row">
      <div class="grow col">
        <div class="row" style="gap:8px;">
          <div class="hist-title">${esc(s.session.title)}</div>
          <div class="tag">${esc(s.session.planLabel)}</div>
        </div>
        <div class="row" style="gap:6px;margin-top:6px;">
          <div class="tag">动作 ${s.exerciseCount}</div>
          <div class="tag">组数 ${s.sets}</div>
          <div class="tag">耗费 ${fmt1(s.totalKcal)} kcal</div>
        </div>
      </div>
      <div class="col" style="align-items:flex-end;">
        <div class="hist-dur">${dur}</div>
        <div style="font-size:11px;color:var(--sub)">已完成</div>
      </div>
    </div>
    <div class="divider" style="margin:10px 0 8px;"></div>
    <div class="hist-foot">
      ${footMetric('容量', `${fmt0(s.totalVolume)} kg`)}
      ${footMetric('组数', `${s.sets}`)}
      ${footMetric('动作', `${s.exerciseCount}`)}
      ${footMetric('消耗', `${fmt1(s.totalKcal)} kcal`)}
    </div>
    ${s.session.endedAt == null ? `<div style="font-size:11px;color:var(--blue);margin-top:6px;">进行中</div>` : ''}
  </div>`;
}

const footMetric = (label, value) => `<div class="foot-metric"><b>${value}</b><span>${label}</span></div>`;

/* ---------- 我的 ---------- */

function renderProfile() {
  if (!S.profile) return loading();
  const p = S.profile;
  const g = p.goal;
  const val = v => (v == null ? '' : fmt0(v));
  return `
    <div>
      <div class="header-title">我的</div>
    </div>
    <div class="card">
      <div style="font-size:17px;font-weight:700;">每日目标</div>
      <div class="goal-grid">
        <div class="field"><label>热量 kcal</label><input id="g-cal" inputmode="decimal" value="${val(g.calorieTarget)}" /></div>
        <div class="field"><label>饮水 ml</label><input id="g-water" inputmode="numeric" value="${g.waterTargetMl ?? ''}" /></div>
        <div class="field"><label>蛋白 g</label><input id="g-pro" inputmode="decimal" value="${val(g.proteinTargetG)}" /></div>
        <div class="field"><label>碳水 g</label><input id="g-carb" inputmode="decimal" value="${val(g.carbTargetG)}" /></div>
        <div class="field"><label>脂肪 g</label><input id="g-fat" inputmode="decimal" value="${val(g.fatTargetG)}" /></div>
      </div>
      <button class="btn block" data-act="saveGoals" style="margin-top:14px;border-radius:12px;">保存目标</button>
    </div>
    <div class="card">
      <div class="row">
        <div class="grow col">
          <div style="font-size:17px;font-weight:700;">体重</div>
          <div style="font-size:12px;color:var(--sub);margin-top:2px;">${p.weightKg != null ? `最近 ${fmt1(p.weightKg)} kg` : '还没有记录'}</div>
        </div>
        <div class="field"><label>kg</label><input id="p-weight" inputmode="decimal" /></div>
      </div>
      <button class="btn block" data-act="logWeightProfile" style="margin-top:10px;border-radius:12px;">记录今日体重</button>
    </div>
    <div class="card">
      <div style="font-size:17px;font-weight:700;">数据与算法</div>
      <div class="divider" style="margin:10px 0;"></div>
      ${infoRow('版本 / 数据', `0.2.2 · 目录 v${p.catalog ? p.catalog.version : '2.0'} · Room v5`)}
      ${infoRow('动作库', `${p.exerciseCount} 个预置/自建动作 · ${p.catalog ? p.catalog.guideCount : 407} 套完整示范`)}
      ${infoRow('示意动画', `${p.catalog ? p.catalog.poseCount : 33} 组矢量姿势`)}
      ${infoRow('食物 / 计划', `${p.catalog ? p.catalog.foodCount : 84} 种食物 · ${p.catalog ? p.catalog.planCount : 13} 套官方计划`)}
      ${infoRow('消耗系数', coeffText())}
      ${infoRow('记录来源', 'manual / preset（ocr 为后续版本）')}
      ${infoRow('数据位置', '本地 SQLite（fitness_agent.db），与手机端同构')}
      ${infoRow('AI 能力', '暂缓（PRD F4），当前全链路本地规则')}
      <div style="font-size:10px;color:var(--faint);margin-top:10px;">运动消耗按机械功与肌肉效率推导的保守下限，另加每组固定基线；首页能量收支中的静息消耗按体重 × 24 小时估算，净平衡 = 饮食吸收 −（运动 + 静息）。均为仅供参考的近似，不是运动处方或医学数据。</div>
    </div>
    <div class="card">
      <div style="font-size:17px;font-weight:700;">数据导出与备份</div>
      <div style="font-size:11px;color:var(--sub);margin:2px 0 10px;">全部在本地生成，点击后由浏览器下载到默认下载目录</div>
      ${[['database', '完整数据库 (.db)'], ['training', '训练记录 CSV'], ['diet', '饮食记录 CSV'], ['wellness', '体重饮水 CSV']]
      .map(([k, l]) => `<button class="btn-outline rect block" data-act="export" data-v="${k}" style="margin-top:8px;">${esc(l)}</button>`).join('')}
    </div>`;
}

const infoRow = (label, value) => `<div class="info-row"><span>${label}</span><b>${esc(value)}</b></div>`;

/* ---------- 训练进行中 ---------- */

function renderSession() {
  const s = S.sess;
  if (!s || !s.session) {
    return `<div class="session-top">
      <button class="icon-btn" data-act="closeSession">${ICON.back}</button>
      <div class="grow col"><div class="title">训练</div></div>
    </div><div class="loading-wrap"><div class="spinner"></div><div>准备中…</div></div>`;
  }
  const session = s.session;
  const planned = (session.plannedExercises || '').split('|').filter(Boolean);
  const ex = S.selectedExercise;
  const grouped = [];
  s.logs.forEach(log => {
    let g = grouped.find(x => x.name === log.exerciseName);
    if (!g) { g = { name: log.exerciseName, logs: [] }; grouped.push(g); }
    g.logs.push(log);
  });

  return `
    <div class="session-top">
      <button class="icon-btn" data-act="closeSession">${ICON.back}</button>
      <div class="grow col">
        <div class="title">${esc(session.title)}</div>
        <div class="sub" id="sess-sub">${esc(session.planLabel)} · ${durationText(S.elapsedSec)}</div>
      </div>
      <button class="text-btn" data-act="askFinish" style="font-weight:600;">结束</button>
    </div>
    <div style="padding:4px 16px 24px;display:flex;flex-direction:column;gap:12px;">
      <div class="card"><div class="stats-row">
        ${statCell('总容量', fmt1(s.totalVolume), 'kg', '')}
        <div class="stat-sep"></div>
        ${statCell('估算消耗', fmt1(s.totalKcal), 'kcal', 'color:var(--blue)')}
        <div class="stat-sep"></div>
        ${statCell('完成组数', String(s.logs.length), '组', '')}
      </div></div>

      <div class="card">
        <div class="row" style="gap:12px;">
          <div class="ex-thumb">${glyph(ex ? ex.equipment : '', 30)}</div>
          <div class="grow col">
            <div class="ex-name">${esc(ex ? ex.name : '未选择动作')}</div>
            <div class="ex-meta">${ex ? `${esc(ex.bodyPart)} · ${esc(ex.equipment)} · 间歇 ${ex.targetRestSeconds ?? 90}s` : '请选择一个动作'}</div>
          </div>
          <button class="btn-outline" data-act="openDemoFromSession" data-name="${esc(ex ? ex.name : '')}">${ICON.run}<span>示范</span></button>
          <button class="btn-outline" data-act="openPicker">${ICON.search}<span>更换</span></button>
        </div>
        <button class="btn-outline block se-open" data-act="openSessionExercises">
          ${ICON.event}<span>本场动作（${sessionExerciseItems().length}）· 集中查看与切换</span>
          <span style="color:var(--sub)">${ICON.chevronRight}</span>
        </button>
        <div class="row between" style="padding-top:10px;">
          <div style="font-size:13px;color:var(--sub)">本次项目总组数</div>
          <div class="row" style="gap:6px;">
            ${[null, 3, 4, 5].map(v => `<button class="pill ${S.plannedTotalSets === v ? 'on' : ''}" data-act="plannedSets" data-v="${v === null ? '' : v}"
              style="padding:8px 14px;">${v === null ? '不设' : v}</button>`).join('')}
          </div>
        </div>
        <div class="switch-row">
          <div class="label">自重动作（重量可留空）</div>
          <button class="switch ${S.isBodyweight ? 'on' : ''}" data-act="bodyweight"></button>
        </div>
      </div>

      <div class="card">
        <div class="row" style="gap:10px;">
          <div class="field"><label>${S.isBodyweight ? '负重 kg（可空）' : '重量 kg'}</label><input id="in-weight" inputmode="decimal" /></div>
          <div class="field"><label>次数</label><input id="in-reps" inputmode="numeric" /></div>
        </div>
        ${S.inputError ? `<div class="error-text">${esc(S.inputError)}</div>` : ''}
        <button class="btn block" data-act="addSet" ${ex ? '' : 'disabled'} style="margin-top:10px;">${ICON.add}<span>记录本组</span></button>
        <div class="hint" style="margin-top:8px;">录入即刷新容量与消耗；组间歇倒计时在下方控制</div>
      </div>

      <div class="card" id="rest-card">${restCard()}</div>

      <div class="card se-recap" data-act="openSessionExercises">
        <div class="row">
          <div class="grow col">
            <div style="font-size:15px;font-weight:700;">本场记录</div>
            <div style="font-size:12px;color:var(--sub);margin-top:4px;">
              ${s.logs.length
                ? `已记录 ${s.logs.length} 组 · ${grouped.length} 个动作；最近一组 ${esc(s.logs[s.logs.length - 1].exerciseName)} ${fmt1(s.logs[s.logs.length - 1].weightKg)} kg × ${s.logs[s.logs.length - 1].reps}`
                : '还没有记录，从上方录入第一组'}
            </div>
          </div>
          <span style="color:var(--sub)">${ICON.chevronRight}</span>
        </div>
        <div class="hint" style="margin-top:8px;">所有动作与逐组明细集中在「本场动作」窗口查看、切换与删除</div>
      </div>
    </div>`;
}

function statCell(label, value, unit, style) {
  return `<div class="stat-cell">
    <div class="stat-value" style="${style}">${value}<span class="stat-unit">${unit}</span></div>
    <div class="stat-label">${label}</div>
  </div>`;
}

function restCard() {
  const r = S.rest;
  const head = `<div class="row"><div style="font-size:16px;font-weight:700;">组间歇</div><div class="grow"></div></div>`;
  if (r.state === 'idle') {
    return `${head}<div style="font-size:12px;color:var(--sub);margin-top:8px;">未在计时。录入一组后，按预设时长自动开始或等待你的继续/结束。</div>`;
  }
  if (r.state === 'waiting') {
    return `${head}
      <div style="font-size:13px;margin-top:8px;">第 ${r.set} 组已完成，还有后续组吗？</div>
      <div class="row" style="gap:10px;margin-top:10px;">
        <button class="btn" data-act="restContinue" style="border-radius:12px;">继续，开始间歇</button>
        <button class="btn-outline rect" data-act="restEnd">结束该项目</button>
      </div>`;
  }
  const progress = r.targetSec > 0 ? r.remainingSec / r.targetSec : 0;
  return `${head}
    <div class="rest-ring-wrap">
      ${ring(progress, 'var(--blue)', 92, 7, `<div id="rest-time" style="font-size:20px;font-weight:700;color:var(--blue);">${durationText(r.remainingSec)}</div>`)}
      <div class="grow col">
        <div style="font-size:14px;font-weight:600;">第 ${r.set} 组后休息</div>
        <div style="font-size:12px;color:var(--sub)">预设 ${r.targetSec}s，到点通知提醒</div>
        <div class="row" style="gap:10px;margin-top:10px;">
          <button class="btn-outline rect" data-act="restSkip">提前跳过</button>
          <button class="text-btn" data-act="restEnd">结束该项目</button>
        </div>
      </div>
    </div>`;
}

/* ---------- 弹层 ---------- */

function renderOverlay() {
  const sheet = S.ui.sheet;
  const dialog = S.ui.dialog;
  if (!sheet && !dialog) { overlayEl.innerHTML = ''; return; }
  overlayEl.innerHTML = dialog ? dialogHtml(buildDialog()) : sheetHtml(sheet);
}

function sheetShell(title, body, closeAct = 'closeSheet') {
  return `<div class="backdrop" data-act="${closeAct}" data-bg="1">
    <div class="sheet" data-stop="1">
      <div class="sheet-handle"></div>
      <div class="row"><div class="sheet-title grow">${title}</div>
      <button class="icon-btn" data-act="${closeAct}">${ICON.close}</button></div>
      ${body}
    </div>
  </div>`;
}

function dialogHtml(d) {
  return `<div class="backdrop center" data-act="closeDialog" data-bg="1">
    <div class="dialog" data-stop="1">${d}</div>
  </div>`;
}

function sheetHtml(sheet) {
  if (sheet.type === 'meal') return mealSheet(sheet);
  if (sheet.type === 'water') return waterSheet();
  if (sheet.type === 'weight') return weightSheet();
  if (sheet.type === 'picker') return pickerSheet();
  if (sheet.type === 'detail') return detailSheet(sheet);
  if (sheet.type === 'sessionExercises') return sessionExercisesSheet();
  return '';
}

/* 本场动作窗口：把单次训练内的所有动作集中在一个可交互页面里查看。
   数据来源 = 计划动作清单 ∪ 已记录动作（去重，保持计划顺序），
   每个动作可切换为当前动作、展开查看逐组记录、删除单组、看动作示范。 */
function sessionExerciseItems() {
  const s = S.sess;
  if (!s || !s.session) return [];
  const planned = (s.session.plannedExercises || '').split('|').filter(Boolean);
  const logged = [...new Set(s.logs.map(l => l.exerciseName))];
  const names = [...new Set([...planned, ...logged])];
  const byName = {};
  s.exercises.forEach(e => { byName[e.name] = e; });
  const stats = s.stats || {};
  return names.map((name, i) => ({
    index: i + 1,
    name,
    meta: byName[name] || null,
    logs: s.logs.filter(l => l.exerciseName === name),
    stat: stats[name] || null,
    planned: planned.includes(name),
  }));
}

function sessionExercisesSheet() {
  const s = S.sess;
  const items = sessionExerciseItems();
  const current = S.selectedExercise ? S.selectedExercise.name : null;
  const totalSets = s ? s.logs.length : 0;
  const totalVolume = items.reduce((n, it) => n + (it.stat ? it.stat.volume : 0), 0);
  const body = `
    <div class="se-summary">
      <div><b>${items.length}</b><span>本场动作</span></div>
      <div><b>${totalSets}</b><span>已记录组</span></div>
      <div><b>${fmt0(totalVolume)}</b><span>容量 kg</span></div>
    </div>
    <div style="font-size:11px;color:var(--faint);margin:10px 0 6px;">点击动作可切换为当前录入项；展开可查看逐组记录并删除。</div>
    <div class="se-list">
      ${items.length ? items.map(it => {
        const on = current === it.name;
        const expanded = S.ui.sessionExerciseExpanded === it.name;
        const metaText = it.meta
          ? `${it.meta.bodyPart} · ${it.meta.equipment} · 间歇 ${it.meta.targetRestSeconds ?? 90}s`
          : '自建动作';
        return `<div class="se-card ${on ? 'on' : ''}">
          <div class="se-head" data-act="toggleSessionExercise" data-name="${esc(it.name)}">
            <div class="se-index">${it.index}</div>
            <div class="grow col">
              <div class="row" style="gap:6px;"><b>${esc(it.name)}</b>
                ${on ? '<span class="se-tag current">当前</span>' : ''}
                ${it.planned ? '<span class="se-tag">计划内</span>' : ''}
              </div>
              <div class="se-meta">${esc(metaText)} · ${it.logs.length} 组 · ${fmt0(it.stat ? it.stat.volume : 0)} kg</div>
            </div>
            <span style="color:var(--sub)">${expanded ? ICON.expandLess : ICON.expandMore}</span>
          </div>
          <div class="row" style="gap:8px;margin-top:8px;">
            <button class="btn-outline grow" data-act="pickSessionExercise" data-name="${esc(it.name)}">${on ? '录入中' : '设为当前'}</button>
            <button class="btn-outline grow" data-act="sessionExerciseDemo" data-name="${esc(it.name)}">${ICON.run}<span>示范</span></button>
          </div>
          ${expanded ? `<div class="divider" style="margin:10px 0 4px;"></div>
            ${it.logs.length ? it.logs.map(l => `<div class="set-row">
              <div class="set-index">${l.setNumber}</div>
              <div class="set-main">${fmt1(l.weightKg)} kg × ${l.reps}</div>
              <div class="set-vol">${fmt1(l.weightKg * l.reps)} kg</div>
              <button class="icon-btn" data-act="deleteSetFromWindow" data-id="${l.id}"
                style="color:var(--faint);width:26px;height:26px;">${ICON.close}</button>
            </div>`).join('') : '<div style="font-size:12px;color:var(--faint);padding:6px 0;">还没有记录组</div>'}
          ` : ''}
        </div>`;
      }).join('') : '<div class="empty-tip">本场还没有动作，用下方按钮添加</div>'}
    </div>
    <button class="btn block" data-act="openPickerFromWindow" style="margin-top:14px;">${ICON.add}<span>添加动作到本场</span></button>`;
  return sheetShell('本场动作', body);
}

function basisLabel(food) {
  return food.measureType === 'count' ? `每${food.unitName}` : '每100g';
}

function mealSelection() {
  const q = S.ui.mealQuery.trim().toLowerCase();
  const filtered = S.home.foods.filter(f => !q || f.name.toLowerCase().includes(q));
  return { filtered, selected: S.home.foods.find(f => f.name === S.ui.mealSelected) || filtered[0] || null };
}

function mealFactor(selected) {
  const amount = Number(S.ui.mealAmount) || 0;
  if (!selected) return 0;
  return selected.measureType === 'count' ? amount : amount / 100;
}

function updateMealHint(selected) {
  const hint = document.getElementById('meal-hint');
  if (hint) hint.textContent = `本次约 ${fmt0(mealFactor(selected) * selected.caloriesPerBasis)} kcal`;
}

function mealSheet(sheet) {
  const h = S.home;
  const mealType = sheet.mealType;
  const label = h.mealLabels[mealType] || '未分类';
  const { filtered, selected } = mealSelection();
  const logs = h.foodLogs.filter(l => l.mealType === mealType);
  const amount = S.ui.mealAmount;
  const amountLabel = selected && selected.measureType === 'count' ? `数量（${selected.unitName}）` : '克数 g';
  const logKcal = l => (l.measureType === 'count' ? l.quantity : l.quantity / 100) * l.caloriesPerBasis;

  const logsHtml = logs.length ? `
    <div style="font-size:12px;color:var(--sub);padding-bottom:4px;">已记录 ${fmt0(logs.reduce((a, l) => a + logKcal(l), 0))} kcal</div>
    <div class="list-scroll short">
      ${logs.map(l => {
    const amountText = l.measureType === 'count'
      ? `${fmt1(l.quantity)}${l.unitName}` : `${fmt0(l.quantity)}g`;
    return `<div class="row" style="padding:6px 0;">
        <div class="grow" style="font-size:14px;">${esc(l.foodName)}</div>
        <div style="font-size:12px;color:var(--sub)">${amountText} · ${fmt0(logKcal(l))} kcal</div>
        <button class="icon-btn" data-act="deleteFood" data-id="${l.id}" style="color:var(--faint);width:28px;height:28px;">${ICON.trash}</button>
      </div><div class="divider"></div>`;
  }).join('')}
    </div>` : '';

  return sheetShell(`${label}记录`, `
    ${logsHtml}
    <div class="field plain" style="margin-top:12px;display:flex;align-items:center;gap:8px;border:1px solid #c9cfd8;border-radius:14px;padding:0 12px;">
      <span style="color:var(--sub)">${ICON.search}</span>
      <input id="meal-query" style="border:none;padding:12px 0;" placeholder="搜索食物" value="${esc(S.ui.mealQuery)}" />
    </div>
    <div class="list-scroll" id="meal-list" style="margin-top:6px;">${mealList(filtered, selected)}</div>
    <div class="row" style="gap:10px;margin-top:10px;">
      <div class="field"><label>${amountLabel}</label><input id="meal-amount" inputmode="decimal" value="${esc(amount)}" /></div>
      <button class="btn" data-act="addFood" ${selected ? '' : 'disabled'}>${ICON.add}<span>记入</span></button>
    </div>
    ${selected ? `<div class="hint" id="meal-hint" style="margin-top:6px;">本次约 ${fmt0(mealFactor(selected) * selected.caloriesPerBasis)} kcal</div>` : ''}
  `);
}

function mealList(filtered, selected) {
  if (!filtered.length) return `<div style="font-size:13px;color:var(--faint);padding:16px 0;">没有匹配的食物</div>`;
  return filtered.map(f => `<div class="pick-row" data-act="selectFood" data-name="${esc(f.name)}">
    <div class="grow col">
      <div class="name">${esc(f.name)}</div>
      <div class="meta">${basisLabel(f)} · ${fmt0(f.caloriesPerBasis)} kcal · 蛋白 ${fmt1(f.proteinPerBasis)}g</div>
    </div>
    ${selected && selected.name === f.name ? `<div class="state">已选</div>` : ''}
  </div>`).join('');
}

function waterSheet() {
  const h = S.home;
  return sheetShell('饮水记录', `
    <div style="font-size:13px;color:var(--sub);margin-top:4px;">今日 ${h.waterMl} / ${h.goal.waterTargetMl ?? '--'} ml</div>
    <div class="row" style="gap:10px;margin-top:14px;">
      ${[250, 500, 750].map(ml => `<button class="btn-outline rect grow" data-act="addWater" data-ml="${ml}" style="font-size:13px;">+${ml} ml</button>`).join('')}
    </div>
    <div class="row" style="gap:10px;margin-top:12px;">
      <div class="field"><label>自定义 ml</label><input id="water-custom" inputmode="numeric" /></div>
      <button class="btn" data-act="addWaterCustom">记录</button>
    </div>`);
}

function weightSheet() {
  const h = S.home;
  return sheetShell('记录体重', `
    <div style="font-size:13px;color:var(--sub);margin-top:4px;">${h.weightKg != null ? `最近体重 ${fmt1(h.weightKg)} kg` : '还没有体重记录'}</div>
    <div class="row" style="gap:10px;margin-top:14px;">
      <div class="field"><label>体重 kg</label><input id="weight-input" inputmode="decimal" value="${h.weightKg != null ? fmt1(h.weightKg) : ''}" /></div>
      <button class="btn" data-act="saveWeight">保存</button>
    </div>`);
}

function pickerSheet() {
  const q = S.ui.mealQuery.trim().toLowerCase();
  const groups = [];
  S.sess.exercises
    .filter(e => guideMatch(e, q))
    .slice(0, 120)
    .forEach(e => {
      let g = groups.find(x => x.part === e.bodyPart);
      if (!g) { g = { part: e.bodyPart, items: [] }; groups.push(g); }
      g.items.push(e);
    });
  const order = S.lib.groups.filter(x => !x.subPart && x.part).map(x => x.part);
  groups.sort((a, b) => {
    const ia = order.indexOf(a.part), ib = order.indexOf(b.part);
    return (ia < 0 ? 999 : ia) - (ib < 0 ? 999 : ib);
  });
  const selectedName = S.selectedExercise ? S.selectedExercise.name : null;
  return sheetShell('选择动作', `
    <div class="field plain" style="margin-top:10px;display:flex;align-items:center;gap:8px;border:1px solid #c9cfd8;border-radius:14px;padding:0 12px;">
      <span style="color:var(--sub)">${ICON.search}</span>
      <input id="picker-query" style="border:none;padding:12px 0;" placeholder="搜名称 / 英文名 / 肌群 / 器械" value="${esc(S.ui.mealQuery)}" />
    </div>
    <div style="max-height:420px;overflow-y:auto;margin-top:8px;">
      ${groups.length ? groups.map(g => `<div class="group-label">${esc(g.part)}</div>
        ${g.items.map(e => `<div class="row" style="padding:8px 0;gap:10px;">
          <span style="color:var(--sub)">${glyph(e.equipment, 22, 'var(--sub)')}</span>
          <div class="grow" style="font-size:15px;">${esc(e.name)}</div>
          <button class="text-btn" data-act="openDemoFromSession" data-name="${esc(e.name)}" style="font-size:12px;">示范</button>
          ${e.name === selectedName
        ? `<div style="font-size:11px;color:var(--blue)">当前</div>`
        : `<button class="text-btn" data-act="pickExercise" data-name="${esc(e.name)}" style="font-size:12px;">选择</button>`}
        </div><div class="divider"></div>`).join('')}`).join('')
      : `<div style="font-size:13px;color:var(--faint);padding:20px 0;">没有匹配的动作</div>`}
    </div>`);
}

function detailSheet(sheet) {
  const e = sheet.exercise;
  const uses = S.lib.usage[e.name] || 0;
  const isolation = e.category === 'isolation';
  return sheetShell('', `
    <div class="detail-head">
      <div class="detail-art">${glyph(e.equipment, 40)}</div>
      <div class="col">
        <div class="detail-name">${esc(e.name)}</div>
        <div class="detail-meta">${esc(e.bodyPart)}${e.subBodyPart ? ` · ${esc(e.subBodyPart)}` : ''} · ${esc(e.equipment)}</div>
      </div>
    </div>
    <div class="divider" style="margin:16px 0;"></div>
    <div class="detail-metrics">
      <div class="metric"><b>${e.targetRestSeconds ?? 90}s</b><span>目标组间歇</span></div>
      <div class="metric"><b>${exerciseCoeffText(isolation)}</b><span>kcal/(kg·次)</span></div>
      <div class="metric"><b>${S.meta ? S.meta.setBaselineKcal : 5}</b><span>kcal/组基线</span></div>
      <div class="metric"><b>${uses} 次</b><span>历史组数</span></div>
    </div>
    <div style="font-size:11px;color:var(--sub);margin-top:14px;">
      ${isolation ? '孤立动作位移短、参与肌群少，系数低于复合动作，组间歇默认更短。' : '复合动作位移大、稳定肌群多，系数更高，建议组间歇 90–150s。'}消耗 = 容量 × 系数 + 组数 × 基线，不含基础代谢。
    </div>
    <button class="btn block" data-act="startFromLibrary" data-name="${esc(e.name)}" style="margin-top:18px;">${ICON.play}<span>用此动作开始训练</span></button>
  `);
}

function buildDialog() {
  const d = S.ui.dialog;
  if (!d) return '';
  if (d.type === 'tanShi') {
    return `<div class="tan-promo">
      <div class="tan-promo-badge">推荐</div>
      <div class="tan-promo-title">去看谭师（谭成义）</div>
      <div class="tan-promo-sub">点击空白处关闭</div>
    </div>`;
  }
  if (d.type === 'deleteSession') {
    return `<h3>删除这条训练记录？</h3>
      <p>「${esc(d.title)}」的 ${d.sets} 组记录会一并删除，且不可恢复。${d.live ? '当前会话正在训练中。' : ''}</p>
      <div class="dialog-actions">
        <button class="text-btn" data-act="closeDialog" style="color:var(--ink)">取消</button>
        <button class="text-btn danger" data-act="confirmDelete" data-id="${d.id}">删除</button>
      </div>`;
  }
  if (d.type === 'finish') {
    return `<h3>结束本场训练？</h3>
      <p>本场已记录 ${S.sess ? S.sess.logs.length : 0} 组，结束后会出现在历史记录中。</p>
      <div class="dialog-actions">
        <button class="text-btn" data-act="closeDialog" style="color:var(--ink)">继续训练</button>
        <button class="text-btn" data-act="confirmFinish">结束</button>
      </div>`;
  }
  if (d.type === 'folder') {
    return `<h3>新增文件夹</h3>
      <div class="field"><label>文件夹名称，如「推拉腿」</label><input id="folder-name" value="${esc(S.ui.folderName)}" /></div>
      <div class="dialog-actions">
        <button class="text-btn" data-act="closeDialog" style="color:var(--ink)">取消</button>
        <button class="text-btn" data-act="confirmFolder">创建</button>
      </div>`;
  }
  if (d.type === 'template') {
    const q = S.ui.tplQuery.trim().toLowerCase();
    const shown = S.home.exercises.filter(e => guideMatch(e, q)).slice(0, 120);
    return `<h3>新建模版</h3>
      <div style="font-size:12px;color:var(--sub)">保存到「${esc(d.folderName)}」</div>
      <div class="field" style="margin-top:8px;"><label>模版名称</label><input id="tpl-name" value="${esc(S.ui.tplName)}" /></div>
      <div class="field" style="margin-top:8px;"><label>搜索动作</label><input id="tpl-query" value="${esc(S.ui.tplQuery)}" /></div>
      <div style="font-size:12px;color:var(--sub);margin-top:10px;">选择预设动作（${S.ui.tplSelected.length}）</div>
      <div class="list-scroll tall" id="tpl-list">
        ${shown.map(e => `<div class="pick-row" data-act="toggleTplExercise" data-name="${esc(e.name)}" style="padding:4px;">
          <div class="checkbox ${S.ui.tplSelected.includes(e.name) ? 'on' : ''}">${S.ui.tplSelected.includes(e.name) ? ICON.check : ''}</div>
          <div class="col"><div class="name">${esc(e.name)}</div><div class="meta">${esc(e.bodyPart)} · ${esc(e.equipment)}</div></div>
        </div>`).join('')}
      </div>
      <div class="dialog-actions">
        <button class="text-btn" data-act="closeDialog" style="color:var(--ink)">取消</button>
        <button class="text-btn" data-act="confirmTemplate" data-id="${d.folderId}">创建</button>
      </div>`;
  }
  if (d.type === 'addExercise') {
    const parts = S.lib.groups.filter(g => !g.subPart && g.part).map(g => g.part);
    return `<h3>新建动作</h3>
      <div class="field"><label>动作名称</label><input id="ex-name" /></div>
      <select class="picker" id="ex-part" style="margin-top:10px;">${parts.map(p => `<option ${p === d.defaultBodyPart ? 'selected' : ''}>${esc(p)}</option>`).join('')}</select>
      <select class="picker" id="ex-equip" style="margin-top:6px;">${S.lib.equipmentOrdered.map(p => `<option ${p === '杠铃' ? 'selected' : ''}>${esc(p)}</option>`).join('')}</select>
      <div class="field" style="margin-top:10px;"><label>目标组间歇（秒）</label><input id="ex-rest" inputmode="numeric" value="90" /></div>
      <div class="dialog-actions">
        <button class="text-btn" data-act="closeDialog" style="color:var(--ink)">取消</button>
        <button class="text-btn" data-act="confirmAddExercise">保存</button>
      </div>`;
  }
  return '';
}

/* ---------- 数据加载 ---------- */

async function loadHome() {
  S.home = await api.get('/api/bootstrap');
  S.meta = S.home.catalog || null;
  S.lib.exercises = S.home.exercises;
  S.lib.groups = S.home.bodyPartGroups;
  S.lib.equipmentOrdered = S.home.equipmentOrdered;
}

/* 消耗估算口径：系数来自服务端目录元数据，界面不再写死数字。 */
function coeffText() {
  const m = S.meta;
  if (!m) return '本地规则估算';
  return `系数 ${m.coefficientVersion}：复合 ${m.compoundCoefficient} / 孤立 ${m.isolationCoefficient} kcal/(kg·次) + ${m.setBaselineKcal} kcal/组`;
}

function exerciseCoeffText(isolation) {
  const m = S.meta;
  if (!m) return '本地规则估算';
  return `${isolation ? '孤立' : '复合'} ${isolation ? m.isolationCoefficient : m.compoundCoefficient}`;
}

async function loadUsage() {
  const data = await api.get('/api/library');
  S.lib.exercises = data.exercises;
  S.lib.usage = data.usage;
}

async function loadGuides() {
  const data = await api.get('/api/guide-catalog');
  S.guides = { count: data.count, version: data.version, poses: data.poses, byName: {} };
  data.index.forEach(m => { S.guides.byName[m.name] = m; });
}

async function loadTrend() {
  const data = await api.get('/api/trend?days=30');
  S.trend.data = data.trend;
}

async function switchTab(i) {
  S.tab = i;
  render();
  try {
    if (i === 1) { await loadUsage(); }
    if (i === 2) {
      const [h] = await Promise.all([api.get('/api/history'), loadTrend()]);
      S.history = h;
    }
    if (i === 3) { S.profile = await api.get('/api/profile'); }
    render();
  } catch (e) { toast(e.message); }
}

async function refreshHome() {
  try { await loadHome(); render(); } catch (e) { toast(e.message); }
}

function pickSelectedExercise(payload) {
  const exercises = payload.exercises || [];
  const current = S.selectedExercise ? exercises.find(e => e.name === S.selectedExercise.name) : null;
  S.selectedExercise = current
    || exercises.find(e => e.name === payload.lastLogged)
    || exercises.find(e => e.name === (payload.session.plannedExercises || '').split('|').filter(Boolean)[0])
    || exercises[0] || null;
}

async function openSession(payload) {
  S.sess = payload;
  pickSelectedExercise(payload);
  S.sessionOpen = true;
  S.templatesOpen = false;
  S.demoOpen = false;
  S.ui.sheet = null;
  S.ui.sessionExerciseExpanded = null;
  S.inputError = null;
  restTimer.end();
  S.elapsedSec = payload.session
    ? Math.max(0, Math.floor(((payload.session.endedAt ?? Date.now()) - payload.session.startedAt) / 1000))
    : 0;
  render();
}

/* ---------- 交互 ---------- */

const handlers = {
  nav: el => switchTab(Number(el.dataset.i)),
  goProfile: () => switchTab(3),
  friends: () => handlers.randomDemo(),
  camera: () => handlers.randomDemo(),
  toggleAllPlans: () => { S.showAllPlans = !S.showAllPlans; render(); },
  trendMetric: el => { S.trend.metric = el.dataset.v; render(); },
  trendDays: el => { S.trend.days = Number(el.dataset.v); render(); },
  export: el => { window.location.href = `/api/export?kind=${encodeURIComponent(el.dataset.v)}`; },
  randomDemo: () => {
    const pool = S.lib.exercises.length ? S.lib.exercises : [];
    if (!pool.length) { toast('动作库加载中'); return; }
    openDemo(pool[Math.floor(Math.random() * pool.length)].name);
  },

  async fab() {
    try { openSession(await api.post('/api/session/ensure')); } catch (e) { toast(e.message); }
  },
  async startTraining() { handlers.fab(); },
  async openSessionAct() {
    try {
      const data = await api.get('/api/session/active');
      if (!data.session) { await handlers.fab(); return; }
      openSession(data);
    } catch (e) { toast(e.message); }
  },

  toggleDiet: () => { S.ui.dietCollapsed = !S.ui.dietCollapsed; render(); },
  planTab: el => { S.ui.planTabIndex = Number(el.dataset.i); S.ui.expandedPlan = null; render(); },
  toggleFolders: () => { S.ui.foldersOpen = !S.ui.foldersOpen; render(); },

  /* 训练模版中心 */
  openTemplates: () => { S.templatesOpen = true; S.ui.expandedPlan = null; render(); },
  closeTemplates: () => { S.templatesOpen = false; render(); },
  togglePlan: el => {
    const i = Number(el.dataset.i);
    S.ui.expandedPlan = S.ui.expandedPlan === i ? null : i;
    render();
  },
  async startPlanFromHub(el) {
    const plan = S.home.officialPlans[Number(el.dataset.i)];
    try {
      openSession(await api.post('/api/session/start', { planLabel: '官方计划', exerciseNames: plan.exerciseNames }));
      S.selectedExercise = S.sess.exercises.find(e => e.name === plan.exerciseNames[0]) || S.selectedExercise;
      render();
    } catch (e) { toast(e.message); }
  },

  /* 本场动作窗口 */
  openSessionExercises: () => { S.ui.sheet = { type: 'sessionExercises' }; render(); },
  toggleSessionExercise: el => {
    S.ui.sessionExerciseExpanded = S.ui.sessionExerciseExpanded === el.dataset.name ? null : el.dataset.name;
    render();
  },
  pickSessionExercise: el => {
    const ex = S.sess.exercises.find(e => e.name === el.dataset.name);
    if (ex) {
      S.selectedExercise = ex;
      S.ui.sheet = null;
      render();
      toast(`已切换到「${ex.name}」`);
    }
  },
  sessionExerciseDemo: el => {
    S.ui.sheet = null;
    openDemo(el.dataset.name, true);
  },
  openPickerFromWindow: () => {
    S.ui.mealQuery = '';
    S.ui.sheet = { type: 'picker' };
    render();
  },
  async deleteSetFromWindow(el) {
    try {
      await api.del(`/api/sets/${el.dataset.id}`);
      S.sess = await api.get('/api/session/active');
      render();
    } catch (e) { toast(e.message); }
  },
  toggleFolder: el => {
    const id = Number(el.dataset.id);
    if (S.ui.expandedFolders.has(id)) S.ui.expandedFolders.delete(id);
    else S.ui.expandedFolders.add(id);
    render();
  },
  refreshHome,

  meal: el => {
    S.ui.mealQuery = '';
    S.ui.mealSelected = null;
    S.ui.mealAmount = '100';
    S.ui.sheet = { type: 'meal', mealType: el.dataset.meal };
    render();
  },
  water: () => { S.ui.sheet = { type: 'water' }; render(); },
  weight: () => { S.ui.sheet = { type: 'weight' }; render(); },
  addFolder: () => { S.ui.folderName = ''; S.ui.dialog = { type: 'folder' }; render(); },
  createTemplate: el => {
    S.ui.tplName = '';
    S.ui.tplQuery = '';
    S.ui.tplSelected = [];
    S.ui.dialog = { type: 'template', folderId: Number(el.dataset.id), folderName: el.dataset.name };
    render();
  },

  askDelete: el => {
    S.ui.dialog = {
      type: 'deleteSession',
      id: Number(el.dataset.id),
      title: el.dataset.title,
      sets: Number(el.dataset.sets),
      live: el.dataset.live === '1',
    };
    render();
  },
  async confirmDelete(el) {
    S.ui.dialog = null;
    try {
      await api.del(`/api/session/${el.dataset.id}`);
      if (S.sessionOpen && S.sess && String(S.sess.session.id) === el.dataset.id) {
        S.sessionOpen = false;
        S.sess = null;
      }
      await refreshHome();
      toast('已删除');
    } catch (e) { S.ui.dialog = null; render(); toast(e.message); }
  },

  async startPlan(el) {
    const plan = S.home.officialPlans[Number(el.dataset.i)];
    try {
      openSession(await api.post('/api/session/start', { planLabel: '官方计划', exerciseNames: plan.exerciseNames }));
      S.selectedExercise = S.sess.exercises.find(e => e.name === plan.exerciseNames[0]) || S.selectedExercise;
      render();
    } catch (e) { toast(e.message); }
  },
  async startTemplate(el) {
    const names = (el.dataset.ex || '').split('|').filter(Boolean);
    try {
      openSession(await api.post('/api/session/start', { planLabel: '个人模版', exerciseNames: names }));
      S.selectedExercise = S.sess.exercises.find(e => e.name === names[0]) || S.selectedExercise;
      render();
    } catch (e) { toast(e.message); }
  },

  closeSheet: () => { S.ui.sheet = null; S.ui.mealQuery = ''; render(); },
  closeDialog: () => { S.ui.dialog = null; render(); },

  selectFood: el => { S.ui.mealSelected = el.dataset.name; render(); },
  async addFood() {
    const amount = Number(document.getElementById('meal-amount').value);
    if (!(amount > 0)) { toast('请输入有效数量'); return; }
    S.ui.mealAmount = String(amount);
    const { selected } = mealSelection();
    if (!selected) return;
    try {
      await api.post('/api/food-logs', { mealType: S.ui.sheet.mealType, foodName: selected.name, quantity: amount });
      await loadHome();
      render();
    } catch (e) { toast(e.message); }
  },
  async deleteFood(el) {
    try { await api.del(`/api/food-logs/${el.dataset.id}`); await loadHome(); render(); } catch (e) { toast(e.message); }
  },
  async addWater(el) {
    try {
      await api.post('/api/water', { amountMl: Number(el.dataset.ml) });
      S.ui.sheet = null;
      await loadHome();
      render();
    } catch (e) { toast(e.message); }
  },
  async addWaterCustom() {
    const ml = Number(document.getElementById('water-custom').value);
    if (!(ml > 0)) { toast('请输入有效毫升数'); return; }
    try {
      await api.post('/api/water', { amountMl: ml });
      S.ui.sheet = null;
      await loadHome();
      render();
    } catch (e) { toast(e.message); }
  },
  async saveWeight() {
    const kg = Number(document.getElementById('weight-input').value);
    if (!(kg > 0)) { toast('请输入有效体重'); return; }
    try {
      await api.post('/api/weight', { weightKg: kg });
      S.ui.sheet = null;
      await loadHome();
      render();
    } catch (e) { toast(e.message); }
  },
  async confirmFolder() {
    const name = document.getElementById('folder-name').value;
    S.ui.folderName = name;
    try {
      await api.post('/api/folders', { name });
      S.ui.dialog = null;
      await loadHome();
      render();
    } catch (e) { toast(e.message); }
  },
  toggleTplExercise: el => {
    const name = el.dataset.name;
    const list = S.ui.tplSelected;
    const i = list.indexOf(name);
    if (i >= 0) list.splice(i, 1); else list.push(name);
    S.ui.dialog = { ...S.ui.dialog };
    render();
  },
  async confirmTemplate(el) {
    const name = document.getElementById('tpl-name').value;
    S.ui.tplName = name;
    try {
      await api.post('/api/templates', { folderId: Number(el.dataset.id), name, exerciseNames: S.ui.tplSelected });
      S.ui.dialog = null;
      await loadHome();
      render();
    } catch (e) { toast(e.message); }
  },

  async saveGoals() {
    const num = id => {
      const v = document.getElementById(id).value.trim();
      return v === '' ? null : Number(v);
    };
    try {
      await api.put('/api/goal', {
        calorieTarget: num('g-cal'),
        proteinTargetG: num('g-pro'),
        carbTargetG: num('g-carb'),
        fatTargetG: num('g-fat'),
        waterTargetMl: num('g-water'),
      });
      S.profile = await api.get('/api/profile');
      await loadHome();
      render();
      toast('目标已保存');
    } catch (e) { toast(e.message); }
  },
  async logWeightProfile() {
    const kg = Number(document.getElementById('p-weight').value);
    if (!(kg > 0)) { toast('请输入有效体重'); return; }
    try {
      await api.post('/api/weight', { weightKg: kg });
      S.profile = await api.get('/api/profile');
      await loadHome();
      render();
      toast('已记录');
    } catch (e) { toast(e.message); }
  },

  /* 动作库 / 动作示范 */
  group: el => { S.lib.groupIndex = Number(el.dataset.i); S.lib.limit = 60; renderLibMain(); markSide(); },
  equip: el => { S.lib.equipment = el.dataset.v || null; S.lib.pinnedOnly = false; S.lib.limit = 60; renderLib(); },
  pinned: () => { S.lib.equipment = null; S.lib.pinnedOnly = !S.lib.pinnedOnly; S.lib.limit = 60; renderLib(); },
  libTab: el => { S.lib.tab = el.dataset.v; S.lib.limit = 60; renderLibMain(); },
  libMore: () => { S.lib.limit += 60; renderLibMain(); },
  fav: el => { favStore.toggle(el.dataset.name); render(); },
  detail: el => { openDemo(el.dataset.name); },
  openDemo: el => { openDemo(el.dataset.name); },
  openDemoFromSession: el => { if (el.dataset.name) openDemo(el.dataset.name, true); },
  closeDemo,
  toggleFavDemo: () => {
    if (!S.demo) return;
    favStore.toggle(S.demo.name);
    render();
    startDemoAnim();
  },
  togglePose: () => { if (S.demo) { S.demo.playing = !S.demo.playing; render(); startDemoAnim(); } },
  poseFrame: el => {
    if (!S.demo) return;
    S.demo.playing = false;
    render();
    const stage = document.getElementById('pose-stage');
    if (stage) stage.innerHTML = poseSvg(S.demo.poseKey, S.demo.equipment, Number(el.dataset.v), true, 240);
  },
  async startFromDemo() {
    if (!S.demo) return;
    const name = S.demo.name;
    closeDemo();
    try {
      const payload = await api.post('/api/session/ensure');
      await openSession(payload);
      S.selectedExercise = S.sess.exercises.find(e => e.name === name) || S.selectedExercise;
      S.tab = 0;
      render();
    } catch (e) { toast(e.message); }
  },
  addExercise: () => {
    const g = S.lib.groups[S.lib.groupIndex] || { part: '胸' };
    S.ui.dialog = { type: 'addExercise', defaultBodyPart: g.part || '胸' };
    render();
  },
  async confirmAddExercise() {
    const name = document.getElementById('ex-name').value;
    if (!name.trim()) { toast('请填写动作名称'); return; }
    try {
      await api.post('/api/exercises', {
        name,
        bodyPart: document.getElementById('ex-part').value,
        equipment: document.getElementById('ex-equip').value,
        restSeconds: document.getElementById('ex-rest').value,
      });
      S.ui.dialog = null;
      await loadUsage();
      render();
      toast('已新建动作');
    } catch (e) { toast(e.message); }
  },
  async startFromLibrary(el) {
    const name = el.dataset.name;
    S.ui.sheet = null;
    try {
      const payload = await api.post('/api/session/ensure');
      await openSession(payload);
      S.selectedExercise = S.sess.exercises.find(e => e.name === name) || S.selectedExercise;
      S.tab = 0;
      render();
    } catch (e) { toast(e.message); }
  },

  /* 训练进行中 */
  closeSession: () => {
    S.sessionOpen = false;
    render();
    refreshHome();
    if (S.tab === 2) api.get('/api/history').then(d => { S.history = d; render(); });
  },
  askFinish: () => { S.ui.dialog = { type: 'finish' }; render(); },
  async confirmFinish() {
    S.ui.dialog = null;
    const id = S.sess.session.id;
    try {
      await api.post(`/api/session/${id}/finish`);
      restTimer.end();
      S.sessionOpen = false;
      S.sess = null;
      await refreshHome();
    } catch (e) { render(); toast(e.message); }
  },
  openPicker: () => { S.ui.mealQuery = ''; S.ui.sheet = { type: 'picker' }; render(); },
  pickExercise: el => {
    S.selectedExercise = S.sess.exercises.find(e => e.name === el.dataset.name) || S.selectedExercise;
    S.ui.sheet = null;
    render();
  },
  plannedSets: el => {
    const v = el.dataset.v;
    S.plannedTotalSets = v === '' ? null : Number(v);
    render();
  },
  bodyweight: () => { S.isBodyweight = !S.isBodyweight; render(); },

  async addSet() {
    const ex = S.selectedExercise;
    if (!ex) return;
    const weightEl = document.getElementById('in-weight');
    const repsEl = document.getElementById('in-reps');
    const weightText = weightEl.value.trim();
    const repsText = repsEl.value.trim();
    const reps = Number(repsText);
    if (!repsText || !Number.isInteger(reps) || reps <= 0) {
      S.inputError = '请填写有效的重量与次数';
      render();
      return;
    }
    let weight;
    if (weightText === '' && S.isBodyweight) {
      weight = ex.defaultBodyweightKg;
    } else {
      weight = Number(weightText);
      if (weightText === '' || Number.isNaN(weight)) {
        S.inputError = '请填写有效的重量与次数';
        render();
        return;
      }
    }
    try {
      const res = await api.post('/api/sets', {
        exerciseName: ex.name, weightKg: weight, reps, isBodyweight: S.isBodyweight,
      });
      S.sess.logs = res.logs;
      S.sess.stats = res.stats;
      S.sess.totalVolume = res.totalVolume;
      S.sess.totalKcal = res.totalKcal;
      S.inputError = null;

      // 双通道判定：未预设总组数 → 等待表态；预设且未到 → 自动计时；到达 → 收尾
      if (S.plannedTotalSets == null) restTimer.setEntered(res.setNumber);
      else if (res.setNumber < S.plannedTotalSets) restTimer.start(res.setNumber, res.targetRestSeconds);
      else restTimer.end();

      render();
    } catch (e) {
      S.inputError = e.message || '请填写有效的重量与次数';
      render();
    }
  },

  restContinue() {
    const ex = S.selectedExercise;
    if (!ex || S.rest.set == null) return;
    restTimer.start(S.rest.set, ex.targetRestSeconds ?? 90);
    render();
  },
  restSkip() { restTimer.end(); render(); },
  restEnd() { restTimer.end(); render(); },

  async deleteSet(el) {
    try {
      await api.del(`/api/sets/${el.dataset.id}`);
      const data = await api.get('/api/session/active');
      S.sess = data;
      pickSelectedExercise(data);
      render();
    } catch (e) { toast(e.message); }
  },
};

function renderLib() {
  if (S.tab !== 1) return;
  render();
}

function renderLibMain() {
  const main = document.getElementById('lib-main');
  if (main) main.innerHTML = libMain();
}

function markSide() {
  document.querySelectorAll('.side-item').forEach((el, i) => el.classList.toggle('on', i === S.lib.groupIndex));
}

/* ---------- 事件绑定 ---------- */

document.getElementById('phone').addEventListener('click', async e => {
  const el = e.target.closest('[data-act]');
  if (!el) return;
  if (el.dataset.bg && e.target !== el) return;
  const act = el.dataset.act;
  if (act === 'openSession') { await handlers.openSessionAct(); return; }
  const fn = handlers[act];
  if (!fn) return;
  if (el.classList.contains('icon-btn') && el.parentElement && el.parentElement.dataset.act) {
    e.stopPropagation();
  }
  await fn(el);
});

function bindInputs() {
  const libQuery = document.getElementById('lib-query');
  if (libQuery) {
    libQuery.addEventListener('input', () => {
      S.lib.query = libQuery.value;
      S.lib.limit = 60;
      renderLibMain();
      const total = document.getElementById('lib-total');
      if (total) {
        const r = libCompute();
        total.textContent = `动作库 ${S.lib.exercises.length} 个 · 当前 ${r.total} 个结果 · ${S.guides ? S.guides.count : 0} 套完整示范 · 全部本地离线`;
      }
    });
  }
  const mealQuery = document.getElementById('meal-query');
  if (mealQuery) {
    mealQuery.addEventListener('input', () => {
      S.ui.mealQuery = mealQuery.value;
      const { filtered, selected } = mealSelection();
      const list = document.getElementById('meal-list');
      if (list) list.innerHTML = mealList(filtered, selected);
      updateMealHint(selected);
    });
  }
  const mealAmount = document.getElementById('meal-amount');
  if (mealAmount) {
    mealAmount.addEventListener('input', () => {
      S.ui.mealAmount = mealAmount.value;
      updateMealHint(mealSelection().selected);
    });
  }
  const pickerQuery = document.getElementById('picker-query');
  if (pickerQuery) {
    pickerQuery.addEventListener('input', () => {
      S.ui.mealQuery = pickerQuery.value;
      S.ui.sheet = { type: 'picker' };
      renderOverlay();
      bindInputs();
      const again = document.getElementById('picker-query');
      if (again) { again.focus(); again.setSelectionRange(again.value.length, again.value.length); }
    });
  }
  const tplQuery = document.getElementById('tpl-query');
  if (tplQuery) {
    tplQuery.addEventListener('input', () => {
      S.ui.tplQuery = tplQuery.value;
      renderOverlay();
      bindInputs();
      const again = document.getElementById('tpl-query');
      if (again) { again.focus(); again.setSelectionRange(again.value.length, again.value.length); }
    });
  }
  const tplName = document.getElementById('tpl-name');
  if (tplName) tplName.addEventListener('input', () => { S.ui.tplName = tplName.value; });
  const folderName = document.getElementById('folder-name');
  if (folderName) folderName.addEventListener('input', () => { S.ui.folderName = folderName.value; });
}

/* ---------- 计时器 ---------- */

setInterval(() => {
  const r = S.rest;
  if (r.state !== 'counting') return;
  const remaining = r.endAt - Date.now();
  if (remaining <= 0) {
    const next = r.set + 1;
    restTimer.end();
    notifyRestDone(next);
    if (S.sessionOpen) {
      const card = document.getElementById('rest-card');
      if (card) card.innerHTML = restCard();
    }
    return;
  }
  r.remainingSec = Math.ceil(remaining / 1000);
  const timeEl = document.getElementById('rest-time');
  if (timeEl) timeEl.textContent = durationText(r.remainingSec);
}, 200);

setInterval(() => {
  if (!S.sessionOpen || !S.sess || !S.sess.session || S.sess.session.endedAt != null) return;
  S.elapsedSec = Math.max(0, Math.floor((Date.now() - S.sess.session.startedAt) / 1000));
  const sub = document.getElementById('sess-sub');
  if (sub) sub.textContent = `${S.sess.session.planLabel} · ${durationText(S.elapsedSec)}`;
}, 1000);

/* ---------- 启动 ---------- */

(async function boot() {
  render();
  try {
    await Promise.all([loadHome(), loadGuides()]);
    await loadUsage();
    await loadTrend();
    render();
  } catch (e) {
    scrollEl.innerHTML = `<div class="empty-tip">加载失败：${esc(e.message)}</div>`;
  }
})();

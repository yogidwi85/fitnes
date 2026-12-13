<!DOCTYPE html>
<html lang="id">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover, user-scalable=no">
<meta name="theme-color" content="#0b1220">
<meta name="mobile-web-app-capable" content="yes">
<meta name="apple-mobile-web-app-capable" content="yes">
<meta name="apple-mobile-web-app-status-bar-style" content="black-translucent">
<link rel="manifest" href="manifest.webmanifest">
<link rel="apple-touch-icon" href="icon-192.png">
<title>FitCheck — Analisis Gerakan Fitnes</title>
<style>
*{margin:0;padding:0;box-sizing:border-box;-webkit-tap-highlight-color:transparent}
html,body{background:#0b1220;color:#e2e8f0;font-family:system-ui,-apple-system,'Segoe UI',sans-serif}
header{display:flex;align-items:center;gap:8px;padding:10px 12px;position:sticky;top:0;background:#0b1220;z-index:5;border-bottom:1px solid #1e293b;flex-wrap:wrap}
.logo{font-weight:800;font-size:17px;color:#4ade80;margin-right:auto;white-space:nowrap}
.pill{padding:7px 13px;border-radius:999px;border:1px solid #334155;background:#111c33;color:#cbd5e1;font-size:13px;font-weight:600}
.pill.active{background:#14532d;border-color:#22c55e;color:#bbf7d0}
#stage{position:relative;width:100%;aspect-ratio:4/3;background:#000;overflow:hidden}
#video,#overlay{position:absolute;inset:0;width:100%;height:100%;object-fit:cover}
#overlay{pointer-events:none}
#hint{position:absolute;left:0;right:0;bottom:8px;text-align:center;font-size:12px;color:#fbbf24;text-shadow:0 1px 3px #000;padding:0 10px}
#hud{position:absolute;top:8px;left:10px;font-size:14px;background:rgba(2,6,23,.65);padding:6px 10px;border-radius:10px;font-variant-numeric:tabular-nums}
.badge{display:inline-block;background:#14532d;color:#86efac;padding:2px 8px;border-radius:6px;font-size:12px;margin-left:4px;font-weight:700}
.badge.off{background:#7f1d1d;color:#fecaca}
#panel{padding:10px 12px 4px}
.stats{display:flex;gap:8px;margin-bottom:8px}
.stat{flex:1;background:#111c33;border:1px solid #1e293b;border-radius:12px;padding:7px 6px;text-align:center;font-size:11px;color:#94a3b8}
.stat b{display:block;font-size:20px;color:#4ade80;margin-top:2px}
#spark{width:100%;height:64px;background:#0f172a;border:1px solid #1e293b;border-radius:12px;margin-bottom:8px}
#checks{list-style:none;margin-bottom:8px}
#checks li{padding:5px 10px;border-radius:8px;margin-bottom:4px;font-size:13px}
#cues{font-size:13px;color:#fde68a;background:#3b2f0b;border:1px solid #a16207;padding:8px 10px;border-radius:10px;margin-bottom:8px}
#cues:empty{display:none}
#reps .rep-card{background:#111c33;border:1px solid #1e293b;border-radius:12px;padding:8px 10px;margin-bottom:6px}
.rep-head{display:flex;justify-content:space-between;font-weight:700;margin-bottom:4px;font-size:14px}
.rline{font-size:12px;padding:2px 6px;border-radius:6px;margin-top:3px}
.scoreS{font-weight:800;border-radius:8px;padding:1px 10px}
.ok0{background:#7f1d1d;color:#fecaca}
.ok1{background:#78350f;color:#fde68a}
.ok2{background:#14532d;color:#86efac}
.controls{display:flex;gap:8px;padding:10px 12px;position:sticky;bottom:0;background:#0b1220;border-top:1px solid #1e293b;padding-bottom:max(10px, env(safe-area-inset-bottom))}
button.big{flex:1;padding:15px;border-radius:12px;border:none;font-size:15px;font-weight:700;background:#22c55e;color:#052e16}
button.big.stop{background:#f59e0b;color:#451a03}
button.ghost{background:#1e293b;color:#e2e8f0;padding:15px 16px;border-radius:12px;border:none;font-size:15px}
</style>
</head>
<body>
<header>
  <span class="logo">🏋️ FitCheck</span>
  <button class="pill active" data-ex="squat">Squat</button>
  <button class="pill" data-ex="curl">Curl</button>
  <button class="pill" data-ex="press">Press</button>
</header>

<div id="stage">
  <video id="video" playsinline muted></video>
  <canvas id="overlay"></canvas>
  <div id="hud">∠ <b id="liveAngle">—</b>° <span class="badge off" id="state">mati</span> <span class="badge">Rep <b id="repCount">0</b></span></div>
  <div id="hint">📐 Rekam dari <b>samping</b>, badan terlihat penuh — <span id="exHint"></span></div>
</div>

<div id="panel">
  <div class="stats">
    <div class="stat">Rata-rata<b id="avgScore">—</b></div>
    <div class="stat">Rep terakhir<b id="lastScore">—</b></div>
    <div class="stat">Durasi<b id="repTime">—</b></div>
  </div>
  <canvas id="spark" width="600" height="64"></canvas>
  <div id="cues"></div>
  <ul id="checks"></ul>
  <div id="reps"></div>
</div>

<div class="controls">
  <button class="big" id="camBtn">▶ Mulai Kamera</button>
  <button class="ghost" id="flipBtn">🔄</button>
  <button class="ghost" id="resetBtn">↺</button>
</div>

<script src="https://cdn.jsdelivr.net/npm/@mediapipe/pose/pose.js" crossorigin="anonymous"></script>
<script src="https://cdn.jsdelivr.net/npm/@mediapipe/camera_utils/camera_utils.js" crossorigin="anonymous"></script>
<script>
'use strict';
const $ = id => document.getElementById(id);
const video = $('video'), canvas = $('overlay'), ctx = canvas.getContext('2d');
const spark = $('spark'), sctx = spark.getContext('2d');
let facing = 'environment', stream = null, mpCam = null, pose = null;
let camRunning = false, selfie = false;
let landmarks = null, lastMeasure = null, tracking = false;
let angleSamples = [], repState = 'idle', cur = null;
let reps = [], totalScore = 0;

/* ---------- util geometri ---------- */
function vis(lm, i) { return (lm[i] && lm[i].visibility != null) ? lm[i].visibility : 0.5; }
function angleAt(a, b, c) {
  const v1x = a.x - b.x, v1y = a.y - b.y, v2x = c.x - b.x, v2y = c.y - b.y;
  const d = v1x * v2x + v1y * v2y, m1 = Math.hypot(v1x, v1y), m2 = Math.hypot(v2x, v2y);
  if (!m1 || !m2) return 0;
  let co = Math.max(-1, Math.min(1, d / (m1 * m2)));
  return Math.acos(co) * 180 / Math.PI;
}
function devFromVertical(top, bot) {
  return Math.atan2(Math.abs(top.x - bot.x), Math.abs(top.y - bot.y) + 1e-6) * 180 / Math.PI;
}

/* ---------- aturan tiap gerakan ---------- */
const SIDE = { L: { sh: 11, el: 13, wr: 15, hip: 23, knee: 25 },
               R: { sh: 12, el: 14, wr: 16, hip: 24, knee: 26 } };
function pickSide(lm) {
  const L = vis(lm, 11) + vis(lm, 13) + vis(lm, 23), R = vis(lm, 12) + vis(lm, 14) + vis(lm, 24);
  return L >= R ? SIDE.L : SIDE.R;
}
function tempoCheck(d) {
  return d.time < 0.8
    ? { ok: 0, t: 'Terlalu cepat', d: d.time.toFixed(1) + 's', cue: 'Kendalikan tempo, target ±2 detik per rep' }
    : { ok: 2, t: 'Tempo terkontrol', d: d.time.toFixed(1) + 's' };
}
const EXERCISES = {
  squat: {
    hint: 'berdiri tegak dulu, lalu squat sedalam mungkin',
    start: a => a < 150,
    end: (a, d) => a > 160 && d.min < 140,
    measure(lm) {
      const s = pickSide(lm);
      if (vis(lm, s.sh) < 0.45 || vis(lm, s.hip) < 0.45 || vis(lm, s.knee) < 0.45) return null;
      const sh = lm[s.sh], hip = lm[s.hip], knee = lm[s.knee];
      return { a: angleAt(sh, hip, knee), lean: devFromVertical(sh, hip),
        pts: { sh, hip, knee, mid: { x: (sh.x + hip.x + knee.x) / 3, y: (sh.y + hip.y + knee.y) / 3 } } };
    },
    checks(d) {
      const c = [];
      if (d.min <= 100) c.push({ ok: 2, t: 'Depth bagus', d: Math.round(d.min) + '°' });
      else if (d.min <= 115) c.push({ ok: 1, t: 'Depth kurang dalam', d: Math.round(d.min) + '°', cue: 'Turun lebih dalam — paha mendekati sejajar lantai' });
      else c.push({ ok: 0, t: 'Depth terlalu dangkal', d: Math.round(d.min) + '°', cue: 'Turun lebih dalam — paha mendekati sejajar lantai' });
      if (d.lean <= 30) c.push({ ok: 2, t: 'Torso stabil', d: 'miring maks ' + Math.round(d.lean) + '°' });
      else if (d.lean <= 42) c.push({ ok: 1, t: 'Torso agak miring', d: Math.round(d.lean) + '°', cue: 'Jaga dada tetap tegak, core aktif' });
      else c.push({ ok: 0, t: 'Torso terlalu miring', d: Math.round(d.lean) + '°', cue: 'Jaga dada tetap tegak, core aktif' });
      c.push(tempoCheck(d));
      return c;
    }
  },
  curl: {
    hint: 'siku di samping badan, rentangkan lalu curl',
    start: a => a < 105,
    end: (a, d) => a > 150 && d.min < 75,
    measure(lm) {
      const s = pickSide(lm);
      if (vis(lm, s.sh) < 0.45 || vis(lm, s.el) < 0.45 || vis(lm, s.wr) < 0.45) return null;
      const sh = lm[s.sh], el = lm[s.el], wr = lm[s.wr];
      return { a: angleAt(sh, el, wr), elbowDev: devFromVertical(sh, el),
        pts: { sh, el, wr, mid: { x: el.x, y: el.y } } };
    },
    checks(d) {
      const c = [];
      if (d.min <= 50) c.push({ ok: 2, t: 'Kontraksi penuh', d: Math.round(d.min) + '°' });
      else if (d.min <= 70) c.push({ ok: 1, t: 'Kurang penuh di atas', d: Math.round(d.min) + '°', cue: 'Angkat lebih tinggi — siku < 50°' });
      else c.push({ ok: 0, t: 'Rentang terlalu kecil', d: Math.round(d.min) + '°', cue: 'Angkat lebih tinggi — siku < 50°' });
      if (d.max >= 145) c.push({ ok: 2, t: 'Ekstensi penuh', d: Math.round(d.max) + '°' });
      else c.push({ ok: 0, t: 'Tidak lurus di bawah', d: Math.round(d.max) + '°', cue: 'Luruskan lengan penuh di bawah' });
      if (d.elbowDev <= 20) c.push({ ok: 2, t: 'Siku stabil', d: Math.round(d.elbowDev) + '°' });
      else c.push({ ok: 1, t: 'Siku bergeser', d: Math.round(d.elbowDev) + '°', cue: 'Jaga siku tetap di samping badan' });
      c.push(tempoCheck(d));
      return c;
    }
  },
  press: {
    hint: 'beban di bahu, press ke atas sampai lockout',
    start: a => a > 152,
    end: (a, d) => a > 160 && d.min < 125,
    measure(lm) {
      const s = pickSide(lm);
      if (vis(lm, s.sh) < 0.45 || vis(lm, s.el) < 0.45 || vis(lm, s.wr) < 0.45) return null;
      const sh = lm[s.sh], el = lm[s.el], wr = lm[s.wr], hip = lm[s.hip];
      const o = { a: angleAt(sh, el, wr), lean: 0,
        pts: { sh, el, wr, mid: { x: el.x, y: el.y } } };
      if (hip && vis(lm, s.hip) > 0.4) o.lean = devFromVertical(sh, hip);
      if (o.a > 152) o.wristDev = Math.abs(wr.x - sh.x);
      return o;
    },
    checks(d) {
      const c = [];
      if (d.max >= 168) c.push({ ok: 2, t: 'Lockout penuh', d: Math.round(d.max) + '°' });
      else if (d.max >= 160) c.push({ ok: 1, t: 'Lockout kurang', d: Math.round(d.max) + '°', cue: 'Lockout siku sampai lurus (≥168°)' });
      else c.push({ ok: 0, t: 'Tidak lockout', d: Math.round(d.max) + '°', cue: 'Lockout siku sampai lurus (≥168°)' });
      if (d.wristDev <= 0.08) c.push({ ok: 2, t: 'Pergelangan di atas bahu', d: (d.wristDev * 100).toFixed(0) });
      else c.push({ ok: 1, t: 'Beban menjauh dari bahu', d: (d.wristDev * 100).toFixed(0), cue: 'Selesaikan dengan tangan tepat di atas bahu' });
      if (d.lean <= 15) c.push({ ok: 2, t: 'Torso tegak', d: Math.round(d.lean) + '°' });
      else c.push({ ok: 0, t: 'Badan condong', d: Math.round(d.lean) + '°', cue: 'Jaga torso tegak, jangan mengayun' });
      c.push(tempoCheck(d));
      return c;
    }
  }
};
let EX = EXERCISES.squat, currentEx = 'squat';

/* ---------- mesin rep ---------- */
function onMeasure(m) {
  angleSamples.push(m.a);
  if (angleSamples.length > 200) angleSamples.shift();
  if (repState === 'idle') {
    if (EX.start(m.a)) {
      repState = 'inrep';
      cur = { min: m.a, max: m.a, t0: performance.now(), lean: 0, elbowDev: 0, wristDev: 1 };
    }
  } else {
    cur.min = Math.min(cur.min, m.a);
    cur.max = Math.max(cur.max, m.a);
    if (m.lean != null) cur.lean = Math.max(cur.lean, m.lean);
    if (m.elbowDev != null) cur.elbowDev = Math.max(cur.elbowDev, m.elbowDev);
    if (m.wristDev != null) cur.wristDev = Math.min(cur.wristDev, m.wristDev);
    if (EX.end(m.a, cur)) { finishRep(); repState = 'idle'; }
  }
}
function finishRep() {
  const d = { min: cur.min, max: cur.max, lean: cur.lean, elbowDev: cur.elbowDev,
              wristDev: cur.wristDev, time: (performance.now() - cur.t0) / 1000 };
  const checks = EX.checks(d);
  let sc = 100;
  checks.forEach(c => { if (c.ok === 0) sc -= 25; else if (c.ok === 1) sc -= 10; });
  sc = Math.max(0, sc);
  reps.push(sc); totalScore += sc;
  $('repCount').textContent = reps.length;
  $('lastScore').textContent = sc;
  $('avgScore').textContent = Math.round(totalScore / reps.length);
  $('repTime').textContent = d.time.toFixed(1) + 's';
  renderChecks(checks, sc);
}
function renderChecks(checks, sc) {
  const ul = $('checks'); ul.innerHTML = '';
  const cues = [];
  checks.forEach(c => {
    const li = document.createElement('li');
    li.textContent = (c.ok === 2 ? '🟢 ' : c.ok === 1 ? '🟡 ' : '🔴 ') + c.t + ' — ' + c.d;
    li.className = c.ok === 2 ? 'ok2' : c.ok === 1 ? 'ok1' : 'ok0';
    ul.appendChild(li);
    if (c.cue && !cues.includes(c.cue)) cues.push(c.cue);
  });
  $('cues').textContent = cues.length
    ? '💡 Perbaiki: ' + cues.join(' · ')
    : '✅ Semua check lolos — teknik bagus, lanjutkan!';
  const card = document.createElement('div');
  card.className = 'rep-card';
  card.innerHTML = '<div class="rep-head"><span>Rep ' + reps.length + '</span>' +
    '<span class="scoreS ' + (sc >= 85 ? 'ok2' : sc >= 70 ? 'ok1' : 'ok0') + '">' + sc + '</span></div>' +
    checks.map(c => '<div class="rline ' + (c.ok === 2 ? 'ok2' : c.ok === 1 ? 'ok1' : 'ok0') + '">' + c.t + ' — ' + c.d + '</div>').join('');
  const rp = $('reps'); rp.prepend(card);
  while (rp.children.length > 8) rp.removeChild(rp.lastChild);
}

/* ---------- pose + kamera ---------- */
function initPose() {
  pose = new Pose({ locateFile: f => 'https://cdn.jsdelivr.net/npm/@mediapipe/pose/' + f });
  pose.setOptions({ modelComplexity: 1, smoothLandmarks: true, enableSegmentation: false,
    minDetectionConfidence: 0.5, minTrackingConfidence: 0.5, selfieMode: selfie });
  pose.onResults(onResults);
}
function onResults(res) {
  if (res && res.poseLandmarks) {
    landmarks = res.poseLandmarks; tracking = true;
    const m = EX.measure(landmarks);
    if (m) { lastMeasure = m; onMeasure(m); $('liveAngle').textContent = Math.round(m.a); }
  } else { landmarks = null; tracking = false; lastMeasure = null; }
}
async function toggleCamera() {
  if (camRunning) { stopAll(); return; }
  try {
    stream = await navigator.mediaDevices.getUserMedia({
      video: { facingMode: { ideal: facing }, width: { ideal: 960 }, height: { ideal: 540 } }, audio: false });
  } catch (e) {
    try { stream = await navigator.mediaDevices.getUserMedia({ video: true }); }
    catch (e2) { $('hint').textContent = '❌ Izin kamera ditolak — izinkan akses kamera lalu coba lagi.'; return; }
  }
  video.srcObject = stream;
  await video.play().catch(() => {});
  selfie = (facing === 'user');
  if (!pose) initPose(); else pose.setOptions({ selfieMode: selfie });
  if (!mpCam) mpCam = new Camera(video, {
    onFrame: async () => { if (video.readyState >= 2 && pose) await pose.send({ image: video }); },
    width: 640, height: 480 });
  mpCam.start(); camRunning = true;
  $('camBtn').textContent = '⏹ Stop'; $('camBtn').classList.add('stop');
}
function stopAll() {
  if (mpCam) { mpCam.stop(); mpCam = null; }
  if (stream) { stream.getTracks().forEach(t => t.stop()); stream = null; }
  video.srcObject = null; camRunning = false;
  $('camBtn').textContent = '▶ Mulai Kamera'; $('camBtn').classList.remove('stop');
}
function resetStats() {
  reps = []; totalScore = 0; repState = 'idle'; angleSamples = [];
  ['repCount', 'avgScore', 'lastScore', 'repTime'].forEach(i => $(i).textContent = '—');
  $('checks').innerHTML = ''; $('cues').textContent = ''; $('reps').innerHTML = '';
}

/* ---------- overlay & grafik ---------- */
function drawOverlay() {
  const w = canvas.width, h = canvas.height;
  ctx.clearRect(0, 0, w, h);
  if (!landmarks) return;
  ctx.save();
  if (selfie) { ctx.translate(w, 0); ctx.scale(-1, 1); }
  ctx.strokeStyle = 'rgba(74,222,128,.85)'; ctx.lineWidth = 3;
  if (window.POSE_CONNECTIONS) for (const cn of POSE_CONNECTIONS) {
    if (vis(landmarks, cn[0]) < 0.35 || vis(landmarks, cn[1]) < 0.35) continue;
    const p = landmarks[cn[0]], q = landmarks[cn[1]];
    ctx.beginPath(); ctx.moveTo(p.x * w, p.y * h); ctx.lineTo(q.x * w, q.y * h); ctx.stroke();
  }
  landmarks.forEach((p, i) => {
    if (vis(landmarks, i) < 0.35) return;
    ctx.fillStyle = '#c4b5fd';
    ctx.beginPath(); ctx.arc(p.x * w, p.y * h, 3, 0, 6.3); ctx.fill();
  });
  if (lastMeasure && lastMeasure.pts) {
    const cols = { sh: '#f472b6', hip: '#facc15', knee: '#38bdf8', el: '#fb923c', wr: '#22d3ee' };
    for (const k in lastMeasure.pts) {
      const p = lastMeasure.pts[k];
      if (!p || p.x == null) continue;
      ctx.fillStyle = cols[k] || '#fff';
      ctx.beginPath(); ctx.arc(p.x * w, p.y * h, 7, 0, 6.3); ctx.fill();
    }
    const mid = lastMeasure.pts.mid;
    if (mid) {
      const t = Math.round(lastMeasure.a) + '°';
      ctx.font = 'bold 24px system-ui';
      ctx.lineWidth = 4; ctx.strokeStyle = 'rgba(0,0,0,.7)'; ctx.fillStyle = '#fff';
      ctx.strokeText(t, mid.x * w + 14, mid.y * h);
      ctx.fillText(t, mid.x * w + 14, mid.y * h);
    }
  }
  ctx.restore();
}
function drawSpark() {
  const w = spark.width, h = spark.height;
  sctx.clearRect(0, 0, w, h);
  const n = angleSamples;
  if (n.length < 2) return;
  const mn = Math.min.apply(null, n), mx = Math.max.apply(null, n), rng = (mx - mn) || 1;
  sctx.beginPath();
  n.forEach((v, i) => {
    const x = i / 199 * w, y = h - 4 - ((v - mn) / rng) * (h - 8);
    i ? sctx.lineTo(x, y) : sctx.moveTo(x, y);
  });
  sctx.strokeStyle = '#38bdf8'; sctx.lineWidth = 2; sctx.stroke();
}
function loop() {
  drawOverlay(); drawSpark();
  const st = $('state');
  if (!camRunning) { st.textContent = 'mati'; st.className = 'badge off'; }
  else if (!tracking) { st.textContent = 'cari posisi…'; st.className = 'badge off'; }
  else { st.textContent = repState === 'inrep' ? 'REP!' : 'siap'; st.className = 'badge'; }
  requestAnimationFrame(loop);
}

/* ---------- events ---------- */
document.querySelectorAll('.pill').forEach(b => b.addEventListener('click', () => {
  document.querySelectorAll('.pill').forEach(x => x.classList.remove('active'));
  b.classList.add('active');
  currentEx = b.dataset.ex; EX = EXERCISES[currentEx];
  $('exHint').textContent = EX.hint;
  resetStats();
}));
$('camBtn').addEventListener('click', toggleCamera);
$('flipBtn').addEventListener('click', () => {
  facing = facing === 'environment' ? 'user' : 'environment';
  if (camRunning) { stopAll(); toggleCamera(); }
});
$('resetBtn').addEventListener('click', resetStats);
video.addEventListener('loadedmetadata', () => {
  canvas.width = video.videoWidth || 640; canvas.height = video.videoHeight || 480;
});
$('exHint').textContent = EX.hint;
if ('serviceWorker' in navigator && location.protocol.startsWith('http')) {
  navigator.serviceWorker.register('sw.js').catch(() => {});
}
loop();
</script>
</body>
</html>

// Solenmar — volo con l'aliante. Il motore (flightStep) è gemello di src/Games/Solenmar.php su AIForge:
// passi fissi di 1/60 s e solo operazioni aritmetiche, così una prova di volo dà lo stesso tempo nel browser e sul server.
// © Roberto Di Flumeri
'use strict';
(() => {
  const SM = window.SM, G = SM.G;
  const F = (SM.Flight = {});

  // ---------- motore deterministico ----------
  F.stats = upg => ({
    vmax: 420 + 40 * (upg.speed || 0),
    liftMul: 1 + 0.08 * (upg.lift || 0),
    ceilBonus: 40 * (upg.lift || 0),
    windMul: 1 - 0.15 * (upg.wind || 0),
  });
  F.init = c => ({ x: c.start[0], y: c.start[1], vx: c.start[2], vy: 0, tick: 0, ring: 0, missed: 0, done: false, crash: false, finishTick: 0 });
  F.tri = (tick, period, phase) => { const u = (tick + phase) / period, f = u - Math.floor(u); return f < 0.5 ? 4 * f - 1 : 3 - 4 * f; };
  /** Un passo di 1/60 s. pitch: 1 = muso su, 0 = dritto, -1 = picchiata. Ritorna gli eventi del passo. */
  F.step = (st, c, pitch, S) => {
    const dt = 1 / 60, ev = [];
    const lk = pitch === 1 ? 2.2 : pitch === -1 ? 0.4 : 1.25;
    let ay = 300 - lk * S.liftMul * st.vx;
    let ax = 60 - 0.25 * st.vx + 0.9 * st.vy, wx = 0;
    for (const z of c.zones) {
      if (st.x >= z[0] && st.x < z[0] + z[2] && st.y >= z[1] && st.y < z[1] + z[3]) {
        if (z[4] === 't') ay -= 420 * z[5];
        else if (z[4] === 'c') ay += 360 * z[5] * S.windMul;
        else if (z[4] === 'w') wx += z[5] * S.windMul;
      }
    }
    if (st.y < c.ceil - S.ceilBonus) ay += 900;
    st.vx += ax * dt; st.vy += ay * dt;
    if (st.vx < 60) st.vx = 60; else if (st.vx > S.vmax) st.vx = S.vmax;
    if (st.vy < -260) st.vy = -260; else if (st.vy > 320) st.vy = 320;
    st.x += (st.vx + wx) * dt; st.y += st.vy * dt;
    st.tick++;
    while (st.ring < c.rings.length) {
      const r = c.rings[st.ring], dx = st.x - r[0], dy = st.y - r[1];
      if (dx * dx + dy * dy <= r[2] * r[2]) { st.ring++; ev.push('ring'); }
      else if (st.x > r[0] + r[2]) { st.ring++; st.missed++; ev.push('miss'); }
      else break;
    }
    let hit = null;
    if (st.y > c.floor) hit = 'floor';
    if (!hit) for (const o of c.rects) { if (st.x > o[0] - 4 && st.x < o[0] + o[2] + 4 && st.y > o[1] - 4 && st.y < o[1] + o[3] + 4) { hit = 'rock'; break; } }
    if (!hit) for (const o of c.circles) { const dx = st.x - o[0], dy = st.y - o[1], rr = o[2] + 4; if (dx * dx + dy * dy < rr * rr) { hit = 'rock'; break; } }
    if (!hit) for (let i = 0; i < c.movers.length; i++) {
      const m = c.movers[i], t = F.tri(st.tick, m[4], m[5]), dx = st.x - (m[0] + m[2] * t), dy = st.y - (m[1] + m[3] * t), rr = m[7] + 4;
      if (dx * dx + dy * dy < rr * rr) { hit = 'mover' + i; break; }
    }
    if (hit) { st.crash = true; ev.push(hit); }
    if (!st.done && st.x >= c.finish) { st.done = true; st.finishTick = st.tick; ev.push('finish'); }
    return ev;
  };
  F.timeMs = st => Math.round(st.finishTick * 1000 / 60) + st.missed * 3000;

  // ---------- generatore dei percorsi (voli della storia e prove a tempo) ----------
  F.generate = (seed, opt) => {
    const r = SM.rng(seed), len = opt.len || 6000, floor = 640, ceil = 40;
    const c = { len, floor, ceil, start: [80, 300, 230], rings: [], rects: [], circles: [], zones: [], movers: [], finish: len, theme: opt.theme || 'bells', storm: !!opt.storm, wind: opt.wind || 0 };
    let y = 300, x = 520;
    c.rings.push([x, y, opt.ringR || 30]);
    while (x < len - 900) {
      const gap = opt.gap || 640, nx = x + gap;
      const ny = Math.round(SM.clamp(y + (r() - 0.5) * 260, 160, 500));
      // L'ostacolo sta tra due anelli ma sempre fuori dalla traiettoria che li unisce: il percorso è sempre superabile.
      const gx = Math.round(x + gap * 0.45), py = y + (ny - y) * 0.45, hi = Math.min(y, ny, py), lo = Math.max(y, ny, py);
      const kind = r();
      if (kind < 0.35 && lo + 90 < 560) { // guglia dal basso, con una corrente calda davanti per scavalcarla
        const top = Math.round(lo + 90 + r() * 60);
        c.rects.push([gx, top, 40 + Math.round(r() * 30), floor + 40 - top]);
        c.zones.push([gx - 190, top - 300, 150, 300, 't', Math.round((0.6 + r() * 0.4) * 100) / 100]);
      } else if (kind < 0.6) { // isolotto sospeso sopra o sotto la rotta
        const rad = 30 + Math.round(r() * 18), up = r() < 0.5;
        const cy = up ? hi - rad - 80 : lo + rad + 80;
        if (cy > 90 && cy < 580) c.circles.push([gx, Math.round(cy), rad]);
      } else if (kind < 0.8 && hi - 90 > 70) { // stalattite dall'alto con corrente fredda sotto
        const bottom = Math.round(hi - 90 - r() * 50);
        c.rects.push([gx, -40, 36, bottom + 40]);
        c.zones.push([gx - 150, bottom + 10, 110, 160, 'c', Math.round((0.4 + r() * 0.3) * 100) / 100]);
      } else { // corrente calda libera sulla rotta
        c.zones.push([gx - 70, Math.round(py - 80), 140, 380, 't', Math.round((0.7 + r() * 0.4) * 100) / 100]);
      }
      if (opt.movers && r() < opt.movers) { // creatura o drone che va su e giù accanto alla rotta
        const amp = Math.round(40 + r() * 40), side = r() < 0.5 ? -1 : 1;
        const my = Math.round(SM.clamp(py + side * (amp + 55), 100, 560));
        c.movers.push([Math.round(x + gap * 0.75), my, 0, amp, Math.round(140 + r() * 120), Math.round(r() * 200), r() < (opt.drones || 0) ? 'drone' : 'cloud', 12]);
      }
      if (opt.wind) c.zones.push([x, 0, gap, floor, 'w', opt.wind]);
      if (opt.storm && r() < 0.4) c.zones.push([Math.round(x + gap * 0.2), 0, 90, floor, 'c', 0.3]);
      x = nx; y = ny;
      c.rings.push([x, y, opt.ringR || 30]);
    }
    // finale: isola d'arrivo
    c.finish = x + 420;
    c.len = c.finish + 300;
    return c;
  };

  // ---------- modalità di gioco: volo ----------
  F.Mode = class {
    constructor(opts) {
      this.o = opts; // { course, upg, trial, title, onDone(result), integrity }
      this.c = opts.course; this.S = F.stats(opts.upg || {});
      this.st = F.init(this.c);
      this.pitch = 0; this.log = [[0, 0]]; this.t = 0;
      this.integrity = opts.integrity || 3; this.inv = 0; this.over = false; this.started = !opts.trial; this.countdown = opts.trial ? 3 : 0;
      this.lastSafe = { x: this.st.x, y: this.st.y };
      this.camX = 0; this.camY = this.st.y - SM.H / 2;
      this.bg = G.background(this.c.theme, SM.W, SM.H, 3, this.c.storm);
      this.clouds1 = G.cloudLayer(SM.W, SM.H, G.THEMES[this.c.theme]?.cloud || '#fff', 11, 0.35);
      this.clouds2 = G.cloudLayer(SM.W, SM.H, '#ffffff', 21, 0.3);
      this.parts = []; this.flash = 0; this.bolts = []; this.boltRng = SM.rng(this.c.len); this.shake = 0;
      SM.Audio.music(this.c.storm ? 'storm' : 'flight'); SM.Audio.wind(true, 0.4);
      SM.UI.flightHud(true, this);
    }
    input() {
      const I = SM.Input;
      let p = 0;
      if (I.down('up') || I.down('jump')) p = 1; else if (I.down('down')) p = -1;
      return p;
    }
    update() {
      this.t += SM.DT;
      if (this.over) return;
      if (this.countdown > 0) { const before = Math.ceil(this.countdown); this.countdown -= SM.DT; if (Math.ceil(this.countdown) !== before) SM.Audio.sfx(this.countdown <= 0 ? 'ring' : 'ui'); if (this.countdown > 0) return; }
      const p = this.input();
      if (p !== this.pitch) { this.pitch = p; if (this.o.trial) this.log.push([this.st.tick, p]); }
      const st = this.st;
      const ev = F.step(st, this.c, this.pitch, this.S);
      for (const e of ev) {
        if (e === 'ring') { SM.Audio.sfx('ring'); this.lastSafe = { x: st.x, y: st.y }; this.burst(st.x, st.y, '#ffe9b0'); }
        else if (e === 'miss') { SM.Audio.sfx('back'); if (this.o.trial) SM.UI.toast('+3 s', 'warn'); }
        else if (e === 'finish') return this.finish();
      }
      if (st.crash) {
        if (this.o.trial) { SM.Audio.sfx('crash'); this.burst(st.x, st.y, '#ff9b3d'); this.over = true; SM.Audio.wind(false); return this.o.onDone({ crashed: true }); }
        // storia: si perde integrità e si riparte dall'ultimo anello
        st.crash = false;
        if (this.inv <= 0) {
          this.integrity--; this.inv = 1.5; this.shake = 0.3; SM.Audio.sfx('crash'); this.burst(st.x, st.y, '#ff9b3d');
          if (this.integrity <= 0) { this.over = true; SM.Audio.wind(false); return this.o.onDone({ failed: true }); }
          st.x = this.lastSafe.x; st.y = this.lastSafe.y; st.vx = 230; st.vy = 0;
        }
      }
      if (this.inv > 0) this.inv -= SM.DT;
      // fulmini della tempesta (solo storia): colonne annunciate poi colpite
      if (this.c.storm && !this.o.trial) {
        if (this.boltRng() < 0.012) this.bolts.push({ x: st.x + 220 + this.boltRng() * 240, t: 0 });
        for (const b of this.bolts) {
          b.t += SM.DT;
          if (b.t > 0.9 && !b.hit) { b.hit = true; SM.Audio.sfx('thunder'); this.flash = 0.25; if (Math.abs(st.x - b.x) < 18 && this.inv <= 0) { this.integrity--; this.inv = 1.5; this.shake = 0.4; SM.Audio.sfx('crash'); if (this.integrity <= 0) { this.over = true; SM.Audio.wind(false); return this.o.onDone({ failed: true }); } } }
        }
        this.bolts = this.bolts.filter(b => b.t < 1.3);
      }
      // scie e particelle
      if (Math.floor(this.t * 30) % 2 === 0) this.parts.push({ x: st.x - 18, y: st.y - 6, vx: -20, vy: 0, life: 0.6, col: 'rgba(255,255,255,.5)' });
      for (const z of this.c.zones) if (z[4] === 't' && Math.abs(z[0] + z[2] / 2 - st.x) < 400 && Math.random() < 0.3) this.parts.push({ x: z[0] + Math.random() * z[2], y: z[1] + z[3], vx: 0, vy: -90 - Math.random() * 60, life: z[3] / 120, col: 'rgba(255,170,90,.55)' });
      else if (z[4] === 'c' && Math.abs(z[0] + z[2] / 2 - st.x) < 400 && Math.random() < 0.25) this.parts.push({ x: z[0] + Math.random() * z[2], y: z[1], vx: 0, vy: 110, life: z[3] / 110, col: 'rgba(150,200,255,.55)' });
      for (const q of this.parts) { q.x += q.vx * SM.DT; q.y += q.vy * SM.DT; q.life -= SM.DT; }
      this.parts = this.parts.filter(q => q.life > 0).slice(-260);
      SM.Audio.wind(true, SM.clamp((st.vx - 150) / 300, 0, 1));
      SM.UI.flightHud(true, this);
    }
    burst(x, y, col) { for (let i = 0; i < 16; i++) { const a = i / 16 * 6.283; this.parts.push({ x, y, vx: Math.cos(a) * 90, vy: Math.sin(a) * 90, life: 0.5, col }); } }
    finish() {
      this.over = true; SM.Audio.wind(false); SM.Audio.sfx('big');
      this.o.onDone({ done: true, ms: F.timeMs(this.st), tick: this.st.finishTick, missed: this.st.missed, log: this.log.slice() });
    }
    render(c) {
      const st = this.st, W = SM.W, H = SM.H;
      this.camX = st.x - 150; this.camY = SM.lerp(this.camY, SM.clamp(st.y - H / 2, -60, this.c.floor + 40 - H), 0.12);
      let sx = 0, sy = 0; if (this.shake > 0) { this.shake -= SM.DT; sx = (Math.random() - 0.5) * 6; sy = (Math.random() - 0.5) * 6; }
      const cx = Math.round(this.camX - sx), cy = Math.round(this.camY - sy);
      // sfondo a parallasse
      const off = -(cx * 0.05) % W; c.drawImage(this.bg, off, 0); c.drawImage(this.bg, off + W, 0);
      const o1 = -(cx * 0.25) % W, o2 = -(cx * 0.6) % W, vy = -cy * 0.1;
      c.drawImage(this.clouds1, o1, vy); c.drawImage(this.clouds1, o1 + W, vy);
      c.save(); c.translate(-cx, -cy);
      const vis = (x, w = 0) => x + w > cx - 60 && x < cx + W + 60;
      // correnti
      for (const z of this.c.zones) {
        if (!vis(z[0], z[2])) continue;
        if (z[4] === 't') { const g = c.createLinearGradient(0, z[1] + z[3], 0, z[1]); g.addColorStop(0, 'rgba(255,150,70,.22)'); g.addColorStop(1, 'rgba(255,150,70,0)'); c.fillStyle = g; c.fillRect(z[0], z[1], z[2], z[3]); }
        else if (z[4] === 'c') { const g = c.createLinearGradient(0, z[1], 0, z[1] + z[3]); g.addColorStop(0, 'rgba(120,180,255,.22)'); g.addColorStop(1, 'rgba(120,180,255,0)'); c.fillStyle = g; c.fillRect(z[0], z[1], z[2], z[3]); }
        else if (z[4] === 'w') { c.strokeStyle = 'rgba(255,255,255,.25)'; c.lineWidth = 1; for (let i = 0; i < 6; i++) { const yy = cy + 30 + i * 45, xx = z[0] + ((this.t * 300 * Math.sign(z[5]) + i * 77) % z[2] + z[2]) % z[2]; c.beginPath(); c.moveTo(xx, yy); c.lineTo(xx + 30 * Math.sign(z[5]), yy); c.stroke(); } }
      }
      // fulmini annunciati
      for (const b of this.bolts) {
        if (b.t < 0.9) { c.fillStyle = `rgba(255,255,160,${0.1 + b.t * 0.2})`; c.fillRect(b.x - 18, cy, 36, H); }
        else { c.strokeStyle = '#fffbd0'; c.lineWidth = 3; c.beginPath(); let yy = cy, xx = b.x; c.moveTo(xx, yy); while (yy < cy + H) { yy += 24; xx = b.x + (Math.random() - 0.5) * 24; c.lineTo(xx, yy); } c.stroke(); }
      }
      // rocce e isolotti
      const th = G.THEMES[this.c.theme] || G.THEMES.bells;
      for (const o of this.c.rects) {
        if (!vis(o[0], o[2])) continue;
        c.fillStyle = th.rock2; c.fillRect(o[0], o[1], o[2], o[3]); c.fillStyle = th.rock; c.fillRect(o[0] + 4, o[1], o[2] - 8, o[3]);
        c.fillStyle = 'rgba(0,0,0,.2)'; for (let yy = o[1] + 10; yy < o[1] + o[3]; yy += 22) c.fillRect(o[0] + 6, yy, o[2] - 12, 3);
        if (o[1] > 0) { c.fillStyle = th.top; c.fillRect(o[0] - 2, o[1], o[2] + 4, 5); c.fillStyle = th.brass; c.fillRect(o[0] + o[2] / 2 - 3, o[1] - 14, 6, 14); c.fillRect(o[0] + o[2] / 2 - 7, o[1] - 18, 14, 4); }
        else { c.fillStyle = th.rock2; c.beginPath(); c.moveTo(o[0], o[1] + o[3]); c.lineTo(o[0] + o[2] / 2, o[1] + o[3] + 18); c.lineTo(o[0] + o[2], o[1] + o[3]); c.fill(); }
      }
      for (const o of this.c.circles) {
        if (!vis(o[0] - o[2], o[2] * 2)) continue;
        c.fillStyle = th.rock2; c.beginPath(); c.moveTo(o[0] - o[2], o[1] - 4); c.lineTo(o[0] + o[2], o[1] - 4); c.lineTo(o[0] + o[2] * 0.5, o[1] + o[2] * 0.6); c.lineTo(o[0], o[1] + o[2] * 1.05); c.lineTo(o[0] - o[2] * 0.6, o[1] + o[2] * 0.5); c.closePath(); c.fill();
        c.fillStyle = th.rock; c.fillRect(o[0] - o[2], o[1] - o[2] * 0.5, o[2] * 2, o[2] * 0.5); c.fillStyle = th.top; c.fillRect(o[0] - o[2] - 2, o[1] - o[2] * 0.5 - 4, o[2] * 2 + 4, 6);
        c.fillStyle = th.brass2; c.fillRect(o[0] - 8, o[1] - o[2] * 0.5 - 16, 16, 12); c.fillStyle = '#c8443a'; c.fillRect(o[0] - 10, o[1] - o[2] * 0.5 - 20, 20, 5);
      }
      // creature e droni
      for (const m of this.c.movers) {
        const tt = F.tri(st.tick, m[4], m[5]), mx = m[0] + m[2] * tt, my = m[1] + m[3] * tt;
        if (!vis(mx - 10, 20)) continue;
        if (m[6] === 'drone') G.draw(c, 'drone', mx - 7, my - 5); else G.draw(c, Math.floor(this.t * 4) % 2 ? 'cloudling1' : 'cloudling2', mx - 8, my - 6);
      }
      // anelli
      this.c.rings.forEach((r, i) => {
        if (!vis(r[0] - r[2], r[2] * 2)) return;
        const passed = i < st.ring, next = i === st.ring;
        c.strokeStyle = passed ? 'rgba(217,164,65,.25)' : next ? '#ffe9b0' : '#d9a441'; c.lineWidth = next ? 4 : 3;
        c.beginPath(); c.ellipse(r[0], r[1], r[2] * 0.35, r[2], 0, 0, 7); c.stroke();
        if (next) { c.strokeStyle = `rgba(255,233,176,${0.3 + Math.sin(this.t * 6) * 0.2})`; c.lineWidth = 2; c.beginPath(); c.ellipse(r[0], r[1], r[2] * 0.45, r[2] + 5, 0, 0, 7); c.stroke(); }
      });
      // isola d'arrivo
      const fx = this.c.finish;
      if (vis(fx - 40, 300)) {
        c.fillStyle = th.rock2; c.beginPath(); c.moveTo(fx - 20, 420); c.lineTo(fx + 260, 420); c.lineTo(fx + 180, 560); c.lineTo(fx + 60, 600); c.closePath(); c.fill();
        c.fillStyle = th.rock; c.fillRect(fx - 20, 400, 280, 22); c.fillStyle = th.top; c.fillRect(fx - 24, 396, 288, 6);
        c.fillStyle = '#2a1622'; c.fillRect(fx, 300, 3, 100); c.fillStyle = '#c8443a'; c.fillRect(fx + 3, 300 + Math.sin(this.t * 5) * 2, 22, 12);
        c.fillStyle = '#ffe9b0'; c.fillRect(fx + 3, 306 + Math.sin(this.t * 5) * 2, 22, 2);
      }
      for (const q of this.parts) { c.fillStyle = q.col; c.fillRect(q.x, q.y, 2, 2); }
      // aliante
      const ang = SM.clamp(Math.atan2(st.vy, st.vx), -0.6, 0.6);
      if (!(this.inv > 0 && Math.floor(this.t * 12) % 2)) G.glider(c, st.x, st.y, ang, this.t, false);
      c.restore();
      c.drawImage(this.clouds2, o2, vy * 2 + 150); c.drawImage(this.clouds2, o2 + W, vy * 2 + 150);
      // soffitto: aria rarefatta
      const ceilY = this.c.ceil - this.S.ceilBonus - cy;
      if (ceilY > -40) { const g = c.createLinearGradient(0, ceilY - 40, 0, ceilY + 10); g.addColorStop(0, 'rgba(200,220,255,.35)'); g.addColorStop(1, 'rgba(200,220,255,0)'); c.fillStyle = g; c.fillRect(0, 0, W, Math.max(0, ceilY + 10)); }
      // mare di tempesta in fondo
      const floorY = this.c.floor - cy;
      if (floorY < H + 20) { c.fillStyle = this.c.storm ? 'rgba(40,40,80,.85)' : 'rgba(255,255,255,.75)'; for (let i = 0; i < 12; i++) { c.beginPath(); c.arc(i * 44 - (cx * 0.8 % 44), floorY + 8 + Math.sin(this.t * 2 + i) * 3, 26, 0, 7); c.fill(); } }
      if (this.flash > 0) { this.flash -= SM.DT; c.fillStyle = `rgba(255,255,230,${this.flash * 2})`; c.fillRect(0, 0, W, H); }
      if (this.countdown > 0) { G.text(c, String(Math.ceil(this.countdown)), W / 2, H / 2 - 20, '#ffe9b0', 32, 'center'); }
      else if (this.o.trial && this.t < 4.2 && this.st.tick < 50) G.text(c, 'VIA!', W / 2, H / 2 - 20, '#ffe9b0', 32, 'center');
    }
    exit() { SM.Audio.wind(false); SM.UI.flightHud(false); }
  };
})();

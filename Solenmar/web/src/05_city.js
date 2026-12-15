// Solenmar — Mar-Ossa, la città sul dorso della balena: si cammina tra i distretti, che si riaccendono
// a ogni frammento del cuore ritrovato. © Roberto Di Flumeri
'use strict';
(() => {
  const SM = window.SM, T = SM.T, G = SM.G;
  const C = (SM.City = {});

  // distretti lungo la strada principale (x in blocchi). need = frammenti necessari per riaccenderlo.
  C.DISTRICTS = [
    { id: 'ponte', name: 'Ponte di volo', x: 6, need: 0, npc: null, col: '#c8443a' },
    { id: 'timone', name: 'Timone', x: 20, need: 0, npc: 'odra', col: '#1f3f6e' },
    { id: 'carto', name: 'Cartografia', x: 34, need: 0, npc: 'fumo', col: '#5b2b6e' },
    { id: 'officina', name: 'Officina', x: 48, need: 1, npc: 'brunella', col: '#3e6b4f' },
    { id: 'mercato', name: 'Mercato', x: 62, need: 2, npc: 'zaffo', col: '#a37a3d' },
    { id: 'osserv', name: 'Osservatorio', x: 76, need: 3, npc: null, col: '#3d4a7a' },
    { id: 'serra', name: 'Serra', x: 90, need: 4, npc: 'lio', col: '#2f8f6a' },
    { id: 'archivio', name: 'Archivio', x: 104, need: 5, npc: null, col: '#6b3a5e' },
    { id: 'cuore', name: 'Camera del Cuore', x: 118, need: 0, npc: null, col: '#ff9b3d' },
  ];
  C.pieces = sv => sv.pieces.filter(Boolean).length;
  C.lit = (sv, d) => C.pieces(sv) >= d.need;

  C.Mode = class {
    constructor(opts) {
      // opts: { save, onDistrict(d), onVesper(), at: id distretto da cui partire }
      this.o = opts; this.sv = opts.save; this.t = 0;
      const w = 128, h = 17, rows = [];
      for (let y = 0; y < h; y++) rows.push(y >= 14 ? '#'.repeat(w) : ' '.repeat(w));
      const def = { id: 'city', rows };
      this.L = SM.Island.parse(def); this.L.tools = {};
      const d0 = C.DISTRICTS.find(d => d.id === opts.at) || C.DISTRICTS[0];
      this.p = SM.Island.newPlayer(d0.x * T + 20, 14 * T - 14);
      this.camX = SM.clamp(this.p.x - SM.W / 2, 0, w * T - SM.W);
      this.bg = G.background('city', SM.W, SM.H, 2, false);
      this.cl = G.cloudLayer(SM.W, SM.H, '#ffd7b0', 5, 0.35);
      this.vesperX = 70 * T;
      this.parts = [];
      SM.Audio.music('city');
      SM.UI.cityHud(true, this);
    }
    vesperHere() { return !!SM.DATA.pendingChoice(this.sv); }
    nearDistrict() {
      const cx = this.p.x + 4;
      if (this.vesperHere() && Math.abs(cx - this.vesperX - 8) < 18) return 'vesper';
      return C.DISTRICTS.find(d => Math.abs(cx - (d.x * T + 24)) < 30) || null;
    }
    update() {
      const In = SM.Input, p = this.p; this.t += SM.DT;
      const near = this.nearDistrict();
      if ((In.consume('act') || In.consume('up')) && near) {
        if (near === 'vesper') this.o.onVesper(); else this.o.onDistrict(near);
        return;
      }
      In.consume('map');
      const ev = SM.Island.stepPlayer(p, this.L, { left: In.down('left'), right: In.down('right'), down: In.down('down'), jump: In.down('jump'), jumpPressed: In.consume('jump') });
      if (ev.includes('jump')) SM.Audio.sfx('jump');
      p.x = SM.clamp(p.x, 4, this.L.w * T - 12);
      this.camX = SM.lerp(this.camX, SM.clamp(p.x + p.face * 30 - SM.W / 2, 0, this.L.w * T - SM.W), 0.1);
      if (Math.random() < 0.08) this.parts.push({ x: this.camX + Math.random() * SM.W, y: 230, vy: -15 - Math.random() * 15, life: 3 });
      for (const q of this.parts) { q.y += q.vy * SM.DT; q.life -= SM.DT; }
      this.parts = this.parts.filter(q => q.life > 0);
      SM.UI.cityHud(true, this);
    }
    render(c) {
      const W = SM.W, H = SM.H, t = this.t, cx = Math.round(this.camX), sv = this.sv, np = C.pieces(sv);
      c.drawImage(this.bg, 0, 0);
      const o1 = -(cx * 0.15 + t * 4) % W; c.drawImage(this.cl, o1, -10); c.drawImage(this.cl, o1 + W, -10);
      // la balena: un'enorme schiena di ottone e pelle che respira
      const breath = Math.sin(t * 0.8) * 2;
      c.fillStyle = '#2c2440'; c.beginPath(); c.ellipse(W / 2 - cx * 0.4 + 900 * 0.4 - 360, 300 + breath, 900, 90, 0, 0, 7); c.fill();
      c.save(); c.translate(-cx, 0);
      // edifici
      for (const d of C.DISTRICTS) this.drawDistrict(c, d, C.lit(sv, d), np, t);
      // ponte di ferro e legno
      c.fillStyle = '#5e3c1c'; c.fillRect(0, 224, 128 * T, 48);
      c.fillStyle = '#8a5a2b'; for (let x = 0; x < 128 * T; x += 16) { c.fillRect(x, 224, 15, 5); }
      c.fillStyle = '#d9a441'; c.fillRect(0, 223, 128 * T, 2);
      c.fillStyle = '#3b2418'; for (let x = 8; x < 128 * T; x += 48) c.fillRect(x, 232, 3, 40);
      // ringhiera e lampioni
      for (let x = 30; x < 128 * T; x += 96) { c.fillStyle = '#2a1622'; c.fillRect(x, 190, 2, 34); c.fillStyle = np > 0 || x < 700 ? '#ffd76a' : '#4a4a5c'; c.fillRect(x - 2, 186, 6, 5); if (np > 0 || x < 700) { c.fillStyle = 'rgba(255,215,106,.12)'; c.beginPath(); c.arc(x + 1, 188, 16, 0, 7); c.fill(); } }
      // personaggi
      for (const d of C.DISTRICTS) {
        if (!d.npc || !C.lit(sv, d)) continue;
        const nx = d.x * T + 44, flip = this.p.x < nx;
        G.draw(c, d.npc, nx, 224 - (d.npc === 'lio' ? 16 : 16), flip);
        if (SM.DATA.npcHasNews(sv, d.id)) G.npcBubble(c, nx, 206, t);
      }
      if (this.vesperHere()) { G.draw(c, 'vesper', this.vesperX, 208, this.p.x < this.vesperX); c.fillStyle = '#e85d9a'; c.fillRect(this.vesperX + 5, 190 + Math.sin(t * 5) * 2, 3, 8); c.fillRect(this.vesperX + 5, 200 + Math.sin(t * 5) * 2, 3, 2); }
      // Tock
      const p = this.p, name = !p.ground ? 'tock_jump' : Math.abs(p.vx) > 10 ? (Math.floor(t * 10) % 2 ? 'tock_run1' : 'tock_run2') : 'tock_idle';
      G.draw(c, name, p.x - 2, p.y - 2, p.face < 0);
      for (const q of this.parts) { c.fillStyle = `rgba(255,240,220,${q.life / 6})`; c.fillRect(q.x, q.y, 2, 2); }
      // indicazione dell'edificio vicino
      const near = this.nearDistrict();
      if (near) {
        const label = near === 'vesper' ? 'Vesper' : near.name, x = near === 'vesper' ? this.vesperX + 8 : near.x * T + 24;
        const ok = near === 'vesper' || C.lit(sv, near) || near.id === 'cuore';
        G.text(c, (SM.Input.touch ? '' : '[E] ') + label + (ok ? '' : ' (spento)'), x, 150 + Math.sin(t * 4), ok ? '#ffe9b0' : '#b8ad98', 8, 'center');
      }
      c.restore();
    }
    drawDistrict(c, d, lit, np, t) {
      const x = d.x * T - 8, base = 224;
      const tall = { ponte: 60, timone: 92, carto: 84, officina: 78, mercato: 70, osserv: 104, serra: 76, archivio: 90, cuore: 110 }[d.id];
      const wdt = d.id === 'cuore' ? 72 : 64;
      if (d.id === 'ponte') {
        c.fillStyle = '#3b2418'; c.fillRect(x - 10, base - 36, 90, 6); c.fillRect(x + 4, base - 30, 4, 30); c.fillRect(x + 64, base - 30, 4, 30);
        c.fillStyle = '#d9a441'; c.fillRect(x - 10, base - 38, 90, 2);
        G.glider(c, x + 36, base - 50, -0.08, t, false);
        c.fillStyle = d.col; c.fillRect(x + 76, base - 70, 2, 34); c.fillRect(x + 78, base - 70 + Math.sin(t * 3) * 2, 14, 8);
        return;
      }
      const top = base - tall;
      c.fillStyle = lit ? '#6b4a3a' : '#3a2c36'; c.fillRect(x, top, wdt, tall);
      c.fillStyle = lit ? d.col : '#2a1f2c'; c.fillRect(x - 4, top - 6, wdt + 8, 8);
      if (d.id === 'osserv') { c.fillStyle = lit ? '#9aa0b0' : '#4a4a5c'; c.beginPath(); c.arc(x + wdt / 2, top - 6, 22, Math.PI, 0); c.fill(); c.fillStyle = '#2a1622'; c.fillRect(x + wdt / 2 + 4, top - 30, 18, 6); }
      else if (d.id === 'serra') { c.fillStyle = lit ? 'rgba(150,240,200,.55)' : 'rgba(80,90,100,.5)'; c.beginPath(); c.moveTo(x - 4, top - 6); c.lineTo(x + wdt / 2, top - 34); c.lineTo(x + wdt + 4, top - 6); c.fill(); }
      else if (d.id === 'cuore') {
        c.fillStyle = 'rgba(200,230,255,.25)'; c.beginPath(); c.arc(x + wdt / 2, top + 10, 34, Math.PI, 0); c.fill();
        // il cuore: sei spicchi, accesi uno per frammento
        const hx = x + wdt / 2, hy = top + 4;
        for (let i = 0; i < 6; i++) { c.fillStyle = this.sv.pieces[i] ? `rgba(255,${150 + Math.sin(t * 3 + i) * 40 | 0},70,1)` : '#3a2c36'; c.beginPath(); c.moveTo(hx, hy); c.arc(hx, hy, 18, -Math.PI / 2 + i * Math.PI / 3, -Math.PI / 2 + (i + 1) * Math.PI / 3); c.fill(); }
        c.strokeStyle = '#d9a441'; c.lineWidth = 2; c.beginPath(); c.arc(hx, hy, 18, 0, 7); c.stroke();
        if (np) { c.fillStyle = `rgba(255,180,90,${0.08 * np})`; c.beginPath(); c.arc(hx, hy, 40 + Math.sin(t * 2) * 4, 0, 7); c.fill(); }
      } else { c.fillStyle = '#2a1622'; c.fillRect(x + wdt - 14, top - 22, 8, 16); if (lit) for (let i = 0; i < 3; i++) { const k = (t * 0.6 + i / 3) % 1; c.fillStyle = `rgba(230,230,240,${0.4 * (1 - k)})`; c.beginPath(); c.arc(x + wdt - 10 + Math.sin(k * 6) * 3, top - 24 - k * 26, 3 + k * 5, 0, 7); c.fill(); } }
      // finestre
      for (let yy = top + 10; yy < base - 30; yy += 18) for (let xx = x + 8; xx < x + wdt - 10; xx += 16) {
        const on = lit && (Math.sin(xx * 7 + yy * 3) > -0.6);
        c.fillStyle = on ? '#ffd76a' : '#241a26'; c.fillRect(xx, yy, 8, 10); c.fillStyle = '#2a1622'; c.fillRect(xx + 3, yy, 1, 10);
      }
      // porta
      c.fillStyle = lit ? '#3b2418' : '#1e151e'; c.fillRect(x + wdt / 2 - 8, base - 24, 16, 24); c.fillStyle = '#d9a441'; c.fillRect(x + wdt / 2 + 4, base - 13, 2, 2);
      // insegna
      c.fillStyle = '#2a1622'; c.fillRect(x + 2, base - 34, wdt - 4, 9);
      G.text(c, d.name.toUpperCase(), x + wdt / 2, base - 33, lit ? '#ffe9b0' : '#6a6f80', 6, 'center');
    }
    exit() { SM.UI.cityHud(false); }
  };
})();

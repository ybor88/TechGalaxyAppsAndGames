// Solenmar — isole: lettura dei livelli, fisica di Tock, meccanismi, nemici, boss ambientali e mappa viva.
// © Roberto Di Flumeri
'use strict';
(() => {
  const SM = window.SM, T = SM.T;
  const I = (SM.Island = {});

  // ---------- livello: dai caratteri agli oggetti ----------
  // # roccia   - passerella   ~ punte   w muro di fondo   h edera
  // @ approdo dell'aliante   C lanterna-checkpoint   M pietra di rilievo   ? cartello
  // * ingranaggio  q molla  j pagina  R mappa rara  e seme  T attrezzo  H frammento del cuore  + cuore
  // c nuvoletta  r drone  s ombra   o anello del rampino   x cassa   l lampada
  // 1 2 3 leve (canali 1-3)   4 5 6 piastre   7 8 9 valvole (serve la chiave)
  // D F G porte dei canali 1-3   V sfiato sempre attivo   U Y K sfiati dei canali 1-3
  // B boss   b leva del boss   Q congegno del boss   X cancello dell'arena
  const STATIC = { '#': 1, '-': 1, '~': 1, w: 1, h: 1 };
  const PICK = { '*': 'cog', q: 'spring', j: 'page', R: 'raremap', e: 'seed', T: 'tool', H: 'heart', '+': 'hp' };
  I.parse = def => {
    const rows = def.rows, h = rows.length, w = Math.max(...rows.map(r => r.length));
    const L = { def, id: def.id, w, h, g: [], doors: [], gates: [], vents: [], rings: [], crates: [], levers: [], plates: [], valves: [], picks: [], enemies: [], checkpoints: [], surveys: [], signs: [], lamps: [], btrig: [], bdev: [], boss: null, start: null, sw: [false, false, false, false], on: [false, true, false, false], tools: {} };
    let signN = 0;
    for (let y = 0; y < h; y++) {
      const out = [];
      for (let x = 0; x < w; x++) {
        const ch = rows[y][x] || ' ';
        out.push(STATIC[ch] ? ch : ' ');
        const px = x * T, py = y * T;
        if (ch === '@') L.start = { x: px + 4, y: py + 2, tx: x, ty: y };
        else if (ch === 'C') L.checkpoints.push({ x: px, y: py, tx: x, ty: y, lit: false });
        else if (ch === 'M') L.surveys.push({ x: px, y: py, idx: L.surveys.length });
        else if (ch === '?') L.signs.push({ x: px, y: py, text: (def.signs || [])[signN++] || '' });
        else if (PICK[ch]) L.picks.push({ x: px, y: py, kind: PICK[ch], key: def.id + ':' + x + ',' + y });
        else if (ch === 'c' || ch === 'r' || ch === 's') L.enemies.push({ kind: ch, x: px + 1, y: py + (ch === 'c' ? 6 : 2), x0: px, y0: py });
        else if (ch === 'o') L.rings.push({ x: px + 8, y: py + 8 });
        else if (ch === 'x') L.crates.push({ x: px, y: py, x0: px, y0: py, w: 16, h: 16, vy: 0 });
        else if (ch === 'l') L.lamps.push({ x: px + 8, y: py + 8 });
        else if ('123'.includes(ch)) L.levers.push({ x: px, y: py, ch: +ch, on: false });
        else if ('456'.includes(ch)) L.plates.push({ x: px, y: py, ch: +ch - 3, on: false });
        else if ('789'.includes(ch)) L.valves.push({ x: px, y: py, ch: +ch - 6, on: false });
        else if ('DFG'.includes(ch)) L.doors.push({ tx: x, ty: y, ch: 'DFG'.indexOf(ch) + 1 });
        else if ('VUYK'.includes(ch)) L.vents.push({ tx: x, ty: y, ch: 'VUYK'.indexOf(ch) });
        else if (ch === 'B') L.boss = { x: px, y: py };
        else if (ch === 'b') L.btrig.push({ x: px, y: py, cd: 0 });
        else if (ch === 'Q') L.bdev.push({ x: px, y: py, fx: 0 });
        else if (ch === 'X') L.gates.push({ tx: x, ty: y });
      }
      L.g.push(out);
    }
    L.tile = (x, y) => (x < 0 || x >= w ? '#' : y < 0 || y >= h ? ' ' : L.g[y][x]);
    L.solidStatic = (x, y) => L.tile(x, y) === '#';
    L.doorMap = {}; for (const d of L.doors) L.doorMap[d.tx + ',' + d.ty] = d;
    L.gateMap = {}; for (const g of L.gates) L.gateMap[g.tx + ',' + g.ty] = g;
    L.gatesUp = false;
    // altezza degli sfiati: salgono finché non incontrano la roccia (massimo 9 blocchi)
    for (const v of L.vents) { let t = v.ty - 1; while (t > v.ty - 9 && !L.solidStatic(v.tx, t)) t--; v.top = t + 1; }
    // celle della mappa (8x8 blocchi): contano quelle in cui si può stare in piedi
    L.CELL = 8; L.cw = Math.ceil(w / 8); L.ch = Math.ceil(h / 8); L.explorable = {};
    for (let y = 0; y < h - 1; y++) for (let x = 0; x < w; x++) {
      const a = L.g[y][x], b = L.g[y + 1][x];
      if (a === ' ' || a === 'w' || a === 'h') if (b === '#' || b === '-') L.explorable[((x / 8) | 0) + ',' + ((y / 8) | 0)] = 1;
    }
    L.nExplorable = Object.keys(L.explorable).length;
    return L;
  };

  // ---------- fisica di Tock (pura: usata anche dagli strumenti di verifica dei livelli) ----------
  I.P = { GRAV: 900, JUMP: 330, CUT: 120, RUN: 112, ACC: 1100, FRIC: 1300, AIR: 700, MAXFALL: 320, GLIDE_FALL: 55, GLIDE_RUN: 128, COYOTE: 0.1, BUFFER: 0.12, VENT: 210, ZIP: 420, RANGE: 116 };
  I.solid = (L, tx, ty) => {
    if (L.tile(tx, ty) === '#') return true;
    const k = tx + ',' + ty, d = L.doorMap[k];
    if (d && !L.on[d.ch]) return true;
    return !!(L.gatesUp && L.gateMap[k]);
  };
  I.newPlayer = (x, y) => ({ x, y, w: 8, h: 14, vx: 0, vy: 0, ground: false, coyote: 0, buffer: 0, jumping: false, glide: false, face: 1, state: 'normal', zip: null, dropT: 0, onOneway: false, pushing: false });
  const ventActive = (L, v) => (v.ch === 0 ? true : L.on[v.ch]);
  /** Muove un corpo in orizzontale: blocchi solidi e casse (che vengono spinte). */
  function moveX(b, L, dx, isPlayer) {
    if (!dx) return;
    b.x += dx;
    const y0 = Math.floor(b.y / T), y1 = Math.floor((b.y + b.h - 0.01) / T);
    if (dx > 0) { const tx = Math.floor((b.x + b.w - 0.01) / T); for (let y = y0; y <= y1; y++) if (I.solid(L, tx, y)) { b.x = tx * T - b.w; b.vx = 0; break; } }
    else { const tx = Math.floor(b.x / T); for (let y = y0; y <= y1; y++) if (I.solid(L, tx, y)) { b.x = (tx + 1) * T; b.vx = 0; break; } }
    for (const c of L.crates) {
      if (c === b || !SM.overlap(b, c)) continue;
      if (isPlayer) { b.pushing = true; const before = c.x; moveX(c, L, dx > 0 ? b.x + b.w - c.x : b.x - (c.x + c.w), false); if (c.x === before && SM.overlap(b, c)) b.x = dx > 0 ? c.x - b.w : c.x + c.w; }
      else b.x = dx > 0 ? c.x - b.w : c.x + c.w;
    }
  }
  /** Muove un corpo in verticale: le passerelle "-" reggono solo chi scende da sopra. */
  function moveY(b, L, dy) {
    const prevBottom = b.y + b.h;
    b.ground = false; b.onOneway = false;
    b.y += dy;
    const x0 = Math.floor(b.x / T), x1 = Math.floor((b.x + b.w - 0.01) / T);
    if (dy > 0) {
      const ty = Math.floor((b.y + b.h - 0.01) / T);
      for (let x = x0; x <= x1; x++) {
        const one = L.tile(x, ty) === '-' && prevBottom <= ty * T + 0.5 && !(b.dropT > 0);
        if (I.solid(L, x, ty) || one) { b.y = ty * T - b.h; b.vy = 0; b.ground = true; b.onOneway = one && !I.solid(L, x, ty); break; }
      }
    } else if (dy < 0) {
      const ty = Math.floor(b.y / T);
      for (let x = x0; x <= x1; x++) if (I.solid(L, x, ty)) { b.y = (ty + 1) * T; b.vy = 0; break; }
    }
    for (const c of L.crates) {
      if (c === b || !SM.overlap(b, c)) continue;
      if (dy > 0 && prevBottom <= c.y + 0.5) { b.y = c.y - b.h; b.vy = 0; b.ground = true; }
      else if (dy < 0) { b.y = c.y + c.h; b.vy = 0; }
    }
  }
  I.moveX = moveX; I.moveY = moveY;
  /** Cerca l'anello del rampino migliore: vicino, sopra la testa, in vista. */
  I.findRing = (p, L) => {
    let best = null, bd = 1e9;
    const cx = p.x + p.w / 2, cy = p.y;
    for (const r of L.rings) {
      const dx = r.x - cx, dy = r.y - cy, d = Math.hypot(dx, dy);
      if (d > I.P.RANGE || r.y > p.y + 6 || d < 6) continue;
      let clear = true;
      for (let k = 1; k < 10; k++) { const sx = cx + dx * k / 10, sy = cy + dy * k / 10; if (I.solid(L, Math.floor(sx / T), Math.floor(sy / T))) { clear = false; break; } }
      if (!clear) continue;
      const score = d - (Math.sign(dx) === p.face ? 30 : 0);
      if (score < bd) { bd = score; best = r; }
    }
    return best;
  };
  /** Un passo di 1/60 s. inp: { left, right, down, jump, jumpPressed, grapple }. */
  I.stepPlayer = (p, L, inp) => {
    const P = I.P, dt = 1 / 60, ev = [];
    if (inp.grapple && L.tools.grapple && p.state !== 'zip') {
      const r = I.findRing(p, L);
      if (r && r !== p.zipFrom) { p.state = 'zip'; p.zip = r; ev.push('grapple'); }
    }
    if (p.state === 'zip') {
      const tx = p.zip.x - p.w / 2, ty = p.zip.y + 4, dx = tx - p.x, dy = ty - p.y, d = Math.hypot(dx, dy);
      if (d <= P.ZIP * dt) { p.x = tx; p.y = ty; p.state = 'hang'; p.vx = p.vy = 0; p.zipFrom = p.zip; }
      else { p.x += dx / d * P.ZIP * dt; p.y += dy / d * P.ZIP * dt; }
      return ev;
    }
    if (p.state === 'hang') {
      const dir = (inp.right ? 1 : 0) - (inp.left ? 1 : 0); if (dir) p.face = dir;
      if (inp.jumpPressed) { p.state = 'normal'; p.vy = -P.JUMP; p.vx = dir * P.RUN * 1.2; p.jumping = true; ev.push('jump'); }
      else if (inp.down) { p.state = 'normal'; p.vy = 40; }
      else return ev;
    }
    if (p.ground) p.zipFrom = null;
    const dir = (inp.right ? 1 : 0) - (inp.left ? 1 : 0);
    if (dir) p.face = dir;
    const target = dir * (p.glide ? P.GLIDE_RUN : P.RUN) * (p.pushing ? 0.45 : 1);
    const acc = p.ground ? (dir ? P.ACC : P.FRIC) : P.AIR;
    p.vx = SM.approach(p.vx, target, acc * dt);
    p.pushing = false;
    if (inp.jumpPressed) p.buffer = P.BUFFER;
    if (p.buffer > 0 && (p.ground || p.coyote > 0)) {
      p.buffer = 0;
      if (inp.down && p.onOneway) { p.dropT = 0.18; p.ground = false; }
      else { p.vy = -P.JUMP; p.ground = false; p.coyote = 0; p.jumping = true; ev.push('jump'); }
    }
    if (p.jumping && !inp.jump && p.vy < -P.CUT) p.vy = -P.CUT;
    if (p.vy >= 0) p.jumping = false;
    p.vy += P.GRAV * dt;
    // sfiati di vapore: spingono verso l'alto
    const cx = p.x + p.w / 2;
    for (const v of L.vents) {
      if (!ventActive(L, v)) continue;
      if (cx > v.tx * T - 2 && cx < v.tx * T + T + 2 && p.y + p.h > v.top * T && p.y < v.ty * T + T) { p.vy = SM.approach(p.vy, -P.VENT, 2600 * dt); p.jumping = false; }
    }
    p.glide = !p.ground && inp.jump && p.vy > 0 && !p.jumping;
    if (p.glide && p.vy > P.GLIDE_FALL) p.vy = SM.approach(p.vy, P.GLIDE_FALL, 1800 * dt);
    if (p.vy > P.MAXFALL) p.vy = P.MAXFALL;
    p.buffer -= dt; p.coyote -= dt; p.dropT -= dt;
    const wasGround = p.ground;
    moveX(p, L, p.vx * dt, true);
    moveY(p, L, p.vy * dt);
    if (!p.ground && wasGround && p.vy >= 0) p.coyote = P.COYOTE;
    if (p.ground && !wasGround) ev.push('land');
    // punte e vuoto
    const x0 = Math.floor((p.x + 1) / T), x1 = Math.floor((p.x + p.w - 1) / T), y0 = Math.floor((p.y + 2) / T), y1 = Math.floor((p.y + p.h - 1) / T);
    for (let y = y0; y <= y1; y++) for (let x = x0; x <= x1; x++) if (L.tile(x, y) === '~' && p.y + p.h > y * T + 9) ev.push('spike');
    if (p.y > L.h * T + 24) ev.push('fall');
    return ev;
  };

  // ---------- boss ambientali: si battono con i congegni dell'isola, non con la forza ----------
  I.BOSS = {
    spider: { name: 'Il Ragno di Bronzo', hp: 3, move: 'ceiling', speed: 46, w: 36, h: 26, shot: 'web' },
    swarm: { name: 'Lo Sciame di Fuliggine', hp: 3, move: 'float', speed: 52, w: 40, h: 30, shot: 'mote' },
    guardian: { name: 'Il Guardiano a Molla', hp: 3, move: 'walk', speed: 40, w: 30, h: 36, shot: 'wave' },
    plant: { name: 'La Pianta di Ferro', hp: 4, move: 'hop', speed: 0, w: 34, h: 34, shot: 'seed' },
    hammer: { name: 'Il Maglio dell\'Ordine', hp: 4, move: 'walk', speed: 50, w: 40, h: 40, shot: 'wave' },
    engine: { name: 'Il Motore della Tempesta', hp: 5, move: 'float', speed: 60, w: 48, h: 34, shot: 'bolt' },
  };

  // ---------- modalità di gioco: isola ----------
  I.Mode = class {
    constructor(opts) {
      // opts: { def, save, onExit(reason), onPiece() }
      this.o = opts; this.sv = opts.save; this.def = opts.def;
      const L = (this.L = I.parse(opts.def));
      L.tools = this.sv.tools;
      this.t = 0; this.parts = []; this.shots = []; this.fx = [];
      const m = (this.map = this.sv.maps[L.id] = this.sv.maps[L.id] || { cells: {}, survey: {}, done: false });
      L.surveys.forEach(s => { s.done = !!m.survey[s.idx]; });
      L.picks = L.picks.filter(k => !this.sv.taken[k.key] && !(k.kind === 'tool' && this.sv.tools[this.def.tool]) && !(k.kind === 'heart' && this.sv.pieces[this.def.piece]));
      this.bossDone = !!this.sv.bosses[L.id];
      for (const k of L.picks) if (k.kind === 'heart' && L.boss && !this.bossDone) k.hidden = true;
      // L'Ordine è più gentile con chi lo ha aiutato: i suoi droni restano spenti.
      const helps = ['c1', 'c2', 'c3'].filter(c => this.sv.choices[c] === 'help').length;
      L.enemies = L.enemies.filter(e => !(e.kind === 'r' && this.def.order && helps >= 2));
      for (const e of L.enemies) Object.assign(e, { w: e.kind === 's' ? 12 : 14, h: e.kind === 'c' ? 10 : 10, vx: e.kind === 'c' ? -30 : e.kind === 'r' ? 36 : 0, vy: 0, alive: true, t: Math.random() * 3, light: 0 });
      this.p = I.newPlayer(L.start.x, L.start.y);
      this.respawn = { x: L.start.x, y: L.start.y };
      this.safe = { x: L.start.x, y: L.start.y };
      this.hearts = this.sv.hearts; this.inv = 0; this.dead = 0;
      this.camX = 0; this.camY = 0; this.snapCam();
      this.bg = SM.G.background(this.def.theme, SM.W, SM.H, this.def.seed || 5, !!this.def.storm);
      this.cl = SM.G.cloudLayer(SM.W, SM.H, SM.G.THEMES[this.def.theme].cloud, 31, 0.3);
      this.tiles = SM.G.tileCanvas(L, this.def.theme);
      this.boss = null; this.fight = false;
      if (L.boss && !this.bossDone) {
        const B = I.BOSS[this.def.boss];
        this.boss = { k: this.def.boss, B, x: L.boss.x, y: L.boss.y, hp: B.hp, st: 'wait', t: 0, target: -1, last: -1, flash: 0, vx: 0, shotT: 2, home: { x: L.boss.x, y: L.boss.y } };
        const gx = L.gates.map(g => g.tx * T); this.arena = gx.length ? [Math.min(...gx), Math.max(...gx) + T] : [L.boss.x - 160, L.boss.x + 160];
      }
      this.dark = !!this.def.dark;
      this.darkCv = document.createElement('canvas'); this.darkCv.width = SM.W; this.darkCv.height = SM.H;
      this.surveying = 0; this.msgCd = 0;
      SM.Audio.music(this.def.music || 'island');
      this.visit();
      SM.UI.islandHud(true, this);
    }
    get lightR() { return this.sv.tools.lantern ? 92 + 22 * (this.sv.lanternLv || 0) : 36; }
    snapCam() { const p = this.p; this.camX = SM.clamp(p.x - SM.W / 2, 0, this.L.w * T - SM.W); this.camY = SM.clamp(p.y - SM.H / 2, 0, this.L.h * T - SM.H); }
    // ---- mappa viva ----
    visit() {
      const L = this.L, k = (((this.p.x + 4) / T / 8) | 0) + ',' + (((this.p.y + 7) / T / 8) | 0);
      if (L.explorable[k] && !this.map.cells[k]) { this.map.cells[k] = 1; this.checkMap(); }
    }
    mapPct() { const L = this.L; let n = 0; for (const k in L.explorable) if (this.map.cells[k]) n++; return L.nExplorable ? n / L.nExplorable : 1; }
    checkMap() {
      if (this.map.done) return;
      const allSurvey = this.L.surveys.every(s => s.done);
      if (allSurvey && this.mapPct() >= 0.75) {
        this.map.done = true; this.sv.write && 0; SM.Save.write();
        SM.Audio.sfx('big'); SM.UI.toast('Mappa completata! La rotta per ' + this.def.name + ' ora è reale: la balena può raggiungerla.', 'gold', 4.5);
      }
    }
    // ---- danni e ripartenze ----
    hurt(kx) {
      if (this.inv > 0 || this.dead > 0) return;
      this.hearts--; this.inv = 1.3; SM.Audio.sfx('hurt');
      const p = this.p; p.state = 'normal'; p.vx = (kx || -p.face) * 130; p.vy = -200;
      if (this.hearts <= 0) { this.dead = 1.2; SM.UI.toast('Tock si rialza alla lanterna più vicina…', 'warn'); }
    }
    revive() { const p = this.p; p.x = this.respawn.x; p.y = this.respawn.y; p.vx = p.vy = 0; p.state = 'normal'; this.hearts = this.sv.hearts; this.inv = 1; this.snapCam(); if (this.boss && this.fight) this.endFight(false); }
    toSafe() { const p = this.p; p.x = this.safe.x; p.y = this.safe.y; p.vx = p.vy = 0; p.state = 'normal'; }
    endFight(won) {
      this.fight = false; this.L.gatesUp = false;
      if (!won) { const b = this.boss; b.x = b.home.x; b.y = b.home.y; b.hp = b.B.hp; b.st = 'wait'; b.target = -1; this.shots = []; SM.Audio.music(this.def.music || 'island'); }
    }
    // ---- aggiornamento ----
    update() {
      const dt = SM.DT, L = this.L, p = this.p, In = SM.Input;
      this.t += dt; if (this.msgCd > 0) this.msgCd -= dt;
      if (this.dead > 0) { this.dead -= dt; if (this.dead <= 0) this.revive(); this.updateFx(); return; }
      if (this.surveying > 0) { this.surveying -= dt; if (Math.random() < 0.3) SM.Audio.sfx('write'); if (this.surveying <= 0) this.finishSurvey(); this.updateFx(); return; }
      if (this.inv > 0) this.inv -= dt;
      // canali: leve e valvole a interruttore, piastre finché qualcosa le preme
      for (const pl of L.plates) { const box = { x: pl.x + 2, y: pl.y + 8, w: 12, h: 8 }; const on = SM.overlap(box, p) || L.crates.some(c => SM.overlap(box, c)); if (on && !pl.on) SM.Audio.sfx('lever'); pl.on = on; }
      for (let ch = 1; ch <= 3; ch++) {
        const was = L.on[ch];
        L.on[ch] = L.levers.some(l => l.ch === ch && l.on) || L.valves.some(v => v.ch === ch && v.on) || L.plates.some(q => q.ch === ch && q.on);
        if (was !== L.on[ch] && L.doors.some(d => d.ch === ch)) SM.Audio.sfx('door');
      }
      // azione: prima gli oggetti vicini, poi il rampino
      let act = In.consume('act'), grapple = false;
      if (act) { if (!this.interact()) grapple = true; act = false; }
      const ev = I.stepPlayer(p, L, { left: In.down('left'), right: In.down('right'), down: In.down('down'), jump: In.down('jump') || In.down('up') && p.state === 'hang', jumpPressed: In.consume('jump'), grapple });
      for (const e of ev) {
        if (e === 'jump') SM.Audio.sfx('jump');
        else if (e === 'land') { SM.Audio.sfx('land'); this.dust(p.x + 4, p.y + p.h); }
        else if (e === 'grapple') SM.Audio.sfx('grapple');
        else if (e === 'spike' || e === 'fall') { this.hurt(); if (this.dead <= 0) this.toSafe(); break; }
      }
      if (grapple && !ev.includes('grapple') && this.msgCd <= 0) {
        if (!this.sv.tools.grapple && L.rings.some(r => Math.hypot(r.x - p.x, r.y - p.y) < 130)) { SM.UI.toast('Serve un rampino per agganciare quell\'anello.'); this.msgCd = 2; }
      }
      if (p.ground && p.state === 'normal') {
        const fx = Math.floor((p.x + 4) / T), fy = Math.floor((p.y + p.h + 2) / T);
        const t1 = L.tile(fx - 1, fy - 1), t2 = L.tile(fx + 1, fy - 1);
        if (!L.doorMap[fx + ',' + fy] && t1 !== '~' && t2 !== '~' && L.tile(fx, fy) !== ' ') this.safe = { x: p.x, y: p.y };
      }
      // casse
      for (const c of L.crates) { c.vy = Math.min(c.vy + I.P.GRAV * dt, I.P.MAXFALL); moveY(c, L, c.vy * dt); if (c.y > L.h * T + 40) { c.x = c.x0; c.y = c.y0; c.vy = 0; SM.UI.toast('La cassa è tornata al suo posto.'); } }
      // raccolta e punti di controllo
      for (const k of L.picks) if (!k.got && !k.hidden && SM.overlap(p, { x: k.x + 2, y: k.y + 2, w: 12, h: 12 })) this.pick(k);
      L.picks = L.picks.filter(k => !k.got);
      for (const cp of L.checkpoints) if (!cp.lit && Math.abs(p.x - cp.x - 4) < 12 && Math.abs(p.y - cp.y) < 20) {
        L.checkpoints.forEach(o => { o.lit = false; }); cp.lit = true; this.respawn = { x: cp.x + 4, y: cp.y + 2 }; this.hearts = this.sv.hearts; SM.Audio.sfx('checkpoint'); SM.UI.toast('Lanterna accesa: cuori ricaricati.');
      }
      this.updateEnemies(); this.updateShots(); this.updateBoss(); this.updateFx();
      this.visit();
      // telecamera
      const tx = SM.clamp(p.x + p.face * 30 - SM.W / 2, 0, Math.max(0, L.w * T - SM.W)), ty = SM.clamp(p.y - SM.H * (this.fight ? 0.74 : 0.55), 0, Math.max(0, L.h * T - SM.H));
      this.camX = SM.lerp(this.camX, tx, 0.1); this.camY = SM.lerp(this.camY, ty, 0.12);
      SM.UI.islandHud(true, this);
    }
    near(o, r = 14) { const p = this.p; return Math.abs(p.x + 4 - (o.x + 8)) < r && Math.abs(p.y + 7 - (o.y + 8)) < 18; }
    /** Leve, valvole, cartelli, pietre di rilievo, approdo e leve del boss. Ritorna true se ha fatto qualcosa. */
    interact() {
      const L = this.L, sv = this.sv;
      for (const l of L.levers) if (this.near(l)) { l.on = !l.on; SM.Audio.sfx('lever'); return true; }
      for (const v of L.valves) if (this.near(v)) {
        if (!sv.tools.key) { SM.UI.toast('La valvola è bloccata: serve la chiave del vapore.'); SM.Audio.sfx('back'); return true; }
        v.on = !v.on; SM.Audio.sfx('steam'); return true;
      }
      for (const b of L.btrig) if (this.near(b)) { this.trigger(L.btrig.indexOf(b)); return true; }
      for (const s of L.signs) if (this.near(s)) { SM.UI.say([{ who: 'sign', text: s.text }]); return true; }
      for (const s of L.surveys) if (this.near(s)) {
        if (s.done) { SM.UI.toast('Qui il rilievo è già fatto.'); return true; }
        this.surveying = 1.1; this.surveyStone = s; SM.UI.toast('Tock prende le misure…'); return true;
      }
      if (this.near({ x: L.start.x - 4, y: L.start.y - 2 }, 20)) { this.o.onPad(); return true; }
      return false;
    }
    finishSurvey() {
      const s = this.surveyStone, L = this.L; s.done = true; this.map.survey[s.idx] = true;
      const cx = (s.x / T / 8) | 0, cy = (s.y / T / 8) | 0;
      for (let y = cy - 2; y <= cy + 2; y++) for (let x = cx - 3; x <= cx + 3; x++) { const k = x + ',' + y; if (L.explorable[k]) this.map.cells[k] = 1; }
      const n = L.surveys.filter(q => q.done).length;
      SM.Audio.sfx('item'); SM.UI.toast(`Rilievo ${n}/${L.surveys.length}: la mappa si allarga.`);
      SM.Save.write(); this.checkMap();
    }
    pick(k) {
      const sv = this.sv; k.got = true; if (k.kind !== 'hp') sv.taken[k.key] = 1;
      this.burst(k.x + 8, k.y + 8, '#ffe9b0', 10);
      switch (k.kind) {
        case 'cog': sv.cogs += 5; SM.Audio.sfx('cog'); break;
        case 'spring': sv.springs++; SM.Audio.sfx('item'); SM.UI.toast('Molla d\'acciaio! Serve a Brunella per migliorare l\'aliante.'); break;
        case 'seed': sv.seeds++; SM.Audio.sfx('item'); SM.UI.toast('Un seme di nuvola: Lio ne andrà matto.'); break;
        case 'hp': this.hearts = Math.min(this.sv.hearts, this.hearts + 1); SM.Audio.sfx('item'); break;
        case 'page': { const pg = SM.DATA.pageFor(k.key); if (!sv.journal.includes(pg.id)) sv.journal.push(pg.id); SM.Audio.sfx('item'); SM.UI.say([{ who: 'page', text: '«' + pg.title + '» — ' + pg.text }]); break; }
        case 'raremap': { const id = this.def.id; if (!sv.rare.includes(id)) sv.rare.push(id); SM.Audio.sfx('big'); SM.UI.toast('Mappa rara! Zaffo al mercato saprà decifrarla.', 'gold', 3.5); break; }
        case 'tool': {
          const tl = this.def.tool; sv.tools[tl] = true; SM.Audio.sfx('big');
          SM.UI.say(SM.DATA.toolText[tl]); break;
        }
        case 'heart': {
          sv.pieces[this.def.piece] = true; SM.Audio.sfx('big');
          SM.Save.write(); this.o.onPiece(); break;
        }
      }
      SM.Save.write();
    }
    // ---- nemici ----
    updateEnemies() {
      const L = this.L, p = this.p, dt = SM.DT;
      for (const e of L.enemies) {
        if (!e.alive) continue;
        e.t += dt;
        if (e.kind === 'c') {
          e.vy = Math.min(e.vy + 900 * dt, 300);
          const nx = e.x + e.vx * dt, ahead = e.vx > 0 ? nx + e.w : nx, footY = Math.floor((e.y + e.h + 2) / T);
          const wall = I.solid(L, Math.floor(ahead / T), Math.floor((e.y + 4) / T)), gap = L.tile(Math.floor(ahead / T), footY) === ' ' && !I.solid(L, Math.floor(ahead / T), footY);
          if (wall || (gap && e.onGround)) e.vx = -e.vx; else e.x = nx;
          const before = e.y; moveY(e, L, e.vy * dt); e.onGround = e.ground; if (e.y === before && !e.ground) e.onGround = false;
        } else if (e.kind === 'r') {
          e.x += e.vx * dt; if (Math.abs(e.x - e.x0) > 56) { e.vx = -e.vx; e.x = e.x0 + Math.sign(e.x - e.x0) * 56; }
          e.y = e.y0 + 2 + Math.sin(e.t * 2.5) * 6;
          if (e.stun > 0) { e.stun -= dt; e.y += 10; continue; }
          e.shot = (e.shot || 2) - dt;
          const dx = p.x - e.x, dy = p.y - e.y, d = Math.hypot(dx, dy);
          if (e.shot <= 0 && d < 150) { e.shot = 2.4; this.shots.push({ x: e.x + 7, y: e.y + 8, vx: dx / d * 85, vy: dy / d * 85, life: 3, kind: 'steam' }); SM.Audio.sfx('steam'); }
        } else if (e.kind === 's') {
          const dx = p.x - e.x, dy = p.y - e.y, d = Math.hypot(dx, dy) || 1;
          const lit = this.sv.tools.lantern && d < this.lightR * 0.8 || this.L.lamps.some(l => Math.hypot(l.x - e.x, l.y - e.y) < 60);
          if (lit) { e.light += dt; e.x -= dx / d * 50 * dt; e.y -= dy / d * 50 * dt; if (e.light > 1.4) { e.alive = false; this.burst(e.x + 6, e.y + 5, '#5b2b6e', 14); SM.Audio.sfx('whoosh'); } }
          else if (d < 170) { e.light = Math.max(0, e.light - dt); e.x += dx / d * 28 * dt; e.y += dy / d * 28 * dt; }
        }
        // contatto: dall'alto si schiaccia (non le ombre), altrimenti fa male
        if (SM.overlap(p, e)) {
          if (e.kind !== 's' && p.vy > 40 && p.y + p.h - e.y < 9) { e.alive = false; p.vy = -260; p.jumping = false; SM.Audio.sfx('stomp'); this.burst(e.x + 7, e.y + 5, '#ffffff', 12); if (Math.random() < 0.5) L.picks.push({ x: e.x, y: e.y - 4, kind: 'hp', key: 'x' }); }
          else this.hurt(Math.sign(p.x - e.x) || 1);
        }
      }
    }
    updateShots() {
      const L = this.L, p = this.p, dt = SM.DT;
      for (const s of this.shots) {
        s.x += s.vx * dt; s.y += s.vy * dt; s.life -= dt; if (s.g) s.vy += s.g * dt;
        if (s.kind === 'wave') { if (Math.abs(s.x - (p.x + 4)) < 8 && p.y + p.h > s.y - 10 && p.y < s.y + 2) { this.hurt(Math.sign(s.vx)); s.life = 0; } if (I.solid(L, Math.floor(s.x / T), Math.floor((s.y - 4) / T))) s.life = 0; continue; }
        if (s.kind === 'bolt') { if (s.life < 0.35 && !s.hit) { s.hit = true; SM.Audio.sfx('thunder'); if (Math.abs(p.x + 4 - s.x) < 14) this.hurt(); } continue; }
        if (I.solid(L, Math.floor(s.x / T), Math.floor(s.y / T))) s.life = 0;
        if (Math.abs(s.x - p.x - 4) < 7 && Math.abs(s.y - p.y - 7) < 9) { this.hurt(Math.sign(s.vx) || 1); s.life = 0; }
      }
      this.shots = this.shots.filter(s => s.life > 0);
    }
    // ---- boss ----
    updateBoss() {
      const b = this.boss; if (!b || b.st === 'dead') return;
      const L = this.L, p = this.p, dt = SM.DT, B = b.B;
      if (!this.fight) {
        if (p.x > this.arena[0] + 24 && p.x < this.arena[1] - 24 && this.dead <= 0) {
          this.fight = true; L.gatesUp = true; b.st = 'move'; b.t = 0; SM.Audio.music('boss'); SM.Audio.sfx('boss');
          SM.UI.toast(B.name + ' — ' + SM.DATA.bossHint[b.k], 'boss', 5);
        }
        return;
      }
      b.t += dt; if (b.flash > 0) b.flash -= dt;
      const devs = L.bdev, speed = B.speed * (1 + (B.hp - b.hp) * 0.22);
      const groundY = (x, top) => { let ty = Math.floor(top / T); while (ty < L.h && !I.solid(L, Math.floor(x / T), ty)) ty++; return ty * T; };
      if (b.st === 'stun') { if (b.t > 1.4) { b.st = 'move'; b.t = 0; } }
      else if (b.st === 'move') {
        if (b.target < 0) { let n; do n = Math.floor(Math.random() * devs.length); while (devs.length > 1 && n === b.last); b.target = n; }
        const tx = devs[b.target].x + 8 - B.w / 2;
        if (B.move === 'hop') { if (b.t > 1.2) { b.x = tx; b.y = groundY(tx + B.w / 2, devs[b.target].y - 40) - B.h; b.st = 'lure'; b.t = 0; this.burst(b.x + B.w / 2, b.y + B.h, '#4fa84f', 14); } }
        else {
          b.x = SM.approach(b.x, tx, speed * dt);
          if (B.move === 'walk') b.y = groundY(b.x + B.w / 2, b.home.y) - B.h;
          else if (B.move === 'float') b.y = b.home.y + Math.sin(b.t * 2) * 10;
          else b.y = b.home.y;
          if (Math.abs(b.x - tx) < 1) { b.st = 'lure'; b.t = 0; }
        }
      } else if (b.st === 'lure') {
        if (B.move === 'ceiling') b.y = SM.approach(b.y, devs[b.target].y + 22, 60 * dt);
        if (B.move === 'float') b.y = b.home.y + Math.sin(this.t * 2) * 10;
        if (b.t > 2.8 - (B.hp - b.hp) * 0.25) { b.last = b.target; b.target = -1; b.st = 'move'; b.t = 0; }
      }
      if (B.move === 'ceiling' && b.st === 'move') b.y = SM.approach(b.y, b.home.y, 50 * dt);
      // attacchi
      b.shotT -= dt;
      if (b.shotT <= 0 && b.st !== 'stun') {
        b.shotT = 2.6 - (B.hp - b.hp) * 0.3;
        const cx = b.x + B.w / 2, cy = b.y + B.h / 2, dx = p.x - cx, dy = p.y - cy, d = Math.hypot(dx, dy) || 1;
        if (B.shot === 'web' || B.shot === 'mote') { for (let i = -1; i <= 1; i++) this.shots.push({ x: cx, y: cy, vx: dx / d * 80 + i * 30, vy: dy / d * 80, life: 4, kind: B.shot }); SM.Audio.sfx('whoosh'); }
        else if (B.shot === 'wave') { const gy = groundY(cx, b.y) ; this.shots.push({ x: cx, y: gy, vx: 110, vy: 0, life: 4, kind: 'wave' }, { x: cx, y: gy, vx: -110, vy: 0, life: 4, kind: 'wave' }); SM.Audio.sfx('stomp'); this.shake = 0.25; }
        else if (B.shot === 'seed') { for (let i = 0; i < 3; i++) this.shots.push({ x: cx, y: b.y, vx: dx / d * 60 + (i - 1) * 40, vy: -220, g: 500, life: 4, kind: 'seed' }); SM.Audio.sfx('jump'); }
        else if (B.shot === 'bolt') { this.shots.push({ x: p.x + 4, y: 0, vx: 0, vy: 0, life: 1.1, kind: 'bolt' }); }
      }
      // contatto
      if (SM.overlap(p, { x: b.x + 4, y: b.y + 4, w: B.w - 8, h: B.h - 6 })) this.hurt(Math.sign(p.x - b.x - B.w / 2) || 1);
    }
    /** Il giocatore aziona la leva n del boss: il congegno n scatta. Se il boss è lì sopra, subisce il colpo. */
    trigger(n) {
      const L = this.L, t = L.btrig[n], dev = L.bdev[n];
      if (!dev) return;
      if (t.cd > this.t) { SM.UI.toast('Il congegno si sta ricaricando…'); return; }
      t.cd = this.t + 1.6; dev.fx = 1;
      const kind = this.def.boss; SM.Audio.sfx({ spider: 'bell', swarm: 'whoosh', guardian: 'steam', plant: 'steam', hammer: 'steam', engine: 'thunder' }[kind] || 'lever');
      const b = this.boss;
      if (b && this.fight && b.st !== 'dead' && b.st !== 'stun' && Math.abs(b.x + b.B.w / 2 - (dev.x + 8)) < 30) {
        b.hp--; b.flash = 0.6; b.st = 'stun'; b.t = 0; this.shake = 0.4; SM.Audio.sfx('boss'); this.burst(b.x + b.B.w / 2, b.y + b.B.h / 2, '#ffe9b0', 24);
        if (b.hp <= 0) { b.st = 'dead'; this.sv.bosses[L.id] = true; this.endFight(true); for (const k of L.picks) k.hidden = false; this.shots = []; SM.Audio.music(this.def.music || 'island'); SM.UI.toast(b.B.name + ' è sconfitto! Il frammento del cuore è libero.', 'gold', 4); SM.Save.write(); }
      }
    }
    // ---- effetti ----
    burst(x, y, col, n = 12) { for (let i = 0; i < n; i++) { const a = Math.random() * 6.283, s = 40 + Math.random() * 80; this.parts.push({ x, y, vx: Math.cos(a) * s, vy: Math.sin(a) * s - 30, life: 0.5 + Math.random() * 0.3, col }); } }
    dust(x, y) { for (let i = 0; i < 5; i++) this.parts.push({ x, y, vx: (Math.random() - 0.5) * 60, vy: -Math.random() * 30, life: 0.3, col: 'rgba(255,255,255,.6)' }); }
    updateFx() {
      for (const q of this.parts) { q.x += q.vx * SM.DT; q.y += q.vy * SM.DT; q.vy += 200 * SM.DT; q.life -= SM.DT; }
      this.parts = this.parts.filter(q => q.life > 0).slice(-300);
      for (const d of this.L.bdev) if (d.fx > 0) d.fx -= SM.DT;
    }
    // ---- disegno ----
    render(c) {
      const L = this.L, p = this.p, G = SM.G, W = SM.W, H = SM.H, t = this.t;
      let sx = 0, sy = 0; if (this.shake > 0) { this.shake -= SM.DT; sx = (Math.random() - 0.5) * 5; sy = (Math.random() - 0.5) * 5; }
      const cx = Math.round(this.camX + sx), cy = Math.round(this.camY + sy);
      c.drawImage(this.bg, 0, 0);
      const o1 = -(cx * 0.2) % W; c.drawImage(this.cl, o1, -cy * 0.05); c.drawImage(this.cl, o1 + W, -cy * 0.05);
      c.save(); c.translate(-cx, -cy);
      c.drawImage(this.tiles, 0, 0);
      const vis = (x, y, w = 16, h = 16) => x + w > cx - 20 && x < cx + W + 20 && y + h > cy - 40 && y < cy + H + 20;
      // porte e cancelli
      for (const d of L.doors) if (vis(d.tx * T, d.ty * T)) G.door(c, d.tx * T, d.ty * T, L.on[d.ch], ['', '#d9a441', '#5fd0a0', '#e85d9a'][d.ch], t);
      if (L.gatesUp) for (const g of L.gates) { c.fillStyle = '#2a1622'; c.fillRect(g.tx * T + 3, g.ty * T, 10, 16); c.fillStyle = '#c8443a'; c.fillRect(g.tx * T + 5, g.ty * T, 2, 16); c.fillRect(g.tx * T + 9, g.ty * T, 2, 16); }
      for (const v of L.vents) if (vis(v.tx * T, v.top * T, 16, (v.ty - v.top + 1) * T)) G.vent(c, v.tx * T, v.ty * T, ventActive(L, v), t, (v.ty - v.top) * T + 8);
      for (const l of L.levers) if (vis(l.x, l.y)) G.lever(c, l.x, l.y, l.on, ['', '#d9a441', '#5fd0a0', '#e85d9a'][l.ch]);
      for (const v of L.valves) if (vis(v.x, v.y)) G.valve(c, v.x, v.y, v.on, t, ['', '#d9a441', '#5fd0a0', '#e85d9a'][v.ch]);
      for (const q of L.plates) if (vis(q.x, q.y)) G.plate(c, q.x, q.y, q.on);
      for (const r of L.rings) if (vis(r.x - 8, r.y - 8)) G.ring(c, r.x - 8, r.y - 8, this.sv.tools.grapple && p.state === 'normal' && I.findRing(p, L) === r);
      for (const k of L.checkpoints) if (vis(k.x, k.y - 12)) G.checkpoint(c, k.x, k.y, k.lit, t);
      for (const s of L.surveys) if (vis(s.x, s.y - 12)) G.survey(c, s.x, s.y, s.done, t);
      for (const s of L.signs) if (vis(s.x, s.y)) { c.fillStyle = '#5e3c1c'; c.fillRect(s.x + 7, s.y + 6, 2, 10); c.fillStyle = '#c9b38a'; c.fillRect(s.x + 2, s.y + 1, 12, 7); c.fillStyle = '#5e3c1c'; c.fillRect(s.x + 4, s.y + 3, 8, 1); c.fillRect(s.x + 4, s.y + 5, 6, 1); }
      for (const l of L.lamps) if (vis(l.x - 8, l.y - 8)) { c.fillStyle = '#2a1622'; c.fillRect(l.x - 1, l.y - 8, 2, 4); G.draw(c, 'oldlamp', l.x - 4, l.y - 4); }
      if (L.start) G.pad(c, L.start.x - 4, L.start.y - 2, t);
      // congegni del boss
      for (let i = 0; i < L.bdev.length; i++) this.drawDevice(c, L.bdev[i], i);
      for (const b of L.btrig) if (vis(b.x, b.y)) G.lever(c, b.x, b.y, b.cd > this.t, '#ff9b3d');
      for (const k of L.crates) if (vis(k.x, k.y)) G.crate(c, k.x, k.y);
      for (const k of L.picks) {
        if (k.hidden || !vis(k.x, k.y)) continue;
        const bob = Math.sin(t * 3 + k.x) * 2, name = { cog: 'cog', spring: 'spring', page: 'page', raremap: 'raremap', seed: 'seed', tool: 't_' + this.def.tool, heart: 'heartpiece', hp: 'hp' }[k.kind];
        if (k.kind === 'heart' || k.kind === 'tool') { c.fillStyle = `rgba(255,215,106,${0.2 + Math.sin(t * 4) * 0.1})`; c.beginPath(); c.arc(k.x + 8, k.y + 8 + bob, 12, 0, 7); c.fill(); }
        const s = G.size(name); G.draw(c, name, k.x + 8 - s.w / 2, k.y + 8 - s.h / 2 + bob);
      }
      // nemici
      for (const e of L.enemies) {
        if (!e.alive || !vis(e.x - 4, e.y - 4)) continue;
        if (e.kind === 'c') G.draw(c, Math.floor(e.t * 5) % 2 ? 'cloudling1' : 'cloudling2', e.x - 1, e.y - 2, e.vx > 0, 1);
        else if (e.kind === 'r') G.draw(c, 'drone', e.x, e.y, false, e.stun > 0 ? 0.5 : 1);
        else G.draw(c, 'shadow', e.x, e.y, false, SM.clamp(0.9 - e.light * 0.5, 0.15, 0.9));
      }
      // boss
      if (this.boss && this.boss.st !== 'dead') this.drawBoss(c, this.boss);
      for (const s of this.shots) {
        if (s.kind === 'wave') { c.fillStyle = 'rgba(255,233,176,.85)'; c.fillRect(s.x - 4, s.y - 8, 8, 8); c.fillStyle = 'rgba(255,155,61,.7)'; c.fillRect(s.x - 2, s.y - 14, 4, 6); }
        else if (s.kind === 'bolt') { if (s.life > 0.35) { c.fillStyle = `rgba(255,255,160,${0.15 + (1.1 - s.life) * 0.3})`; c.fillRect(s.x - 14, cy, 28, H); } else { c.strokeStyle = '#fffbd0'; c.lineWidth = 3; c.beginPath(); let yy = cy, xx = s.x; c.moveTo(xx, yy); while (yy < cy + H) { yy += 20; xx = s.x + (Math.random() - 0.5) * 20; c.lineTo(xx, yy); } c.stroke(); } }
        else { c.fillStyle = { web: '#e8e0d0', mote: '#2a1622', steam: '#ffffff', seed: '#4fa84f' }[s.kind] || '#fff'; c.beginPath(); c.arc(s.x, s.y, 3, 0, 7); c.fill(); }
      }
      // Tock
      if (!(this.inv > 0 && Math.floor(t * 14) % 2) && this.dead <= 0) this.drawTock(c);
      for (const q of this.parts) { c.fillStyle = q.col; c.fillRect(q.x, q.y, 2, 2); }
      c.restore();
      if (this.dark) this.renderDark(c, cx, cy);
      if (this.surveying > 0) { c.fillStyle = 'rgba(0,0,0,.35)'; c.fillRect(0, H - 22, W, 22); G.text(c, 'Rilievo in corso' + '.'.repeat(1 + Math.floor(t * 4) % 3), W / 2, H - 16, '#ffe9b0', 8, 'center'); }
      if (this.dead > 0) { c.fillStyle = `rgba(20,8,20,${Math.min(1, 1.3 - this.dead)})`; c.fillRect(0, 0, W, H); }
    }
    drawTock(c) {
      const p = this.p, G = SM.G, t = this.t, flip = p.face < 0;
      let name = 'tock_idle';
      if (this.inv > 1) name = 'tock_hurt';
      else if (p.state !== 'normal') name = 'tock_up';
      else if (!p.ground) name = 'tock_jump';
      else if (Math.abs(p.vx) > 10) name = Math.floor(t * 10) % 2 ? 'tock_run1' : 'tock_run2';
      const x = p.x - 2, y = p.y - 2;
      if (p.state !== 'normal' && p.zip) { c.strokeStyle = '#c9b38a'; c.lineWidth = 1; c.beginPath(); c.moveTo(p.x + 4, p.y); c.lineTo(p.zip.x, p.zip.y); c.stroke(); }
      if (p.glide) { c.fillStyle = '#8a5a1f'; c.fillRect(x - 6, y - 5, 24, 2); c.fillStyle = '#e8d6b0'; c.fillRect(x - 5, y - 8, 22, 3); c.fillStyle = '#c8443a'; c.fillRect(x + 3, y - 8, 6, 2); c.strokeStyle = '#2a1622'; c.beginPath(); c.moveTo(x, y - 4); c.lineTo(x + 3, y + 8); c.moveTo(x + 12, y - 4); c.lineTo(x + 9, y + 8); c.stroke(); }
      G.draw(c, name, x, y, flip);
      if (this.sv.tools.lantern && this.dark) { c.fillStyle = '#ffd76a'; c.fillRect(p.x + (flip ? -2 : 8), p.y + 8, 3, 4); }
    }
    renderDark(c, cx, cy) {
      const d = this.darkCv, x = d.getContext('2d'), W = SM.W, H = SM.H, p = this.p;
      x.globalCompositeOperation = 'source-over'; x.clearRect(0, 0, W, H); x.fillStyle = 'rgba(8,4,14,.93)'; x.fillRect(0, 0, W, H);
      x.globalCompositeOperation = 'destination-out';
      const hole = (hx, hy, r) => { const g = x.createRadialGradient(hx, hy, r * 0.25, hx, hy, r); g.addColorStop(0, 'rgba(0,0,0,1)'); g.addColorStop(1, 'rgba(0,0,0,0)'); x.fillStyle = g; x.beginPath(); x.arc(hx, hy, r, 0, 7); x.fill(); };
      hole(p.x + 4 - cx, p.y + 7 - cy, this.lightR + Math.sin(this.t * 7) * 2);
      for (const l of this.L.lamps) hole(l.x - cx, l.y - cy, 64);
      for (const k of this.L.checkpoints) if (k.lit) hole(k.x + 8 - cx, k.y - 6 - cy, 50);
      for (const k of this.L.picks) if (k.kind === 'heart' && !k.hidden || k.kind === 'tool') hole(k.x + 8 - cx, k.y + 8 - cy, 30);
      for (const dv of this.L.bdev) if (dv.fx > 0) { x.fillStyle = 'rgba(0,0,0,1)'; x.fillRect(dv.x - 10 - cx, 0, 36, H); }
      if (this.boss && this.fight) hole(this.boss.x + this.boss.B.w / 2 - cx, this.boss.y + this.boss.B.h / 2 - cy, 46);
      c.drawImage(d, 0, 0);
    }
    drawDevice(c, d, i) {
      const k = this.def.boss, t = this.t, x = d.x, y = d.y, f = d.fx;
      if (k === 'spider') { // campana appesa: quando la leva tira la fune, scende e suona
        const dy = f > 0 ? Math.sin(f * Math.PI) * 26 : 0;
        c.strokeStyle = '#2a1622'; c.beginPath(); c.moveTo(x + 8, y - 40); c.lineTo(x + 8, y + dy); c.stroke();
        c.fillStyle = '#d9a441'; c.beginPath(); c.moveTo(x - 4, y + 18 + dy); c.lineTo(x + 20, y + 18 + dy); c.lineTo(x + 15, y + dy); c.lineTo(x + 1, y + dy); c.closePath(); c.fill(); c.fillStyle = '#8a5a1f'; c.fillRect(x - 4, y + 16 + dy, 24, 3);
        if (f > 0) { c.strokeStyle = `rgba(255,233,176,${f})`; c.beginPath(); c.arc(x + 8, y + 12 + dy, 30 * (1 - f) + 10, 0, 7); c.stroke(); }
      } else if (k === 'swarm' || k === 'engine') { // finestra di luce o parafulmine
        if (k === 'swarm') { c.fillStyle = '#3a3f4b'; c.fillRect(x - 2, y, 20, 8); c.fillStyle = f > 0 ? '#ffe9b0' : '#59606e'; c.fillRect(x, y + 2, 16, 4); if (f > 0) { c.fillStyle = `rgba(255,240,190,${f * 0.5})`; c.fillRect(x - 6, y + 8, 28, 260); } }
        else { c.fillStyle = '#9aa0b0'; c.fillRect(x + 7, y - 30, 2, 46); c.fillStyle = '#d9a441'; c.fillRect(x + 5, y - 34, 6, 6); if (f > 0) { c.strokeStyle = '#fffbd0'; c.lineWidth = 3; c.beginPath(); let yy = y - 34, xx = x + 8; c.moveTo(xx, yy); while (yy > y - 200) { yy -= 20; xx = x + 8 + (Math.random() - 0.5) * 18; c.lineTo(xx, yy); } c.stroke(); } }
      } else { // sfiato, serbatoio d'acqua o tubo: un getto verso l'alto
        const col = k === 'plant' ? '#7ac0ff' : '#ffffff';
        c.fillStyle = k === 'plant' ? '#4d77c9' : '#4a4a5c'; c.fillRect(x, y + 10, 16, 6); c.fillStyle = '#d9a441'; c.fillRect(x + 2, y + 8, 12, 2);
        if (f > 0) for (let j = 0; j < 12; j++) { const kk = (j / 12 + t * 2) % 1; c.fillStyle = col; c.globalAlpha = f * (1 - kk); c.beginPath(); c.arc(x + 8 + Math.sin(j * 5) * 6, y + 8 - kk * 90, 3 + kk * 6, 0, 7); c.fill(); }
        c.globalAlpha = 1;
      }
      if (this.boss && this.fight && this.boss.st === 'lure' && this.boss.target === i) { c.fillStyle = `rgba(255,155,61,${0.4 + Math.sin(t * 10) * 0.3})`; c.fillRect(x + 4, y + 18, 8, 3); }
    }
    drawBoss(c, b) {
      const B = b.B, x = Math.round(b.x), y = Math.round(b.y), t = this.t, w = B.w, h = B.h;
      c.save(); if (b.flash > 0 && Math.floor(t * 20) % 2) c.globalAlpha = 0.5;
      const eye = (ex, ey) => { c.fillStyle = '#ff3b3b'; c.fillRect(ex, ey, 4, 3); c.fillStyle = '#ffe9b0'; c.fillRect(ex + 1, ey, 1, 1); };
      if (b.k === 'spider') {
        c.strokeStyle = '#e8e0d0'; c.beginPath(); c.moveTo(x + w / 2, y - 200); c.lineTo(x + w / 2, y + 4); c.stroke();
        c.strokeStyle = '#8a5a1f'; c.lineWidth = 2; for (let i = 0; i < 4; i++) { const a = Math.sin(t * 8 + i) * 3; c.beginPath(); c.moveTo(x + w / 2, y + 12); c.lineTo(x - 2 + i * 2, y + 4 + i * 6 + a); c.lineTo(x - 6, y + 20 + i * 3); c.moveTo(x + w / 2, y + 12); c.lineTo(x + w + 2 - i * 2, y + 4 + i * 6 - a); c.lineTo(x + w + 6, y + 20 + i * 3); c.stroke(); }
        c.lineWidth = 1; c.fillStyle = '#a0522d'; c.beginPath(); c.ellipse(x + w / 2, y + 12, 13, 11, 0, 0, 7); c.fill(); c.fillStyle = '#d9a441'; c.fillRect(x + w / 2 - 8, y + 6, 16, 3); eye(x + w / 2 - 7, y + 14); eye(x + w / 2 + 3, y + 14);
      } else if (b.k === 'swarm') {
        for (let i = 0; i < 26; i++) { const a = i * 2.4 + t * (1 + i % 3), r = 8 + (i * 7) % 14; c.fillStyle = i % 4 ? '#1a0f1f' : '#5b2b6e'; c.beginPath(); c.arc(x + w / 2 + Math.cos(a) * r, y + h / 2 + Math.sin(a * 1.3) * r * 0.7, 3 + i % 3, 0, 7); c.fill(); }
        eye(x + w / 2 - 8, y + h / 2 - 2); eye(x + w / 2 + 4, y + h / 2 - 2);
      } else if (b.k === 'guardian' || b.k === 'hammer') {
        const step = Math.sin(t * 6) * 2, big = b.k === 'hammer';
        c.fillStyle = big ? '#4a3a3a' : '#59606e'; c.fillRect(x + 4, y + 8, w - 8, h - 16);
        c.fillStyle = big ? '#c97a3d' : '#d9a441'; c.fillRect(x + 4, y + 8, w - 8, 4); c.fillRect(x + 8, y + h - 8 + step, 8, 8); c.fillRect(x + w - 16, y + h - 8 - step, 8, 8);
        c.fillStyle = '#2a1622'; c.fillRect(x + w / 2 - 8, y, 16, 10); eye(x + w / 2 - 6, y + 3); eye(x + w / 2 + 2, y + 3);
        c.save(); c.translate(x + w / 2, y + 16); c.rotate(Math.sin(t * 3) * 0.6); c.fillStyle = '#9aa0b0'; c.fillRect(-2, 0, 4, big ? 26 : 16); if (big) { c.fillStyle = '#6a6f80'; c.fillRect(-10, 22, 20, 12); } c.restore();
        c.strokeStyle = '#ffe9b0'; c.beginPath(); c.arc(x + w / 2, y + h / 2, 5, t * 4, t * 4 + 4); c.stroke();
      } else if (b.k === 'plant') {
        c.fillStyle = '#2f8f6a'; c.fillRect(x + w / 2 - 4, y + 14, 8, h - 14); c.fillStyle = '#5fd0a0'; c.fillRect(x + w / 2 - 14, y + 20, 10, 4); c.fillRect(x + w / 2 + 4, y + 26, 10, 4);
        const open = Math.abs(Math.sin(t * 4)) * 6;
        c.fillStyle = '#6a6f80'; c.beginPath(); c.ellipse(x + w / 2, y + 10 - open / 2, 15, 7, 0, Math.PI, 0); c.fill(); c.beginPath(); c.ellipse(x + w / 2, y + 10 + open / 2, 15, 7, 0, 0, Math.PI); c.fill();
        c.fillStyle = '#c8443a'; c.fillRect(x + w / 2 - 10, y + 9, 20, Math.max(1, open)); eye(x + w / 2 - 2, y + 2 - open / 2);
      } else if (b.k === 'engine') {
        c.fillStyle = '#2c2f40'; c.beginPath(); c.ellipse(x + w / 2, y + h / 2, w / 2, h / 2 - 4, 0, 0, 7); c.fill();
        c.fillStyle = '#b8a060'; c.fillRect(x + 6, y + h / 2 - 2, w - 12, 4);
        for (let i = 0; i < 3; i++) { c.fillStyle = '#7a80a0'; c.fillRect(x + 10 + i * 12, y + 2 + Math.sin(t * 9 + i) * 2, 4, 8); }
        c.strokeStyle = '#fffbd0'; c.beginPath(); c.moveTo(x + 4, y + h - 4); c.lineTo(x + 10 + Math.random() * 8, y + h + 8); c.stroke(); eye(x + w / 2 - 6, y + h / 2 - 8); eye(x + w / 2 + 2, y + h / 2 - 8);
      }
      c.restore();
      // barra della vita
      const bw = 40; c.fillStyle = '#2a1622'; c.fillRect(x + w / 2 - bw / 2 - 1, y - 9, bw + 2, 5); c.fillStyle = '#ff6b6b'; c.fillRect(x + w / 2 - bw / 2, y - 8, bw * b.hp / B.hp, 3);
    }
    exit() { SM.UI.islandHud(false); }
  };
})();

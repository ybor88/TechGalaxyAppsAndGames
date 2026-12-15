/*! Solenmar — un gioco di Roberto Di Flumeri per AIForge. © Roberto Di Flumeri. Tutti i diritti riservati. */

// ---- 01_core.js ----
// Solenmar — nucleo: costanti, utilità, input (tastiera e touch), audio sintetizzato, salvataggi. © Roberto Di Flumeri
'use strict';
const SM = (window.SM = window.SM || {});
SM.W = 480; SM.H = 270; SM.T = 16; SM.DT = 1 / 60;

// ---------- utilità ----------
SM.clamp = (v, a, b) => (v < a ? a : v > b ? b : v);
SM.lerp = (a, b, t) => a + (b - a) * t;
SM.approach = (v, t, d) => (v < t ? Math.min(v + d, t) : Math.max(v - d, t));
SM.esc = s => String(s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
SM.fmtTime = ms => { const s = ms / 1000, m = Math.floor(s / 60); return (m ? m + ':' + String(Math.floor(s % 60)).padStart(2, '0') : Math.floor(s)) + '.' + String(Math.floor(ms % 1000)).padStart(3, '0').slice(0, 2); };
/** Generatore pseudo-casuale con seme (solo per la grafica e i voli della storia). */
SM.rng = seed => { let s = seed >>> 0 || 1; return () => { s = (s * 1664525 + 1013904223) >>> 0; return s / 4294967296; }; };
SM.overlap = (a, b) => a.x < b.x + b.w && a.x + a.w > b.x && a.y < b.y + b.h && a.y + a.h > b.y;

// ---------- input ----------
SM.Input = (() => {
  const keymap = {
    ArrowLeft: 'left', KeyA: 'left', ArrowRight: 'right', KeyD: 'right', ArrowUp: 'up', KeyW: 'up', ArrowDown: 'down', KeyS: 'down',
    Space: 'jump', KeyZ: 'jump', KeyK: 'jump', KeyE: 'act', KeyX: 'act', KeyJ: 'act', Enter: 'act', KeyM: 'map', Escape: 'pause', KeyP: 'pause',
  };
  const down = {}, pressed = {};
  let touch = false;
  const set = (a, v) => { if (v && !down[a]) pressed[a] = true; down[a] = v; };
  window.addEventListener('keydown', e => {
    const a = keymap[e.code];
    if (!a || !SM.Input.enabled || SM.focus === false) return;
    if (e.target && /INPUT|TEXTAREA|SELECT/.test(e.target.tagName)) return;
    e.preventDefault(); set(a, true);
  });
  window.addEventListener('keyup', e => { const a = keymap[e.code]; if (a) down[a] = false; });
  window.addEventListener('blur', () => { for (const k in down) down[k] = false; });
  return {
    enabled: true,
    down: a => !!down[a],
    pressed: a => { const p = !!pressed[a]; return p; },
    consume: a => { const p = !!pressed[a]; pressed[a] = false; return p; },
    endFrame: () => { for (const k in pressed) pressed[k] = false; },
    set,
    clear: () => { for (const k in down) down[k] = false; for (const k in pressed) pressed[k] = false; },
    get touch() { return touch; }, set touch(v) { touch = v; },
  };
})();

// ---------- audio: tutto sintetizzato, nessun file ----------
SM.Audio = (() => {
  let ctx = null, master = null, musicGain = null, sfxGain = null, noiseBuf = null, musicTimer = null, musicName = '', windNode = null;
  const prefs = JSON.parse(localStorage.getItem('solenmar.audio') || '{"music":0.5,"sfx":0.8}');
  function init() {
    if (ctx) { if (ctx.state === 'suspended') ctx.resume(); return; }
    const AC = window.AudioContext || window.webkitAudioContext; if (!AC) return;
    ctx = new AC();
    master = ctx.createGain(); master.connect(ctx.destination);
    musicGain = ctx.createGain(); musicGain.gain.value = prefs.music * 0.35; musicGain.connect(master);
    sfxGain = ctx.createGain(); sfxGain.gain.value = prefs.sfx * 0.6; sfxGain.connect(master);
    noiseBuf = ctx.createBuffer(1, ctx.sampleRate, ctx.sampleRate);
    const d = noiseBuf.getChannelData(0); for (let i = 0; i < d.length; i++) d[i] = Math.random() * 2 - 1;
  }
  function tone(freq, dur, type = 'square', vol = 0.3, slide = 0, delay = 0, dest = sfxGain) {
    if (!ctx) return;
    const t = ctx.currentTime + delay, o = ctx.createOscillator(), g = ctx.createGain();
    o.type = type; o.frequency.setValueAtTime(freq, t);
    if (slide) o.frequency.exponentialRampToValueAtTime(Math.max(30, freq + slide), t + dur);
    g.gain.setValueAtTime(0.0001, t); g.gain.exponentialRampToValueAtTime(vol, t + 0.01); g.gain.exponentialRampToValueAtTime(0.0001, t + dur);
    o.connect(g); g.connect(dest); o.start(t); o.stop(t + dur + 0.02);
  }
  function noise(dur, vol = 0.3, freq = 1200, delay = 0, q = 1) {
    if (!ctx) return;
    const t = ctx.currentTime + delay, s = ctx.createBufferSource(), f = ctx.createBiquadFilter(), g = ctx.createGain();
    s.buffer = noiseBuf; f.type = 'bandpass'; f.frequency.value = freq; f.Q.value = q;
    g.gain.setValueAtTime(vol, t); g.gain.exponentialRampToValueAtTime(0.0001, t + dur);
    s.connect(f); f.connect(g); g.connect(sfxGain); s.start(t); s.stop(t + dur + 0.05);
  }
  const SFX = {
    jump: () => tone(330, 0.12, 'square', 0.15, 260),
    land: () => noise(0.06, 0.15, 400),
    cog: () => { tone(988, 0.07, 'square', 0.12); tone(1319, 0.12, 'square', 0.12, 0, 0.06); },
    item: () => [523, 659, 784, 1047].forEach((f, i) => tone(f, 0.18, 'triangle', 0.2, 0, i * 0.08)),
    big: () => [392, 523, 659, 784, 1047, 1319].forEach((f, i) => tone(f, 0.3, 'triangle', 0.22, 0, i * 0.1)),
    hurt: () => { tone(220, 0.25, 'sawtooth', 0.2, -140); noise(0.2, 0.2, 600); },
    lever: () => { tone(180, 0.06, 'square', 0.15); tone(140, 0.08, 'square', 0.15, 0, 0.07); },
    door: () => { noise(0.35, 0.2, 300, 0, 2); tone(90, 0.35, 'sawtooth', 0.08, -30); },
    steam: () => noise(0.6, 0.25, 2500, 0, 0.5),
    bell: () => [262, 524, 786].forEach((f, i) => tone(f, 1.6, 'sine', 0.25 / (i + 1))),
    grapple: () => { tone(900, 0.08, 'square', 0.1, 400); noise(0.1, 0.1, 3000); },
    ui: () => tone(660, 0.05, 'square', 0.1),
    back: () => tone(440, 0.05, 'square', 0.1),
    write: () => noise(0.05, 0.08, 5000),
    stomp: () => { tone(200, 0.1, 'square', 0.18, 300); noise(0.12, 0.15, 900); },
    boss: () => { tone(110, 0.5, 'sawtooth', 0.2, -50); noise(0.4, 0.25, 200); },
    thunder: () => { noise(1.2, 0.4, 150, 0, 0.7); noise(0.3, 0.3, 900); },
    ring: () => { tone(1175, 0.1, 'triangle', 0.18); tone(1568, 0.2, 'triangle', 0.18, 0, 0.08); },
    crash: () => { noise(0.5, 0.35, 500); tone(160, 0.4, 'sawtooth', 0.15, -100); },
    whoosh: () => noise(0.4, 0.15, 800, 0, 0.6),
    checkpoint: () => [392, 587, 784].forEach((f, i) => tone(f, 0.2, 'triangle', 0.15, 0, i * 0.07)),
  };
  // Musica generativa: accordi lenti e un arpeggio, diversi per ogni luogo.
  const SONGS = {
    title: { root: 196, chords: [[0, 4, 7], [-3, 0, 4], [-7, -3, 0], [-5, -1, 2]], tempo: 0.42, wave: 'triangle', arp: [0, 2, 1, 2] },
    city: { root: 220, chords: [[0, 4, 7], [5, 9, 12], [-3, 0, 4], [-5, -1, 2]], tempo: 0.3, wave: 'triangle', arp: [0, 1, 2, 1, 0, 2] },
    flight: { root: 247, chords: [[0, 4, 7], [-2, 2, 5], [-4, 0, 3], [-2, 2, 5]], tempo: 0.22, wave: 'sine', arp: [0, 2, 1, 2, 0, 1] },
    island: { root: 196, chords: [[0, 3, 7], [-4, 0, 3], [-2, 2, 5], [-5, -2, 2]], tempo: 0.34, wave: 'triangle', arp: [0, 2, 1] },
    dark: { root: 147, chords: [[0, 3, 7], [1, 4, 8], [0, 3, 7], [-2, 1, 5]], tempo: 0.5, wave: 'sine', arp: [0, 1] },
    boss: { root: 165, chords: [[0, 3, 7], [1, 4, 8], [-2, 1, 5], [0, 3, 6]], tempo: 0.16, wave: 'sawtooth', arp: [0, 2, 1, 2] },
    storm: { root: 139, chords: [[0, 3, 7], [-1, 3, 6], [-4, 0, 3], [-2, 1, 5]], tempo: 0.2, wave: 'sawtooth', arp: [0, 1, 2, 1] },
    ending: { root: 262, chords: [[0, 4, 7], [5, 9, 12], [7, 11, 14], [0, 4, 7]], tempo: 0.45, wave: 'triangle', arp: [0, 1, 2, 1] },
  };
  function music(name) {
    if (!ctx || name === musicName) return;
    stopMusic(); musicName = name;
    const s = SONGS[name]; if (!s) return;
    let step = 0;
    const st = n => s.root * Math.pow(2, n / 12);
    const play = () => {
      const ch = s.chords[Math.floor(step / 8) % s.chords.length];
      if (step % 8 === 0) ch.forEach(n => tone(st(n) / 2, s.tempo * 8.2, 'sine', 0.12, 0, 0, musicGain));
      const a = ch[s.arp[step % s.arp.length]];
      tone(st(a) * (step % 16 < 8 ? 1 : 2), s.tempo * 0.9, s.wave, s.wave === 'sawtooth' ? 0.035 : 0.07, 0, 0, musicGain);
      step++;
    };
    play(); musicTimer = setInterval(play, s.tempo * 1000);
  }
  function stopMusic() { if (musicTimer) clearInterval(musicTimer); musicTimer = null; musicName = ''; }
  function wind(on, strength = 0.5) {
    if (!ctx) return;
    if (on && !windNode) {
      const s = ctx.createBufferSource(), f = ctx.createBiquadFilter(), g = ctx.createGain();
      s.buffer = noiseBuf; s.loop = true; f.type = 'lowpass'; f.frequency.value = 500; g.gain.value = 0.05;
      s.connect(f); f.connect(g); g.connect(sfxGain); s.start(); windNode = { s, f, g };
    }
    if (windNode) {
      if (!on) { windNode.s.stop(); windNode = null; return; }
      windNode.g.gain.value = 0.03 + strength * 0.1; windNode.f.frequency.value = 300 + strength * 900;
    }
  }
  return {
    init, music, stopMusic, wind, prefs,
    sfx: n => { if (ctx && SFX[n]) SFX[n](); },
    setVol(kind, v) { prefs[kind] = v; localStorage.setItem('solenmar.audio', JSON.stringify(prefs)); if (musicGain) { musicGain.gain.value = prefs.music * 0.35; sfxGain.gain.value = prefs.sfx * 0.6; } },
    suspend(v) { if (ctx) v ? ctx.suspend() : ctx.resume(); },
  };
})();

// ---------- salvataggio ----------
SM.Save = (() => {
  const KEY = 'solenmar.save.v1';
  const fresh = () => ({
    v: 1, created: Date.now(), playMs: 0,
    pieces: [false, false, false, false, false, false],
    tools: { grapple: false, lantern: false, key: false },
    cogs: 0, springs: 0, hearts: 3,
    upg: { speed: 0, lift: 0, wind: 0 },
    maps: {},            // id isola -> { cells: {}, survey: {}, done }
    taken: {},           // oggetti raccolti per sempre ("i1:12,5")
    rare: [], journal: [],
    whale: 'home', weather: 0,
    choices: { c1: null, c2: null, c3: null },
    quests: {},           // stato delle missioni della città
    seen: {},             // dialoghi già visti
    ending: null,
    trials: {},           // miglior tempo locale per prova di volo
    lanternLv: 0,
    bosses: {},           // boss sconfitti per isola
    seeds: 0,             // semi consegnati o da consegnare a Lio
    read: {},             // mappe rare decifrate da Zaffo
    intro: false,
  });
  let data = null;
  return {
    get data() { return data; },
    exists: () => !!localStorage.getItem(KEY),
    load() { try { data = Object.assign(fresh(), JSON.parse(localStorage.getItem(KEY) || 'null') || {}); } catch (_) { data = fresh(); } return data; },
    reset() { data = fresh(); this.write(); return data; },
    write() { if (data) try { localStorage.setItem(KEY, JSON.stringify(data)); } catch (_) {} },
    fresh,
  };
})();

// ---- 02_gfx.js ----
// Solenmar — grafica: pixel art disegnata da codice (sprite a caratteri), blocchi, sfondi e decorazioni. © Roberto Di Flumeri
'use strict';
(() => {
  const SM = window.SM;
  const G = (SM.G = {});

  // ---------- sprite a caratteri: ogni lettera è un colore, "." è trasparente ----------
  const PAL = {
    k: '#2a1622', s: '#f2c29b', S: '#d99a72', h: '#6b3b1f', g: '#d9a441', G: '#8fe3ff', r: '#c8443a', R: '#8f2a25',
    c: '#7a5233', C: '#553620', b: '#3b2418', p: '#3e4a6b', w: '#ffffff', y: '#ffd76a', o: '#ff9b3d', B: '#4d77c9',
    v: '#5b2b6e', V: '#8a4fa3', n: '#2d2d3a', N: '#4a4a5c', e: '#ff3b3b', m: '#e8e0d0', M: '#b8ad98', t: '#2f8f6a', T: '#5fd0a0',
    x: '#6a6f80', X: '#9aa0b0', u: '#c9b38a', z: '#a37a3d', q: '#ffe9b0', l: '#7ac0ff', d: '#1a0f1f', a: '#e85d9a',
  };
  const cache = {};
  function build(rows, pal = PAL, w = 0) {
    const width = w || Math.max(...rows.map(r => r.length));
    const cv = document.createElement('canvas'); cv.width = width; cv.height = rows.length;
    const c = cv.getContext('2d');
    rows.forEach((row, y) => { for (let x = 0; x < width; x++) { const ch = row[x] || '.'; if (ch !== '.' && pal[ch]) { c.fillStyle = pal[ch]; c.fillRect(x, y, 1, 1); } } });
    const fl = document.createElement('canvas'); fl.width = width; fl.height = rows.length;
    const f = fl.getContext('2d'); f.translate(width, 0); f.scale(-1, 1); f.drawImage(cv, 0, 0);
    return { cv, fl, w: width, h: rows.length };
  }
  G.sprite = (name, rows, pal) => (cache[name] = build(rows, pal ? Object.assign({}, PAL, pal) : PAL));
  G.draw = (c, name, x, y, flip = false, alpha = 1) => {
    const s = cache[name]; if (!s) return;
    if (alpha !== 1) c.globalAlpha = alpha;
    c.drawImage(flip ? s.fl : s.cv, Math.round(x), Math.round(y));
    if (alpha !== 1) c.globalAlpha = 1;
  };
  G.size = name => cache[name];

  // ---------- Tock: cartografo-meccanico con occhialoni e sciarpa ----------
  const tockHead = [
    '....kkkkk...',
    '...khhhhhk..',
    '..khhhhhhhk.',
    '..kgGggGgk..',
    '..kssssssk..',
    '..ksksskSk..',
    '...kssssk...',
    '..krrrrrrk..',
  ];
  const tockBody = [
    '.kcrrcccck..',
    '.kccccCcck..',
    'kscccCcccsk.',
    '.kkcccccckk.',
  ];
  const legs = {
    idle: ['..kppkkppk..', '..kppk.kppk.', '..kbbk.kbbk.', '..kkkk.kkkk.'],
    run1: ['..kppkkppk..', '.kppk...kppk', '.kbbk....kbb', '.kkk......kk'],
    run2: ['...kppppk...', '...kpkkpk...', '...kbkkbk...', '...kkkkkk...'],
    jump: ['..kppkkppk..', '..kpk..kpk..', '..kbk..kbk..', '...k....k...'],
  };
  const armsUp = ['ks.kcCcck.sk', '.kccccCcck..', '..kcccccck..', '..kkcccckk..'];
  G.sprite('tock_idle', [...tockHead, ...tockBody, ...legs.idle]);
  G.sprite('tock_run1', [...tockHead, ...tockBody, ...legs.run1]);
  G.sprite('tock_run2', [...tockHead, ...tockBody, ...legs.run2]);
  G.sprite('tock_jump', [...tockHead, ...tockBody, ...legs.jump]);
  G.sprite('tock_up', [...tockHead, ...armsUp, ...legs.jump]);
  G.sprite('tock_hurt', [...tockHead.map(r => r.replace(/s/g, 'S')), ...tockBody, ...legs.jump]);

  // ---------- personaggi di Mar-Ossa (stessa base, cappelli e colori diversi) ----------
  const person = (hat, face, body, leg) => [...hat, ...face, ...body, ...leg];
  const faceA = ['..kssssssk..', '..ksksskSk..', '...kssssk...'];
  const legA = ['..kppkkppk..', '..kppk.kppk.', '..kbbk.kbbk.', '..kkkk.kkkk.'];
  const bodyA = ['..kccccccck.', '.kcccCccccck', 'kscccCcccccs', '.kccccccccck', '..kccccccck.'];
  G.sprite('odra', person(['...kkkkkk...', '..kggggggk..', '.kkkkkkkkkk.', '..khhhhhhk..'], faceA, bodyA, legA), { c: '#1f3f6e', C: '#d9a441', h: '#e8e0d0', g: '#1f3f6e' });
  G.sprite('brunella', person(['...kkkkkk...', '..kooooook..', '..kGGkkGGk..', '..khhhhhhk..'], faceA, bodyA, legA), { c: '#3e6b4f', C: '#2a4a36', h: '#c8443a', o: '#6a6f80' });
  G.sprite('fumo', person(['............', '...kkkkkk...', '..kmmmmmmk..', '..kmmmmmmk..'], ['..kssssssk..', '..ksksskSk..', '..kmmmmmmk.', '...kmmmmk...'], bodyA, legA), { c: '#5b2b6e', C: '#d9a441' });
  G.sprite('vesper', person(['..kkkkkkkk..', '.knnnnnnnnk.', '..kkkkkkkk..', '..knnnnnnk..'], ['..kssssssk..', '..kskssksk..', '...kssssk...'], bodyA, legA), { c: '#2d2d3a', C: '#e85d9a', p: '#2d2d3a', h: '#2d2d3a' });
  G.sprite('zaffo', person(['....kkkk....', '...kaaaak...', '..kaaaaaak..', '..khhhhhhk..'], faceA, bodyA, legA), { c: '#a37a3d', C: '#5b2b6e', h: '#2a1622' });
  G.sprite('lio', ['............', '............', '....kkkk....', '...khhhhk...', '...kssssk...', '...kskskk...', '....kssk....', '...krrrrk...', '..kccccccк..'.replace('к', 'k'), '..kscccsk...', '...kcccck...', '...kpkkpk...', '...kpk.kpk..', '...kbk.kbk..', '...kkk.kkk..', '............'], { c: '#4d77c9', h: '#ffd76a' });

  // ---------- nemici ----------
  G.sprite('cloudling1', ['....kkkkk.......', '..kkmmmmmkk.....', '.kmmmmmmmmmkkk..', 'kmmmmwmmmwmmmmk.', 'kmmmmkmmmkmmmmmk', 'kMmmmmmmmmmmmmmk', 'kMMmmmmkkmmmmmMk', '.kMMMmmmmmmmMMk.', '..kkMMMMMMMMkk..', '....kkkkkkkk....', '.....k.k.k.k....', '......k...k.....']);
  G.sprite('cloudling2', ['....kkkkk.......', '..kkmmmmmkk.....', '.kmmmmmmmmmkkk..', 'kmmmmwmmmwmmmmk.', 'kmmmmkmmmkmmmmmk', 'kMmmmmmmmmmmmmmk', 'kMMmmmmkkmmmmmMk', '.kMMMmmmmmmmMMk.', '..kkMMMMMMMMkk..', '....kkkkkkkk....', '....k.k.k.k.....', '.....k...k......']);
  G.sprite('drone', ['..kkkkkkkkkk..', '.....kxxk.....', '...kkggggkk...', '..kggzzzzggk..', '.kgzzkeekzzgk.', '.kgzzkeekzzgk.', '..kggzzzzggk..', '...kkggggkk...', '....kx..xk....', '....k....k....']);
  G.sprite('shadow', ['....kkkk....', '..kkddddkk..', '.kddddddddk.', 'kddyddddyddk', 'kddddddddddk', 'kddddddddddk', '.kddddddddk.', '.kdkddkddkd.', '..k..k..k...']);

  // ---------- oggetti ----------
  G.sprite('cog', ['..k..k..', '.kgkkgk.', 'kgggggk.', '.ggzzgg.', 'kgzkkzgk', '.ggzzgg.', 'kgggggk.', '.kgkkgk.']);
  G.sprite('spring', ['.kkkkkk.', '..kggk..', '.kggggk.', '..kggk..', '.kggggk.', '..kggk..', '.kggggk.', '.kkkkkk.']);
  G.sprite('page', ['kkkkkkk.', 'kmmmmmkk', 'kmkkkmmk', 'kmmmmmmk', 'kmkkkkmk', 'kmmmmmmk', 'kmkkkmmk', 'kkkkkkkk']);
  G.sprite('raremap', ['.kkkkkkk.', 'kuuzuuuuk', 'kzuuurruk', 'kuuuurruk', 'kuzzuuuuk', 'kuuuuzuuk', 'kuruuuuzk', '.kkkkkkk.']);
  G.sprite('heartpiece', ['...kk..kk...', '..koyk.kook.', '.koyyokkooyk', '.koyyyooyyok', '.kooyyyyyyok', '..kooyyyyok.', '...kooyyok..', '....kooyk...', '.....kok....', '......k.....']);
  G.sprite('hp', ['.kk.kk.', 'krrkrrk', 'krrrrrk', '.krrrk.', '..krk..', '...k...']);
  G.sprite('hp0', ['.kk.kk.', 'kNNkNNk', 'kNNNNNk', '.kNNNk.', '..kNk..', '...k...']);
  G.sprite('t_grapple', ['....kkk.', '...kgggk', '..kgk.kg', '.kgk..kg', 'kxk...k.', 'kxk.....', 'kxxk....', '.kk.....']);
  G.sprite('t_lantern', ['...kk...', '..kggk..', '.kggggk.', '.kyqqyk.', '.kyqqyk.', '.kyyyyk.', '.kggggk.', '..kkkk..']);
  G.sprite('t_key', ['..kkk...', '.kgggk..', '.kg.gk..', '.kgggk..', '..kgk...', '..kgkk..', '..kggk..', '..kkk...']);
  G.sprite('seed', ['...kk...', '..kttk..', '.kttTtk.', '.ktTttk.', '..kttk..', '...kk...']);
  G.sprite('oldlamp', ['...kk...', '..kzzk..', '.kzqqzk.', '.kqyyqk.', '.kzqqzk.', '..kzzk..', '...kk...']);

  // ---------- temi delle isole ----------
  G.THEMES = {
    city: { sky: ['#3a1d4f', '#b8577a', '#ffb070'], rock: '#7a4b2a', rock2: '#4f2f1c', top: '#d9a441', brass: '#d9a441', brass2: '#8a5a1f', far: '#6b3a5e', cloud: '#ffd7b0' },
    bells: { sky: ['#5a7fb8', '#a9c6e6', '#ffe2b8'], rock: '#7d7f8f', rock2: '#55566a', top: '#7fbf6a', brass: '#d9a441', brass2: '#8a5a1f', far: '#8fa3c8', cloud: '#ffffff' },
    grove: { sky: ['#2f6f6a', '#7fc4a0', '#f0e6b0'], rock: '#6b5236', rock2: '#47351f', top: '#4fa84f', brass: '#c98f3d', brass2: '#7a521d', far: '#4f8f7a', cloud: '#eaffef' },
    light: { sky: ['#1b1f3b', '#3d4a7a', '#e08a5c'], rock: '#59606e', rock2: '#3a3f4b', top: '#9aa0b0', brass: '#d9a441', brass2: '#8a5a1f', far: '#3d3f66', cloud: '#c9c3e6' },
    green: { sky: ['#4a7f5a', '#a6d6a0', '#fff0c0'], rock: '#8a6d4a', rock2: '#5e4a31', top: '#6fcf6a', brass: '#e0b050', brass2: '#8f6a2a', far: '#6f9f70', cloud: '#ffffff' },
    forge: { sky: ['#2a0f12', '#6e2a1c', '#f07a2a'], rock: '#4a3a3a', rock2: '#2e2222', top: '#a0522d', brass: '#c97a3d', brass2: '#6e3a1a', far: '#4a1f1f', cloud: '#ffb08a' },
    storm: { sky: ['#0f0f22', '#2c2f55', '#5a5f8f'], rock: '#4a4f66', rock2: '#2c2f40', top: '#7a80a0', brass: '#b8a060', brass2: '#6a5a2a', far: '#23264a', cloud: '#8890c0' },
    wreck: { sky: ['#3d5a7a', '#8fb0c8', '#e8d6b0'], rock: '#6a5a4a', rock2: '#453a2f', top: '#8f8f6a', brass: '#b0804a', brass2: '#6a4a2a', far: '#5f7a90', cloud: '#f0f0ff' },
    crystal: { sky: ['#2a2f6e', '#7a6fd0', '#f0c0ff'], rock: '#6a7ab0', rock2: '#454f80', top: '#9ff0ff', brass: '#d0b0ff', brass2: '#7a5ab0', far: '#5a4fa0', cloud: '#ffe8ff' },
  };

  // ---------- sfondo a strati (cielo, sole, isole lontane, nuvole) ----------
  G.background = (themeName, w, h, seed = 1, storm = false) => {
    const th = G.THEMES[themeName] || G.THEMES.bells;
    const cv = document.createElement('canvas'); cv.width = w; cv.height = h;
    const c = cv.getContext('2d'), r = SM.rng(seed);
    const g = c.createLinearGradient(0, 0, 0, h);
    const sky = storm ? ['#14142a', '#2c2f55', '#4a4f7a'] : th.sky;
    g.addColorStop(0, sky[0]); g.addColorStop(0.6, sky[1]); g.addColorStop(1, sky[2]); c.fillStyle = g; c.fillRect(0, 0, w, h);
    if (!storm) { c.fillStyle = 'rgba(255,240,200,.85)'; c.beginPath(); c.arc(w * 0.72, h * 0.32, 22, 0, 7); c.fill(); c.fillStyle = 'rgba(255,240,200,.25)'; c.beginPath(); c.arc(w * 0.72, h * 0.32, 34, 0, 7); c.fill(); }
    // isole lontane sospese
    c.fillStyle = storm ? '#1d1f3a' : th.far;
    for (let i = 0; i < 5; i++) {
      const x = r() * w, y = h * (0.35 + r() * 0.3), s = 14 + r() * 26;
      c.beginPath(); c.moveTo(x - s, y); c.lineTo(x + s, y); c.lineTo(x + s * 0.4, y + s * 0.9); c.lineTo(x, y + s * 1.3); c.lineTo(x - s * 0.5, y + s * 0.8); c.closePath(); c.fill();
      c.fillRect(x - s * 0.3, y - s * 0.5, s * 0.25, s * 0.5); c.fillRect(x + s * 0.1, y - s * 0.8, s * 0.2, s * 0.8);
    }
    // mare di nuvole in basso
    c.fillStyle = storm ? 'rgba(80,85,130,.8)' : th.cloud;
    for (let i = 0; i < 26; i++) { const x = (i / 26) * w + r() * 10, y = h - 18 + r() * 10, rad = 14 + r() * 16; c.globalAlpha = 0.85; c.beginPath(); c.arc(x, y, rad, 0, 7); c.fill(); }
    c.globalAlpha = 1;
    return cv;
  };
  G.cloudLayer = (w, h, color, seed, alpha = 0.6) => {
    const cv = document.createElement('canvas'); cv.width = w; cv.height = h;
    const c = cv.getContext('2d'), r = SM.rng(seed); c.fillStyle = color; c.globalAlpha = alpha;
    for (let i = 0; i < 9; i++) { const x = r() * w, y = r() * h * 0.7 + 20, s = 8 + r() * 14; for (const ox of [0, -w]) for (let k = 0; k < 4; k++) { c.beginPath(); c.arc(x + ox + k * s * 0.8, y + (k % 2) * 3, s * (1 - Math.abs(k - 1.5) * 0.2), 0, 7); c.fill(); } }
    return cv;
  };

  // ---------- blocchi ----------
  G.tileCanvas = (level, theme) => {
    const th = G.THEMES[theme] || G.THEMES.bells, T = SM.T;
    const cv = document.createElement('canvas'); cv.width = level.w * T; cv.height = level.h * T;
    const c = cv.getContext('2d'), r = SM.rng(7);
    const solid = (x, y) => level.solidStatic(x, y);
    for (let y = 0; y < level.h; y++) for (let x = 0; x < level.w; x++) {
      const ch = level.tile(x, y), px = x * T, py = y * T;
      if (ch === '#') {
        c.fillStyle = th.rock; c.fillRect(px, py, T, T);
        c.fillStyle = th.rock2; for (let i = 0; i < 4; i++) c.fillRect(px + Math.floor(r() * 14), py + Math.floor(r() * 14), 2, 2);
        if (!solid(x, y + 1)) { c.fillStyle = th.rock2; c.fillRect(px, py + T - 3, T, 3); }
        if (!solid(x - 1, y)) { c.fillStyle = 'rgba(0,0,0,.18)'; c.fillRect(px, py, 2, T); }
        if (!solid(x + 1, y)) { c.fillStyle = 'rgba(0,0,0,.25)'; c.fillRect(px + T - 2, py, 2, T); }
        if (!solid(x, y - 1)) { c.fillStyle = th.top; c.fillRect(px, py, T, 4); c.fillRect(px + 2 + Math.floor(r() * 10), py + 4, 3, 2); c.fillStyle = 'rgba(255,255,255,.25)'; c.fillRect(px, py, T, 1); }
      } else if (ch === '-') {
        c.fillStyle = th.brass2; c.fillRect(px, py, T, 6); c.fillStyle = th.brass; c.fillRect(px, py, T, 4);
        c.fillStyle = 'rgba(0,0,0,.35)'; c.fillRect(px + 3, py + 1, 1, 1); c.fillRect(px + 12, py + 1, 1, 1);
        if (level.tile(x - 1, y) !== '-') { c.fillStyle = th.brass2; c.fillRect(px + 2, py + 6, 2, 6); }
        if (level.tile(x + 1, y) !== '-') { c.fillStyle = th.brass2; c.fillRect(px + 12, py + 6, 2, 6); }
      } else if (ch === '~') {
        c.fillStyle = th.brass2; c.fillRect(px, py + 12, T, 4);
        c.fillStyle = '#c9c9d6'; for (let i = 0; i < 4; i++) { c.beginPath(); c.moveTo(px + i * 4, py + 12); c.lineTo(px + i * 4 + 2, py + 4); c.lineTo(px + i * 4 + 4, py + 12); c.fill(); }
      } else if (ch === 'w') { // muro di sfondo (rovine) non solido
        c.fillStyle = 'rgba(0,0,0,.18)'; c.fillRect(px, py, T, T); c.fillStyle = 'rgba(0,0,0,.12)'; c.fillRect(px, py + 7, T, 1); c.fillRect(px + 7, py, 1, 7); c.fillRect(px + 3, py + 8, 1, 8);
      } else if (ch === 'h') { // catena/edera decorativa
        c.fillStyle = th.top; c.fillRect(px + 7, py, 2, T); c.fillRect(px + 5, py + 4, 2, 3); c.fillRect(px + 9, py + 10, 2, 3);
      }
    }
    return cv;
  };

  // ---------- decorazioni animate disegnate al volo ----------
  G.lever = (c, x, y, on, color) => {
    c.fillStyle = '#3b2418'; c.fillRect(x + 4, y + 12, 8, 4); c.fillStyle = color || '#d9a441'; c.fillRect(x + 5, y + 13, 6, 2);
    c.strokeStyle = '#2a1622'; c.lineWidth = 2; c.beginPath(); c.moveTo(x + 8, y + 13); c.lineTo(x + (on ? 13 : 3), y + 4); c.stroke();
    c.fillStyle = on ? '#7fff7f' : '#ff6b6b'; c.fillRect(x + (on ? 12 : 2), y + 2, 3, 3);
  };
  G.valve = (c, x, y, on, t, color) => {
    c.fillStyle = '#4a4a5c'; c.fillRect(x + 6, y + 9, 4, 7);
    c.save(); c.translate(x + 8, y + 7); c.rotate(on ? t * 3 : 0);
    c.strokeStyle = color || '#c8443a'; c.lineWidth = 2; c.beginPath(); c.arc(0, 0, 5, 0, 7); c.stroke();
    c.beginPath(); c.moveTo(-5, 0); c.lineTo(5, 0); c.moveTo(0, -5); c.lineTo(0, 5); c.stroke(); c.restore();
  };
  G.door = (c, x, y, open, color, t) => {
    if (open) { c.fillStyle = 'rgba(0,0,0,.25)'; c.fillRect(x, y, 16, 3); return; }
    c.fillStyle = '#3a3f4b'; c.fillRect(x, y, 16, 16); c.fillStyle = '#59606e'; for (let i = 0; i < 4; i++) c.fillRect(x + 1 + i * 4, y, 2, 16);
    c.fillStyle = color || '#d9a441'; c.fillRect(x, y + 6, 16, 3); c.fillStyle = 'rgba(255,255,255,.2)'; c.fillRect(x, y, 16, 1);
  };
  G.vent = (c, x, y, on, t, h) => {
    c.fillStyle = '#3a3f4b'; c.fillRect(x, y + 12, 16, 4); c.fillStyle = '#9aa0b0'; for (let i = 0; i < 4; i++) c.fillRect(x + 1 + i * 4, y + 12, 2, 3);
    if (!on) return;
    for (let i = 0; i < 10; i++) {
      const k = ((t * 1.4 + i / 10) % 1), py = y + 12 - k * h, px = x + 8 + Math.sin(i * 7 + t * 5) * 5;
      c.fillStyle = `rgba(240,240,255,${0.5 * (1 - k)})`; c.beginPath(); c.arc(px, py, 3 + k * 5, 0, 7); c.fill();
    }
  };
  G.ring = (c, x, y, active) => {
    c.strokeStyle = '#6a6f80'; c.lineWidth = 1; c.beginPath(); c.moveTo(x + 8, y - 16); c.lineTo(x + 8, y + 3); c.stroke();
    c.strokeStyle = active ? '#ffe9b0' : '#d9a441'; c.lineWidth = 2; c.beginPath(); c.arc(x + 8, y + 8, 5, 0, 7); c.stroke();
    if (active) { c.strokeStyle = 'rgba(255,233,176,.35)'; c.beginPath(); c.arc(x + 8, y + 8, 9, 0, 7); c.stroke(); }
  };
  G.checkpoint = (c, x, y, lit, t) => {
    c.fillStyle = '#2a1622'; c.fillRect(x + 7, y - 6, 2, 22); c.fillRect(x + 4, y + 14, 8, 2);
    c.fillStyle = '#d9a441'; c.fillRect(x + 4, y - 10, 8, 6);
    c.fillStyle = lit ? `rgba(255,${200 + Math.sin(t * 6) * 30 | 0},90,1)` : '#4a4a5c'; c.fillRect(x + 5, y - 9, 6, 4);
    if (lit) { c.fillStyle = 'rgba(255,200,90,.18)'; c.beginPath(); c.arc(x + 8, y - 7, 14, 0, 7); c.fill(); }
  };
  G.plate = (c, x, y, on) => { c.fillStyle = '#3b2418'; c.fillRect(x + 1, y + 13, 14, 3); c.fillStyle = on ? '#7fff7f' : '#d9a441'; c.fillRect(x + 2, y + (on ? 13 : 11), 12, on ? 1 : 2); };
  G.pad = (c, x, y, t) => {
    c.fillStyle = '#8a5a1f'; c.fillRect(x - 8, y + 12, 32, 4); c.fillStyle = '#d9a441'; c.fillRect(x - 8, y + 11, 32, 2);
    c.fillStyle = '#2a1622'; c.fillRect(x - 6, y - 10, 1, 22); c.fillStyle = '#c8443a'; c.fillRect(x - 5, y - 10 + Math.sin(t * 4), 8, 5);
  };
  G.survey = (c, x, y, done, t) => {
    c.fillStyle = '#7d7f8f'; c.fillRect(x + 3, y - 8, 10, 24); c.fillStyle = '#55566a'; c.fillRect(x + 3, y - 8, 10, 2);
    c.strokeStyle = done ? '#ffe9b0' : '#d9a441'; c.lineWidth = 1; c.beginPath(); c.arc(x + 8, y + 1, 4, 0, 7); c.stroke();
    c.beginPath(); c.moveTo(x + 8, y - 3); c.lineTo(x + 8, y + 5); c.moveTo(x + 4, y + 1); c.lineTo(x + 12, y + 1); c.stroke();
    if (!done) { c.fillStyle = `rgba(255,233,176,${0.3 + Math.sin(t * 4) * 0.2})`; c.fillRect(x + 7, y - 14, 2, 4); }
  };
  G.crate = (c, x, y) => {
    c.fillStyle = '#8a5a2b'; c.fillRect(x, y, 16, 16); c.fillStyle = '#5e3c1c'; c.fillRect(x, y, 16, 2); c.fillRect(x, y + 14, 16, 2); c.fillRect(x, y, 2, 16); c.fillRect(x + 14, y, 2, 16);
    c.strokeStyle = '#5e3c1c'; c.lineWidth = 2; c.beginPath(); c.moveTo(x + 2, y + 2); c.lineTo(x + 14, y + 14); c.stroke();
  };
  G.npcBubble = (c, x, y, t) => { c.fillStyle = '#ffe9b0'; c.fillRect(x + 4, y - 10 + Math.sin(t * 5) * 1.5, 8, 6); c.fillStyle = '#2a1622'; c.fillRect(x + 5, y - 8 + Math.sin(t * 5) * 1.5, 6, 1); };

  // ---------- aliante (volo) ----------
  G.glider = (c, x, y, angle, t, flash) => {
    c.save(); c.translate(x, y); c.rotate(angle);
    // ala di ottone e tela
    c.fillStyle = '#8a5a1f'; c.beginPath(); c.moveTo(-22, -6); c.lineTo(18, -9); c.lineTo(24, -6); c.lineTo(-16, -3); c.closePath(); c.fill();
    c.fillStyle = flash ? '#ffffff' : '#e8d6b0'; c.beginPath(); c.moveTo(-20, -7); c.lineTo(16, -10); c.lineTo(20, -8); c.lineTo(-14, -5); c.closePath(); c.fill();
    c.fillStyle = '#c8443a'; c.fillRect(-4, -10, 6, 2);
    c.strokeStyle = '#2a1622'; c.lineWidth = 1; c.beginPath(); c.moveTo(-2, -6); c.lineTo(0, 2); c.moveTo(6, -7); c.lineTo(2, 2); c.stroke();
    // Tock appeso
    c.fillStyle = '#7a5233'; c.fillRect(-3, 1, 9, 6); c.fillStyle = '#f2c29b'; c.fillRect(4, -1, 5, 5); c.fillStyle = '#6b3b1f'; c.fillRect(4, -2, 5, 2); c.fillStyle = '#8fe3ff'; c.fillRect(7, 0, 2, 1);
    c.fillStyle = '#c8443a'; c.fillRect(-1, 1, 6, 2); c.fillRect(-6 - Math.sin(t * 14) * 2, 1, 5, 2);
    c.fillStyle = '#3e4a6b'; c.fillRect(-7, 5, 6, 3);
    c.restore();
  };

  // ---------- testo pixel (per i numeri nel mondo) ----------
  G.text = (c, s, x, y, color = '#fff', size = 8, align = 'left') => {
    c.font = `bold ${size}px monospace`; c.textAlign = align; c.textBaseline = 'top';
    c.fillStyle = '#2a1622'; c.fillText(s, x + 1, y + 1); c.fillStyle = color; c.fillText(s, x, y);
  };
})();

// ---- 03_flight.js ----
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

// ---- 04_island.js ----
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

// ---- 05_city.js ----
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

// ---- 06_levels.js ----
// Solenmar — livelli delle isole (generato da tools/levels.py, non modificare a mano). © Roberto Di Flumeri
'use strict';
(window.SM.DATA = window.SM.DATA || {}).levels = [{"id": "i1","name": "Rocca delle Campane","theme": "bells","music": "island","tool": "grapple","piece": 0,"boss": "spider","seed": 11,"signs": ["Benvenuto sulla Rocca delle Campane! ← → per muoverti, Spazio per saltare. Tieni premuto Spazio mentre cadi per planare.","Le pietre di rilievo disegnano la mappa: fermati accanto e premi E. Servono tutte, più tre quarti dell'isola esplorata.","Leve e porte dello stesso colore sono collegate. Premi E accanto alla leva.","Il rampino: premi E vicino a un anello per agganciarti, poi Spazio per lanciarti oltre.","Oltre il cancello dorme il Ragno di Bronzo. Dicono che non sopporti il suono delle campane…"],"rows": ["                                                                                             #################","                                                                                             #################","                                                                                             #################","                                                                                             #################","                                                                                             #              ##","                                                                                             #              ##","                                                                                             #      B       ##","                                                                                             #              ##","                                             ##                                              #              ##","                                             ##                                        r     #  Q   Q   Q   ##","                                             ##                                              #              ##","                                             ##                                        * M   #              ##","                                             ##                 o     o     o         -----  #              ##","                   e                         ##         T                                    #              ##","                 ----          q*j           ##        ###         *     *                   #              ##","                              -----          DD        ###                         ---       X             X##","              **                             DD     ## ###                                   X        H    X##","             ----                 c   ? 1    DD C ? ## ### M                    C   c      ? X  b   b   b  X##","                  #####    ##################################                  ###############################","   @  ?   ? M     #####    ##################################                  ###############################","#######################    ##################################                  ###############################","#######################    ##################################                  ###############################","#######################    ##################################                  ###############################","#######################    ##################################                  ###############################","#######################    ##################################                  ###############################","#######################    ##################################                  ###############################"]},{"id": "i2","name": "Bosco dei Mantici","theme": "grove","music": "dark","dark": true,"tool": "lantern","piece": 1,"boss": "swarm","seed": 23,"signs": ["Il Bosco dei Mantici è avvolto nel buio. Le ombre temono la luce: cerca la lanterna, in alto sopra il mantice.","Gli sfiati di vapore ti sollevano: entra nel getto e lasciati portare in alto.","Spingi la cassa sulla piastra: la porta resta aperta finché qualcosa la preme.","Lo Sciame di Fuliggine odia la luce del giorno. Apri le finestre del soffitto quando ci passa sotto!"],"rows": ["                                                                                                    ####################","                                                                                                    ####################","                                                                                                    ####################","                                                                                                    ####################","                                                                                                    #   Q    Q    Q   ##","                                                                                                    #                 ##","                                                                                                    #                 ##","                                                                            R e                     #                 ##","                                                            ##            -----                     #                 ##","                                                            ##                                      #                 ##","                 l                                          ##      j M*                            #        B        ##","                                                            ##     ------                           #                 ##","               *  T                                         ##                  s                   #                 ##","             --------                                       ##                                      #                 ##","                                     o     o                ##                                 j    #                 ##","     l     l                  s                             ##          s                     ---   X                X##","                                        *                   ##                                      X          H     X##","                                                            DD                              C    M? X   b    b    b  X##","                                                            DD                             #############################","   @ ?  M ? V             *                      C? x  4#   DD    V             q  c *     #############################","##################################              #######################################    #############################","##################################~~~~~~~~~~~~~~#######################################    #############################","#######################################################################################    #############################","#######################################################################################    #############################","#######################################################################################    #############################","#######################################################################################    #############################"]},{"id": "i3","name": "Faro Spento","theme": "light","music": "dark","dark": true,"tool": "key","piece": 2,"boss": "guardian","seed": 37,"signs": ["Il Faro Spento guidava le navi del cielo. Sali fino in cima, dove il Guardiano a Molla fa la ronda.","Valvole del vapore: serve la chiave per girarle. Ogni valvola alimenta sfiati e portelli del suo colore.","Il Guardiano cammina sugli sfiati del pavimento. Leva in alto, vapore in basso: colpiscilo quando ci passa sopra!"],"rows": ["################################################################","################################################################","################################################################","################################################################","################################################################","##       #                                                    ##","##       #                                                    ##","##       #                                                    ##","##       #       b           b           b                    ##","##       #      ---         ---    B    ---                   ##","##       X                                                  X ##","##       X                          H                       X ##","##     ? X          Q           Q           Q       M   *   X ##","####FFF#########################################################","####FFF#########################################################","##                                                            ##","##                   o    o    o                              ##","##                                                            ##","##                          *                                 ##","## q V   8  s   j   ~~~~~~~~~~~~~~~     M   *     C           ##","#####################################################         ##","#####################################################         ##","##                                                            ##","##                                                            ##","##                                                            ##","##                                                            ##","##          *         s       T     ?   7       e         U   ##","##      ########################################################","##      ########################################################","##                                                            ##","##    l                                                       ##","##                                                            ##","##                                                            ##","## V      c     *       j     s           C                   ##","#############################################                 ##","#############################################                 ##","##                                                            ##","##                                           ----   ----      ##","##                                                            ##","##  @  ?  M         *     c      *      q                     ##","################################################################","################################################################","################################################################","################################################################"]},{"id": "i4","name": "Serre Sospese","theme": "green","music": "island","piece": 3,"boss": "plant","seed": 41,"signs": ["Le Serre Sospese nutrivano Mar-Ossa. Ora una pianta di ferro si beve tutta l'acqua.","Una cassa può tenere premuta una piastra al posto tuo.","Con la chiave del vapore puoi aprire la valvola e svegliare lo sfiato.","La Pianta di Ferro spunta accanto ai serbatoi. Rovesciale addosso l'acqua gelata!"],"rows": ["                                                                                                    ####################","                                                                                                    ####################","                                                                                                    ####################","                                                                                                    ####################","                                                                                                    #                 ##","                                                                                                    #                 ##","                                                                                                    #                 ##","                                                                                                    #                 ##","                                                                                                    #                 ##","                                                  R *                                               #         B       ##","                                        ##      -----                            o     o            #                 ##","                                        ##                                                   r      #   b     b     b ##","                                        ##                M              j*q        *               #  ---   ---   -- ##","                                        ##              -----          ------                       X                X##","                                        ##                                                          X      H         X##","                                        ##           *                                     C  e  M? X   Q     Q     QX##","                                        ##        -----                                   ##############################","                                        ##                                                ##############################","                                        GG                                                ##############################","                                        GG  -----                                         ##############################","                                        GG                                                ##############################","   @  ?   M   *       x  ?    6#   c    GG   c      ~~~~~~~     ? 7 C U                   ##############################","#############################################################################             ##############################","#############################################################################             ##############################","#############################################################################             ##############################","#############################################################################             ##############################","#############################################################################             ##############################","#############################################################################             ##############################"]},{"id": "i5","name": "Fonderia dell'Ordine","theme": "forge","music": "island","piece": 4,"boss": "hammer","order": true,"seed": 53,"signs": ["La Fonderia dell'Ordine del Vapore. I droni sparano getti di vapore: saltaci sopra per spegnerli.","Leva, valvola e piastra: tre porte, tre colori.","Il Maglio dell'Ordine pesta il pavimento. Apri i tubi del vapore quando ci passa sopra!"],"rows": ["                                                                                                    ##############################","                                                                                                    ##############################","                                                                                                    ##############################","                                                                                                    ##############################","                                                                                                    #                           ##","                                                                                                    #                           ##","                                              #             #             #                         #                           ##","                                              #             #             #                         #                           ##","                                              #           r #             #                         #                           ##","                                              #             #             #                         #                           ##","                                              #      j8 M   #             #                         #             B             ##","                                              #     -----   #             #                         #                           ##","                                              #             #             #                         #                           ##","              r                               #             #    r        #                         #                           ##","                                              #             #             #      o     o            #                           ##","                         *                    #             #             #                     je  #                           ##","                        ---                   D             F             G         *          ---- #     b       b       b     ##","                                              D             F             G                         X    ---     ---     ---   X##","                   ---      ---               D             F             G                         X         H                X##","   @  ?  M                        1   c   *   D C V         F  x   ?  6#  G               C M  q  ? X     Q       Q       Q    X##","#################              ################################################          #########################################","#################              ################################################          #########################################","#################~~~~~~~~~~~~~~################################################~~~~~~~~~~#########################################","##################################################################################################################################","##################################################################################################################################","##################################################################################################################################"]},{"id": "i6","name": "Occhio della Tempesta","theme": "storm","music": "storm","storm": true,"piece": 5,"boss": "engine","seed": 67,"signs": ["L'Occhio della Tempesta: qui nacque il Motore che spezzò il cuore della balena. Aggrappati agli anelli!","Il Motore della Tempesta si nutre di fulmini. Alza i parafulmini quando ci passa sopra!"],"rows": ["                                                                                                ##################################","                                                                                                ##################################","                                                                                                ##################################","                                                                                                ##################################","                                                                                                #                               ##","                                                                                                #                               ##","                                                                      #                         #                               ##","                                                                      #                         #                               ##","                                                                  e*  #                         #               B               ##","                                                                ----- #                         #                               ##","                                                          j M7        #                         #                               ##","                                                         ------       #                         #                               ##","                                                                      #                         #                               ##","                                                                      #            r            #                               ##","                                                r                     #                         #                               ##","                                                                      #                         #                               ##","                  o     o     o     o                                 D                         #                               ##","                                                                      D                         X                              X##","                     *     *     *                                    D                         X           H                  X##","                                          C  c     *    V             D C     ~~~   * ~~~ q  M? X     Q b       Q b       Q b  X##","                                         #########################################################################################","   @  ?   M                              #########################################################################################","###############                          #########################################################################################","###############                          #########################################################################################","###############                          #########################################################################################","###############                          #########################################################################################","###############                          #########################################################################################","###############                          #########################################################################################"]},{"id": "s1","name": "Relitti","theme": "wreck","music": "island","secret": true,"seed": 71,"signs": ["Qui riposano le navi del cielo che la tempesta ha inghiottito. Forse una di loro portava una mappa…"],"rows": ["","","","","","","","","                                          o     o","","","                              *   *  q                      R*","                            -----------                   -----","","                  *   *  q","                -----------                            ---","","   @  ?  M    --                                     C            M   j","#############                                       ####################","#############       c      *      c                 ####################","#########################################           ####################","#########################################           ####################","#########################################           ####################","#########################################           ####################"]},{"id": "s2","name": "Atollo di Cristallo","theme": "crystal","music": "island","secret": true,"seed": 83,"signs": ["L'Atollo di Cristallo appare solo quando la tempesta squarcia le nuvole. Sbrigati a esplorarlo!"],"rows": ["","","","","","","                                                       R*","                                                     -----","","                              o     o","","                         *       *","                        ###","                    *   ###               C  M  c   V","                   ###  ###              ############","               *   ###  ###              ############","              ###  ###  ###              ############","   @  ? M     ###  ###  ###              ############       j   q  *  *","###########   ###  ###  ###              ###############################","###########   ###  ###  ###              ###############################","###########   ###  ###  ###              ###############################","###########   ###  ###  ###~~~~~~~~~~~~~~###############################","###########   ###  ###  ################################################","###########   ###  ###  ################################################"]}];

// ---- 07_data.js ----
// Solenmar — storia, personaggi, dialoghi, scelte e finali. © Roberto Di Flumeri
'use strict';
(() => {
  const SM = window.SM;
  const D = (SM.DATA = SM.DATA || {});

  D.WHO = {
    tock: { name: 'Tock', sprite: 'tock_idle' },
    odra: { name: 'Odra, la timoniera', sprite: 'odra' },
    fumo: { name: 'Fumo, il cartografo', sprite: 'fumo' },
    brunella: { name: 'Brunella, l\'inventrice', sprite: 'brunella' },
    zaffo: { name: 'Zaffo, il mercante', sprite: 'zaffo' },
    lio: { name: 'Lio, il giardiniere', sprite: 'lio' },
    vesper: { name: 'Vesper dell\'Ordine', sprite: 'vesper' },
    sign: { name: 'Cartello', sprite: null },
    page: { name: 'Pagina ritrovata', sprite: 'page' },
    '': { name: '', sprite: null },
  };

  D.characters = [
    { id: 'tock', bio: 'Apprendista cartografo e meccanico. Il suo inchiostro di nuvola rende vere le rotte che disegna.' },
    { id: 'odra', bio: 'Timoniera di Solenmar da trent\'anni. Parla poco, ascolta il respiro della balena.' },
    { id: 'fumo', bio: 'Il vecchio maestro di Tock. Tossisce vapore e ricorda ogni nuvola che abbia mai disegnato.' },
    { id: 'brunella', bio: 'Inventrice dell\'Officina. Ha costruito l\'aliante di Tock con un ombrello e una caldaia.' },
    { id: 'zaffo', bio: 'Mercante di tutto e del contrario di tutto. Sa leggere le mappe rare, a modo suo.' },
    { id: 'lio', bio: 'Il più giovane giardiniere della Serra. Colleziona semi di nuvola e nomi di stelle.' },
    { id: 'vesper', bio: 'Emissaria dell\'Ordine del Vapore. Nessuno sa se sia venuta a chiedere perdono o a prendere qualcosa.' },
  ];

  D.intro = [
    { who: '', text: 'Sopra il mare di nuvole nuota Solenmar, la balena d\'ottone. Sul suo dorso vive una città intera: Mar-Ossa.' },
    { who: '', text: 'Una notte il Motore della Tempesta, costruito dall\'Ordine del Vapore, scagliò un fulmine. Colpì la balena al cuore.' },
    { who: '', text: 'Il Cuore di Solenmar si spezzò in sei frammenti, sparsi su sei isole lontane. Da allora le luci della città si spengono, una dopo l\'altra.' },
    { who: 'odra', text: 'Tock, svegliati. La balena rallenta: senza cuore non saprà più dove andare.' },
    { who: 'fumo', text: 'Solenmar nuota solo lungo le rotte disegnate con l\'inchiostro di nuvola. Se mappi un\'isola, quella rotta diventa vera.' },
    { who: 'odra', text: 'Prendi l\'aliante al Ponte di volo, a sinistra. Raggiungi le isole, disegnane la mappa e riporta i frammenti del cuore.' },
    { who: 'tock', text: 'Una mappa alla volta. Ce la faremo.' },
  ];

  // ---------- isole e rotte ----------
  D.NODES = {
    home: { name: 'Mar-Ossa', x: 46, y: 160 },
    i1: { name: 'Rocca delle Campane', x: 108, y: 108, fl: { len: 4200, movers: 0.2, theme: 'bells' } },
    i2: { name: 'Bosco dei Mantici', x: 176, y: 152, fl: { len: 5000, movers: 0.35, theme: 'grove' } },
    s1: { name: 'Relitti', x: 196, y: 58, secret: true, fl: { len: 5200, movers: 0.4, theme: 'wreck', storm: true } },
    i3: { name: 'Faro Spento', x: 250, y: 100, fl: { len: 5600, movers: 0.4, theme: 'light' } },
    i4: { name: 'Serre Sospese', x: 318, y: 152, fl: { len: 6000, movers: 0.45, drones: 0.2, theme: 'green' } },
    s2: { name: 'Atollo di Cristallo', x: 330, y: 52, secret: true, fl: { len: 5600, movers: 0.45, theme: 'crystal', storm: true } },
    i5: { name: 'Fonderia dell\'Ordine', x: 384, y: 104, fl: { len: 6600, movers: 0.55, drones: 0.7, theme: 'forge' } },
    i6: { name: 'Occhio della Tempesta', x: 420, y: 40, fl: { len: 7200, movers: 0.6, drones: 0.4, theme: 'storm', storm: true, wind: -30 } },
  };
  D.EDGES = [['home', 'i1'], ['i1', 'i2'], ['i2', 'i3'], ['i3', 'i4'], ['i4', 'i5'], ['i5', 'i6'], ['i2', 's1'], ['i4', 's2']];
  D.neighbors = id => D.EDGES.filter(e => e.includes(id)).map(e => (e[0] === id ? e[1] : e[0]));
  D.level = id => D.levels.find(l => l.id === id);
  D.WEATHER = ['Sereno', 'Vento', 'Sereno', 'Tempesta'];
  D.isStorm = sv => sv.weather === 3;
  /** Isole raggiungibili in volo dalla posizione attuale della balena. */
  D.flights = sv => {
    const w = sv.whale, list = D.neighbors(w).filter(n => n !== 'home');
    if (w !== 'home') list.unshift(w);
    return list.filter(n => !D.NODES[n].secret || D.isStorm(sv) || sv.maps[n]);
  };
  /** Dove può andare la balena: casa e isole con la mappa completata. */
  D.whaleTargets = sv => ['home', ...Object.keys(D.NODES).filter(n => n !== 'home' && sv.maps[n] && sv.maps[n].done)];

  // ---------- attrezzi e boss ----------
  D.toolText = {
    grapple: [{ who: 'tock', text: 'Un rampino d\'ottone! Con questo posso agganciarmi agli anelli e superare i burroni.' }, { who: '', text: 'Hai ottenuto il RAMPINO. Premi E vicino a un anello per agganciarti, poi Spazio per lanciarti.' }],
    lantern: [{ who: 'tock', text: 'Una lanterna a vapore. Le ombre non mi faranno più paura.' }, { who: '', text: 'Hai ottenuto la LANTERNA. Illumina il buio e scaccia le ombre che ti si avvicinano.' }],
    key: [{ who: 'tock', text: 'La chiave del vapore! Apre le valvole di tutta l\'Ordine… e di tutta Mar-Ossa.' }, { who: '', text: 'Hai ottenuto la CHIAVE DEL VAPORE. Premi E accanto a una valvola per girarla.' }],
  };
  D.bossHint = {
    spider: 'Tira la fune della campana quando il ragno ci scende sotto.',
    swarm: 'Apri la finestra del soffitto quando lo sciame ci passa sotto.',
    guardian: 'Apri il vapore quando il guardiano cammina sullo sfiato.',
    plant: 'Rovescia il serbatoio quando la pianta spunta accanto.',
    hammer: 'Apri il tubo del vapore quando il maglio ci passa sopra.',
    engine: 'Alza il parafulmine quando il motore ci passa sopra.',
  };

  // ---------- frammenti del cuore ----------
  D.pieceScene = [
    [{ who: 'tock', text: 'Il primo frammento! È caldo, batte ancora piano.' }, { who: 'odra', text: 'L\'ho sentito anch\'io dal timone: la balena ha respirato più a fondo. L\'Officina di Brunella si è riaccesa!' }],
    [{ who: 'tock', text: 'Secondo frammento. Il bosco adesso respira con la luce.' }, { who: 'odra', text: 'Il Mercato ha riaperto le serrande. Zaffo ti cercava già: dice di aver «qualcosa di raro» per te.' }],
    [{ who: 'tock', text: 'Il faro si è riacceso! E il terzo frammento è mio.' }, { who: 'fumo', text: 'L\'Osservatorio è di nuovo vivo. Da lassù si possono attendere le tempeste… e le isole che solo le tempeste mostrano.' }],
    [{ who: 'tock', text: 'L\'acqua torna a scorrere nelle serre. Quarto frammento!' }, { who: 'lio', text: 'La Serra di Mar-Ossa è accesa! Se trovi semi di nuvola, portameli: ne faccio un giardino.' }],
    [{ who: 'tock', text: 'Il maglio si è fermato. Quinto frammento: ne manca solo uno.' }, { who: 'fumo', text: 'L\'Archivio è aperto. Lì custodiamo le rotte più veloci: mettiti alla prova, se ti va.' }],
    [{ who: 'tock', text: 'Il Motore della Tempesta tace. Ho l\'ultimo frammento!' }, { who: 'odra', text: 'Torna subito. Alla Camera del Cuore, all\'estrema destra della città: è ora di ridare il cuore a Solenmar.' }],
  ];

  // ---------- le scelte di Vesper: aiutare o opporsi all'Ordine del Vapore ----------
  D.CHOICES = {
    c1: {
      after: 3,
      lines: [{ who: 'vesper', text: 'Sono Vesper, dell\'Ordine del Vapore. So cosa pensate di noi, e in parte avete ragione.' }, { who: 'vesper', text: 'Le tue mappe sono le migliori del cielo, Tock. Dammene una copia: le navi dell\'Ordine potranno pattugliare le rotte e nessuno si perderà più.' }],
      q: 'Consegni le tue mappe all\'Ordine?',
      help: { label: 'Consegna le mappe', lines: [{ who: 'vesper', text: 'Grazie. Non lo dimenticherò: i droni dell\'Ordine saranno… più gentili con te.' }] },
      oppose: { label: 'Tieni le mappe per Mar-Ossa', lines: [{ who: 'vesper', text: 'Capisco. Le rotte sono vostre. Ma il cielo è grande, e l\'Ordine ha pazienza.' }] },
    },
    c2: {
      after: 4,
      lines: [{ who: 'vesper', text: 'L\'acqua delle serre è tornata. L\'Ordine ne ha bisogno per le caldaie: una pompa, solo una, collegata alla Serra.' }, { who: 'lio', text: 'Ma è l\'acqua dei miei semi!' }],
      q: 'Lasci che l\'Ordine colleghi la sua pompa alla Serra?',
      help: { label: 'Permetti la pompa', lines: [{ who: 'vesper', text: 'Le caldaie dell\'Ordine ripartiranno. Lio avrà acqua a sufficienza, te lo prometto.' }, { who: 'lio', text: '…Speriamo.' }] },
      oppose: { label: 'L\'acqua resta alla Serra', lines: [{ who: 'lio', text: 'Grazie, Tock! I semi ti ringraziano. Anche se non parlano.' }, { who: 'vesper', text: 'L\'Ordine troverà altra acqua. O altri modi.' }] },
    },
    c3: {
      after: 5,
      lines: [{ who: 'vesper', text: 'Ascoltami bene. Il Motore della Tempesta non doveva colpire la balena. Doveva domare le tempeste.' }, { who: 'vesper', text: 'Quando lo fermerai, non distruggerlo. Lascia che l\'Ordine lo ripari: niente più tempeste, mai più.' }],
      q: 'Che ne farai del Motore della Tempesta?',
      help: { label: 'Lascialo all\'Ordine', lines: [{ who: 'vesper', text: 'Allora il cielo avrà finalmente un padrone gentile. O almeno spero.' }] },
      oppose: { label: 'Lo smonterai pezzo per pezzo', lines: [{ who: 'vesper', text: 'Forse hai ragione tu. Le tempeste fanno anche crescere le isole nuove…' }] },
    },
  };
  D.pendingChoice = sv => {
    const n = sv.pieces.filter(Boolean).length;
    for (const k of ['c1', 'c2', 'c3']) if (n >= D.CHOICES[k].after && !sv.choices[k]) return k;
    return null;
  };

  D.ENDINGS = {
    ordine: {
      title: 'L\'Arca del Vapore',
      lines: [{ who: '', text: 'Il cuore torna a battere. Solenmar apre gli occhi, e sul suo dorso si accendono le fornaci dell\'Ordine.' }, { who: 'vesper', text: 'Le tempeste sono domate, le rotte sorvegliate. Nessuno si perderà più nel cielo.' }, { who: 'odra', text: 'La balena è viva e la città è sicura. Ma da stanotte non canta più.' }, { who: '', text: 'Tock diventa Cartografo Maggiore dell\'Ordine. Le sue mappe guidano mille navi d\'ottone… e qualche volta, di notte, sogna rotte che nessuno conosce.' }],
    },
    libero: {
      title: 'Il Cielo Libero',
      lines: [{ who: '', text: 'Il cuore torna a battere. Solenmar canta, e il suo canto spazza via le ultime nuvole nere.' }, { who: 'vesper', text: 'L\'Ordine si è sciolto. Credo che resterò qui, se Mar-Ossa mi vuole.' }, { who: 'fumo', text: 'Guarda, Tock: nuove isole all\'orizzonte. Nessuno le ha mai disegnate.' }, { who: '', text: 'La balena punta verso cieli inesplorati. Tock apre un quaderno nuovo. La prima pagina è bianca, e bellissima.' }],
    },
    patto: {
      title: 'Il Patto del Vapore',
      lines: [{ who: '', text: 'Il cuore torna a battere. Solenmar riprende a nuotare, scortata da tre navi d\'ottone dell\'Ordine.' }, { who: 'vesper', text: 'Un patto, allora: le rotte a Mar-Ossa, le caldaie all\'Ordine, il cielo a tutti.' }, { who: 'odra', text: 'Non è perfetto. Ma le cose vive raramente lo sono.' }, { who: '', text: 'Tock disegna la prima mappa condivisa tra la città e l\'Ordine. Fumo dice che è la più difficile che abbia mai visto. E la più bella.' }],
    },
  };
  D.endingFor = sv => { const h = ['c1', 'c2', 'c3'].filter(c => sv.choices[c] === 'help').length; return h === 3 ? 'ordine' : h === 0 ? 'libero' : 'patto'; };

  // ---------- pagine del diario e mappe rare ----------
  D.pages = {
    'i1-0': { title: 'La prima campana', text: 'Le campane della Rocca suonavano per avvisare le navi del cielo. Quando suonavano tutte insieme, la balena rispondeva cantando.' },
    'i2-0': { title: 'I mantici', text: 'Il bosco respira grazie a mantici grandi come case. Nessuno ricorda chi li abbia costruiti: forse la balena stessa, quando era giovane.' },
    'i2-1': { title: 'Appunti di Fumo, 1', text: '«L\'inchiostro di nuvola non mente: ciò che disegni con cura diventa strada. Ciò che disegni di fretta diventa nebbia.»' },
    'i3-0': { title: 'Il guardiano del faro', text: 'Il Guardiano a Molla fu costruito per tenere acceso il faro. Quando la luce si spense, continuò a fare la ronda. Al buio.' },
    'i3-1': { title: 'Appunti di Fumo, 2', text: '«Il cuore di Solenmar è fatto di corallo e ingranaggi. Si dice che batta al ritmo delle rotte che la balena conosce.»' },
    'i4-0': { title: 'Le serre', text: 'Ogni seme di nuvola, se annaffiato con pioggia d\'alta quota, diventa un piccolo cumulo. Lio ne ha già battezzati diciassette.' },
    'i5-0': { title: 'Registro dell\'Ordine', text: '«Progetto Motore della Tempesta: raccogliere l\'energia dei fulmini per le fornaci. Rischio per la fauna del cielo: trascurabile.» Qualcuno ha cerchiato «trascurabile» in rosso.' },
    'i5-1': { title: 'Lettera di Vesper', text: '«Ho chiesto di fermare il collaudo. Mi hanno risposto che una balena non ha voce in capitolo. Si sbagliavano: ha la voce più grande del cielo.»' },
    'i6-0': { title: 'Il primo fulmine', text: 'Il fulmine che spezzò il cuore non era rivolto alla balena. Cercava il metallo più grande del cielo. Solenmar era lì, a proteggere la città.' },
    's1-0': { title: 'Diario di bordo', text: 'Nave «Allodola», ultimo giorno: la tempesta ci spinge verso un\'isola che non esiste sulle carte. Se qualcuno trova questo diario, la mappa è nella stiva.' },
    's2-0': { title: 'Il canto del cristallo', text: 'L\'atollo vibra quando la balena canta. Fumo sostiene che sia nato da una nota rimasta impigliata tra le nuvole.' },
  };
  const pageIds = {};
  D.pageFor = key => {
    if (pageIds[key]) return D.pages[pageIds[key]];
    const [id] = key.split(':'), lv = D.level(id); let n = 0;
    for (let y = 0; y < lv.rows.length; y++) for (let x = 0; x < lv.rows[y].length; x++) if (lv.rows[y][x] === 'j') { pageIds[id + ':' + x + ',' + y] = id + '-' + n; n++; }
    const pid = pageIds[key] || id + '-0';
    return Object.assign({ id: pid }, D.pages[pid] || { title: 'Pagina strappata', text: 'Le parole sono sbiadite.' });
  };
  D.pageList = () => Object.keys(D.pages);
  D.rareLore = {
    i2: { title: 'Carta dei venti alti', text: 'Mostra le correnti calde sopra il bosco. Zaffo giura che valga una fortuna.', cogs: 30 },
    i4: { title: 'Carta delle piogge', text: 'Segna le nuvole che piovono acqua dolce. Lio la vorrebbe appesa in Serra.', cogs: 30 },
    s1: { title: 'Carta dell\'Allodola', text: 'La rotta segreta di una nave scomparsa. Porta a un cielo dove le tempeste dormono.', cogs: 40 },
    s2: { title: 'Carta di cristallo', text: 'Trasparente come il ghiaccio: la si legge solo controluce, e indica dove nascono le isole nuove.', cogs: 40 },
  };

  // ---------- aliante: miglioramenti ----------
  D.UPG = {
    speed: { name: 'Eliche di velocità', desc: 'Più velocità massima in picchiata e in volo.' },
    lift: { name: 'Ali di seta di nuvola', desc: 'Più portanza e quota massima più alta.' },
    wind: { name: 'Stabilizzatori', desc: 'Il vento e le correnti fredde ti spostano meno.' },
  };
  D.upgCost = lv => ({ cogs: [20, 40, 70][lv], springs: [1, 1, 2][lv] });

  // ---------- prove a tempo (classifica condivisa su AIForge) ----------
  D.TRIALS = {
    r1: { name: 'Brezza di Mar-Ossa', desc: 'Percorso facile tra le campane, ideale per imparare le correnti.' },
    r2: { name: 'Gola dei Mantici', desc: 'Vento contrario, creature e correnti fredde.' },
    r3: { name: 'Occhio di Tempesta', desc: 'Tempesta, droni e vento forte: solo per piloti esperti.' },
  };

  // ---------- dialoghi dei distretti ----------
  const pc = sv => sv.pieces.filter(Boolean).length;
  D.npcHasNews = (sv, id) => {
    if (id === 'timone') return D.whaleTargets(sv).some(n => n !== sv.whale && !sv.seen['moved:' + n]);
    if (id === 'mercato') return sv.rare.some(r => !sv.read[r]);
    if (id === 'serra') return sv.seeds > 0 && !sv.quests.lio;
    if (id === 'officina') return ['speed', 'lift', 'wind'].some(k => sv.upg[k] < 3 && sv.cogs >= D.upgCost(sv.upg[k]).cogs && sv.springs >= D.upgCost(sv.upg[k]).springs);
    return false;
  };
  D.talk = {
    timone: sv => {
      const done = Object.keys(sv.maps).filter(k => sv.maps[k].done).length;
      if (!done) return [{ who: 'odra', text: 'La balena può nuotare solo verso isole già mappate. Completa la mappa di un\'isola e potrò portarla fin lì.' }];
      return [{ who: 'odra', text: 'Dove portiamo Solenmar? Dalla nuova posizione potrai raggiungere in volo le isole vicine.' }];
    },
    carto: sv => [{ who: 'fumo', text: pc(sv) < 6 ? 'Ogni isola mappata è una rotta in più. Ricorda: tutte le pietre di rilievo, e almeno tre quarti dell\'isola esplorata.' : 'Hai disegnato il cielo intero, ragazzo. Sono fiero di te.' }],
    officina: () => [{ who: 'brunella', text: 'Ingranaggi e molle: portameli e l\'aliante volerà più veloce, più in alto e più stabile.' }],
    mercato: sv => [{ who: 'zaffo', text: sv.rare.length ? 'Una mappa rara! Lascia fare a Zaffo: la decifro e ti pago il giusto. Più o meno.' : 'Compro, vendo, scambio. Le mappe rare le pago bene, se ne trovi.' }],
    osserv: sv => [{ who: 'fumo', text: 'Da qui si legge il cielo. ' + (D.isStorm(sv) ? 'C\'è tempesta: le isole segrete sono visibili dalla carta del Ponte di volo!' : 'Se aspetti la tempesta, appariranno isole che col sereno non si vedono.') }],
    serra: sv => [{ who: 'lio', text: sv.quests.lio ? 'Il giardino di nuvole cresce! Grazie ancora, Tock.' : `Ho bisogno di 5 semi di nuvola per il giardino. Ne hai trovati ${sv.seeds}.` }],
    archivio: () => [{ who: 'fumo', text: 'Le prove a tempo: rotte fisse, aliante di serie, solo il tuo talento. Nella versione su AIForge i tempi finiscono in classifica.' }],
  };
})();

// ---- 08_ui.js ----
// Solenmar — interfaccia: HUD, dialoghi, menu navigabili da tastiera e touch, carta delle rotte, mappe, diario, controlli touch.
// © Roberto Di Flumeri
'use strict';
(() => {
  const SM = window.SM, G = SM.G, esc = SM.esc;
  const UI = (SM.UI = {});
  let root, stage, hud, toasts, layer, touch;
  const stack = [];
  const icons = {};
  UI.icon = (name, cls = '') => {
    if (!icons[name]) { const s = G.size(name); icons[name] = s ? s.cv.toDataURL() : ''; }
    return `<img class="sm-ico ${cls}" src="${icons[name]}" alt="">`;
  };
  const h = (tag, cls, html) => { const e = document.createElement(tag); if (cls) e.className = cls; if (html != null) e.innerHTML = html; return e; };

  UI.init = el => {
    root = el; root.classList.add('sm');
    root.innerHTML = '<div class="sm-stage"><canvas class="sm-canvas" width="480" height="270"></canvas><div class="sm-hud"></div><div class="sm-toasts"></div><div class="sm-touch"></div><div class="sm-layer"></div></div><p class="sm-copy">© Roberto Di Flumeri</p>';
    stage = root.querySelector('.sm-stage'); hud = root.querySelector('.sm-hud'); toasts = root.querySelector('.sm-toasts'); layer = root.querySelector('.sm-layer'); touch = root.querySelector('.sm-touch');
    buildTouch();
    window.addEventListener('keydown', onKey, true);
    const resize = () => {
      const r = root.getBoundingClientRect(), w = r.width, hgt = r.height || w * 9 / 16;
      const s = Math.min(w / 480, hgt / 270);
      stage.style.width = Math.floor(480 * s) + 'px'; stage.style.height = Math.floor(270 * s) + 'px';
      stage.style.setProperty('--u', s + 'px');
    };
    window.addEventListener('resize', resize); new ResizeObserver(resize).observe(root); resize();
    return root.querySelector('.sm-canvas');
  };
  UI.setMode = m => { root.dataset.mode = m; };

  // ---------- pila delle finestre modali ----------
  UI.open = (el, o = {}) => {
    const item = { el, o }; stack.push(item); layer.appendChild(el);
    SM.Input.enabled = false; SM.Input.clear();
    requestAnimationFrame(() => el.classList.add('in'));
    return { close: (v) => UI.close(item, v) };
  };
  UI.close = (item, v) => {
    const i = stack.indexOf(item); if (i < 0) return;
    stack.splice(i, 1); item.el.remove();
    if (!stack.length) { SM.Input.enabled = true; SM.Input.clear(); }
    if (item.o.done) item.o.done(v);
  };
  UI.busy = () => stack.length > 0;
  /** Chiude la finestra in cima (tasto Indietro di Android). */
  UI.back = () => { const t = stack[stack.length - 1]; if (!t) return false; if (t.o.cancel !== false) { SM.Audio.sfx('back'); UI.close(t, null); } return true; };
  function onKey(e) {
    const t = stack[stack.length - 1]; if (!t || SM.focus === false) return;
    if (e.target && /INPUT|TEXTAREA|SELECT/.test(e.target.tagName) && e.target.type !== 'range') return;
    const k = e.code;
    const map = { ArrowUp: 'up', KeyW: 'up', ArrowDown: 'down', KeyS: 'down', ArrowLeft: 'left', KeyA: 'left', ArrowRight: 'right', KeyD: 'right', Enter: 'ok', Space: 'ok', KeyE: 'ok', KeyX: 'ok', KeyJ: 'ok', KeyZ: 'ok', Escape: 'back', Backspace: 'back', KeyP: 'back', KeyM: 'back' };
    const a = map[k]; if (!a) return;
    e.preventDefault(); e.stopPropagation();
    if (e.repeat && a === 'ok') return;
    if (t.o.key) t.o.key(a);
  }

  // ---------- notifiche ----------
  UI.toast = (msg, kind = '', secs = 2.6) => {
    const e = h('div', 'sm-toast ' + kind, esc(msg)); toasts.appendChild(e);
    while (toasts.children.length > 3) toasts.firstChild.remove();
    setTimeout(() => e.classList.add('out'), secs * 1000); setTimeout(() => e.remove(), secs * 1000 + 400);
  };

  // ---------- ritratti ----------
  function portrait(who) {
    const w = SM.DATA.WHO[who] || SM.DATA.WHO[''];
    if (!w.sprite) return null;
    const s = G.size(w.sprite), cv = document.createElement('canvas'); cv.width = 16; cv.height = 16; cv.className = 'sm-portrait';
    cv.getContext('2d').drawImage(s.cv, Math.floor((16 - s.w) / 2), 0, s.w, Math.min(16, s.h), Math.floor((16 - s.w) / 2), 0, s.w, Math.min(16, s.h));
    return cv;
  }

  // ---------- dialoghi ----------
  UI.say = lines => new Promise(res => {
    if (!lines || !lines.length) return res();
    const box = h('div', 'sm-modal sm-dialog'); let i = 0, shown = 0, timer = null, full = '';
    const body = h('div', 'sm-dlg-body'), name = h('div', 'sm-dlg-name'), text = h('div', 'sm-dlg-text'), more = h('div', 'sm-dlg-more', '▼');
    const pic = h('div', 'sm-dlg-pic');
    body.append(name, text, more); box.append(pic, body);
    const show = () => {
      const l = lines[i], w = SM.DATA.WHO[l.who] || SM.DATA.WHO[''];
      name.textContent = w.name; name.style.display = w.name ? '' : 'none';
      pic.innerHTML = ''; const p = portrait(l.who); if (p) pic.appendChild(p); pic.style.display = p ? '' : 'none';
      box.classList.toggle('narr', !l.who);
      full = l.text; shown = 0; text.textContent = ''; more.style.visibility = 'hidden';
      clearInterval(timer);
      timer = setInterval(() => { shown += 2; text.textContent = full.slice(0, shown); if (shown % 6 === 0) SM.Audio.sfx('write'); if (shown >= full.length) { clearInterval(timer); more.style.visibility = 'visible'; } }, 22);
    };
    const next = () => {
      if (shown < full.length) { shown = full.length; text.textContent = full; clearInterval(timer); more.style.visibility = 'visible'; return; }
      SM.Audio.sfx('ui'); i++;
      if (i >= lines.length) { clearInterval(timer); handle.close(); } else show();
    };
    box.addEventListener('pointerup', next);
    const handle = UI.open(box, { key: a => { if (a === 'ok') next(); else if (a === 'back') { clearInterval(timer); handle.close(); } }, done: () => res() });
    show();
  });

  // ---------- menu generico a elenco ----------
  /** items: [{ label, sub, value, disabled, right, icon }] → Promise(valore | null) */
  UI.menu = (o) => new Promise(res => {
    const box = h('div', 'sm-modal sm-menu ' + (o.cls || ''));
    if (o.title) box.appendChild(h('h2', 'sm-title', esc(o.title)));
    if (o.html) box.appendChild(h('div', 'sm-menu-text', o.html));
    else if (o.text) box.appendChild(h('p', 'sm-menu-text', esc(o.text)));
    const list = h('div', 'sm-list'); box.appendChild(list);
    const btns = [];
    (o.items || []).forEach((it) => {
      const b = h('button', 'sm-item' + (it.disabled ? ' off' : ''), `${it.icon ? UI.icon(it.icon) : ''}<span class="l">${esc(it.label)}${it.sub ? `<small>${esc(it.sub)}</small>` : ''}</span>${it.right ? `<span class="r">${it.right}</span>` : ''}`);
      b.type = 'button';
      b.addEventListener('click', () => pick(btns.indexOf(b)));
      b.addEventListener('pointerenter', () => focus(btns.indexOf(b)));
      list.appendChild(b); btns.push(b);
    });
    if (o.cancel !== false) { const b = h('button', 'sm-item back', `<span class="l">${esc(o.backLabel || 'Indietro')}</span>`); b.type = 'button'; b.addEventListener('click', () => { SM.Audio.sfx('back'); handle.close(null); }); list.appendChild(b); btns.push(b); }
    let f = Math.max(0, (o.items || []).findIndex(it => !it.disabled));
    const focus = i => { f = i; btns.forEach((b, k) => b.classList.toggle('focus', k === f)); btns[f] && btns[f].scrollIntoView({ block: 'nearest' }); };
    const pick = i => {
      const it = (o.items || [])[i];
      if (!it) { SM.Audio.sfx('back'); return handle.close(null); }
      if (it.disabled) { SM.Audio.sfx('back'); if (it.why) UI.toast(it.why); return; }
      SM.Audio.sfx('ui'); handle.close(it.value !== undefined ? it.value : i);
    };
    const handle = UI.open(box, {
      cancel: o.cancel,
      key: a => { if (a === 'up') focus((f - 1 + btns.length) % btns.length); else if (a === 'down') focus((f + 1) % btns.length); else if (a === 'ok') pick(f); else if (a === 'back' && o.cancel !== false) { SM.Audio.sfx('back'); handle.close(null); } },
      done: v => res(v === undefined ? null : v),
    });
    focus(f);
  });
  UI.confirm = (title, text, yes = 'Sì', no = 'No') => UI.menu({ title, text, items: [{ label: yes, value: true }, { label: no, value: false }], cancel: false }).then(v => v === true);

  // ---------- HUD ----------
  let hudKey = '';
  const setHud = html => { if (html !== hudKey) { hudKey = html; hud.innerHTML = html; } };
  const hearts = (n, max) => { let s = ''; for (let i = 0; i < max; i++) s += UI.icon(i < n ? 'hp' : 'hp0', 'hp'); return s; };
  UI.islandHud = (on, m) => {
    if (!on) return setHud('');
    const sv = m.sv, L = m.L, pct = Math.round(m.mapPct() * 100), sd = L.surveys.filter(s => s.done).length;
    const tools = ['grapple', 'lantern', 'key'].filter(t => sv.tools[t]).map(t => UI.icon('t_' + t)).join('');
    setHud(`<div class="sm-hud-row"><span class="hh">${hearts(m.hearts, sv.hearts)}</span><span>${UI.icon('cog')}${sv.cogs}</span><span>${UI.icon('spring')}${sv.springs}</span><span class="tools">${tools}</span></div>
      <div class="sm-hud-row right"><b>${esc(m.def.name)}</b><span class="${m.map.done ? 'gold' : ''}">Mappa ${pct}% · rilievi ${sd}/${L.surveys.length}${m.map.done ? ' ✓' : ''}</span></div>`);
  };
  UI.flightHud = (on, m) => {
    if (!on) return setHud('');
    const c = m.c, st = m.st, prog = Math.min(1, st.x / c.finish);
    const left = m.o.trial ? `<span class="time">${SM.fmtTime(Math.round(st.tick * 1000 / 60) + st.missed * 3000)}</span>${st.missed ? `<span class="warn">+${st.missed * 3}s</span>` : ''}` : `<span class="hh">${hearts(m.integrity, m.o.integrity || 3)}</span>`;
    setHud(`<div class="sm-hud-row">${left}<span>Anelli ${st.ring - st.missed}/${c.rings.length}</span></div>
      <div class="sm-hud-row right"><b>${esc(m.o.title || '')}</b><span class="bar"><i style="width:${(prog * 100).toFixed(1)}%"></i></span></div>`);
  };
  UI.cityHud = (on, m) => {
    if (!on) return setHud('');
    const sv = m.sv, np = sv.pieces.filter(Boolean).length;
    setHud(`<div class="sm-hud-row"><span>${UI.icon('heartpiece')}${np}/6</span><span>${UI.icon('cog')}${sv.cogs}</span><span>${UI.icon('spring')}${sv.springs}</span></div>
      <div class="sm-hud-row right"><b>Mar-Ossa</b><span>${SM.DATA.WEATHER[sv.weather]} · balena: ${esc(SM.DATA.NODES[sv.whale].name)}</span></div>`);
  };
  UI.clearHud = () => setHud('');

  // ---------- carta delle rotte (Ponte di volo e Timone) ----------
  /** mode 'fly': sceglie un'isola da raggiungere in volo; mode 'whale': sceglie dove portare la balena. */
  UI.chart = (sv, mode) => new Promise(res => {
    const D = SM.DATA, box = h('div', 'sm-modal sm-chart');
    box.appendChild(h('h2', 'sm-title', mode === 'fly' ? 'Ponte di volo — scegli la rotta' : 'Timone — dove portiamo Solenmar?'));
    const cv = document.createElement('canvas'); cv.width = 480; cv.height = 200; cv.className = 'sm-chart-cv'; box.appendChild(cv);
    const info = h('div', 'sm-chart-info'); box.appendChild(info);
    const row = h('div', 'sm-chart-btns'); box.appendChild(row);
    const go = h('button', 'sm-item', '<span class="l">Parti</span>'), back = h('button', 'sm-item back', '<span class="l">Indietro</span>');
    row.append(go, back);
    const options = mode === 'fly' ? D.flights(sv) : D.whaleTargets(sv).filter(n => n !== sv.whale);
    const storm = D.isStorm(sv);
    let f = 0;
    const visible = n => !D.NODES[n].secret || storm || sv.maps[n];
    const draw = () => {
      const c = cv.getContext('2d'), t = performance.now() / 1000;
      c.fillStyle = '#e8d6b0'; c.fillRect(0, 0, 480, 200);
      c.fillStyle = 'rgba(160,120,70,.15)'; for (let i = 0; i < 480; i += 24) c.fillRect(i, 0, 1, 200); for (let i = 0; i < 200; i += 24) c.fillRect(0, i, 480, 1);
      if (storm) { c.fillStyle = 'rgba(60,60,110,.18)'; c.fillRect(0, 0, 480, 200); }
      for (const [a, b] of D.EDGES) {
        if (!visible(a) || !visible(b)) continue;
        const A = D.NODES[a], B = D.NODES[b], real = (a === 'home' || (sv.maps[a] && sv.maps[a].done)) && (b === 'home' || (sv.maps[b] && sv.maps[b].done));
        c.strokeStyle = real ? '#8f2a25' : 'rgba(85,54,32,.6)'; c.lineWidth = real ? 2 : 1; c.setLineDash(real ? [] : [4, 4]);
        c.beginPath(); c.moveTo(A.x, A.y); c.lineTo(B.x, B.y); c.stroke();
      }
      c.setLineDash([]);
      for (const id in D.NODES) {
        if (!visible(id)) continue;
        const n = D.NODES[id], lv = id !== 'home' && D.level(id), m = sv.maps[id];
        const ok = options.includes(id), sel = options[f] === id;
        c.fillStyle = id === 'home' ? '#c8443a' : n.secret ? '#7a6fd0' : '#7a5233';
        c.beginPath(); c.arc(n.x, n.y, sel ? 9 : 7, 0, 7); c.fill();
        if (m && m.done) { c.strokeStyle = '#d9a441'; c.lineWidth = 2; c.beginPath(); c.arc(n.x, n.y, 10, 0, 7); c.stroke(); }
        if (lv && lv.piece !== undefined && sv.pieces[lv.piece]) G.draw(c, 'heartpiece', n.x + 6, n.y - 18);
        if (sel) { c.strokeStyle = `rgba(200,68,58,${0.5 + Math.sin(t * 6) * 0.4})`; c.lineWidth = 2; c.beginPath(); c.arc(n.x, n.y, 14, 0, 7); c.stroke(); }
        c.font = 'bold 8px monospace'; c.textAlign = 'center'; c.fillStyle = ok ? '#2a1622' : 'rgba(42,22,34,.45)'; c.fillText(n.name, n.x, n.y + 20);
      }
      const W = D.NODES[sv.whale];
      c.fillStyle = '#3e4a6b'; c.beginPath(); c.ellipse(W.x - 16, W.y - 12, 12, 5, 0, 0, 7); c.fill(); c.fillRect(W.x - 30, W.y - 15, 6, 6);
      c.fillStyle = '#2a1622'; c.font = '8px monospace'; c.textAlign = 'left'; c.fillText('Tempo: ' + D.WEATHER[sv.weather], 8, 192);
      c.fillText('© Roberto Di Flumeri', 370, 192);
    };
    const upd = () => {
      const id = options[f];
      if (!id) { info.innerHTML = mode === 'fly' ? 'Nessuna rotta disponibile.' : 'Nessuna isola mappata dove portare la balena. Completa la mappa di un\'isola!'; go.classList.add('off'); return; }
      go.classList.remove('off');
      const n = D.NODES[id], m = sv.maps[id], lv = D.level(id);
      const bits = [];
      if (lv) bits.push(m && m.done ? 'mappa completa' : m ? 'mappa in corso' : 'inesplorata');
      if (lv && lv.piece !== undefined) bits.push(sv.pieces[lv.piece] ? 'frammento recuperato' : 'frammento del cuore');
      if (n.secret) bits.push('isola segreta');
      if (mode === 'fly' && (n.fl.storm || D.isStorm(sv))) bits.push('volo in tempesta');
      info.innerHTML = `<b>${esc(n.name)}</b> — ${esc(bits.join(' · '))}`;
    };
    const hit = e => { const r = cv.getBoundingClientRect(), x = (e.clientX - r.left) * 480 / r.width, y = (e.clientY - r.top) * 200 / r.height; let best = -1, bd = 20; options.forEach((id, i) => { const n = D.NODES[id], d = Math.hypot(n.x - x, n.y - y); if (d < bd) { bd = d; best = i; } }); return best; };
    cv.addEventListener('click', e => { const i = hit(e); if (i >= 0) { if (i === f) choose(); else { f = i; SM.Audio.sfx('ui'); upd(); } } });
    const choose = () => { if (!options[f]) return; SM.Audio.sfx('ui'); handle.close(options[f]); };
    go.addEventListener('click', choose); back.addEventListener('click', () => handle.close(null));
    const timer = setInterval(draw, 50);
    const handle = UI.open(box, {
      key: a => { if (a === 'left' || a === 'up') { f = (f - 1 + options.length) % Math.max(1, options.length); SM.Audio.sfx('ui'); upd(); } else if (a === 'right' || a === 'down') { f = (f + 1) % Math.max(1, options.length); SM.Audio.sfx('ui'); upd(); } else if (a === 'ok') choose(); else if (a === 'back') handle.close(null); },
      done: v => { clearInterval(timer); res(v || null); },
    });
    draw(); upd();
  });

  // ---------- mappa disegnata di un'isola ----------
  UI.mapView = (def, mapState, player) => new Promise(res => {
    const L = SM.Island.parse(def), box = h('div', 'sm-modal sm-mapview');
    box.appendChild(h('h2', 'sm-title', 'Mappa — ' + def.name));
    const sc = Math.max(1, Math.min(4, Math.floor(Math.min(440 / L.w, 170 / L.h))));
    const cv = document.createElement('canvas'); cv.width = L.w * sc + 8; cv.height = L.h * sc + 8; cv.className = 'sm-map-cv'; box.appendChild(cv);
    const c = cv.getContext('2d');
    c.fillStyle = '#e8d6b0'; c.fillRect(0, 0, cv.width, cv.height);
    const cells = mapState ? mapState.cells : {};
    const drawn = (x, y) => cells[((x / 8) | 0) + ',' + ((y / 8) | 0)];
    for (let y = 0; y < L.h; y++) for (let x = 0; x < L.w; x++) {
      if (!drawn(x, y)) { c.fillStyle = 'rgba(160,140,110,.35)'; if ((x + y) % 3 === 0) c.fillRect(4 + x * sc, 4 + y * sc, sc, sc); continue; }
      const ch = L.tile(x, y);
      c.fillStyle = ch === '#' ? '#553620' : ch === '-' ? '#a37a3d' : ch === '~' ? '#c8443a' : 'rgba(255,248,230,1)';
      c.fillRect(4 + x * sc, 4 + y * sc, sc, sc);
    }
    const dot = (x, y, col, r = 2) => { c.fillStyle = col; c.beginPath(); c.arc(4 + x / 16 * sc, 4 + y / 16 * sc, r + sc / 2, 0, 7); c.fill(); };
    L.surveys.forEach(s => { if (drawn(s.x / 16, s.y / 16) || (mapState && mapState.survey[s.idx])) dot(s.x + 8, s.y + 8, mapState && mapState.survey[s.idx] ? '#2f8f6a' : '#d9a441'); });
    if (L.start) dot(L.start.x, L.start.y, '#c8443a');
    if (player) dot(player.x + 4, player.y + 7, '#4d77c9', 3);
    const L2 = Object.keys(L.explorable).length, n = Object.keys(L.explorable).filter(k => cells[k]).length;
    const sd = L.surveys.filter(s => mapState && mapState.survey[s.idx]).length;
    box.appendChild(h('p', 'sm-menu-text', `Esplorata: ${L2 ? Math.round(n / L2 * 100) : 0}% (serve il 75%) · Pietre di rilievo: ${sd}/${L.surveys.length} · ${mapState && mapState.done ? '<b class="gold">Mappa completata: la rotta è reale!</b>' : 'Mappa incompleta'}`));
    box.appendChild(h('p', 'sm-legend', '<i style="background:#c8443a"></i>approdo <i style="background:#4d77c9"></i>Tock <i style="background:#d9a441"></i>pietra da rilevare <i style="background:#2f8f6a"></i>pietra rilevata'));
    const b = h('button', 'sm-item back', '<span class="l">Chiudi</span>'); b.addEventListener('click', () => handle.close()); box.appendChild(b);
    const handle = UI.open(box, { key: a => { if (a === 'ok' || a === 'back') handle.close(); }, done: () => res() });
  });

  // ---------- diario ----------
  UI.journal = async (sv) => {
    const D = SM.DATA;
    for (;;) {
      const tab = await UI.menu({ title: 'Diario di Tock', items: [
        { label: 'Pagine ritrovate', sub: `${sv.journal.length}/${D.pageList().length}`, value: 'pages' },
        { label: 'Personaggi', sub: 'Chi abita Mar-Ossa', value: 'chars' },
        { label: 'Mappe rare', sub: `${sv.rare.length}/4`, value: 'rare' },
        { label: 'Mappe delle isole', sub: `${Object.keys(sv.maps).filter(k => sv.maps[k].done).length}/8 completate`, value: 'maps' },
      ] });
      if (!tab) return;
      if (tab === 'pages') {
        const items = D.pageList().map(id => sv.journal.includes(id) ? { label: D.pages[id].title, value: id } : { label: '???', sub: 'Pagina non ancora trovata', disabled: true });
        const id = await UI.menu({ title: 'Pagine ritrovate', items, cls: 'tall' });
        if (id) await UI.say([{ who: 'page', text: '«' + D.pages[id].title + '» — ' + D.pages[id].text }]);
      } else if (tab === 'chars') {
        const met = c => c.id === 'tock' || c.id === 'odra' || c.id === 'fumo' || (c.id === 'brunella' && sv.pieces.filter(Boolean).length >= 1) || (c.id === 'zaffo' && sv.pieces.filter(Boolean).length >= 2) || (c.id === 'lio' && sv.pieces.filter(Boolean).length >= 4) || (c.id === 'vesper' && sv.choices.c1);
        const items = D.characters.map(c => met(c) ? { label: D.WHO[c.id].name, sub: c.bio, icon: D.WHO[c.id].sprite, value: c.id } : { label: '???', sub: 'Non ancora incontrato', disabled: true });
        await UI.menu({ title: 'Personaggi', items, cls: 'tall' });
      } else if (tab === 'rare') {
        const items = Object.keys(D.rareLore).map(id => sv.rare.includes(id) ? { label: D.rareLore[id].title, sub: sv.read[id] ? D.rareLore[id].text : 'Da far decifrare a Zaffo, al Mercato', icon: 'raremap', value: id } : { label: '???', sub: 'Mappa rara non ancora trovata', disabled: true });
        await UI.menu({ title: 'Mappe rare', items });
      } else if (tab === 'maps') {
        const ids = D.levels.map(l => l.id).filter(id => sv.maps[id]);
        const id = await UI.menu({ title: 'Mappe delle isole', text: ids.length ? '' : 'Nessuna isola ancora esplorata.', items: ids.map(id => ({ label: D.level(id).name, sub: sv.maps[id].done ? 'Completata' : 'In corso', value: id })) });
        if (id) await UI.mapView(D.level(id), sv.maps[id]);
      }
    }
  };

  // ---------- opzioni ----------
  UI.options = () => new Promise(res => {
    const box = h('div', 'sm-modal sm-menu');
    const P = SM.Audio.prefs;
    box.innerHTML = `<h2 class="sm-title">Opzioni</h2>
      <label class="sm-slider">Musica <input type="range" min="0" max="1" step="0.1" value="${P.music}" data-k="music"></label>
      <label class="sm-slider">Effetti <input type="range" min="0" max="1" step="0.1" value="${P.sfx}" data-k="sfx"></label>
      <p class="sm-menu-text small">Tastiera: ← → muoversi · Spazio salto e planata · E azione e rampino · M mappa · Esc pausa. In volo: ↑ o Spazio cabra, ↓ picchia.</p>`;
    box.querySelectorAll('input').forEach(i => i.addEventListener('input', () => { SM.Audio.setVol(i.dataset.k, +i.value); SM.Audio.sfx('ui'); }));
    const b = h('button', 'sm-item back', '<span class="l">Chiudi</span>'); b.addEventListener('click', () => handle.close()); box.appendChild(b);
    const handle = UI.open(box, {
      key: a => {
        const ins = box.querySelectorAll('input');
        if (a === 'left' || a === 'right') { const i = ins[UI._opt || 0]; i.value = SM.clamp(+i.value + (a === 'right' ? 0.1 : -0.1), 0, 1).toFixed(1); i.dispatchEvent(new Event('input')); }
        else if (a === 'up' || a === 'down') { UI._opt = ((UI._opt || 0) + 1) % 2; ins.forEach((i, k) => i.parentElement.classList.toggle('focus', k === UI._opt)); }
        else handle.close();
      }, done: () => res(),
    });
    box.querySelectorAll('input')[0].parentElement.classList.add('focus'); UI._opt = 0;
  });

  // ---------- controlli touch ----------
  function buildTouch() {
    touch.innerHTML = `
      <div class="pad left"><button data-a="left" class="t-walk">◀</button><button data-a="right" class="t-walk">▶</button>
        <button data-a="down" class="t-fly">▼</button><button data-a="up" class="t-fly">▲</button></div>
      <div class="pad right"><button data-a="act" class="t-walk">E</button><button data-a="jump" class="t-walk big">⤒</button></div>
      <div class="pad top"><button data-a="map" class="t-walk small">🗺</button><button data-a="pause" class="small">II</button></div>`;
    touch.querySelectorAll('button').forEach(b => {
      const a = b.dataset.a;
      const on = e => { e.preventDefault(); b.classList.add('on'); if (UI.busy()) return; SM.Input.set(a, true); SM.Audio.init(); };
      const off = e => { e.preventDefault(); b.classList.remove('on'); SM.Input.set(a, false); };
      b.addEventListener('pointerdown', on); b.addEventListener('pointerup', off); b.addEventListener('pointercancel', off); b.addEventListener('pointerleave', off);
      b.addEventListener('contextmenu', e => e.preventDefault());
    });
    const detect = () => { SM.Input.touch = true; root.classList.add('is-touch'); };
    window.addEventListener('touchstart', detect, { once: true, passive: true });
  }
})();

// ---- prove a tempo (generato da tools/build.js) ----
window.SM.TRIALS = {"r1":{"id":"r1","seed":1101,"len":5080,"floor":640,"ceil":40,"start":[80,300,230],"rings":[[520,300,30],[1160,342,30],[1800,450,30],[2440,356,30],[3080,312,30],[3720,224,30],[4360,160,30]],"rects":[[808,473,53,207],[1448,576,65,104],[2728,454,70,226],[3368,450,49,230]],"circles":[[4008,344,40]],"zones":[[618,173,150,300,"t",0.67],[1258,276,150,300,"t",0.74],[2018,328,140,380,"t",0.86],[2538,154,150,300,"t",0.76],[3178,150,150,300,"t",0.92]],"movers":[[2920,228,0,53,172,140,"cloud",12],[4200,297,0,47,225,113,"cloud",12]],"finish":4780,"theme":"bells","storm":false,"wind":0},"r2":{"id":"r2","seed":2203,"len":6360,"floor":640,"ceil":40,"start":[80,300,230],"rings":[[520,300,30],[1160,193,30],[1800,302,30],[2440,256,30],[3080,244,30],[3720,264,30],[4360,331,30],[5000,444,30],[5640,407,30]],"rects":[[808,404,46,276],[2088,440,45,240],[3368,383,57,297],[5288,558,54,122]],"circles":[[4008,149,35],[4648,571,47]],"zones":[[618,104,150,300,"t",0.84],[520,0,640,640,"w",-35],[1378,162,140,380,"t",0.78],[1160,0,640,640,"w",-35],[1898,140,150,300,"t",0.69],[1800,0,640,640,"w",-35],[2658,171,140,380,"t",0.79],[2440,0,640,640,"w",-35],[3178,83,150,300,"t",0.63],[3080,0,640,640,"w",-35],[3720,0,640,640,"w",-35],[4360,0,640,640,"w",-35],[5098,258,150,300,"t",0.75],[5000,0,640,640,"w",-35]],"movers":[[1640,133,0,54,217,148,"cloud",12],[4200,173,0,66,171,69,"cloud",12],[4840,504,0,67,199,114,"cloud",12]],"finish":6060,"theme":"grove","storm":false,"wind":-35},"r3":{"id":"r3","seed":3307,"len":7000,"floor":640,"ceil":40,"start":[80,300,230],"rings":[[520,300,30],[1160,305,30],[1800,199,30],[2440,170,30],[3080,183,30],[3720,160,30],[4360,160,30],[5000,196,30],[5640,183,30],[6280,179,30]],"rects":[[808,404,42,276],[2088,309,69,371],[2728,276,62,404],[4648,300,52,380],[5288,-40,36,125]],"circles":[[1448,416,31],[4008,273,33],[5928,298,35]],"zones":[[618,104,150,300,"t",0.76],[520,0,640,640,"w",-50],[1160,0,640,640,"w",-50],[1898,9,150,300,"t",0.73],[1800,0,640,640,"w",-50],[2538,-24,150,300,"t",0.64],[2440,0,640,640,"w",-50],[2568,0,90,640,"c",0.3],[3080,0,640,640,"w",-50],[3208,0,90,640,"c",0.3],[3720,0,640,640,"w",-50],[3848,0,90,640,"c",0.3],[4458,0,150,300,"t",0.74],[4360,0,640,640,"w",-50],[5138,95,110,160,"c",0.68],[5000,0,640,640,"w",-50],[5128,0,90,640,"c",0.3],[5640,0,640,640,"w",-50]],"movers":[[1000,176,0,71,239,113,"drone",12],[1640,375,0,63,167,190,"cloud",12],[2920,283,0,52,157,20,"cloud",12],[5480,100,0,59,153,95,"drone",12],[6120,100,0,59,147,19,"cloud",12]],"finish":6700,"theme":"storm","storm":true,"wind":-50}};

// ---- 09_main.js ----
// Solenmar — regia del gioco: titolo, città, voli, isole, prove a tempo, finali; ciclo a passo fisso.
// © Roberto Di Flumeri
'use strict';
(() => {
  const SM = window.SM, UI = SM.UI, D = SM.DATA, G = SM.G, F = SM.Flight;
  const Game = (SM.Game = { mode: null, state: '', fade: 0, fadeDir: 0, fadeCb: null });
  let canvas, ctx, sv;

  // ---------- balena (titolo e finale) ----------
  function drawWhale(c, x, y, s, t, lit) {
    c.save(); c.translate(x, y); c.scale(s, s);
    const sw = Math.sin(t * 1.2) * 0.08;
    c.fillStyle = '#3e4a6b'; c.beginPath(); c.moveTo(-120, 0); c.quadraticCurveTo(-110, -46, -20, -48); c.quadraticCurveTo(80, -50, 120, -10); c.quadraticCurveTo(150, 10, 190, -10 + sw * 60); c.lineTo(200, 10 + sw * 60); c.quadraticCurveTo(150, 30, 110, 22); c.quadraticCurveTo(0, 44, -100, 22); c.quadraticCurveTo(-130, 14, -120, 0); c.fill();
    c.fillStyle = '#e8d6b0'; c.beginPath(); c.moveTo(-110, 16); c.quadraticCurveTo(0, 46, 108, 20); c.quadraticCurveTo(0, 34, -110, 16); c.fill();
    c.fillStyle = '#d9a441'; for (let i = 0; i < 7; i++) { c.fillRect(-80 + i * 26, -40 + Math.abs(i - 3) * 2, 16, 4); }
    c.fillStyle = '#8a5a1f'; c.beginPath(); c.moveTo(-10, 18); c.lineTo(20, 50 + sw * 40); c.lineTo(36, 22); c.fill();
    c.fillStyle = '#ffe9b0'; c.beginPath(); c.arc(-92, -6, 5, 0, 7); c.fill(); c.fillStyle = '#2a1622'; c.beginPath(); c.arc(-91, -6, 2.5, 0, 7); c.fill();
    // la città sul dorso
    const houses = [[-70, 18], [-50, 26], [-30, 34], [-8, 22], [14, 40], [36, 28], [58, 20], [78, 14]];
    houses.forEach(([hx, hh], i) => { c.fillStyle = '#6b4a3a'; c.fillRect(hx, -46 - hh, 16, hh); c.fillStyle = '#c8443a'; c.fillRect(hx - 2, -48 - hh, 20, 4); c.fillStyle = lit > i ? '#ffd76a' : '#2a1f2c'; c.fillRect(hx + 5, -40 - hh, 5, 6); });
    c.fillStyle = 'rgba(230,230,240,.5)'; for (let i = 0; i < 3; i++) { const k = (t * 0.4 + i / 3) % 1; c.beginPath(); c.arc(-60 + i * 50, -80 - k * 40, 4 + k * 8, 0, 7); c.fill(); }
    // cuore che brilla
    if (lit > 0) { c.fillStyle = `rgba(255,170,80,${0.15 + 0.1 * Math.sin(t * 3)})`; c.beginPath(); c.arc(-20, -6, 18 + lit * 2, 0, 7); c.fill(); }
    c.restore();
  }
  class TitleMode {
    constructor(ending) { this.t = 0; this.bg = G.background('city', SM.W, SM.H, 9, false); this.cl = G.cloudLayer(SM.W, SM.H, '#ffd7b0', 4, 0.4); this.cl2 = G.cloudLayer(SM.W, SM.H, '#ffffff', 8, 0.5); this.ending = ending; }
    update() { this.t += SM.DT; }
    render(c) {
      const W = SM.W, H = SM.H, t = this.t;
      c.drawImage(this.bg, 0, 0);
      const o = -(t * 8) % W; c.drawImage(this.cl, o, 0); c.drawImage(this.cl, o + W, 0);
      drawWhale(c, this.ending ? 250 : 330, 150 + Math.sin(t * 0.9) * 6, 0.62, t, this.ending ? 8 : sv ? sv.pieces.filter(Boolean).length : 0);
      const o2 = -(t * 20) % W; c.drawImage(this.cl2, o2, 80); c.drawImage(this.cl2, o2 + W, 80);
    }
  }

  // ---------- transizioni ----------
  function fadeTo(cb) { Game.fadeDir = 1; Game.fadeCb = cb; }
  function setMode(m, name) {
    if (Game.mode && Game.mode.exit) Game.mode.exit();
    Game.mode = m; Game.state = name; UI.setMode(name); SM.Input.clear();
  }
  const save = () => SM.Save.write();

  // ---------- titolo ----------
  async function title() {
    setMode(new TitleMode(false), 'title'); UI.clearHud(); SM.Audio.music('title');
    for (;;) {
      if (Game.state !== 'title') return;
      const has = SM.Save.exists();
      const items = [];
      if (has) items.push({ label: 'Continua', sub: summary(), value: 'cont' });
      items.push({ label: 'Nuova partita', value: 'new' }, { label: 'Prove di volo', sub: 'Tre rotte a tempo, classifica su AIForge', value: 'trials' }, { label: 'Opzioni', value: 'opt' }, { label: 'Riconoscimenti', value: 'cred' });
      if (window.SolenmarAndroid) items.push({ label: 'Esci', value: 'exit' });
      const v = await UI.menu({ cls: 'titlemenu', html: `<img class="sm-logo" src="${SM.base}img/logo.webp" alt="Solenmar">`, items, cancel: false });
      if (v === 'cont') { sv = SM.Save.load(); return fadeTo(() => toCity('ponte')); }
      if (v === 'new') {
        if (has && !(await UI.confirm('Nuova partita', 'Il salvataggio attuale verrà sovrascritto. Continuare?'))) continue;
        sv = SM.Save.reset();
        return fadeTo(async () => { setMode(new TitleMode(false), 'intro'); await UI.say(D.intro); sv.intro = true; save(); toCity('ponte'); UI.toast('Vai al Ponte di volo, qui accanto, e premi E.', 'gold', 5); });
      }
      if (v === 'trials') { Game.trialBack = 'title'; return trialsMenu(); }
      if (v === 'opt') await UI.options();
      if (v === 'cred') await UI.say([{ who: '', text: 'SOLENMAR — ideato, scritto e programmato per AIForge. Grafica in pixel e musica generate dal codice.' }, { who: '', text: '© Roberto Di Flumeri. Tutti i diritti riservati.' }]);
      if (v === 'exit') { window.SolenmarAndroid.exit(); return; }
    }
  }
  function summary() {
    try { const s = JSON.parse(localStorage.getItem('solenmar.save.v1')); const n = s.pieces.filter(Boolean).length; return `Frammenti ${n}/6 · ingranaggi ${s.cogs}` + (s.ending ? ' · finale visto' : ''); } catch (_) { return ''; }
  }

  // ---------- città ----------
  function toCity(at) {
    sv = sv || SM.Save.load();
    setMode(new SM.City.Mode({ save: sv, at, onDistrict, onVesper }), 'city');
    if (D.pendingChoice(sv)) UI.toast('Vesper dell\'Ordine ti aspetta in città.', 'boss', 4);
    save();
  }
  async function onDistrict(d) {
    const C = SM.City;
    if (!C.lit(sv, d) && d.id !== 'cuore') { SM.Audio.sfx('back'); return UI.say([{ who: '', text: `${d.name}: le luci sono spente. Si riaccenderà quando riporterai ${d.need === 1 ? 'il primo frammento' : d.need + ' frammenti'} del cuore.` }]); }
    const talk = D.talk[d.id];
    if (talk && !sv.seen['talk:' + d.id]) { sv.seen['talk:' + d.id] = 1; await UI.say(talk(sv)); }
    switch (d.id) {
      case 'ponte': { const dest = await UI.chart(sv, 'fly'); if (dest) fadeTo(() => startFlight(dest)); break; }
      case 'timone': {
        if (talk) await UI.say(talk(sv));
        const to = await UI.chart(sv, 'whale');
        if (to) { sv.whale = to; sv.seen['moved:' + to] = 1; save(); SM.Audio.sfx('bell'); UI.toast(`Solenmar nuota verso ${D.NODES[to].name}.`, 'gold', 3.5); }
        break;
      }
      case 'carto': {
        const v = await UI.menu({ title: 'Cartografia', text: 'Fumo tiene le mappe e il diario di Tock.', items: [{ label: 'Diario e mappe', value: 'j' }, { label: 'Parla con Fumo', value: 't' }] });
        if (v === 'j') await UI.journal(sv); else if (v === 't') await UI.say(talk(sv));
        break;
      }
      case 'officina': await workshop(); break;
      case 'mercato': await market(); break;
      case 'osserv': {
        await UI.say(talk(sv));
        const v = await UI.menu({ title: 'Osservatorio', text: 'Tempo attuale: ' + D.WEATHER[sv.weather] + '. Il tempo cambia anche ogni volta che torni alla balena.', items: [{ label: 'Attendi il sereno', value: 0 }, { label: 'Attendi il vento', sub: 'Il vento spinge l\'aliante in volo', value: 1 }, { label: 'Attendi la tempesta', sub: 'Svela le isole segrete', value: 3 }] });
        if (v !== null) { sv.weather = v; save(); SM.Audio.sfx(v === 3 ? 'thunder' : 'whoosh'); UI.toast('Il cielo cambia: ' + D.WEATHER[v] + '.'); }
        break;
      }
      case 'serra': {
        if (!sv.quests.lio && sv.seeds >= 5) { sv.quests.lio = true; sv.hearts = Math.min(6, sv.hearts + 1); save(); SM.Audio.sfx('big'); await UI.say([{ who: 'lio', text: 'Cinque semi di nuvola! Guarda come crescono… Tieni, questo è per te: un cuore di vetro soffiato. Ti renderà più resistente.' }, { who: '', text: 'Cuori massimi +1.' }]); }
        else await UI.say(talk(sv));
        break;
      }
      case 'archivio': {
        const v = await UI.menu({ title: 'Archivio', items: [{ label: 'Prove di volo', sub: 'Tre rotte a tempo', value: 'tr' }, { label: 'Diario e mappe', value: 'j' }] });
        if (v === 'tr') { Game.trialBack = 'city'; trialsMenu(); } else if (v === 'j') await UI.journal(sv);
        break;
      }
      case 'cuore': {
        const n = sv.pieces.filter(Boolean).length;
        if (n < 6) await UI.say([{ who: '', text: `Il Cuore di Solenmar batte piano: ${n} frammenti su 6. Ogni frammento riaccende un distretto di Mar-Ossa.` }]);
        else if (D.pendingChoice(sv)) await UI.say([{ who: 'odra', text: 'Prima di ridare il cuore alla balena, Vesper vuole parlarti. È in mezzo alla strada.' }]);
        else if (await UI.confirm('Camera del Cuore', sv.ending ? 'Vuoi rivedere il finale?' : 'Hai tutti i frammenti. Ridare il cuore a Solenmar?')) fadeTo(ending);
        break;
      }
    }
  }
  async function workshop() {
    for (;;) {
      const items = ['speed', 'lift', 'wind'].map(k => {
        const lv = sv.upg[k], c = D.upgCost(lv), max = lv >= 3;
        const can = !max && sv.cogs >= c.cogs && sv.springs >= c.springs;
        return { label: `${D.UPG[k].name} · livello ${lv}/3`, sub: D.UPG[k].desc, right: max ? 'MAX' : `${c.cogs} ${UI.icon('cog')} ${c.springs} ${UI.icon('spring')}`, disabled: !can, why: max ? 'Già al massimo.' : 'Ti servono più ingranaggi o molle.', value: k };
      });
      const k = await UI.menu({ title: 'Officina di Brunella', text: `Hai ${sv.cogs} ingranaggi e ${sv.springs} molle.`, items });
      if (!k) return;
      const c = D.upgCost(sv.upg[k]); sv.cogs -= c.cogs; sv.springs -= c.springs; sv.upg[k]++; save(); SM.Audio.sfx('item');
      UI.toast(`${D.UPG[k].name}: livello ${sv.upg[k]}!`, 'gold');
    }
  }
  async function market() {
    await UI.say(D.talk.mercato(sv));
    for (;;) {
      const items = [];
      for (const id of sv.rare) if (!sv.read[id]) items.push({ label: 'Decifra: ' + D.rareLore[id].title, sub: `Zaffo ti paga ${D.rareLore[id].cogs} ingranaggi`, icon: 'raremap', value: 'r:' + id });
      items.push({ label: 'Molla d\'acciaio', sub: 'Per l\'Officina', right: `15 ${UI.icon('cog')}`, disabled: sv.cogs < 15, why: 'Non hai abbastanza ingranaggi.', value: 'spring' });
      items.push({ label: 'Cuore di riserva', sub: 'Cuori massimi +1 (fino a 6)', right: `60 ${UI.icon('cog')}`, disabled: sv.cogs < 60 || sv.hearts >= 6, why: sv.hearts >= 6 ? 'Hai già il massimo dei cuori.' : 'Non hai abbastanza ingranaggi.', value: 'heart' });
      if (sv.tools.lantern) items.push({ label: 'Lente per la lanterna', sub: `Più luce nel buio (livello ${sv.lanternLv}/2)`, right: `35 ${UI.icon('cog')} 1 ${UI.icon('spring')}`, disabled: sv.lanternLv >= 2 || sv.cogs < 35 || sv.springs < 1, why: sv.lanternLv >= 2 ? 'Già al massimo.' : 'Non te la puoi permettere.', value: 'lens' });
      const v = await UI.menu({ title: 'Mercato di Zaffo', text: `Hai ${sv.cogs} ingranaggi e ${sv.springs} molle.`, items });
      if (!v) return;
      if (v.startsWith('r:')) { const id = v.slice(2), r = D.rareLore[id]; sv.read[id] = true; sv.cogs += r.cogs; SM.Audio.sfx('big'); await UI.say([{ who: 'zaffo', text: `«${r.title}». ${r.text}` }, { who: '', text: `Ricevi ${r.cogs} ingranaggi.` }]); }
      else if (v === 'spring') { sv.cogs -= 15; sv.springs++; SM.Audio.sfx('cog'); }
      else if (v === 'heart') { sv.cogs -= 60; sv.hearts++; SM.Audio.sfx('item'); UI.toast('Cuori massimi: ' + sv.hearts, 'gold'); }
      else if (v === 'lens') { sv.cogs -= 35; sv.springs--; sv.lanternLv++; SM.Audio.sfx('item'); UI.toast('La lanterna fa più luce.', 'gold'); }
      save();
    }
  }
  async function onVesper() {
    const k = D.pendingChoice(sv); if (!k) return;
    const ch = D.CHOICES[k];
    await UI.say(ch.lines);
    const v = await UI.menu({ title: 'Vesper dell\'Ordine', text: ch.q, items: [{ label: ch.help.label, sub: 'Aiuta l\'Ordine del Vapore', value: 'help' }, { label: ch.oppose.label, sub: 'Opponiti all\'Ordine del Vapore', value: 'oppose' }], cancel: false });
    sv.choices[k] = v; save();
    await UI.say(ch[v].lines);
  }

  // ---------- volo della storia ----------
  function startFlight(dest) {
    const n = D.NODES[dest], fl = n.fl, storm = !!fl.storm || D.isStorm(sv);
    const visits = (sv.seen['fl:' + dest] = (sv.seen['fl:' + dest] || 0) + 1);
    const r = SM.rng(dest.charCodeAt(1) * 977 + visits * 131);
    const wind = (fl.wind || 0) + (sv.weather === 1 ? (r() < 0.5 ? -45 : 45) : storm ? -20 : 0);
    const short = sv.whale === dest;
    const course = F.generate(Math.floor(r() * 1e6), { len: short ? 2600 : fl.len, theme: fl.theme, storm, movers: fl.movers, drones: fl.drones || 0, wind });
    const integ = 3 + Math.min(2, sv.upg.wind);
    setMode(new F.Mode({ course, upg: sv.upg, integrity: integ, title: 'Volo verso ' + n.name, onDone: res => {
      if (res.done) { UI.toast('Atterraggio riuscito!', 'gold'); setTimeout(() => fadeTo(() => enterIsland(dest)), 900); }
      else { UI.toast('L\'aliante è danneggiato: torni alla balena.', 'warn', 3.5); setTimeout(() => fadeTo(() => backToWhale(false)), 1200); }
    } }), 'flight');
    if (sv.weather === 1 && !storm) UI.toast('Vento ' + (wind < 0 ? 'contrario' : 'a favore') + ' sulla rotta.');
    if (storm) UI.toast('Tempesta! Attento ai fulmini annunciati dalle colonne di luce.', 'warn', 4);
  }

  // ---------- isola ----------
  function enterIsland(id) {
    const def = D.level(id);
    const m = new SM.Island.Mode({ def, save: sv, onPad: async () => { if (await UI.confirm('Approdo dell\'aliante', 'Tornare alla balena? Oggetti e mappa restano salvati.')) fadeTo(() => backToWhale(true)); }, onPiece: () => pieceFound(def) });
    setMode(m, 'island');
    UI.toast(def.name, 'title', 3);
    save();
  }
  async function pieceFound(def) {
    await UI.say(D.pieceScene[def.piece]);
    const n = sv.pieces.filter(Boolean).length, lit = SM.City.DISTRICTS.find(d => d.need === n);
    if (lit) UI.toast(`Si è riacceso un distretto: ${lit.name}!`, 'gold', 4);
    if (!(sv.maps[def.id] && sv.maps[def.id].done)) UI.toast('Ricorda: completa la mappa dell\'isola per portarci la balena.', '', 4);
    if (await UI.confirm('Frammento del cuore', 'Tornare subito alla balena?', 'Sì, torna', 'Resta a esplorare')) fadeTo(() => backToWhale(true));
  }
  function backToWhale(advance) {
    if (advance) sv.weather = (sv.weather + 1) % 4;
    save(); toCity('ponte');
  }

  // ---------- prove a tempo ----------
  async function trialsMenu() {
    setMode(new TitleMode(false), 'trials'); UI.clearHud(); SM.Audio.music('flight');
    const host = window.SolenmarHost;
    const s = SM.Save.exists() ? SM.Save.load() : SM.Save.fresh();
    const items = Object.keys(D.TRIALS).map(r => ({ label: D.TRIALS[r].name, sub: D.TRIALS[r].desc, right: s.trials[r] ? SM.fmtTime(s.trials[r]) : '—', value: r }));
    const r = await UI.menu({ title: 'Prove di volo', text: host ? 'I tempi vengono verificati e salvati nella classifica condivisa di AIForge.' : 'Aliante di serie per tutti: conta solo la tua abilità. Anello mancato: +3 secondi.', items });
    if (!r) return trialsExit();
    runTrial(r);
  }
  function trialsExit() { if (Game.trialBack === 'city' && sv) fadeTo(() => toCity('archivio')); else title(); }
  async function runTrial(r) {
    const host = window.SolenmarHost;
    let ok = true;
    if (host && host.start) { try { await host.start(r); } catch (e) { ok = false; UI.toast('Classifica non raggiungibile: il tempo non verrà salvato online.', 'warn', 4); } }
    const course = SM.TRIALS[r];
    setMode(new F.Mode({ course, upg: {}, trial: true, title: D.TRIALS[r].name, onDone: res => setTimeout(() => trialDone(r, res, ok), 700) }), 'trial');
  }
  async function trialDone(r, res, online) {
    const host = window.SolenmarHost, s = sv || (SM.Save.exists() ? SM.Save.load() : null);
    let text = '';
    if (res.crashed) text = 'L\'aliante si è schiantato. Riprova!';
    else {
      text = `Tempo: ${SM.fmtTime(res.ms)}${res.missed ? ` (con ${res.missed} anelli mancati, +${res.missed * 3} s)` : ''}.`;
      const best = JSON.parse(localStorage.getItem('solenmar.trials') || '{}');
      if (!best[r] || res.ms < best[r]) { best[r] = res.ms; localStorage.setItem('solenmar.trials', JSON.stringify(best)); text += ' Nuovo record personale!'; }
      if (s) { if (!s.trials[r] || res.ms < s.trials[r]) s.trials[r] = res.ms; SM.Save.write(); }
      if (host && host.finish && online) { try { const m = await host.finish(r, { p: res.log, t: res.tick }); if (m) text += ' ' + m; } catch (e) { text += ' (Invio alla classifica non riuscito.)'; } }
    }
    const v = await UI.menu({ title: D.TRIALS[r].name, text, items: [{ label: 'Riprova', value: 'again' }, { label: 'Altre prove', value: 'list' }, { label: 'Esci', value: 'exit' }], cancel: false });
    if (v === 'again') runTrial(r); else if (v === 'list') trialsMenu(); else trialsExit();
  }
  // i tempi migliori stanno anche fuori dal salvataggio, così valgono pure senza una partita
  const _fresh = SM.Save.fresh;
  SM.Save.fresh = () => Object.assign(_fresh(), { trials: JSON.parse(localStorage.getItem('solenmar.trials') || '{}') });

  // ---------- finale ----------
  async function ending() {
    const key = D.endingFor(sv), E = D.ENDINGS[key];
    setMode(new TitleMode(true), 'ending'); UI.clearHud(); SM.Audio.music('ending'); SM.Audio.sfx('big');
    await UI.say([{ who: '', text: 'Tock appoggia l\'ultimo frammento al suo posto. Sei spicchi d\'ottone e corallo si richiudono, e il cuore di Solenmar batte. Una volta. Due. Cento.' }]);
    await UI.say(E.lines);
    sv.ending = key; save();
    await UI.menu({ title: 'Fine — ' + E.title, html: `<p class="sm-menu-text">Hai concluso Solenmar con il finale «${SM.esc(E.title)}». Gli altri finali dipendono dalle scelte fatte con Vesper.</p><p class="sm-menu-text small">Isole segrete, mappe rare, pagine del diario e prove a tempo ti aspettano ancora.</p><p class="sm-menu-text small">Solenmar © Roberto Di Flumeri</p>`, items: [{ label: 'Continua a esplorare', value: 1 }], cancel: false });
    fadeTo(() => toCity('cuore'));
  }

  // ---------- pausa ----------
  async function pause() {
    const st = Game.state;
    const items = [{ label: 'Riprendi', value: 'go' }];
    if (st === 'island') items.push({ label: 'Mappa dell\'isola', value: 'map' }, { label: 'Diario', value: 'j' });
    if (st === 'city') items.push({ label: 'Diario', value: 'j' });
    items.push({ label: 'Opzioni', value: 'opt' });
    if (st === 'island') items.push({ label: 'Torna alla balena', sub: 'Oggetti e mappa restano salvati', value: 'leave' });
    if (st === 'flight') items.push({ label: 'Abbandona il volo', value: 'leave' });
    if (st === 'trial') items.push({ label: 'Ritirati dalla prova', value: 'quit' });
    if (st !== 'trial') items.push({ label: 'Menu principale', value: 'title' });
    SM.Audio.sfx('ui');
    const v = await UI.menu({ title: 'Pausa', items, backLabel: 'Riprendi' });
    if (v === 'map') await UI.mapView(Game.mode.def, Game.mode.map, Game.mode.p);
    else if (v === 'j') await UI.journal(sv);
    else if (v === 'opt') await UI.options();
    else if (v === 'leave') fadeTo(() => backToWhale(st === 'island'));
    else if (v === 'quit') { Game.mode.over = true; trialsMenu(); }
    else if (v === 'title') { save(); fadeTo(title); }
  }

  // ---------- ciclo principale ----------
  let acc = 0, last = 0, saveT = 0;
  function frame(now) {
    requestAnimationFrame(frame);
    const dt = Math.min(0.1, (now - (last || now)) / 1000); last = now;
    acc += dt;
    while (acc >= SM.DT) {
      acc -= SM.DT;
      if (Game.fadeDir) {
        Game.fade += Game.fadeDir * SM.DT * 4;
        if (Game.fade >= 1 && Game.fadeDir > 0) { Game.fade = 1; Game.fadeDir = -1; const cb = Game.fadeCb; Game.fadeCb = null; if (cb) cb(); }
        else if (Game.fade <= 0 && Game.fadeDir < 0) { Game.fade = 0; Game.fadeDir = 0; }
        continue;
      }
      if (UI.busy() || !Game.mode) { SM.Input.endFrame(); continue; }
      const In = SM.Input;
      if (In.consume('pause') && /island|city|flight|trial/.test(Game.state)) { pause(); continue; }
      if (In.consume('map') && Game.state === 'island') { UI.mapView(Game.mode.def, Game.mode.map, Game.mode.p); continue; }
      Game.mode.update();
      In.endFrame();
      if (sv && /island|city/.test(Game.state)) { sv.playMs += SM.DT * 1000; saveT += SM.DT; if (saveT > 20) { saveT = 0; save(); } }
    }
    if (Game.mode) Game.mode.render(ctx);
    if (Game.fade > 0) { ctx.fillStyle = `rgba(20,8,20,${Game.fade})`; ctx.fillRect(0, 0, SM.W, SM.H); }
  }

  // ---------- avvio ----------
  SM.start = (el, opts = {}) => {
    SM.base = opts.base || '';
    if (opts.embedded) { // dentro una pagina web: la tastiera va al gioco solo dopo averci cliccato
      SM.focus = false;
      document.addEventListener('pointerdown', e => { SM.focus = el.contains(e.target); if (!SM.focus) SM.Input.clear(); }, true);
      el.addEventListener('focus', () => { SM.focus = true; });
    }
    canvas = UI.init(el); ctx = canvas.getContext('2d'); ctx.imageSmoothingEnabled = false;
    const unlock = () => SM.Audio.init();
    window.addEventListener('pointerdown', unlock); window.addEventListener('keydown', unlock);
    document.addEventListener('visibilitychange', () => { SM.Audio.suspend(document.hidden); if (document.hidden && sv) save(); });
    if (SM.Save.exists()) sv = SM.Save.load();
    requestAnimationFrame(frame);
    if (opts.mode === 'trials') { Game.trialBack = 'title'; trialsMenu(); } else title();
  };
  // ponte con l'app Android
  window.Solenmar = {
    back() {
      if (UI.back()) return 'true';
      if (/island|city|flight|trial/.test(Game.state)) { pause(); return 'true'; }
      if (Game.state === 'trials' || Game.state === 'ending') { title(); return 'true'; }
      return 'false';
    },
    pause() { if (sv) save(); if (!UI.busy() && /island|city|flight|trial/.test(Game.state)) pause(); },
    trials() { Game.trialBack = 'title'; trialsMenu(); },
  };
})();

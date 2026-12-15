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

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

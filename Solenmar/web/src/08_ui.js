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

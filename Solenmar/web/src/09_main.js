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

// HoopsMeet — web app (JavaScript senza framework). © Roberto Di Flumeri
'use strict';

const S = { me: null, csrf: '', unread: 0, pos: null, posReal: false, center: [40.8518, 14.2681], radius: 5, maps: [] };
const LEVELS = { tutti: 'Tutti i livelli', principiante: 'Principiante', intermedio: 'Intermedio', avanzato: 'Avanzato' };
const ROLES = { qualsiasi: 'Qualsiasi ruolo', playmaker: 'Playmaker', guardia: 'Guardia', ala: 'Ala', centro: 'Centro' };
const view = () => document.getElementById('view');

// ---------- Utilità ----------

const h = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const ic = {
  pin: '<svg viewBox="0 0 24 24"><path d="M12 2a7 7 0 0 0-7 7c0 5.2 7 13 7 13s7-7.8 7-13a7 7 0 0 0-7-7Zm0 9.5A2.5 2.5 0 1 1 14.5 9 2.5 2.5 0 0 1 12 11.5Z"/></svg>',
  clock: '<svg viewBox="0 0 24 24"><path d="M12 2a10 10 0 1 0 10 10A10 10 0 0 0 12 2Zm1 10.4 3.5 2.1-1 1.7L11 13V7h2Z"/></svg>',
  people: '<svg viewBox="0 0 24 24"><path d="M9 11a4 4 0 1 0-4-4 4 4 0 0 0 4 4Zm8 0a3 3 0 1 0-3-3 3 3 0 0 0 3 3ZM9 13c-3.3 0-7 1.6-7 4v2h14v-2c0-2.4-3.7-4-7-4Zm8 0c-.5 0-1 0-1.5.1A4.8 4.8 0 0 1 18 17v2h4v-2c0-2.4-2.7-4-5-4Z"/></svg>',
  plus: '<svg viewBox="0 0 24 24"><path d="M11 5h2v6h6v2h-6v6h-2v-6H5v-2h6Z"/></svg>',
  target: '<svg viewBox="0 0 24 24"><path d="M12 8a4 4 0 1 0 4 4 4 4 0 0 0-4-4Zm9 3h-2.1A7 7 0 0 0 13 5.1V3h-2v2.1A7 7 0 0 0 5.1 11H3v2h2.1a7 7 0 0 0 5.9 5.9V21h2v-2.1a7 7 0 0 0 5.9-5.9H21Zm-9 6a5 5 0 1 1 5-5 5 5 0 0 1-5 5Z"/></svg>',
  check: '<svg viewBox="0 0 24 24"><path d="m9 16.2-4.2-4.2-1.4 1.4L9 19 21 7l-1.4-1.4Z"/></svg>',
};

function toast(msg, err = false) {
  const t = document.getElementById('toast');
  t.textContent = msg;
  t.className = 'show' + (err ? ' err' : '');
  clearTimeout(toast.timer);
  toast.timer = setTimeout(() => (t.className = ''), 3800);
}

async function api(path, { method = 'GET', body = null, form = null } = {}) {
  const opts = { method, credentials: 'same-origin', headers: { 'X-CSRF-Token': S.csrf } };
  if (form) opts.body = form;
  else if (body) { opts.body = JSON.stringify(body); opts.headers['Content-Type'] = 'application/json'; }
  let res;
  try { res = await fetch('api/' + path, opts); } catch (e) { throw Object.assign(new Error('Sei offline: controlla la connessione'), { status: 0 }); }
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw Object.assign(new Error(data.error || 'Errore ' + res.status), { status: res.status, data });
  return data;
}

const fmtDay = d => {
  const date = new Date(d), today = new Date(), tmr = new Date(); tmr.setDate(today.getDate() + 1);
  const same = (a, b) => a.toDateString() === b.toDateString();
  const day = same(date, today) ? 'Oggi' : same(date, tmr) ? 'Domani' : date.toLocaleDateString('it-IT', { weekday: 'short', day: 'numeric', month: 'short' });
  return day.charAt(0).toUpperCase() + day.slice(1) + ', ' + date.toLocaleTimeString('it-IT', { hour: '2-digit', minute: '2-digit' });
};
const fmtKm = km => km == null ? '' : km < 1 ? Math.round(km * 1000) + ' m' : km.toFixed(1).replace('.', ',') + ' km';
const ago = d => {
  const s = (Date.now() - new Date(d)) / 1000;
  if (s < 60) return 'adesso';
  if (s < 3600) return Math.floor(s / 60) + ' min fa';
  if (s < 86400) return Math.floor(s / 3600) + ' h fa';
  return new Date(d).toLocaleDateString('it-IT', { day: 'numeric', month: 'short' });
};
const relClass = r => r >= 80 ? 'ok' : r >= 50 ? 'warn' : 'full';
const initials = n => h(String(n).trim().split(/\s+/).map(p => p[0]).slice(0, 2).join('').toUpperCase());
const stateLabel = { open: 'Posti liberi', almost: 'Quasi pieno', full: 'Pieno' };
const stateColor = { open: '#22c55e', almost: '#facc15', full: '#ef4444' };

function courtArt() { return '<div class="court-art" aria-hidden="true">🏀</div>'; }

// ---------- Posizione ----------

function locate(force = false) {
  return new Promise(resolve => {
    if (S.pos && !force) return resolve(S.pos);
    const saved = JSON.parse(localStorage.getItem('hm_pos') || 'null');
    const fallback = () => { S.pos = saved || { lat: S.center[0], lng: S.center[1] }; S.posReal = !!saved; resolve(S.pos); };
    if (!navigator.geolocation) return fallback();
    navigator.geolocation.getCurrentPosition(p => {
      S.pos = { lat: +p.coords.latitude.toFixed(5), lng: +p.coords.longitude.toFixed(5) };
      S.posReal = true;
      localStorage.setItem('hm_pos', JSON.stringify(S.pos));
      sendPosition();
      resolve(S.pos);
    }, fallback, { enableHighAccuracy: false, timeout: 8000, maximumAge: 300000 });
  });
}

function sendPosition() {
  if (!S.me || !S.posReal) return;
  const last = +localStorage.getItem('hm_pos_sent') || 0;
  if (Date.now() - last < 10 * 60 * 1000) return;
  localStorage.setItem('hm_pos_sent', Date.now());
  api('me/position', { method: 'POST', body: S.pos }).catch(() => {});
}

// ---------- Mappa ----------

function clearMaps() { S.maps.forEach(m => m.remove()); S.maps = []; }

function makeMap(el, center, zoom = 13) {
  const map = L.map(el, { zoomControl: true, attributionControl: true }).setView(center, zoom);
  L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 19, attribution: '© OpenStreetMap' }).addTo(map);
  S.maps.push(map);
  return map;
}

const pinIcon = (cls, emoji = '🏀') => L.divIcon({ className: '', html: `<div class="pin ${cls}"><span>${emoji}</span></div>`, iconSize: [34, 34], iconAnchor: [17, 34], popupAnchor: [0, -30] });
const meIcon = () => L.divIcon({ className: '', html: '<div class="me-dot"></div>', iconSize: [18, 18], iconAnchor: [9, 9] });

function addMe(map) {
  if (S.posReal) L.marker([S.pos.lat, S.pos.lng], { icon: meIcon(), interactive: false, keyboard: false }).addTo(map);
}

function eventMarkers(map, events) {
  // Più eventi sullo stesso campo: un solo segnaposto con l'elenco.
  const byCourt = {};
  events.forEach(e => (byCourt[e.court.id] = byCourt[e.court.id] || []).push(e));
  const bounds = [];
  Object.values(byCourt).forEach(list => {
    const c = list[0].court, best = list.find(e => e.state !== 'full') || list[0];
    const html = `<strong>${h(c.name)}</strong><br>` + list.slice(0, 4).map(e =>
      `<a href="#/evento/${e.id}">${h(fmtDay(e.starts_at))} · ${h(e.format)}</a> <span style="color:${stateColor[e.state]}">${e.going}/${e.slots}</span>`).join('<br>');
    L.marker([c.lat, c.lng], { icon: pinIcon(best.state), title: c.name }).addTo(map).bindPopup(html);
    bounds.push([c.lat, c.lng]);
  });
  return bounds;
}

function fit(map, bounds) {
  if (S.posReal) bounds = bounds.concat([[S.pos.lat, S.pos.lng]]);
  if (bounds.length > 1) map.fitBounds(bounds, { padding: [30, 30], maxZoom: 15 });
}

const legend = () => `<div class="legend"><span><i style="background:#22c55e"></i>Posti liberi</span><span><i style="background:#facc15"></i>Quasi pieno</span><span><i style="background:#ef4444"></i>Pieno</span>${S.posReal ? '<span><i style="background:#3aa0ff"></i>Tu</span>' : ''}</div>`;

// ---------- Componenti ----------

function eventItem(e) {
  return `<a class="card item" href="#/evento/${e.id}">
    <div class="info">
      <div class="row" style="gap:6px">${e.live ? '<span class="pill live">● Cercano giocatori</span>' : ''}${e.kind === 'torneo' ? '<span class="pill orange">Torneo</span>' : ''}<h3>${h(e.title)}</h3></div>
      <div class="meta"><span>${ic.pin}${h(e.court.name)}${e.distance_km != null ? ' · ' + fmtKm(e.distance_km) : ''}</span></div>
      <div class="meta"><span>${ic.clock}${h(fmtDay(e.starts_at))}</span><span>${h(e.format)}</span>${e.level !== 'tutti' ? `<span>${h(LEVELS[e.level])}</span>` : ''}
        ${e.my_status === 'going' ? '<span class="pill ok">Partecipi</span>' : e.my_status === 'waiting' ? '<span class="pill warn">In attesa</span>' : ''}</div>
    </div>
    <span class="count ${e.state}" title="${stateLabel[e.state]}">${e.going}/${e.slots}</span>
  </a>`;
}

function courtItem(c) {
  return `<a class="card item" href="#/campo/${c.id}">
    ${c.photo ? `<img class="thumb" src="${h(c.photo)}" alt="" loading="lazy">` : '<div class="thumb" style="display:grid;place-items:center;font-size:1.6rem">🏀</div>'}
    <div class="info">
      <h3>${h(c.name)}</h3>
      <div class="meta"><span>${ic.pin}${fmtKm(c.distance_km)}</span><span>${c.indoor ? 'Al chiuso' : "All'aperto"}</span><span>${c.paid ? 'A pagamento' : 'Gratis'}</span><span>${c.hoops} canestri</span></div>
    </div>
    ${c.verified ? `<span class="pill ok">${ic.check}Verificato</span>` : '<span class="pill warn">Da verificare</span>'}
  </a>`;
}

const radiusSeg = (values = [1, 5, 10]) => `<div class="seg" role="group" aria-label="Distanza">${values.map(r => `<button type="button" data-radius="${r}" class="${S.radius === r ? 'on' : ''}">${r} km</button>`).join('')}</div>`;

function bindRadius(rerender) {
  view().querySelectorAll('[data-radius]').forEach(b => b.onclick = () => { S.radius = +b.dataset.radius; localStorage.setItem('hm_radius', S.radius); rerender(); });
}

const posNotice = () => S.posReal ? '' : `<div class="notice">📍 Posizione non disponibile: ti mostro la zona di Napoli. <button class="btn" type="button" id="locate-btn" style="padding:6px 12px;margin-left:6px">Usa il GPS</button></div>`;
function bindLocate(rerender) {
  const b = document.getElementById('locate-btn');
  if (b) b.onclick = async () => { await locate(true); if (!S.posReal) toast('Non riesco a leggere la posizione: controlla i permessi del browser', true); rerender(); };
}

function needLogin(msg = 'Accedi per continuare') {
  toast(msg);
  sessionStorage.setItem('hm_after_login', location.hash);
  location.hash = '#/accedi';
}

// ---------- Pagine ----------

async function pageEvents() {
  await locate();
  const fmt = sessionStorage.getItem('hm_fmt') || '';
  const free = sessionStorage.getItem('hm_free') === '1';
  const { events } = await api(`events?lat=${S.pos.lat}&lng=${S.pos.lng}&radius=${S.radius}&format=${fmt}&free=${free ? 1 : ''}`);
  view().innerHTML = `
    ${S.me ? '' : `<section class="card hero">
      <h1>Trova, organizza e <b>gioca a basket</b> nella tua zona!</h1>
      <div class="steps">
        <div class="step"><span class="n">1</span><div><strong>Scopri i campi</strong><div class="small muted">Campetti vicino a te con mappa e GPS.</div></div></div>
        <div class="step"><span class="n">2</span><div><strong>Crea o trova un evento</strong><div class="small muted">Organizza una partita o unisciti a una già in programma.</div></div></div>
        <div class="step"><span class="n">3</span><div><strong>Prenota il tuo posto</strong><div class="small muted">Vedi quanti posti restano e conferma.</div></div></div>
        <div class="step"><span class="n">4</span><div><strong>Gioca!</strong><div class="small muted">Nuovi compagni, si fa squadra e si va in campo.</div></div></div>
      </div>
      <div class="row"><a class="btn btn-primary" href="#/accedi?nuovo=1">Iscriviti gratis</a><a class="btn" href="#/accedi">Ho già un account</a></div>
    </section>`}
    ${posNotice()}
    <div class="two-col">
      <div><div class="map" id="map"></div>${legend()}</div>
      <div>
        <div class="row between"><h2 style="margin:.6rem 0">Eventi vicino a te</h2>${radiusSeg()}</div>
        <div class="toolbar">
          <div class="seg" role="group" aria-label="Formato">${[['', 'Tutti'], ['3vs3', '3vs3'], ['5vs5', '5vs5']].map(([v, l]) => `<button type="button" data-fmt="${v}" class="${fmt === v ? 'on' : ''}">${l}</button>`).join('')}</div>
          <label class="check small"><input type="checkbox" id="free" ${free ? 'checked' : ''}> Solo con posti liberi</label>
        </div>
        <div class="list">${events.length ? events.map(eventItem).join('') : `<div class="card empty"><div class="big">🏀</div><p>Nessun evento entro ${S.radius} km.</p><p class="small">Allarga la distanza o crea tu la prima partita.</p></div>`}</div>
        <a class="btn btn-primary btn-block btn-lg fab" href="#/nuovo-evento">${ic.plus} Crea un evento</a>
      </div>
    </div>`;
  const map = makeMap(document.getElementById('map'), [S.pos.lat, S.pos.lng], S.radius <= 1 ? 15 : S.radius <= 5 ? 13 : 12);
  addMe(map);
  fit(map, eventMarkers(map, events));
  bindRadius(pageEvents);
  bindLocate(pageEvents);
  view().querySelectorAll('[data-fmt]').forEach(b => b.onclick = () => { sessionStorage.setItem('hm_fmt', b.dataset.fmt); pageEvents(); });
  document.getElementById('free').onchange = e => { sessionStorage.setItem('hm_free', e.target.checked ? '1' : '0'); pageEvents(); };
}

async function pageCourts() {
  await locate();
  if (![5, 10, 25].includes(S.radius)) S.radius = S.radius < 5 ? 5 : 10;
  const r = S.radius;
  const { courts } = await api(`courts?lat=${S.pos.lat}&lng=${S.pos.lng}&radius=${r}`);
  view().innerHTML = `
    ${posNotice()}
    <div class="row between"><h1>Campi vicino a te</h1>${radiusSeg([5, 10, 25])}</div>
    <p class="muted small">I campi li aggiunge la community. Quando almeno 2 giocatori diversi li confermano diventano <span class="pill ok">Verificato</span>: così niente doppioni o campi inventati.</p>
    <div class="list">${courts.length ? courts.map(courtItem).join('') : `<div class="card empty"><div class="big">📍</div><p>Nessun campo registrato entro ${r} km.</p><p class="small">Conosci un campetto? Aggiungilo tu.</p></div>`}</div>
    <a class="btn btn-primary btn-block btn-lg fab" href="#/nuovo-campo">${ic.plus} Aggiungi un campo</a>`;
  bindRadius(pageCourts);
  bindLocate(pageCourts);
}

async function pageMap() {
  await locate();
  const show = sessionStorage.getItem('hm_map') || 'eventi';
  view().innerHTML = `
    ${posNotice()}
    <div class="toolbar between">
      <div class="seg" role="group" aria-label="Cosa mostrare"><button type="button" data-show="eventi" class="${show === 'eventi' ? 'on' : ''}">Eventi</button><button type="button" data-show="campi" class="${show === 'campi' ? 'on' : ''}">Campi</button></div>
      ${radiusSeg([1, 5, 10, 25])}
      <button class="icon-btn" type="button" id="recenter" aria-label="Centra sulla mia posizione">${ic.target}</button>
    </div>
    <div class="map tall" id="map"></div>
    ${show === 'eventi' ? legend() : '<div class="legend"><span><i style="background:#ff7a1a"></i>Campo</span></div>'}`;
  const map = makeMap(document.getElementById('map'), [S.pos.lat, S.pos.lng], 13);
  addMe(map);
  const radiusCircle = L.circle([S.pos.lat, S.pos.lng], { radius: S.radius * 1000, color: '#ff7a1a', weight: 1, fillOpacity: .04 }).addTo(map);
  map.fitBounds(radiusCircle.getBounds(), { padding: [10, 10] });
  if (show === 'eventi') {
    const { events } = await api(`events?lat=${S.pos.lat}&lng=${S.pos.lng}&radius=${S.radius}`);
    eventMarkers(map, events);
    if (!events.length) toast(`Nessun evento entro ${S.radius} km`);
  } else {
    const { courts } = await api(`courts?lat=${S.pos.lat}&lng=${S.pos.lng}&radius=${S.radius}`);
    courts.forEach(c => L.marker([c.lat, c.lng], { icon: pinIcon('court'), title: c.name }).addTo(map)
      .bindPopup(`<strong>${h(c.name)}</strong><br>${c.indoor ? 'Al chiuso' : "All'aperto"} · ${c.paid ? 'A pagamento' : 'Gratis'}<br><a href="#/campo/${c.id}">Apri il campo</a> · <a href="#/nuovo-evento?campo=${c.id}">Crea evento</a>`));
  }
  bindRadius(pageMap);
  bindLocate(pageMap);
  view().querySelectorAll('[data-show]').forEach(b => b.onclick = () => { sessionStorage.setItem('hm_map', b.dataset.show); pageMap(); });
  document.getElementById('recenter').onclick = async () => { await locate(true); if (S.posReal) map.setView([S.pos.lat, S.pos.lng], 15); else toast('Posizione non disponibile', true); };
}

async function pageEvent(id) {
  const { event: e } = await api('events/' + id);
  const pct = Math.min(100, Math.round(e.going / e.slots * 100));
  const free = Math.max(0, e.slots - e.going);
  const nav = `https://www.google.com/maps/dir/?api=1&destination=${e.court.lat},${e.court.lng}`;
  let action = '';
  if (e.cancelled) action = '<div class="notice">Questo evento è stato annullato.</div>';
  else if (e.phase === 'ended') action = '<div class="notice">Partita conclusa.</div>';
  else if (e.is_organizer) action = '';
  else if (e.my_status === 'going') action = `<button class="btn btn-danger btn-block" id="leave" ${e.phase !== 'upcoming' ? 'disabled' : ''}>Non posso più venire</button><p class="hint">Ritirati appena sai che non puoi: il posto passa subito al primo in lista d'attesa e non perdi punti.</p>`;
  else if (e.my_status === 'waiting') action = `<div class="notice">Sei in lista d'attesa (posizione ${e.my_wait_position}). Se si libera un posto entri in automatico e ricevi una notifica.</div><button class="btn btn-danger btn-block" id="leave">Esci dalla lista d'attesa</button>`;
  else action = `<button class="btn btn-primary btn-block btn-lg" id="join">${e.state === 'full' ? "Mettimi in lista d'attesa" : 'Partecipo'}</button>`;

  const canLive = e.is_organizer && !e.cancelled && e.phase !== 'ended' && new Date(e.starts_at) - Date.now() <= 30 * 60 * 1000;
  const playerRow = (p, attendance) => `<${attendance ? 'div' : 'a'} class="player" ${attendance ? '' : `href="#/giocatore/${p.id}"`}><span class="avatar">${initials(p.name)}</span>
      <span><strong>${h(p.name)}</strong>${p.id === e.organizer.id ? ' <span class="pill orange">Organizza</span>' : ''}<br><span class="small muted">${h(LEVELS[p.level] || p.level)} · ${h(ROLES[p.role] || p.role)}</span></span>
      ${attendance ?? `<span class="rel" style="color:${p.reliability >= 80 ? '#4ade80' : p.reliability >= 50 ? '#fde047' : '#fca5a5'}" title="Affidabilità">${p.reliability}%</span>`}</${attendance ? 'div' : 'a'}>`;

  view().innerHTML = `
    <div class="two-col">
      <div class="detail-head">
        ${e.live || e.kind === 'torneo' || e.series ? `<div class="row">${e.live ? '<span class="pill live">● Cercano giocatori adesso</span>' : ''}${e.kind === 'torneo' ? '<span class="pill orange">Torneo</span>' : ''}${e.series ? '<span class="pill">Ogni settimana</span>' : ''}</div>` : ''}
        <h1>${h(e.title)}</h1>
        <div class="meta" style="font-size:1rem"><span>${ic.clock}${h(fmtDay(e.starts_at))} – ${new Date(e.ends_at).toLocaleTimeString('it-IT', { hour: '2-digit', minute: '2-digit' })}</span></div>
        <div class="meta" style="font-size:1rem"><span>${ic.pin}<a href="#/campo/${e.court.id}">${h(e.court.name)}</a></span>${e.court.verified ? '<span class="pill ok">Campo verificato</span>' : '<span class="pill warn">Campo da verificare</span>'}</div>
        <div class="row"><span class="pill">${h(e.format)}</span><span class="pill">${h(LEVELS[e.level])}</span><span class="pill">${e.court.indoor ? 'Al chiuso' : "All'aperto"}</span><span class="pill">${e.court.paid ? 'A pagamento' : 'Gratis'}</span></div>
        <div class="card">
          <div class="row between"><span class="big-count" style="color:${stateColor[e.state]}">${e.going}/${e.slots}</span><span class="count ${e.state}">${e.state === 'full' ? 'Pieno' : free + (free === 1 ? ' posto libero' : ' posti liberi')}</span></div>
          <div class="bar" style="margin:8px 0 12px"><i style="width:${pct}%;background:${stateColor[e.state]}"></i></div>
          ${e.waiting ? `<p class="small muted">${e.waiting} in lista d'attesa</p>` : ''}
          ${action}
        </div>
        ${e.notes ? `<div class="card"><strong>Note dell'organizzatore</strong><p style="margin:.4rem 0 0;white-space:pre-line">${h(e.notes)}</p></div>` : ''}
        ${canLive ? `<div class="card live-box"><strong>Cerchiamo giocatori adesso</strong><p class="small">Avvisa con una notifica i giocatori entro 5 km: chi non ha compagni può unirsi al volo.</p>
          <button class="btn ${e.live ? '' : 'btn-primary'} btn-block" id="live">${e.live ? 'Basta, siamo al completo' : '📣 Cerca giocatori adesso'}</button></div>` : ''}
        ${e.attendance_open ? `<div class="card"><strong>Chi si è presentato?</strong><p class="small muted">Conferma le presenze: chi non è venuto perde 15 punti di affidabilità, chi c'era ne guadagna 2. Una volta salvate non si cambiano.</p>
          <div class="players" id="att">${e.players.map(p => playerRow(p, p.attended === null
            ? `<label class="check rel"><input type="checkbox" data-att="${p.id}" checked> c'era</label>`
            : `<span class="rel">${p.attended ? '✅ presente' : '❌ assente'}</span>`)).join('')}</div>
          ${e.players.some(p => p.attended === null) ? '<button class="btn btn-green btn-block" id="save-att" style="margin-top:10px">Salva presenze</button>' : ''}</div>` : ''}
        ${e.is_organizer && !e.cancelled && e.phase === 'upcoming' ? '<button class="btn btn-danger" id="cancel">Annulla evento</button>' : ''}
      </div>
      <div>
        <div class="map" id="map" style="height:220px"></div>
        <div class="row" style="margin:8px 0"><a class="btn" href="${nav}" target="_blank" rel="noopener">${ic.pin} Indicazioni</a><button class="btn" id="share" type="button">Condividi</button></div>
        <h2>Giocatori (${e.players.length})</h2>
        <div class="players">${e.players.map(p => playerRow(p)).join('') || '<p class="muted">Ancora nessuno.</p>'}</div>
        ${e.waitlist.length ? `<h2>Lista d'attesa</h2><div class="players">${e.waitlist.map(p => playerRow(p)).join('')}</div>` : ''}
      </div>
    </div>`;
  const map = makeMap(document.getElementById('map'), [e.court.lat, e.court.lng], 16);
  L.marker([e.court.lat, e.court.lng], { icon: pinIcon(e.state) }).addTo(map);

  const act = async (path, body, okMsg) => {
    if (!S.me) return needLogin('Accedi per partecipare');
    try { const r = await api(path, { method: 'POST', body: body || {} }); if (okMsg) toast(typeof okMsg === 'function' ? okMsg(r) : okMsg); pageEvent(id); refreshUnread(); }
    catch (err) { toast(err.message, true); }
  };
  const $ = id => document.getElementById(id);
  if ($('join')) $('join').onclick = () => act(`events/${id}/join`, null, r => r.status === 'going' ? 'Il posto è tuo! 🏀' : "Sei in lista d'attesa: ti avvisiamo se si libera un posto");
  if ($('leave')) $('leave').onclick = () => confirm('Vuoi davvero liberare il tuo posto?') && act(`events/${id}/leave`, null, 'Posto liberato');
  if ($('cancel')) $('cancel').onclick = () => confirm('Annullare l\'evento? Tutti i partecipanti riceveranno una notifica.') && act(`events/${id}/cancel`, null, 'Evento annullato');
  if ($('live')) $('live').onclick = () => act(`events/${id}/live`, { on: !e.live }, r => e.live ? 'Ricerca giocatori chiusa' : `Avviso inviato a ${r.notified} ${r.notified === 1 ? 'giocatore' : 'giocatori'} nelle vicinanze`);
  if ($('save-att')) $('save-att').onclick = () => {
    const players = {};
    document.querySelectorAll('[data-att]').forEach(c => (players[c.dataset.att] = c.checked));
    act(`events/${id}/attendance`, { players }, 'Presenze salvate');
  };
  $('share').onclick = async () => {
    const url = location.href, text = `${e.title} · ${fmtDay(e.starts_at)} · ${e.court.name} (${e.going}/${e.slots})`;
    if (navigator.share) navigator.share({ title: 'HoopsMeet', text, url }).catch(() => {});
    else { await navigator.clipboard?.writeText(text + ' ' + url); toast('Link copiato'); }
  };
}

async function pageCourt(id) {
  const { court: c, events } = await api('courts/' + id);
  view().innerHTML = `
    <div class="two-col">
      <div class="detail-head">
        ${c.photo ? `<img class="court-photo" src="${h(c.photo)}" alt="Foto di ${h(c.name)}">` : courtArt()}
        <h1>${h(c.name)}</h1>
        ${c.address ? `<div class="meta" style="font-size:1rem"><span>${ic.pin}${h(c.address)}</span></div>` : ''}
        <div class="row"><span class="pill">${c.indoor ? 'Al chiuso' : "All'aperto"}</span><span class="pill">${c.paid ? 'A pagamento' : 'Gratis'}</span><span class="pill">${c.hoops} canestri</span>
          ${c.verified ? `<span class="pill ok">${ic.check}Verificato</span>` : `<span class="pill warn">Da verificare (${c.confirmations}/2)</span>`}</div>
        <p class="small muted">Aggiunto da ${h(c.creator)}. ${c.confirmations} ${c.confirmations === 1 ? 'conferma' : 'conferme'} dalla community.</p>
        ${S.me && S.me.id !== c.created_by && !c.confirmed_by_me ? '<div class="card"><strong>Ci sei stato?</strong><p class="small muted">Conferma che il campo esiste ed è come descritto: aiuti gli altri a fidarsi.</p><button class="btn btn-green" id="confirm">Confermo, il campo esiste</button></div>' : ''}
        ${c.confirmed_by_me ? '<p class="pill ok">Hai confermato questo campo</p>' : ''}
        <a class="btn btn-primary btn-lg" href="#/nuovo-evento?campo=${c.id}">${ic.plus} Crea un evento qui</a>
      </div>
      <div>
        <div class="map" id="map" style="height:240px"></div>
        <div class="row" style="margin:8px 0"><a class="btn" href="https://www.google.com/maps/dir/?api=1&destination=${c.lat},${c.lng}" target="_blank" rel="noopener">${ic.pin} Indicazioni</a></div>
        <h2>Prossimi eventi</h2>
        <div class="list">${events.length ? events.map(eventItem).join('') : '<p class="muted">Nessun evento in programma su questo campo.</p>'}</div>
      </div>
    </div>`;
  const map = makeMap(document.getElementById('map'), [c.lat, c.lng], 16);
  L.marker([c.lat, c.lng], { icon: pinIcon('court') }).addTo(map);
  const b = document.getElementById('confirm');
  if (b) b.onclick = async () => { try { await api(`courts/${id}/confirm`, { method: 'POST' }); toast('Grazie per la conferma!'); pageCourt(id); } catch (err) { toast(err.message, true); } };
}

async function pageNewEvent(params) {
  if (!S.me) return needLogin('Accedi per creare un evento');
  await locate();
  const { courts } = await api(`courts?lat=${S.pos.lat}&lng=${S.pos.lng}&radius=25`);
  const pre = +params.get('campo') || 0;
  if (pre && !courts.some(c => c.id === pre)) {
    try { const { court } = await api('courts/' + pre); courts.unshift(court); } catch (e) { /* campo inesistente: si sceglie dall'elenco */ }
  }
  const d = new Date(Date.now() + 2 * 3600 * 1000); d.setMinutes(d.getMinutes() < 30 ? 30 : 60, 0, 0);
  const local = new Date(d - d.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
  view().innerHTML = `
    <h1>Crea un evento</h1>
    ${courts.length ? '' : '<div class="notice">Non ci sono campi entro 25 km: <a href="#/nuovo-campo">aggiungi prima il campo</a>.</div>'}
    <form class="card" id="f" novalidate>
      <div class="field"><label for="court">Campo</label>
        <select id="court" name="court_id" required>${courts.map(c => `<option value="${c.id}" ${c.id === pre ? 'selected' : ''}>${h(c.name)}${c.distance_km != null ? ' · ' + fmtKm(c.distance_km) : ''}${c.verified ? '' : ' (da verificare)'}</option>`).join('')}</select>
        <span class="hint">Non lo trovi? <a href="#/nuovo-campo">Aggiungi un campo</a></span></div>
      <div class="grid2">
        <div class="field"><label for="when">Giorno e ora</label><input type="datetime-local" id="when" value="${local}" required></div>
        <div class="field"><label for="dur">Durata</label><select id="dur" name="duration_min">${[60, 90, 120, 180].map(m => `<option value="${m}" ${m === 90 ? 'selected' : ''}>${m >= 120 ? m / 60 + ' ore' : m === 90 ? '1 ora e mezza' : '1 ora'}</option>`).join('')}</select></div>
      </div>
      <div class="grid2">
        <div class="field"><label for="format">Formato</label><select id="format" name="format"><option value="3vs3">3vs3 (mezzo campo)</option><option value="5vs5">5vs5 (campo intero)</option></select></div>
        <div class="field"><label for="slots">Posti totali</label><input type="number" id="slots" name="slots" min="2" max="40" value="6" required><span class="hint">Te compreso. Con i cambi puoi metterne di più.</span></div>
      </div>
      <div class="grid2">
        <div class="field"><label for="level">Livello richiesto</label><select id="level" name="level">${Object.entries(LEVELS).map(([k, v]) => `<option value="${k}">${v}</option>`).join('')}</select></div>
        <div class="field"><label for="kind">Tipo</label><select id="kind" name="kind"><option value="partita">Partita amichevole</option><option value="torneo">Torneo amatoriale</option></select></div>
      </div>
      <div class="field"><label for="title">Titolo <span class="muted">(facoltativo)</span></label><input id="title" name="title" maxlength="80" placeholder="es. Pickup del giovedì"></div>
      <div class="field"><label for="notes">Note <span class="muted">(facoltativo)</span></label><textarea id="notes" name="notes" rows="3" maxlength="500" placeholder="Porta una maglia chiara e una scura, si gioca ai 21…"></textarea></div>
      <div class="field"><label for="repeat">Ripeti</label><select id="repeat" name="repeat_weeks"><option value="0">Solo questa volta</option>${[3, 5, 7].map(n => `<option value="${n}">Ogni settimana per ${n + 1} settimane</option>`).join('')}</select></div>
      <p class="error" id="err" hidden></p>
      <button class="btn btn-primary btn-block btn-lg" ${courts.length ? '' : 'disabled'}>Crea evento</button>
    </form>`;
  const fmt = document.getElementById('format'), slots = document.getElementById('slots');
  fmt.onchange = () => (slots.value = fmt.value === '3vs3' ? 6 : 10);
  document.getElementById('f').onsubmit = async ev => {
    ev.preventDefault();
    const f = ev.target, when = new Date(document.getElementById('when').value);
    const err = document.getElementById('err');
    if (isNaN(when)) { err.textContent = 'Scegli giorno e ora'; err.hidden = false; return; }
    const body = Object.fromEntries(new FormData(f));
    body.starts_at = when.toISOString();
    f.querySelector('button').disabled = true;
    try { const { id } = await api('events', { method: 'POST', body }); toast('Evento creato! Condividilo con i tuoi amici'); location.hash = '#/evento/' + id; }
    catch (e2) { err.textContent = e2.message; err.hidden = false; f.querySelector('button').disabled = false; }
  };
}

async function pageNewCourt() {
  if (!S.me) return needLogin('Accedi per aggiungere un campo');
  await locate();
  view().innerHTML = `
    <h1>Aggiungi un campo</h1>
    <form class="card" id="f" novalidate>
      <div class="field"><label>Posizione</label><div class="map pick" id="map"></div>
        <span class="hint">Trascina il segnaposto o tocca la mappa nel punto esatto del campo.</span>
        <button type="button" class="btn" id="here" style="margin-top:6px">${ic.target} Sono al campo adesso</button></div>
      <div class="field"><label for="name">Nome</label><input id="name" name="name" maxlength="80" required placeholder="es. Campetto Villa Floridiana"></div>
      <div class="field"><label for="address">Indirizzo o indicazioni <span class="muted">(facoltativo)</span></label><input id="address" name="address" maxlength="160" placeholder="es. ingresso da via Cimarosa"></div>
      <div class="grid2">
        <div class="field"><label for="indoor">Tipo</label><select id="indoor" name="indoor"><option value="0">All'aperto</option><option value="1">Al chiuso</option></select></div>
        <div class="field"><label for="paid">Costo</label><select id="paid" name="paid"><option value="0">Gratis</option><option value="1">A pagamento</option></select></div>
      </div>
      <div class="field"><label for="hoops">Numero di canestri</label><input type="number" id="hoops" name="hoops" min="1" max="12" value="2"></div>
      <div class="field"><label for="photo">Foto <span class="muted">(facoltativa)</span></label><input type="file" id="photo" name="photo" accept="image/jpeg,image/png,image/webp">
        <span class="hint">La foto viene ricompressa e ripulita dai dati di posizione.</span></div>
      <p class="error" id="err" hidden></p>
      <button class="btn btn-primary btn-block btn-lg">Aggiungi campo</button>
      <p class="hint">Il campo diventa "Verificato" quando altri 2 giocatori lo confermano.</p>
    </form>`;
  const map = makeMap(document.getElementById('map'), [S.pos.lat, S.pos.lng], 16);
  const marker = L.marker([S.pos.lat, S.pos.lng], { draggable: true, icon: pinIcon('court') }).addTo(map);
  map.on('click', e => marker.setLatLng(e.latlng));
  document.getElementById('here').onclick = async () => { await locate(true); if (!S.posReal) return toast('Posizione non disponibile', true); marker.setLatLng([S.pos.lat, S.pos.lng]); map.setView([S.pos.lat, S.pos.lng], 17); };
  document.getElementById('f').onsubmit = async ev => {
    ev.preventDefault();
    const f = ev.target, fd = new FormData(f), err = document.getElementById('err');
    const p = marker.getLatLng();
    fd.set('lat', p.lat.toFixed(6)); fd.set('lng', p.lng.toFixed(6));
    if (!fd.get('photo') || !fd.get('photo').size) fd.delete('photo');
    f.querySelector('button').disabled = true;
    try { const { id } = await api('courts', { method: 'POST', form: fd }); toast('Campo aggiunto, grazie!'); location.hash = '#/campo/' + id; }
    catch (e2) {
      err.innerHTML = h(e2.message) + (e2.data?.existing_id ? ` <a href="#/campo/${e2.data.existing_id}">Apri il campo esistente</a>` : '');
      err.hidden = false; f.querySelector('button').disabled = false;
    }
  };
}

function pageLogin(params) {
  if (S.me) { location.hash = '#/profilo'; return; }
  const isNew = params.get('nuovo') === '1';
  view().innerHTML = `
    <div style="max-width:440px;margin:0 auto">
      <h1>${isNew ? 'Crea il tuo account' : 'Accedi'}</h1>
      <form class="card" id="f">
        ${isNew ? `<div class="field"><label for="name">Nome o soprannome</label><input id="name" name="name" maxlength="40" required autocomplete="nickname"></div>` : ''}
        <div class="field"><label for="email">Email</label><input type="email" id="email" name="email" required autocomplete="email"></div>
        <div class="field"><label for="password">Password</label><input type="password" id="password" name="password" required minlength="${isNew ? 8 : 1}" autocomplete="${isNew ? 'new-password' : 'current-password'}">${isNew ? '<span class="hint">Almeno 8 caratteri.</span>' : ''}</div>
        ${isNew ? `<div class="grid2"><div class="field"><label for="level">Livello</label><select id="level" name="level">${['principiante', 'intermedio', 'avanzato'].map(l => `<option value="${l}" ${l === 'intermedio' ? 'selected' : ''}>${LEVELS[l]}</option>`).join('')}</select></div>
          <div class="field"><label for="role">Ruolo</label><select id="role" name="role">${Object.entries(ROLES).map(([k, v]) => `<option value="${k}">${v}</option>`).join('')}</select></div></div>` : ''}
        <p class="error" id="err" hidden></p>
        <button class="btn btn-primary btn-block btn-lg">${isNew ? 'Iscriviti gratis' : 'Accedi'}</button>
      </form>
      <p class="muted" style="text-align:center">${isNew ? 'Hai già un account? <a href="#/accedi">Accedi</a>' : 'Non hai un account? <a href="#/accedi?nuovo=1">Iscriviti gratis</a>'}</p>
    </div>`;
  document.getElementById('f').onsubmit = async ev => {
    ev.preventDefault();
    const err = document.getElementById('err');
    try {
      await api(isNew ? 'auth/register' : 'auth/login', { method: 'POST', body: Object.fromEntries(new FormData(ev.target)) });
      await loadMe();
      sendPosition();
      toast(isNew ? `Benvenuto ${S.me.name}! 🏀` : `Ciao ${S.me.name}!`);
      location.hash = sessionStorage.getItem('hm_after_login') || '#/eventi';
      sessionStorage.removeItem('hm_after_login');
    } catch (e2) { err.textContent = e2.message; err.hidden = false; }
  };
}

async function pageProfile() {
  if (!S.me) return pageLogin(new URLSearchParams());
  const [{ events }, pub] = await Promise.all([api('events?mine=1'), api('users/' + S.me.id)]);
  const u = S.me;
  const upcoming = events.filter(e => e.phase !== 'ended' && !e.cancelled);
  const toConfirm = events.filter(e => e.is_organizer && e.phase === 'ended' && !e.cancelled);
  const pushState = !('PushManager' in window) ? 'unsupported' : Notification.permission;
  view().innerHTML = `
    <div class="two-col">
      <div>
        <div class="card">
          <div class="row"><span class="avatar" style="width:56px;height:56px;font-size:1.3rem">${initials(u.name)}</span><div><h1 style="margin:0">${h(u.name)}</h1><span class="muted small">${h(LEVELS[u.level])} · ${h(ROLES[u.role])}</span></div></div>
          <div class="stats" style="margin-top:12px">
            <div><strong style="color:${u.reliability >= 80 ? '#4ade80' : u.reliability >= 50 ? '#fde047' : '#fca5a5'}">${u.reliability}%</strong><span class="small muted">Affidabilità</span></div>
            <div><strong>${u.games_played}</strong><span class="small muted">Partite</span></div>
            <div><strong>${u.no_shows}</strong><span class="small muted">Assenze</span></div>
          </div>
          <p class="hint">L'affidabilità parte da 100%: +2 per ogni partita giocata, −15 se prenoti e non ti presenti.</p>
        </div>
        ${toConfirm.length ? `<h2>Da confermare</h2><div class="list">${toConfirm.map(eventItem).join('')}</div><p class="hint">Apri la partita e segna chi si è presentato.</p>` : ''}
        <h2>Le mie prossime partite</h2>
        <div class="list">${upcoming.length ? upcoming.map(eventItem).join('') : '<p class="muted">Nessuna partita in programma. <a href="#/eventi">Trova un evento</a></p>'}</div>
        ${pub.recent.length ? `<h2>Ultime partite giocate</h2><div class="list">${pub.recent.map(r => `<a class="card item" href="#/evento/${r.id}"><div class="info"><h3>${h(r.title)}</h3><div class="meta"><span>${h(r.court)}</span><span>${h(fmtDay(r.starts_at))}</span></div></div></a>`).join('')}</div>` : ''}
      </div>
      <div>
        <h2>Notifiche sul telefono</h2>
        <div class="card">
          ${pushState === 'granted' ? '<p>✅ Attive su questo dispositivo.</p>' : pushState === 'denied' ? '<p class="small">Le notifiche sono bloccate nelle impostazioni del browser per questo sito.</p>' : pushState === 'unsupported' ? '<p class="small">Questo browser non supporta le notifiche push. Su iPhone installa prima l\'app nella schermata Home (Condividi → Aggiungi a Home).</p>' : '<p class="small">Ricevi promemoria, posti liberati e partite che cercano giocatori vicino a te.</p><button class="btn btn-primary" id="push">Attiva le notifiche</button>'}
        </div>
        <h2>Profilo giocatore</h2>
        <form class="card" id="f">
          <div class="field"><label for="name">Nome</label><input id="name" name="name" maxlength="40" value="${h(u.name)}" required></div>
          <div class="grid2">
            <div class="field"><label for="level">Livello</label><select id="level" name="level">${['principiante', 'intermedio', 'avanzato'].map(l => `<option value="${l}" ${u.level === l ? 'selected' : ''}>${LEVELS[l]}</option>`).join('')}</select></div>
            <div class="field"><label for="role">Ruolo</label><select id="role" name="role">${Object.entries(ROLES).map(([k, v]) => `<option value="${k}" ${u.role === k ? 'selected' : ''}>${v}</option>`).join('')}</select></div>
          </div>
          <div class="field"><label for="pref">Formato preferito</label><select id="pref" name="pref_format">${[['tutti', 'Indifferente'], ['3vs3', '3vs3'], ['5vs5', '5vs5']].map(([k, v]) => `<option value="${k}" ${u.pref_format === k ? 'selected' : ''}>${v}</option>`).join('')}</select></div>
          <div class="field"><label for="bio">Due righe su di te</label><textarea id="bio" name="bio" maxlength="280" rows="2" placeholder="es. Gioco da 10 anni, tiro da tre, disponibile la sera">${h(u.bio)}</textarea></div>
          <label class="check"><input type="checkbox" name="notify_live" value="1" ${u.notify_live ? 'checked' : ''}> Avvisami quando una partita vicino a me cerca giocatori</label>
          <p class="hint">Per questo avviso salviamo la tua ultima zona, arrotondata a circa 100 metri.</p>
          <button class="btn btn-primary" style="margin-top:8px">Salva profilo</button>
        </form>
        <p class="small muted">${h(u.email)}</p>
        <button class="btn btn-danger" id="logout">Esci</button>
      </div>
    </div>`;
  document.getElementById('f').onsubmit = async ev => {
    ev.preventDefault();
    try { await api('me', { method: 'PUT', body: Object.fromEntries(new FormData(ev.target)) }); await loadMe(); toast('Profilo salvato'); pageProfile(); }
    catch (e2) { toast(e2.message, true); }
  };
  document.getElementById('logout').onclick = async () => { await api('auth/logout', { method: 'POST' }); await loadMe(); location.hash = '#/eventi'; };
  const pb = document.getElementById('push');
  if (pb) pb.onclick = enablePush;
}

async function pagePlayer(id) {
  const { user: u, recent } = await api('users/' + id);
  view().innerHTML = `
    <div style="max-width:560px;margin:0 auto">
      <div class="card">
        <div class="row"><span class="avatar" style="width:56px;height:56px;font-size:1.3rem">${initials(u.name)}</span><div><h1 style="margin:0">${h(u.name)}</h1><span class="muted small">${h(LEVELS[u.level])} · ${h(ROLES[u.role])}${u.pref_format !== 'tutti' ? ' · preferisce il ' + h(u.pref_format) : ''}</span></div></div>
        ${u.bio ? `<p>${h(u.bio)}</p>` : ''}
        <div class="stats" style="margin-top:12px">
          <div><strong style="color:${u.reliability >= 80 ? '#4ade80' : u.reliability >= 50 ? '#fde047' : '#fca5a5'}">${u.reliability}%</strong><span class="small muted">Affidabilità</span></div>
          <div><strong>${u.games_played}</strong><span class="small muted">Partite</span></div>
          <div><strong>${u.no_shows}</strong><span class="small muted">Assenze</span></div>
        </div>
      </div>
      ${recent.length ? `<h2>Ultime partite</h2><div class="list">${recent.map(r => `<a class="card item" href="#/evento/${r.id}"><div class="info"><h3>${h(r.title)}</h3><div class="meta"><span>${h(r.court)}</span><span>${h(fmtDay(r.starts_at))}</span></div></div></a>`).join('')}</div>` : ''}
    </div>`;
}

async function pageNotifications() {
  if (!S.me) return needLogin();
  const { notifications } = await api('notifications');
  const emoji = { live: '📣', promoted: '🎉', reminder: '⏰', join: '🙋', cancelled: '🚫', noshow: '⚠️', court: '✅' };
  view().innerHTML = `
    <h1>Notifiche</h1>
    <div class="list">${notifications.length ? notifications.map(n => `<a class="card notif ${n.read ? '' : 'unread'}" href="${h(n.link || '#/notifiche')}">
      <span style="font-size:1.4rem">${emoji[n.kind] || '🏀'}</span><div><strong>${h(n.title)}</strong><div class="small">${h(n.body)}</div><div class="when">${ago(n.created_at)}</div></div></a>`).join('')
      : '<div class="card empty"><div class="big">🔔</div><p>Nessuna notifica.</p></div>'}</div>`;
  if (notifications.some(n => !n.read)) api('notifications/read', { method: 'POST' }).then(() => setUnread(0)).catch(() => {});
}

// ---------- Notifiche push ----------

async function enablePush() {
  try {
    const perm = await Notification.requestPermission();
    if (perm !== 'granted') return toast('Notifiche non autorizzate', true);
    const { key } = await api('push/key');
    if (!key) return toast('Notifiche push non configurate sul server', true);
    const reg = await navigator.serviceWorker.ready;
    const raw = Uint8Array.from(atob(key.replace(/-/g, '+').replace(/_/g, '/') + '=='.slice(0, (4 - key.length % 4) % 4)), c => c.charCodeAt(0));
    const sub = (await reg.pushManager.getSubscription()) || await reg.pushManager.subscribe({ userVisibleOnly: true, applicationServerKey: raw });
    await api('push/subscribe', { method: 'POST', body: { endpoint: sub.endpoint } });
    toast('Notifiche attivate 🔔');
    pageProfile();
  } catch (e) { toast('Non riesco ad attivare le notifiche: ' + e.message, true); }
}

// ---------- Avvio e navigazione ----------

function setUnread(n) {
  S.unread = n;
  const b = document.getElementById('unread');
  b.textContent = n > 9 ? '9+' : n;
  b.hidden = !n;
}

async function refreshUnread() {
  if (!S.me) return setUnread(0);
  try { const { unread } = await api('notifications?latest=1'); setUnread(unread); } catch (e) { /* offline */ }
}

async function loadMe() {
  const d = await api('me');
  S.me = d.user; S.csrf = d.csrf; S.center = d.default_center;
  setUnread(d.unread);
  document.getElementById('me-btn').classList.toggle('on', !!S.me);
}

const routes = [
  [/^\/eventi$/, pageEvents, 'eventi'], [/^\/campi$/, pageCourts, 'campi'], [/^\/mappa$/, pageMap, 'mappa'],
  [/^\/evento\/(\d+)$/, m => pageEvent(+m[1]), 'eventi'], [/^\/campo\/(\d+)$/, m => pageCourt(+m[1]), 'campi'],
  [/^\/nuovo-evento$/, (m, p) => pageNewEvent(p), 'eventi'], [/^\/nuovo-campo$/, pageNewCourt, 'campi'],
  [/^\/accedi$/, (m, p) => pageLogin(p), ''], [/^\/profilo$/, pageProfile, ''], [/^\/notifiche$/, pageNotifications, ''],
  [/^\/giocatore\/(\d+)$/, m => pagePlayer(+m[1]), ''],
];

async function router() {
  const [path, qs] = (location.hash.slice(1) || '/eventi').split('?');
  const params = new URLSearchParams(qs || '');
  const r = routes.find(([re]) => re.test(path));
  if (!r) { location.hash = '#/eventi'; return; }
  clearMaps();
  document.querySelectorAll('.tabs a').forEach(a => a.classList.toggle('on', a.dataset.tab === r[2]));
  document.getElementById('bell').classList.toggle('on', path === '/notifiche');
  view().innerHTML = '<div class="loading">Caricamento…</div>';
  window.scrollTo(0, 0);
  try { await r[1](path.match(r[0]), params); }
  catch (e) {
    if (e.status === 401) return needLogin();
    view().innerHTML = `<div class="card empty"><div class="big">😕</div><p>${h(e.message)}</p><a class="btn" href="#/eventi">Torna agli eventi</a></div>`;
  }
}

async function start() {
  S.radius = +localStorage.getItem('hm_radius') || 5;
  try { await loadMe(); } catch (e) { /* offline: si prova comunque */ }
  window.addEventListener('hashchange', router);
  router();
  setInterval(refreshUnread, 60000);
  document.addEventListener('visibilitychange', () => document.visibilityState === 'visible' && refreshUnread());
  if ('serviceWorker' in navigator) navigator.serviceWorker.register('sw.js').catch(() => {});
}

document.addEventListener('DOMContentLoaded', start);

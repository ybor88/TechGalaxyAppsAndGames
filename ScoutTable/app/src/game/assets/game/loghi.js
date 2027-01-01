// ScoutTable Game — stemmi di club, nazionali e competizioni: l'immagine principale della voce su en.wikipedia, come nelle card di ScoutTable.
// Si scaricano una volta sola e restano sul telefono. I marchi sono dei rispettivi titolari: uso personale. © Roberto Di Flumeri
const API = 'https://en.wikipedia.org/w/api.php', SCAFFALE = 'stg-stemmi-1', CH = 'stg_wiki', memo = new Map(), attesa = new Map(); let indirizzi = null, timer = 0, pausaFino = 0, inCorso = 0; const coda = [];
const leggi = () => { if (!indirizzi) { try { indirizzi = JSON.parse(localStorage.getItem(CH)) || {}; } catch (e) { indirizzi = {}; } } return indirizzi; }, salva = () => { try { localStorage.setItem(CH, JSON.stringify(indirizzi)); } catch (e) { /* spazio finito: si cercano di nuovo */ } }, dorme = (ms) => new Promise((r) => setTimeout(r, ms));
const FISSI = { EuroLeague: ['Euroleague Basketball'], 'FIFA World Cup': ['FIFA'], 'FIFA Women\'s World Cup': ['FIFA'], 'FIFA U-20 World Cup': ['FIFA'], 'Copa América': ['CONMEBOL'], 'FIBA Women\'s Basketball World Cup': ['FIBA'], 'UEFA European Championship': ['UEFA Euro 2024', 'UEFA'], 'UEFA Women\'s Championship': ['UEFA Women\'s Euro 2025', 'UEFA'], 'NBA G League': ['2025–26 NBA G League season'], 'ABA League': ['ABA League JTD'], 'Belgian Pro League': ['Belgian First Division A'], 'EuroLeague Next Generation Tournament': ['Euroleague Basketball'], 'Campionato Primavera 1': ['Lega Serie A'], 'Coppa Italia (women\'s football)': ['Coppa Italia'] };
/** Altre voci da provare quando quella giusta non ha un'immagine: la sezione principale del club, la federazione, il Paese. */
function alternative(t) {
  const a = [...(FISSI[t] || [])]; let m; if ((m = t.match(/^(.+?) (?:men's |women's )?basketball$/))) a.push(m[1]); if ((m = t.match(/^(.+?) women's national (basketball|football|soccer) team$/))) a.push(m[2] === 'basketball' ? `${m[1]} men's national basketball team` : `${m[1]} national football team`, m[1]); else if ((m = t.match(/^(.+?) (?:men's )?national .+ team$/))) a.push(m[1]);
  if (/\((women|women's basketball|basketball|football|men's basketball)\)$/.test(t)) a.push(t.replace(/ \([^)]*\)$/, '')); if (/ (Women|W\.F\.C\.|Féminin|Femenino|Femení)$/.test(t)) a.push(t.replace(/ Women$/, '').replace(/ (Féminin|Femenino|Femení)$/, '').replace(/ W\.F\.C\.$/, ' F.C.')); return a;
}
async function chiedi(titoli) { // l'indirizzo dell'immagine per ogni voce
  const out = {}; for (let i = 0; i < titoli.length; i += 40) {
    const l = titoli.slice(i, i + 40); let j = null; for (let k = 0; k < 4 && !j; k++) { const w = pausaFino - Date.now(); if (w > 0) await dorme(w); const r = await fetch(API + '?' + new URLSearchParams({ action: 'query', prop: 'pageimages', piprop: 'thumbnail', pithumbsize: '330', pilicense: 'any', pilimit: 'max', redirects: '1', format: 'json', formatversion: '2', origin: '*', titles: l.join('|') })); if (r.ok) j = await r.json().catch(() => null); if (!j) pausaFino = Date.now() + 4000 * (k + 1); } if (!j || !j.query) throw new Error('nessuna risposta');
    const da = {}; for (const x of [...(j.query.normalized || []), ...(j.query.redirects || [])]) da[x.from] = x.to; const p = {}; for (const x of j.query.pages || []) if (x.thumbnail) p[x.title] = x.thumbnail.source; for (const t of l) { let y = t; for (let k = 0; k < 4 && da[y]; k++) y = da[y]; out[t] = p[y] || ''; } if (i + 40 < titoli.length) await dorme(500);
  } return out;
}
async function smaltisci() {
  timer = 0; const l = [...attesa.keys()].filter((t) => !attesa.get(t).via); if (!l.length) return; for (const t of l) attesa.get(t).via = true; const I = leggi();
  try { const r = await chiedi(l), no = l.filter((t) => !r[t]), alt = new Map(no.map((t) => [t, alternative(t)])), tutte = [...new Set([...alt.values()].flat())]; if (tutte.length) { const q = await chiedi(tutte); for (const [t, a] of alt) r[t] = a.map((x) => q[x]).find(Boolean) || ''; } for (const t of l) { I[t] = r[t] || Date.now(); } salva(); for (const t of l) { attesa.get(t).ok(r[t]); attesa.delete(t); } } catch (e) { for (const t of l) { attesa.get(t).ok(null); attesa.delete(t); } }
}
function indirizzo(t) { const v = leggi()[t]; if (typeof v === 'string' || (v && Date.now() - v < 30 * 864e5)) return Promise.resolve(typeof v === 'string' ? v : ''); let x = attesa.get(t); if (!x) { x = {}; x.p = new Promise((ok) => { x.ok = ok; }); attesa.set(t, x); } if (!timer) timer = setTimeout(smaltisci, 80); return x.p; }
async function conTurno(f) { if (inCorso >= 4) await new Promise((ok) => coda.push(ok)); inCorso++; try { return await f(); } finally { inCorso--; const n = coda.shift(); if (n) n(); } }
/** Lo stemma di una voce come indirizzo locale, oppure null. */
export function stemmaDi(titolo) {
  if (!titolo || titolo === '-') return Promise.resolve(null); if (!memo.has(titolo)) memo.set(titolo, (async () => {
    const k = 'https://stemmi.locale/' + encodeURIComponent(titolo), S = 'caches' in window ? await caches.open(SCAFFALE).catch(() => null) : null, c = S && await S.match(k).catch(() => null); if (c) return URL.createObjectURL(await c.blob());
    if (!navigator.onLine) return null; const u = await indirizzo(titolo); if (!u) return null; return conTurno(async () => { const r = await fetch(u); if (!r.ok) return null; const b = await r.blob(); if (S) await S.put(k, new Response(b, { headers: { 'Content-Type': b.type } })).catch(() => {}); return URL.createObjectURL(b); });
  })().catch(() => null).then((u) => { if (!u) memo.delete(titolo); return u; })); return memo.get(titolo);
}
export async function immagineDi(titolo) { const u = await stemmaDi(titolo); if (!u) return null; const i = new Image(); i.src = u; try { await i.decode(); return i; } catch (e) { return null; } }
const tinta = (n) => { let h = 5; for (const c of n) h = (h * 31 + c.charCodeAt(0)) >>> 0; return `hsl(${h % 360} 45% 32%)`; }, iniziali = (n) => n.replace(/[^\p{L}\p{N} ]/gu, '').split(/\s+/).filter((x) => x.length > 1 || /\d/.test(x)).slice(0, 2).map((x) => x[0]).join('').toUpperCase();
/** Segnaposto con le iniziali, sostituito dallo stemma quando arriva. */
export const segno = (titolo, nome, cl = '') => `<span class="stm ${cl}" data-w="${titolo.replace(/&/g, '&amp;').replace(/"/g, '&quot;')}" style="--h:${tinta(nome)}" aria-hidden="true">${iniziali(nome)}</span>`;
export function riempi(el) { for (const s of el.querySelectorAll('.stm[data-w]')) { const t = s.dataset.w; s.removeAttribute('data-w'); stemmaDi(t).then((u) => { if (!u || !s.isConnected) return; const i = new Image(); i.alt = ''; i.onload = () => { s.textContent = ''; s.classList.add('ok'); s.appendChild(i); }; i.src = u; }); } }

// ScoutTable Game — dalle tabelle lette nella pagina alla squadra che scende in campo: ruoli, medie e formazione.
// © Roberto Di Flumeri
export const norm = (s) => String(s || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase().replace(/[^a-z0-9%+]+/g, ' ').trim();
export const numero = (s) => { let t = String(s ?? '').trim().replace(/\s/g, ''); if (!t) return null; if (/^-?\d{1,3}(,\d{3})+(\.\d+)?$/.test(t)) t = t.replace(/,/g, ''); else t = t.replace(',', '.'); const n = parseFloat(t.replace('%', '')); return Number.isFinite(n) ? n : null; };
const clamp = (v, a, b) => (v < a ? a : v > b ? b : v), somma = (l, f) => l.reduce((a, x) => a + (f(x) || 0), 0);

// ---------- nomi delle colonne: FBref e Basketball-Reference usano data-stat, Proballers e i CSV i titoli ----------
const CALCIO = {
  nome: ['player', 'giocatore', 'nome'], naz: ['nationality', 'nation'], ruolo: ['position', 'pos', 'ruolo'], eta: ['age', 'eta'], pres: ['games', 'mp', 'matches played', 'presenze'], tit: ['games starts', 'starts'], min: ['minutes', 'min', 'minuti'], n90: ['minutes 90s', '90s'],
  gol: ['goals', 'gls', 'gol'], assist: ['assists', 'ast', 'assist'], rig: ['pens made', 'pk'], tiri: ['shots', 'sh', 'shots total'], porta: ['shots on target', 'sot'], gialli: ['cards yellow', 'crdy'], rossi: ['cards red', 'crdr'], falli: ['fouls', 'fls'], contrasti: ['tackles won', 'tklw', 'tackles'], intercetti: ['interceptions', 'int'],
  subiti: ['gk goals against', 'ga'], parate: ['gk saves', 'saves'], pparate: ['gk save pct', 'save%'], num: ['shirtnumber', 'number', '#'],
};
const BASKET = {
  nome: ['name display', 'player', 'giocatore', 'joueur', 'jugador', 'nome', 'spieler'], ruolo: ['pos', 'position', 'ruolo', 'poste'], pres: ['games', 'g', 'gp', 'mj', 'pg', 'partite'], tit: ['games started', 'gs', 'st'], min: ['mp per g', 'mp', 'min', 'minutes', 'mins'], pti: ['pts per g', 'pts', 'points', 'punti', 'pt'],
  m2: ['fg2 per g', '2m', '2pm', '2p', '2fgm'], a2: ['fg2a per g', '2a', '2pa', '2fga'], p2: ['fg2 pct', '2%', '2p%', '2pts%', '2pt%', '2fg%', '% 2'], m3: ['fg3 per g', '3m', '3pm', '3p', '3fgm'], a3: ['fg3a per g', '3a', '3pa', '3fga'], p3: ['fg3 pct', '3%', '3p%', '3pts%', '3pt%', '3fg%', '% 3'],
  mf: ['fg per g', 'fg', 'fgm'], af: ['fga per g', 'fga'], pf: ['fg pct', 'fg%'], ml: ['ft per g', 'ft', 'ftm', '1m'], al: ['fta per g', 'fta', '1a'], pl: ['ft pct', 'ft%', '1%', '% ft'], off: ['orb per g', 'orb', 'or', 'off', 'oreb', 'ro'], dif: ['drb per g', 'drb', 'dr', 'def', 'dreb', 'rd'], rimb: ['trb per g', 'trb', 'reb', 'rebounds', 'tr', 'rimbalzi'],
  assist: ['ast per g', 'ast', 'assists', 'as', 'pd', 'assist'], rec: ['stl per g', 'stl', 'steals', 'st', 'in', 'pr'], stop: ['blk per g', 'blk', 'blocks', 'bs', 'ct', 'sd'], perse: ['tov per g', 'tov', 'to', 'turnovers', 'bp', 'pp'], falli: ['pf per g', 'pf', 'fo', 'fouls'], eff: ['eff', 'eval', 'pir'], num: ['number', '#', 'no', 'no.'],
  // coppie "fatti-tentati"
  c2: ['2m 2a', '2m a', '2pm a', '2pts', '2fg', '2 pts', '2fgm a'], c3: ['3m 3a', '3m a', '3pm a', '3pts', '3fg', '3 pts', '3fgm a'], cl: ['1m 1a', '1m a', 'ftm a', 'ftm fta', 'fts', 'lf'], cf: ['fgm a', 'fgm fga', 'fgs'],
};
const chiave = (mappa) => { const m = new Map(); for (const k in mappa) for (const n of mappa[k]) if (!m.has(n)) m.set(n, k); return (t) => m.get(norm(t.replace(/_/g, ' '))); };
const chCalcio = chiave(CALCIO), chBasket = chiave(BASKET);
const TESTI = new Set(['nome', 'ruolo', 'naz']);

function giocatoriDa(tabelle, ch) {
  const G = new Map();
  for (const t of tabelle) for (const r of t.righe) {
    const o = {}; for (const k in r) { if (k[0] === '_') continue; const c = ch(k); if (c && !(c in o) && r[k] !== '') o[c] = r[k]; }
    const nome = r._nome || o.nome; if (!nome || nome.length < 3 || /^(squad|opponent|team|total|average|player|avversar|totale|media)/i.test(nome) || !/[a-z]/i.test(nome)) continue;
    const id = norm(nome), g = G.get(id) || { nome: String(nome).replace(/\s*\*$/, '').trim() };
    for (const k in o) { if (k === 'nome') continue; if (k in g && g[k] !== null) continue; if (/^c[23lf]$/.test(k)) { const m = String(o[k]).split(/[-/]/); if (m.length === 2) { const s = k[1]; g['m' + s] ??= numero(m[0]); g['a' + s] ??= numero(m[1]); } } else g[k] = TESTI.has(k) ? o[k] : numero(k === 'eta' ? String(o[k]).split('-')[0] : o[k]); }
    G.set(id, g);
  }
  return [...G.values()];
}

// ---------- calcio ----------
export function squadraCalcio(p) {
  const tt = p.tabelle, std = tt.filter((t) => /stats_standard/.test(t.id) || t.righe.some((r) => 'goals' in r || 'Gls' in r)), minuti = (t) => somma(t.righe, (r) => numero(r.minutes ?? r.Min) || 0);
  // campionato (o la tabella con più minuti), poi le altre per portieri, tiri e disciplina della stessa competizione
  const prima = std.sort((a, b) => minuti(b) - minuti(a))[0]; if (!prima) return null; const comp = prima.id.replace(/^stats_standard/, '');
  const resto = tt.filter((t) => t !== prima && /stats_(keeper|shooting|misc|defense|playing_time)/.test(t.id) && (!comp || t.id.endsWith(comp))), altri = resto.length ? resto : tt.filter((t) => t !== prima && /stats_(keeper|shooting|misc)/.test(t.id));
  const G = giocatoriDa([prima, ...altri], chCalcio).filter((g) => (g.min || g.pres || 0) > 0); if (G.length < 11) return null;
  for (const g of G) {
    const r = String(g.ruolo || '').toUpperCase(); g.ruolo = /GK|^P/.test(r) ? 'P' : /^DF|^D/.test(r) ? 'D' : /^FW|^A/.test(r) ? 'A' : 'C'; g.ruoli = r; if (g.parate != null || g.subiti != null) g.ruolo = 'P';
    g.pres = g.pres || Math.ceil((g.min || 0) / 90); g.min = g.min || g.pres * 70; for (const k of ['gol', 'assist', 'gialli', 'rossi']) g[k] = g[k] || 0;
    const p90 = Math.max(3, g.min / 90); g.g90 = (g.gol + .12 * p90 ** .5 * (g.ruolo === 'A' ? .35 : g.ruolo === 'C' ? .12 : .04)) / p90; g.a90 = (g.assist + .1) / p90;
  }
  const minP = somma(G, (g) => g.min) / 11 / 90, partite = clamp(Math.round(Math.max(minP, Math.max(...G.map((g) => g.pres)))), 1, 70), por = G.filter((g) => g.ruolo === 'P'), subiti = somma(por, (g) => g.subiti);
  const minPor = somma(por, (g) => g.min) / 90 || partite;
  return finale(p, 'calcio', G, { partite, gf: somma(G, (g) => g.gol) / partite, gs: subiti ? subiti / minPor : null });
}
/** Undici titolare: i più impiegati, con un modulo coerente con i ruoli. */
export function undici(sq) {
  const G = sq.giocatori.map((g, i) => ({ g, i })).sort((a, b) => b.g.min - a.g.min), di = (r) => G.filter((x) => x.g.ruolo === r), por = di('P')[0] || G[G.length - 1], sc = G.filter((x) => x !== por && x.g.ruolo !== 'P'), T = [], n = { D: 0, C: 0, A: 0 }, MAX = { D: 5, C: 5, A: 3 }, MIN = { D: 3, C: 2, A: 1 };
  for (const x of sc) { if (T.length === 10) break; const manca = Object.keys(MIN).reduce((a, k) => a + Math.max(0, MIN[k] - n[k]), 0); const r = x.g.ruolo; if (n[r] >= MAX[r] || (10 - T.length <= manca && n[r] >= MIN[r])) continue; T.push(x); n[r]++; }
  for (const x of sc) { if (T.length === 10) break; if (!T.includes(x)) { T.push(x); n[x.g.ruolo]++; } }
  const ord = [por, ...T.filter((x) => x.g.ruolo === 'D'), ...T.filter((x) => x.g.ruolo === 'C'), ...T.filter((x) => x.g.ruolo === 'A')].map((x) => x.i);
  return { modulo: [n.D, n.C, n.A], titolari: ord, panchina: G.filter((x) => !ord.includes(x.i) && x.g.ruolo !== 'P').slice(0, 9).map((x) => x.i) };
}

// ---------- basket ----------
export function squadraBasket(p) {
  // la tabella delle medie: quella con punti e minuti; il roster, se c'è, aggiunge ruoli e numeri
  const colonne = (t) => new Set((t.teste.length ? t.teste : Object.keys(t.righe[0] || {})).map(chBasket)), buone = p.tabelle.filter((t) => { const c = colonne(t); return c.has('nome') && c.has('pti'); }), media = (t) => { const v = t.righe.map((r) => { for (const k in r) if (chBasket(k) === 'pti') return numero(r[k]) || 0; return 0; }); return Math.max(0, ...v); };
  const punteggio = (t) => { const c = colonne(t), m = media(t); return c.size + (m > 3 && m < 45 ? 10 : 0) + (/per_game/.test(t.id) ? 20 : 0) + (t.righe.some((r) => r._link) ? 2 : 0); };
  const prima = buone.sort((a, b) => punteggio(b) - punteggio(a))[0]; if (!prima) return null;
  const roster = p.tabelle.filter((t) => t !== prima && (/^roster$/.test(t.id) || (colonne(t).has('nome') && !colonne(t).has('pti'))));
  const G = giocatoriDa([prima, ...roster], chBasket).filter((g) => g.pti != null); if (G.length < 5) return null;
  const tot = Math.max(...G.map((g) => g.pti)) > 60; // totali di stagione: si riportano alla media partita
  for (const g of G) {
    g.pres = g.pres || 1; if (tot) for (const k of ['min', 'pti', 'm2', 'a2', 'm3', 'a3', 'mf', 'af', 'ml', 'al', 'off', 'dif', 'rimb', 'assist', 'rec', 'stop', 'perse', 'falli']) if (g[k] != null) g[k] /= g.pres;
    const pc = (v) => (v == null ? null : v > 1 ? v / 100 : v); g.p2 = pc(g.p2); g.p3 = pc(g.p3); g.pl = pc(g.pl); g.pf = pc(g.pf);
    if (g.m2 == null && g.mf != null) { g.m2 = g.mf - (g.m3 || 0); g.a2 = g.af != null ? g.af - (g.a3 || 0) : g.m2 / (g.pf || .47); }
    // colonne mancanti ricavate dai punti
    if (g.m3 == null) g.m3 = g.a3 != null && g.p3 != null ? g.a3 * g.p3 : g.p3 ? g.pti * .2 / 3 : 0; if (g.ml == null) g.ml = g.al != null && g.pl != null ? g.al * g.pl : g.pti * .16; if (g.m2 == null) g.m2 = g.a2 != null && g.p2 != null ? g.a2 * g.p2 : Math.max(0, (g.pti - 3 * g.m3 - g.ml) / 2);
    g.a2 = g.a2 ?? g.m2 / (g.p2 || .49); g.a3 = g.a3 ?? (g.m3 ? g.m3 / (g.p3 || .34) : 0); g.al = g.al ?? g.ml / (g.pl || .74);
    g.p2 = clamp((g.m2 + 1.5) / (g.a2 + 3.1), .25, .72); g.p3 = clamp((g.m3 + .32) / (g.a3 + 1), .1, .5); g.pl = clamp((g.ml + .74) / (g.al + 1), .35, .95);
    g.rimb = g.rimb ?? (g.off || 0) + (g.dif || 0); g.off = g.off ?? g.rimb * .26; g.dif = g.dif ?? g.rimb - g.off; for (const [k, v] of [['assist', 1], ['rec', .6], ['stop', .3], ['perse', 1.2], ['falli', 2]]) g[k] = g[k] ?? v; g.min = clamp(g.min || g.pti * 2 + 4, 1, 44);
    const r = String(g.ruolo || '').toUpperCase(), k36 = 36 / Math.max(6, g.min), lungo = (g.rimb * .55 + g.stop * 1.8 - g.assist * .7 - g.m3 * .9) * k36;
    g.taglia = /C/.test(r) && !/G/.test(r) ? 5 : /PF|^F-C/.test(r) ? 4 : /SF|^F/.test(r) ? 3 : /SG|G-F/.test(r) ? 2 : /PG|^G/.test(r) ? 1 : clamp(1 + (lungo + 4) * .42, 1, 5); g.ruolo = ['', 'PM', 'G', 'AP', 'AG', 'C'][Math.round(g.taglia)];
  }
  const minuti = somma(G, (g) => g.min * Math.min(1, g.pres / Math.max(...G.map((x) => x.pres)))); G.sort((a, b) => b.min - a.min);
  return finale(p, 'basket', G.slice(0, 15), { partite: Math.max(...G.map((g) => g.pres)), quarto: /nba|lakers|basketball-reference/i.test(p.titolo + p.url) || minuti > 222 ? 12 : 10 });
}
/** I cinque in campo: i più impiegati, disposti dal più piccolo al più grande. */
export const quintetto = (sq, ids) => ids.slice().sort((a, b) => sq.giocatori[a].taglia - sq.giocatori[b].taglia);

function finale(p, sport, G, extra) {
  const an = (p.url + ' ' + p.titolo + ' ' + (p.h1 || '')).match(/(19|20)\d{2}[-/](?:(?:19|20)?\d{2})/), solo = (p.titolo + ' ' + p.url).match(/(?:19|20)\d{2}/); let stagione = an ? an[0].replace('/', '-') : solo ? solo[0] : '';
  let nome = (p.h1 || p.titolo || '').split('|')[0].replace(/(19|20)\d{2}[-/](?:(?:19|20)?\d{2})|\b(19|20)\d{2}\b/g, ' ').replace(/\([^)]*\)/g, ' ').replace(/\b(stats|statistics|overview|roster|and|all competitions|team|schedule|FBref\.com|history|women)\b/gi, ' ').replace(/[,–|:]| - .*$/g, ' ').replace(/\s+/g, ' ').trim();
  if (!nome || nome.length > 40) { const m = p.url.match(/\/([A-Za-z][A-Za-z0-9-]+?)(?:-Stats)?(?:\/\d{4})?\/?(?:[?#].*)?$/); nome = m ? m[1].replace(/-/g, ' ').replace(/\b\w/g, (c) => c.toUpperCase()) : 'Squadra'; }
  const usati = new Set(); G.forEach((g, i) => { let n = g.num; if (!(n >= 0 && n < 100) || usati.has(n)) { n = null; } if (n != null) { usati.add(n); g.numOk = true; } g.num = n; });
  const pref = sport === 'calcio' ? { P: [1, 12, 22, 33], D: [2, 3, 5, 6, 4, 13, 15, 23, 24, 25, 26], C: [8, 10, 7, 14, 16, 17, 20, 21, 18, 27, 28], A: [9, 11, 19, 30, 29, 32, 99] } : null; let libero = 4;
  G.forEach((g) => { if (g.num != null) return; let n = pref && pref[g.ruolo].find((x) => !usati.has(x)); while (n == null) { if (!usati.has(libero)) n = libero; libero++; } usati.add(n); g.num = n; });
  return { id: norm(nome + ' ' + stagione + ' ' + sport).replace(/ /g, '-'), sport, nome, stagione, link: p.url, logo: p.logo || '', femminile: /women|femminile|wnba|feminin/i.test(p.titolo + ' ' + p.url), ...extra, giocatori: G };
}

/** La pagina letta → squadra, oppure null se non ci sono abbastanza giocatori. */
export function squadraDa(p, sport) { const s = sport || (/fbref/i.test(p.url) ? 'calcio' : /ball/i.test(p.url) ? 'basket' : ''); return s === 'calcio' ? squadraCalcio(p) : s === 'basket' ? squadraBasket(p) : squadraCalcio(p) || squadraBasket(p); }
/** Testo incollato (CSV di FBref o tabella copiata): stesse colonne, separate da virgole, tabulazioni o punti e virgola. */
export function squadraDaTesto(testo, sport, nome, stagione) {
  const righe = testo.split(/\r?\n/).map((r) => r.replace(/^\s*,(?=[^,]*,)/, '')).filter((r) => r.trim()), sep = ['\t', ';', ','].sort((a, b) => testo.split(b).length - testo.split(a).length)[0], spezza = (r) => { const o = []; let c = '', q = false; for (const x of r) { if (x === '"') q = !q; else if (x === sep && !q) { o.push(c.trim()); c = ''; } else c += x; } o.push(c.trim()); return o; };
  const ch = sport === 'calcio' ? chCalcio : chBasket, i = righe.findIndex((r) => spezza(r).filter((c) => ch(c)).length >= 4); if (i < 0) return null; const teste = spezza(righe[i]);
  const rr = righe.slice(i + 1).map((r) => { const v = spezza(r), o = {}; teste.forEach((t, j) => { if (!(t in o)) o[t] = v[j] ?? ''; }); return o; });
  const s = squadraDa({ url: '', titolo: `${nome} ${stagione}`, h1: nome, logo: '', tabelle: [{ id: sport === 'calcio' ? 'stats_standard' : '', titolo: '', teste, righe: rr }] }, sport); if (s) { s.nome = nome; s.stagione = stagione; } return s;
}

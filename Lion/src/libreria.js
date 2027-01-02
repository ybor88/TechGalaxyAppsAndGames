// LION – libreria di base in codice nativo, uguale sul server e nel browser. © Roberto Di Flumeri
import { Guasto, Obj } from './vm.js';
const N = {}; export const NATIVI = N;
const err = (c, m) => { throw new Guasto(c, m); };
const nn = (v, m) => { if (v === null || v === undefined) err('NullError', `Stai chiamando ${m}() su un valore null`); return v; };
const intero = (x, m) => { const r = x + 0; if (!Number.isSafeInteger(r)) err('ArithmeticError', `${m}: ${x} non sta in un int`); return r; };

N.print = (vm, v) => { vm.o.stampa?.(vm.testo(v)); };
N.sleep = (vm, ms) => { vm.ora.dorme = true; return new Promise(r => setTimeout(r, Math.max(0, ms))); };
N.range = (vm, a, b, s) => { if (s === 0) err('ArithmeticError', 'range: il passo non può essere 0'); const n = Math.max(0, Math.ceil((b - a) / s)); if (n > 5e7) err('RuntimeError', 'range: troppi numeri'); const l = new Array(n); for (let i = 0; i < n; i++) l[i] = a + i * s; return l; };
N.parallel = (vm, l) => { const req = vm.ora.req, gruppo = vm.ora.gruppo; return Promise.all(nn(l, 'parallel').map(f => { const q = vm.fibra(f.f, [], f.self, f.up, req); q.gruppo = gruppo; return new Promise((ok, no) => queueMicrotask(() => vm.avvia(q).then(ok, no))); })); };
N.assert = (vm, ok, m) => { if (!ok) err('AssertError', m); };
N.typeOf = (vm, v) => vm.tipoDi(v);
N.int_ = (vm, v) => typeof v === 'number' ? Math.trunc(v) : N['string.toInt'](vm, vm.testo(v));

for (const f of ['sqrt', 'pow', 'abs', 'min', 'max', 'sin', 'cos', 'tan', 'atan2', 'asin', 'acos', 'log', 'log10', 'exp', 'hypot']) { const g = Math[f]; N['Math.' + f] = (vm, a, b) => b === undefined ? g(a) : g(a, b); }
Object.assign(N, {
  'Math.iabs': (vm, a) => Math.abs(a), 'Math.imin': (vm, a, b) => Math.min(a, b), 'Math.imax': (vm, a, b) => Math.max(a, b), 'Math.sign': (vm, a) => Math.sign(a) + 0,
  'Math.floor': (vm, a) => intero(Math.floor(a), 'floor'), 'Math.ceil': (vm, a) => intero(Math.ceil(a), 'ceil'), 'Math.round': (vm, a) => intero(Math.round(a), 'round'), 'Math.roundTo': (vm, a, d) => Number(Number(a).toFixed(Math.max(0, Math.min(12, d)))),
  'Random.next': () => Math.random(), 'Random.range': (vm, a, b) => { if (b < a) err('RuntimeError', 'Random.range: il secondo numero deve essere più grande del primo'); return a + Math.floor(Math.random() * (b - a + 1)); }, 'Random.chance': (vm, p) => Math.random() < p,
  'Random.id': (vm, n) => { const a = 'abcdefghijkmnpqrstuvwxyz23456789'; return Array.from(crypto.getRandomValues(new Uint8Array(Math.max(1, Math.min(200, n)))), x => a[x % 32]).join(''); },
});
const D = ms => new Date(ms === -1 ? Date.now() : ms), d2 = n => String(n).padStart(2, '0');
Object.assign(N, {
  'Time.now': () => Date.now(), 'Time.date': (vm, m) => { const d = D(m); return `${d2(d.getDate())}/${d2(d.getMonth() + 1)}/${d.getFullYear()}`; }, 'Time.clock': (vm, m) => { const d = D(m); return `${d2(d.getHours())}:${d2(d.getMinutes())}:${d2(d.getSeconds())}`; }, 'Time.iso': (vm, m) => { const d = D(m); if (isNaN(d)) err('RuntimeError', 'Data non valida'); return d.toISOString(); },
  'Time.parse': (vm, s) => { const r = Date.parse(s); if (isNaN(r)) err('FormatError', `'${s}' non è una data: usa 2027-01-31 oppure 2027-01-31T18:30`); return r; },
  'Time.year': (vm, m) => D(m).getFullYear(), 'Time.month': (vm, m) => D(m).getMonth() + 1, 'Time.day': (vm, m) => D(m).getDate(), 'Time.weekday': (vm, m) => D(m).getDay() || 7, 'Time.hour': (vm, m) => D(m).getHours(), 'Time.minute': (vm, m) => D(m).getMinutes(),
  'Json.stringify': (vm, v, b) => JSON.stringify(vm.aJson(v), null, b ? 2 : 0), 'Json.read': (vm, s) => vm.daJson(leggiJson(s)), 'Json.parse': (vm, s, t) => vm.daJson(leggiJson(s), t), 'Json.parseList': (vm, s, t) => vm.daJson(leggiJson(s), `List<${t}>`),
  'System.env': (vm, n, a) => a, 'System.args': () => [], 'System.exit': vm => { vm.spegni(); return new Promise(() => {}); }, 'System.platform': () => 'browser', 'System.error': (vm, v) => { (vm.o.stampaErrore || vm.o.stampa)?.(vm.testo(v)); },
  'Console.read': (vm, p) => vm.o.leggi ? vm.o.leggi(p) : err('RuntimeError', 'Console.read non è disponibile qui'), 'Console.write': (vm, v) => { vm.o.stampa?.(vm.testo(v), true); }, 'Console.clear': vm => { vm.o.pulisci?.(); },
});
export function leggiJson(s) { try { return JSON.parse(nn(s, 'Json.parse')); } catch (e) { if (e instanceof Guasto) throw e; err('JsonError', 'Il testo non è un JSON valido'); } }
async function http(vm, metodo, url, corpo, testate) {
  if (!/^https?:\/\//i.test(url)) err('NetworkError', `Indirizzo non valido: ${url}`);
  const h = { ...Object.fromEntries(testate || []) }; const o = { method: metodo, headers: h, signal: AbortSignal.timeout(20000) }; if (corpo !== null && corpo !== undefined && metodo !== 'GET') { o.body = typeof corpo === 'string' ? corpo : JSON.stringify(vm.aJson(corpo)); if (!Object.keys(h).some(k => k.toLowerCase() === 'content-type')) h['Content-Type'] = typeof corpo === 'string' ? 'text/plain' : 'application/json'; }
  let r, t; try { r = await fetch(url, o); t = await r.text(); } catch (e) { throw new Guasto('NetworkError', e.name === 'TimeoutError' ? `${url} non risponde` : `Non riesco a raggiungere ${url}`); }
  if (!r.ok) throw new Guasto('HttpError', `${url} ha risposto ${r.status}`, { status: r.status }); return t;
}
const auto = (vm, t) => { try { return vm.daJson(JSON.parse(t)); } catch { return t; } };
Object.assign(N, { 'Http.get': async (vm, u) => auto(vm, await http(vm, 'GET', u)), 'Http.getText': (vm, u) => http(vm, 'GET', u), 'Http.post': async (vm, u, b) => auto(vm, await http(vm, 'POST', u, b)), 'Http.request': async (vm, m, u, b, h) => auto(vm, await http(vm, m.toUpperCase(), u, b, h)) });

const met = (t, o) => { for (const k in o) N[`${t}.${k}`] = (vm, s, a, b) => { if (s === null || s === undefined) nn(s, k); return o[k](s, a, b, vm); }; };
met('string', {
  length: s => s.length, upper: s => s.toUpperCase(), lower: s => s.toLowerCase(), trim: s => s.trim(), contains: (s, a) => s.includes(a), startsWith: (s, a) => s.startsWith(a), endsWith: (s, a) => s.endsWith(a), indexOf: (s, a, i) => s.indexOf(a, i), lastIndexOf: (s, a) => s.lastIndexOf(a),
  sub: (s, a, b = -1) => { const f = b === -1 ? s.length : b; if (a < 0 || f > s.length || a > f) err('IndexError', `sub(${a}, ${b}) esce dal testo, che ha ${s.length} caratteri`); return s.slice(a, f); }, replace: (s, a, b) => s.split(a).join(b), split: (s, a) => s.split(a),
  repeat: (s, n) => { if (n < 0 || n * s.length > 1e8) err('RuntimeError', `repeat(${n}): numero non valido`); return s.repeat(n); }, padLeft: (s, n, c = ' ') => s.padStart(n, c), padRight: (s, n, c = ' ') => s.padEnd(n, c), code: (s, i = 0) => { if (!(i >= 0 && i < s.length)) err('IndexError', `L'indice ${i} non esiste: il testo ha ${s.length} caratteri`); return s.charCodeAt(i); },
  toInt: s => { const t = s.trim(); if (!/^[+-]?\d+$/.test(t) || !Number.isSafeInteger(Number(t))) err('FormatError', `'${s}' non è un numero intero`); return Number(t) + 0; }, toDouble: s => { const t = s.trim().replace(',', '.'); if (!/^[+-]?(\d+\.?\d*|\.\d+)([eE][+-]?\d+)?$/.test(t)) err('FormatError', `'${s}' non è un numero`); return Number(t); }, isNumber: s => /^\s*[+-]?(\d+[.,]?\d*|[.,]\d+)\s*$/.test(s), isEmpty: s => s.length === 0,
  reverse: s => [...s].reverse().join(''), chars: s => [...s], matches: (s, r) => { let x; try { x = new RegExp(`^(?:${r})$`, 'u'); } catch { err('FormatError', `Espressione regolare non valida: ${r}`); } return x.test(s); }, capitalize: s => s.charAt(0).toUpperCase() + s.slice(1),
});
const formato = (x, d = 0) => { const q = Math.max(0, Math.min(12, d)); const [i, f] = Math.abs(x).toFixed(q).split('.'); return (x < 0 && Number(x.toFixed(q)) !== 0 ? '-' : '') + i.replace(/\B(?=(\d{3})+$)/g, '.') + (f ? ',' + f : ''); };
met('int', { toDouble: x => x, format: formato, hex: x => x.toString(16), char: x => { if (!(x >= 0 && x <= 0x10ffff)) err('RuntimeError', `${x} non è un carattere`); return String.fromCodePoint(x); } });
met('double', { toInt: x => intero(Math.trunc(x), 'toInt'), format: (x, d = 2) => Number.isFinite(x) ? formato(x, d) : String(x) });
const ind = (l, i, f = l.length) => { if (!(i >= 0 && i < f)) err('IndexError', `L'indice ${i} non esiste: la lista ha ${l.length} ${l.length === 1 ? 'elemento' : 'elementi'}`); }, piena = (l, m) => { if (!l.length) err('IndexError', `${m}() su una lista vuota`); };
const dove = (l, x, vm) => { if (!(x instanceof Obj)) return l.indexOf(x); for (let i = 0; i < l.length; i++) if (vm.uguali(l[i], x)) return i; return -1; };
met('List', {
  size: l => l.length, add: (l, x) => { l.push(x); }, addAll: (l, m) => { const c = nn(m, 'addAll').slice(); for (const x of c) l.push(x); }, insert: (l, i, x) => { ind(l, i, l.length + 1); l.splice(i, 0, x); }, get: (l, i) => { ind(l, i); return l[i]; }, set: (l, i, x) => { ind(l, i); l[i] = x; }, removeAt: (l, i) => { ind(l, i); return l.splice(i, 1)[0]; },
  remove: (l, x, _, vm) => { const i = dove(l, x, vm); if (i >= 0) l.splice(i, 1); return i >= 0; }, clear: l => { l.length = 0; }, contains: (l, x, _, vm) => dove(l, x, vm) >= 0, indexOf: (l, x, _, vm) => dove(l, x, vm), isEmpty: l => !l.length, first: l => { piena(l, 'first'); return l[0]; }, last: l => { piena(l, 'last'); return l[l.length - 1]; }, pop: l => { piena(l, 'pop'); return l.pop(); },
  slice: (l, a, b = -1) => l.slice(a, b === -1 ? undefined : b), reversed: l => l.slice().reverse(), join: (l, s = ', ', _, vm) => l.map(x => vm.testo(x)).join(s), sorted: l => l.slice().sort((a, b) => typeof a === 'string' && typeof b === 'string' ? a.localeCompare(b, 'it') : a < b ? -1 : a > b ? 1 : 0), copy: l => l.slice(), swap: (l, a, b) => { ind(l, a); ind(l, b); const t = l[a]; l[a] = l[b]; l[b] = t; },
  shuffled: l => { const r = l.slice(); for (let i = r.length - 1; i > 0; i--) { const j = Math.floor(Math.random() * (i + 1)); [r[i], r[j]] = [r[j], r[i]]; } return r; },
});
met('Map', {
  size: m => m.size, take: (m, k) => { if (!m.has(k)) err('KeyError', `La chiave '${k?.n ?? k}' non esiste nella Map: controlla con has() o usa getOr()`); return m.get(k); }, get: (m, k) => m.has(k) ? m.get(k) : null, getOr: (m, k, a) => m.has(k) ? m.get(k) : a, put: (m, k, v) => { m.set(k, v); }, has: (m, k) => m.has(k), remove: (m, k) => { const v = m.has(k) ? m.get(k) : null; m.delete(k); return v; }, clear: m => { m.clear(); }, isEmpty: m => !m.size, keys: m => [...m.keys()], values: m => [...m.values()], copy: m => new Map(m), putAll: (m, o) => { for (const [k, v] of nn(o, 'putAll')) m.set(k, v); },
});
met('enum', { name: e => e.n, index: e => e.i });

// LION – istruzioni della macchina virtuale e formato del file compilato .lionc. © Roberto Di Flumeri
// [nome, numero di operandi]
const ISTR = [
  ['CONST', 1], ['INT', 1], ['NULL', 0], ['TRUE', 0], ['FALSE', 0], ['LOAD', 1], ['STORE', 1], ['LOADC', 1], ['STOREC', 1], ['CELL', 1], ['CELLCOPY', 1], ['UP', 1], ['STUP', 1],
  ['THIS', 0], ['GGET', 1], ['GSET', 1], ['FGET', 1], ['FSET', 1], ['FGETN', 1], ['FSETN', 1], ['POP', 0], ['DUP', 0], ['DUP2', 0], ['SWAPX', 0],
  ['ADD', 0], ['IADD', 0], ['CAT', 0], ['LCAT', 0], ['SUB', 0], ['ISUB', 0], ['MUL', 0], ['IMUL', 0], ['DIV', 0], ['IDIV', 0], ['MOD', 0], ['IMOD', 0], ['NEG', 0], ['NOT', 0], ['BNOT', 0], ['SHL', 0], ['SHR', 0], ['BAND', 0], ['BOR', 0], ['BXOR', 0],
  ['EQ', 0], ['NE', 0], ['LT', 0], ['LE', 0], ['GT', 0], ['GE', 0],
  ['JMP', 1], ['JF', 1], ['JT', 1], ['JNN', 1], ['JNULL', 1],
  ['CALL', 2], ['CALLV', 1], ['INVOKE', 2], ['CALLM', 2], ['NEW', 1], ['NAT', 2], ['SVC', 3],
  ['LIST', 1], ['MAP', 1], ['IDX', 0], ['SETIDX', 0], ['LAMBDA', 2], ['FUNV', 1], ['BINDM', 1], ['RET', 0], ['THROW', 0], ['CAST', 1], ['IS', 1], ['TRUNC', 0], ['TOSTR', 0],
  ['ENUM', 2], ['ENUMV', 1], ['ITER', 0], ['NEXT', 2], ['SPAWN', 0], ['INCL', 2],
];
export const OP = {}, NOMI = [], ARITA = []; ISTR.forEach(([n, a], i) => { OP[n] = i; NOMI[i] = n; ARITA[i] = a; });
export const VERSIONE = 1;
const MAGIA = [0x4c, 0x49, 0x4f, 0x4e]; // LION

// ---------- scrittura ----------
class Scrive {
  constructor() { this.b = new Uint8Array(4096); this.n = 0; }
  spazio(k) { if (this.n + k > this.b.length) { const c = new Uint8Array(Math.max(this.b.length * 2, this.n + k)); c.set(this.b); this.b = c; } }
  byte(x) { this.spazio(1); this.b[this.n++] = x; }
  u(x) { while (x >= 128) { this.byte((x % 128) | 128); x = Math.floor(x / 128); } this.byte(x); }
  i(x) { this.u(x < 0 ? -x * 2 - 1 : x * 2); }
  d(x) { this.spazio(8); new DataView(this.b.buffer).setFloat64(this.n, x); this.n += 8; }
  s(x) { if (x === null || x === undefined) { this.u(0); return; } const t = new TextEncoder().encode(x); this.u(t.length + 1); this.spazio(t.length); this.b.set(t, this.n); this.n += t.length; }
  l(a, f) { this.u(a.length); for (const x of a) f(x); }
}
class Legge {
  constructor(b) { this.b = b; this.n = 0; this.v = new DataView(b.buffer, b.byteOffset, b.byteLength); this.td = new TextDecoder('utf-8', { fatal: true }); }
  byte() { if (this.n >= this.b.length) throw new Error('File .lionc incompleto'); return this.b[this.n++]; }
  u() { let r = 0, m = 1, x; do { x = this.byte(); r += (x & 127) * m; m *= 128; } while (x & 128); return r; }
  i() { const x = this.u(); return x % 2 ? -(x + 1) / 2 : x / 2; }
  d() { if (this.n + 8 > this.b.length) throw new Error('File .lionc incompleto'); const x = this.v.getFloat64(this.n); this.n += 8; return x; }
  s() { const k = this.u(); if (!k) return null; if (this.n + k - 1 > this.b.length) throw new Error('File .lionc incompleto'); const t = this.td.decode(this.b.subarray(this.n, this.n + k - 1)); this.n += k - 1; return t; }
  l(f) { const k = this.u(), a = []; if (k > this.b.length) throw new Error('File .lionc danneggiato'); for (let i = 0; i < k; i++) a.push(f()); return a; }
}
export function codifica(p) {
  const w = new Scrive(); MAGIA.forEach(x => w.byte(x)); w.u(VERSIONE); w.s(p.nome); w.byte(p.web ? 1 : 0);
  w.l(p.k, x => { if (x === null) w.byte(0); else if (typeof x === 'string') { w.byte(1); w.s(x); } else { w.byte(2); w.d(x); } });
  w.l(p.file, x => w.s(x)); w.l(p.nat, x => w.s(x));
  w.l(p.fn, f => { if (!f) { w.byte(0); return; } w.byte(1); w.s(f.n); w.u(f.file); w.u(f.np); w.u(f.nl); w.l(f.code, x => w.i(x)); let q = 0; w.l(f.righe, x => { w.i(x - q); q = x; }); w.l(f.exc, x => w.i(x)); });
  w.l(p.cl, c => { if (!c) { w.byte(0); return; } w.byte(1); w.s(c.n); w.i(c.base); w.l(c.ifs, x => w.u(x)); w.byte(c.fl); w.l(c.campi, f => { w.s(f.n); w.s(f.t); w.byte(f.p ? 1 : 0); }); w.l(Object.entries(c.met), ([n, f]) => { w.s(n); w.i(f); }); w.i(c.init); w.i(c.cost); w.s(c.info ? JSON.stringify(c.info) : null); });
  w.l(p.en, e => { if (!e) { w.byte(0); return; } w.byte(1); w.s(e.n); w.l(e.v, x => w.s(x)); });
  w.l(p.gl, g => { w.s(g.n); w.i(g.f); w.s(g.t); }); w.i(p.main);
  return w.b.slice(0, w.n);
}
export function decodifica(b) { try { return decodifica_(b); } catch (e) { if (/LION|lionc/.test(e.message)) throw e; throw new Error('File .lionc danneggiato: ricompila il sorgente'); } }
function decodifica_(b) {
  if (!MAGIA.every((x, i) => b[i] === x)) throw new Error('Questo non è un file compilato LION (.lionc)');
  const r = new Legge(b); r.n = 4; const v = r.u(); if (v !== VERSIONE) throw new Error(`File compilato con un'altra versione di LION (${v}): ricompila il sorgente`);
  const p = { nome: r.s(), web: !!r.byte() };
  p.k = r.l(() => { const t = r.byte(); return t === 0 ? null : t === 1 ? r.s() : r.d(); }); p.file = r.l(() => r.s()); p.nat = r.l(() => r.s());
  p.fn = r.l(() => { if (!r.byte()) return null; const f = { n: r.s(), file: r.u(), np: r.u(), nl: r.u(), code: Int32Array.from(r.l(() => r.i())) }; let q = 0; f.righe = r.l(() => (q += r.i())); f.exc = r.l(() => r.i()); return f; });
  p.cl = r.l(() => { if (!r.byte()) return null; const c = { n: r.s(), base: r.i(), ifs: r.l(() => r.u()), fl: r.byte(), campi: r.l(() => ({ n: r.s(), t: r.s(), p: !!r.byte() })), met: Object.fromEntries(r.l(() => [r.s(), r.i()])), init: r.i(), cost: r.i() }; const q = r.s(); c.info = q ? JSON.parse(q) : null; return c; });
  p.en = r.l(() => r.byte() ? { n: r.s(), v: r.l(() => r.s()) } : null); p.gl = r.l(() => ({ n: r.s(), f: r.i(), t: r.s() })); p.main = r.i();
  return p;
}
// riga del sorgente per una posizione nel codice: righe = [pc, riga, pc, riga, ...]
export function rigaDi(f, pc) { let r = 0; for (let i = 0; i < f.righe.length; i += 2) { if (f.righe[i] > pc) break; r = f.righe[i + 1]; } return r; }

export function smonta(p, tutto = false) {
  const o = [`; ${p.nome} – bytecode LION v${VERSIONE}   © Roberto Di Flumeri`, `; ${p.k.length} costanti, ${p.fn.filter(Boolean).length} funzioni, ${p.cl.filter(Boolean).length} classi`, ''];
  p.fn.forEach((f, i) => {
    if (!f || (!tutto && p.file[f.file].startsWith('lion/'))) return;
    o.push(`#${i} ${f.n}  (parametri ${f.np}, variabili ${f.nl})  ${p.file[f.file]}`); let riga = 0;
    for (let pc = 0; pc < f.code.length;) {
      const c = f.code[pc], a = c === OP.LAMBDA ? 2 + 2 * f.code[pc + 2] : ARITA[c], x = [...f.code.slice(pc + 1, pc + 1 + a)]; let nota = ''; const n = NOMI[c];
      if (['CONST', 'FGETN', 'FSETN', 'INVOKE', 'CAST', 'IS', 'BINDM'].includes(n)) nota = JSON.stringify(p.k[x[0]]); else if (n === 'NAT') nota = p.nat[x[0]]; else if (n === 'CALL' || n === 'CALLM' || n === 'LAMBDA' || n === 'FUNV') nota = p.fn[x[0]]?.n; else if (n === 'NEW') nota = p.cl[x[0]]?.n; else if (n === 'GGET' || n === 'GSET') nota = p.gl[x[0]].n; else if (n === 'SVC') nota = `${p.cl[x[0]]?.n}.${p.k[x[1]]}`;
      const r = rigaDi(f, pc); o.push(`  ${r !== riga ? String(r).padStart(4) : '    '}  ${String(pc).padStart(5)}  ${n.padEnd(8)} ${x.join(' ')}${nota ? `   ; ${nota}` : ''}`); riga = r; pc += 1 + a;
    }
    for (let j = 0; j < f.exc.length; j += 4) o.push(`        protetto ${f.exc[j]}–${f.exc[j + 1]} → ${f.exc[j + 2]} ${f.exc[j + 3] < 0 ? 'finally' : p.k[f.exc[j + 3]]}`);
    o.push('');
  });
  return o.join('\n');
}

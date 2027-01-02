// LION – la macchina virtuale: esegue il bytecode, sul server e nel browser. © Roberto Di Flumeri
import { rigaDi } from './bytecode.js';
import { NATIVI } from './libreria.js';

export class Obj { constructor(c, v) { this.c = c; this.v = v; } }
export class Voce { constructor(en, n, i) { this.en = en; this.n = n; this.i = i; } }
export class Fn { constructor(f, up, self) { this.f = f; this.up = up; this.self = self; } }
// errore creato dal codice nativo: diventa un oggetto eccezione di LION
export class Guasto extends Error { constructor(classe, msg, extra) { super(msg); this.classe = classe; this.extra = extra; } }
class Lancio { constructor(v) { this.v = v; } }
class Quadro { constructor(f, bp, self, up, via) { this.f = f; this.code = f.code; this.pc = 0; this.bp = bp; this.self = self; this.up = up; this.via = via; } }
const MAX = Number.MAX_SAFE_INTEGER;
const VUOTO = [];

export class Vm {
  // ospite: { stampa(testo), nativi: {nome: fn}, fetta: ms o 0, allaPausa(fibra), remoto(servizio, metodo, args), locale(nomeServizio) }
  constructor(prog, ospite = {}) {
    this.p = prog; this.o = ospite; this.pronte = []; this.attive = new Set(); this.gira = false; this.pausa = false; this.ferma = false; this.tipi = new Map(); this.nid = 0;
    this.nomi = new Map(); this.cl = prog.cl.map((c, i) => c && { ...c, id: i, met: Object.assign(Object.create(null), c.met), tutti: new Set() });
    const pronta = c => { if (c.fatta) return c; c.fatta = true; c.cam = []; c.inits = []; c.tutti.add(c.n); const met = Object.create(null); for (const i of c.ifs) { const q = this.cl[i]; if (!q) continue; pronta(q); q.tutti.forEach(x => c.tutti.add(x)); for (const k in q.met) if (q.met[k] >= 0) met[k] = q.met[k]; } if (c.base >= 0) { const b = pronta(this.cl[c.base]); c.cam.push(...b.cam); c.inits.push(...b.inits); b.tutti.forEach(x => c.tutti.add(x)); for (const k in b.met) if (b.met[k] >= 0 || !(k in met)) met[k] = b.met[k]; } for (const k in c.met) if (c.met[k] >= 0 || !(k in met)) met[k] = c.met[k]; c.met = met; c.cam.push(...c.campi); if (c.init >= 0) c.inits.push(c.init); c.ix = Object.create(null); c.cam.forEach((f, i) => { c.ix[f.n] = i; }); return c; };
    for (const c of this.cl) if (c) { pronta(c); this.nomi.set(c.n, c); }
    this.en = prog.en.map(e => e && { n: e.n, v: null, voci: e.v }); this.enn = new Map(); for (const e of this.en) if (e) { e.v = e.voci.map((n, i) => new Voce(e, n, i)); this.enn.set(e.n, e); }
    this.nat = prog.nat.map(n => (ospite.nativi && ospite.nativi[n]) || NATIVI[n] || (() => { throw new Guasto('RuntimeError', `${n} non è disponibile ${ospite.dove || 'qui'}`); }));
    this.gl = prog.gl.map(g => this.zero(g.t)); this.svc = new Map(); this.fnNomi = new Map(prog.fn.map((f, i) => [f?.n, i]));
  }
  zero(t) { return t === 'int' || t === 'double' ? 0 : t === 'bool' ? false : t === 'string' ? '' : null; }

  // ---------- fibre ----------
  fibra(fi, args = [], self = null, up = VUOTO, req = null) {
    const f = this.p.fn[fi]; const q = { id: ++this.nid, s: [], fr: [], esito: null, sveglia: null, req, gruppo: this.gruppo || 0, su: null, err: null };
    for (let i = 0; i < f.nl; i++) q.s.push(i < f.np ? (i < args.length ? args[i] : null) : null);
    q.fr.push(new Quadro(f, 0, self, up, false)); q.sp = f.nl; return q;
  }
  avvia(q) { return new Promise((ok, no) => { q.esito = [ok, no]; this.attive.add(q); this.accoda(q); }); }
  accoda(q) { this.pronte.push(q); if (!this.gira && !this.pausa) this.giro(); }
  giro() {
    this.gira = true;
    try {
      while (this.pronte.length && !this.ferma) {
        const q = this.pronte[0]; const r = this.corri(q, this.o.fetta || 0);
        if (r === 'fetta') { this.pausa = true; (this.o.dopo || (f => setTimeout(f, 0)))(() => { this.pausa = false; if (!this.ferma) this.giro(); }); return; }
        this.pronte.shift();
        if (r === 'fine') { this.attive.delete(q); this.o.allaPausa?.(q, true); q.esito?.[0](q.val); }
        else if (r === 'errore') { this.attive.delete(q); this.o.allaPausa?.(q, true); q.esito?.[1](q.err); }
        else {
          this.o.allaPausa?.(q, false);
          const torna = (k, v) => { if (q.morta || this.ferma) return; q.dorme = false; if (k) this.spingi(q, v); else q.daLanciare = v; this.accoda(q); };
          q.attesa.then(v => torna(true, v === undefined ? null : v), e => torna(false, e));
        }
      }
    } finally { this.gira = false; }
  }
  spingi(q, v) { q.s[q.sp++] = v; }
  spegni() { this.ferma = true; for (const q of this.attive) q.morta = true; this.attive.clear(); this.pronte.length = 0; }
  // ferma le fibre addormentate di una pagina chiusa
  svuotaGruppo(g) { for (const q of [...this.attive]) if (q.gruppo !== g && q.dorme) { q.morta = true; this.attive.delete(q); } }

  chiama(fn, args = [], req = null) { const a = args.slice(0, this.p.fn[fn.f].np); return this.avvia(this.fibra(fn.f, a, fn.self, fn.up, req)); }
  chiamaNome(nome, args = []) { return this.avvia(this.fibra(this.fnNomi.get(nome), args)); }
  // esecuzione immediata, per toString() e confronti: non può aspettare rete o file
  subito(fi, args, self, up) { const q = this.fibra(fi, args, self, up); const r = this.corri(q, 0); if (r === 'fine') return q.val; if (r === 'errore') throw new Lancio(q.err); throw new Guasto('RuntimeError', 'Qui non si può aspettare: sposta la chiamata fuori da toString() o dal confronto'); }
  subitoFn(fn, args) { return this.subito(fn.f, args.slice(0, this.p.fn[fn.f].np), fn.self, fn.up); }
  async inizio() { for (let i = 0; i < this.p.gl.length; i++) if (this.p.gl[i].f >= 0) this.gl[i] = await this.avvia(this.fibra(this.p.gl[i].f)); }
  async principale() { await this.inizio(); if (this.p.main < 0) throw new Error('Manca void main() { ... }: è da lì che parte il programma'); await this.avvia(this.fibra(this.p.main)); }

  nuovo(c, args) { const o = new Obj(c, new Array(c.cam.length).fill(null)); for (const i of c.inits) this.subito(i, [], o, VUOTO); if (args) { let k = c; while (k && k.cost < 0) k = this.cl[k.base]; if (k) this.subito(k.cost, args, o, VUOTO); } return o; }
  servizio(c) { let o = this.svc.get(c.n); if (!o) { o = this.nuovo(c); this.svc.set(c.n, o); } return o; }
  eccezione(classe, msg, extra) { const c = this.nomi.get(classe) || this.nomi.get('RuntimeError') || this.nomi.get('Exception'); const o = new Obj(c, c.cam.map(f => this.zero(f.t))); o.v[c.ix.message] = msg; if (extra) for (const k in extra) if (k in c.ix) o.v[c.ix[k]] = extra[k]; return o; }
  traccia(q) { const l = []; for (let i = q.fr.length - 1; i >= 0 && l.length < 12; i--) { const { f, pc } = q.fr[i]; const file = this.p.file[f.file]; if (file.startsWith('lion/') && l.length + i > 0 && q.fr.slice(0, i).some(x => !this.p.file[x.f.file].startsWith('lion/'))) continue; l.push(`${f.n} (${file}:${rigaDi(f, i === q.fr.length - 1 ? pc : pc - 1)})`); } return l.join('\n'); }
  // testo leggibile di un errore non gestito
  descriviErrore(e) { if (e instanceof Obj) { const m = e.v[e.c.ix.message], t = e.v[e.c.ix.trace]; return `${e.c.n}: ${m}` + (t ? '\n' + t.split('\n').map(x => '    in ' + x).join('\n') : ''); } if (e instanceof Lancio) return this.descriviErrore(e.v); return e?.message || String(e); }

  // ---------- valori ----------
  testo(v, liv = 0) {
    if (typeof v === 'string') return v; if (v === null || v === undefined) return 'null'; if (typeof v === 'number') return String(v); if (typeof v === 'boolean') return v ? 'true' : 'false';
    if (liv > 6) return '...';
    if (Array.isArray(v)) { const a = v.slice(0, 1000).map(x => this.testo(x, liv + 1)); if (v.length > 1000) a.push(`... altri ${v.length - 1000}`); return '[' + a.join(', ') + ']'; }
    if (v instanceof Map) return '{' + [...v].slice(0, 1000).map(([k, x]) => `${this.testo(k, liv + 1)}: ${this.testo(x, liv + 1)}`).join(', ') + '}';
    if (v instanceof Voce) return v.n; if (v instanceof Fn) return 'funzione';
    if (v instanceof Obj) { const m = v.c.met.toString; if (m >= 0) return this.testo(this.subito(m, [], v, VUOTO), liv + 1); if (v.c.tutti.has('Exception')) return `${v.c.n}: ${v.v[v.c.ix.message]}`; return `${v.c.n}(${v.c.cam.map((f, i) => `${f.n}: ${this.testo(v.v[i], liv + 1)}`).join(', ')})`; }
    return String(v);
  }
  tipoDi(v) { if (v === null || v === undefined) return 'null'; if (typeof v === 'number') return Number.isInteger(v) ? 'int' : 'double'; if (typeof v === 'boolean') return 'bool'; if (typeof v === 'string') return 'string'; if (Array.isArray(v)) return 'List'; if (v instanceof Map) return 'Map'; if (v instanceof Obj) return v.c.n; if (v instanceof Voce) return v.en.n; return 'funzione'; }
  uguali(a, b) { if (a === b) return true; if (a instanceof Obj && b instanceof Obj && a.c === b.c && a.c.fl & 1) return a.v.every((x, i) => this.uguali(x, b.v[i])); return (a === null || a === undefined) && (b === null || b === undefined); }
  tipo(d) { let t = this.tipi.get(d); if (t) return t; const m = /^([^<]+)(?:<(.*)>)?$/.exec(d); const a = []; if (m[2]) { let l = 0, q = ''; for (const c of m[2]) { if (c === '<') l++; if (c === '>') l--; if (c === ',' && !l) { a.push(q); q = ''; } else q += c; } a.push(q); } t = { n: m[1], a: a.map(x => this.tipo(x)), d }; this.tipi.set(d, t); return t; }
  e(v, d) {
    const t = this.tipo(d);
    switch (t.n) { case 'any': return true; case 'int': return typeof v === 'number' && Number.isInteger(v); case 'double': return typeof v === 'number'; case 'string': return typeof v === 'string'; case 'bool': return typeof v === 'boolean'; case 'List': return Array.isArray(v); case 'Map': return v instanceof Map; case 'fn': return v instanceof Fn; case 'Class': return typeof v === 'string'; }
    return v instanceof Obj ? v.c.tutti.has(t.n) : v instanceof Voce ? v.en.n === t.n : false;
  }
  cast(v, d) { const n = this.tipo(d).n; if (v === null && !['int', 'double', 'bool'].includes(n)) return v; if (this.e(v, d)) return v; throw new Guasto('CastError', `Qui serve ${d}, ma il valore è ${this.tipoDi(v)}${v === null ? '' : ` (${this.testo(v).slice(0, 60)})`}${v instanceof Map && this.nomi.has(n) ? `. Per leggere un JSON come ${n} usa Json.parse(testo, ${n})` : ''}`); }
  aJson(v, liv = 0) {
    if (liv > 60) throw new Guasto('JsonError', 'Oggetto troppo annidato, o che contiene se stesso');
    if (v === undefined || v === null || typeof v === 'string' || typeof v === 'boolean') return v ?? null; if (typeof v === 'number') return Number.isFinite(v) ? v : null;
    if (Array.isArray(v)) return v.map(x => this.aJson(x, liv + 1)); if (v instanceof Voce) return v.n; if (v instanceof Fn) return null;
    const o = {}; const metti = (k, x) => Object.defineProperty(o, k, { value: x, enumerable: true, configurable: true, writable: true });
    if (v instanceof Map) { for (const [k, x] of v) metti(k instanceof Voce ? k.n : String(k), this.aJson(x, liv + 1)); return o; }
    v.c.cam.forEach((f, i) => { if (!f.p) metti(f.n, this.aJson(v.v[i], liv + 1)); }); return o;
  }
  daJson(j, d = 'any', dove = 'il valore') {
    const t = typeof d === 'string' ? this.tipo(d) : d; const no = q => { throw new Guasto('JsonError', `${dove}: serve ${q}, ma c'è ${j === null ? 'null' : Array.isArray(j) ? 'una lista' : typeof j === 'object' ? 'un oggetto' : JSON.stringify(j).slice(0, 40)}`); };
    if (j === undefined) j = null;
    switch (t.n) {
      case 'any': if (Array.isArray(j)) return j.map(x => this.daJson(x)); if (j && typeof j === 'object') return new Map(Object.entries(j).map(([k, x]) => [k, this.daJson(x)])); return j;
      case 'int': if (!Number.isSafeInteger(j)) no('un numero intero'); return j; case 'double': if (typeof j !== 'number') no('un numero'); return j; case 'bool': if (typeof j !== 'boolean') no('true o false'); return j;
      case 'string': if (j !== null && typeof j !== 'string') no('un testo'); return j; case 'void': return null;
      case 'List': if (j === null) return null; if (!Array.isArray(j)) no('una lista'); return j.map((x, i) => this.daJson(x, t.a[0], `${dove}[${i}]`));
      case 'Map': { if (j === null) return null; if (typeof j !== 'object' || Array.isArray(j)) no('un oggetto'); const e = this.enn.get(t.a[0].n); return new Map(Object.entries(j).map(([k, x]) => [e ? this.voce(e, k, dove) : t.a[0].n === 'int' ? Number(k) : k, this.daJson(x, t.a[1], `${dove}.${k}`)])); }
    }
    if (j === null) return null; const en = this.enn.get(t.n); if (en) return this.voce(en, j, dove);
    const c = this.nomi.get(t.n); if (!c) no(t.n); if (typeof j !== 'object' || Array.isArray(j)) no(`un oggetto ${t.n}`);
    const o = this.nuovo(c); c.cam.forEach((f, i) => { if (!f.p && Object.hasOwn(j, f.n)) o.v[i] = this.daJson(j[f.n], f.t, `${c.n}.${f.n}`); }); return o;
  }
  voce(e, n, dove) { const v = e.v.find(x => x.n === n); if (!v) throw new Guasto('JsonError', `${dove}: '${String(n).slice(0, 40)}' non è una voce di ${e.n}`); return v; }

  // ---------- esecuzione ----------
  // I numeri dei case sono quelli di OP in bytecode.js (li controlla test/prova.js): scritti per esteso il motore
  // JavaScript li trasforma in una tabella di salti e l'esecuzione è decine di volte più rapida.
  nonEntra(f) { if (!f) throw new Guasto('RuntimeError', 'Questa funzione non è disponibile nel browser'); throw new Guasto('StackError', 'Troppe chiamate una dentro l\'altra: forse una funzione richiama se stessa senza fermarsi'); }
  corri(q, fetta) {
    const { p, gl } = this, k = p.k, fns = p.fn, S = q.s; let sp = q.sp, fr = q.fr[q.fr.length - 1], code = fr.code, pc = fr.pc, bp = fr.bp, conta = 20000; const fine = fetta ? performance.now() + fetta : 0; const vm = this; this.ora = q;
    const nullo = (v, cosa) => { if (v === null || v === undefined) throw new Guasto('NullError', cosa); };
    for (;;) {
      let qui = pc;
      try {
        if (q.daLanciare) { const e = q.daLanciare; q.daLanciare = null; qui = pc - 1; throw e; }
        for (;;) {
          qui = pc;
          switch (code[pc++]) {
            case 0: /*CONST*/ S[sp++] = k[code[pc++]]; break;
            case 1: /*INT*/ S[sp++] = code[pc++]; break;
            case 2: /*NULL*/ S[sp++] = null; break; case 3: /*TRUE*/ S[sp++] = true; break; case 4: /*FALSE*/ S[sp++] = false; break;
            case 5: /*LOAD*/ S[sp++] = S[bp + code[pc++]]; break;
            case 6: /*STORE*/ S[bp + code[pc++]] = S[--sp]; break;
            case 7: /*LOADC*/ S[sp++] = S[bp + code[pc++]].x; break;
            case 8: /*STOREC*/ S[bp + code[pc++]].x = S[--sp]; break;
            case 9: /*CELL*/ { const i = bp + code[pc++]; S[i] = { x: S[i] }; break; }
            case 10: /*CELLCOPY*/ { const i = bp + code[pc++]; S[i] = { x: S[i].x }; break; }
            case 11: /*UP*/ S[sp++] = fr.up[code[pc++]].x; break; case 12: /*STUP*/ fr.up[code[pc++]].x = S[--sp]; break;
            case 13: /*THIS*/ S[sp++] = fr.self; break;
            case 14: /*GGET*/ S[sp++] = gl[code[pc++]]; break; case 15: /*GSET*/ gl[code[pc++]] = S[--sp]; break;
            case 16: /*FGET*/ { const o = S[sp - 1]; if (o === null) nullo(o, `Stai leggendo un campo di un oggetto che è null`); S[sp - 1] = o.v[code[pc++]]; break; }
            case 17: /*FSET*/ { const v = S[--sp], o = S[sp - 1]; if (o === null) nullo(o, 'Stai cambiando un campo di un oggetto che è null'); o.v[code[pc++]] = v; S[sp - 1] = v; break; }
            case 18: /*FGETN*/ { const n = k[code[pc++]], o = S[sp - 1]; nullo(o, `Stai leggendo '${n}' da un valore null`); if (o instanceof Map) S[sp - 1] = o.has(n) ? o.get(n) : null; else if (o instanceof Obj && n in o.c.ix) S[sp - 1] = o.v[o.c.ix[n]]; else throw new Guasto('RuntimeError', `${vm.tipoDi(o)} non ha '${n}'`); break; }
            case 19: /*FSETN*/ { const n = k[code[pc++]], v = S[--sp], o = S[sp - 1]; nullo(o, `Stai cambiando '${n}' di un valore null`); if (o instanceof Map) o.set(n, v); else if (o instanceof Obj && n in o.c.ix) { const i = o.c.ix[n]; o.v[i] = vm.cast(v, o.c.cam[i].t); } else throw new Guasto('RuntimeError', `${vm.tipoDi(o)} non ha '${n}'`); S[sp - 1] = v; break; }
            case 20: /*POP*/ sp--; break; case 21: /*DUP*/ S[sp] = S[sp - 1]; sp++; break; case 22: /*DUP2*/ S[sp] = S[sp - 2]; S[sp + 1] = S[sp - 1]; sp += 2; break;
            case 24: /*ADD*/ { const b = S[--sp], a = S[sp - 1]; if (typeof a === 'number' && typeof b === 'number') S[sp - 1] = a + b; else if (typeof a === 'string' || typeof b === 'string') S[sp - 1] = vm.testo(a) + vm.testo(b); else if (Array.isArray(a) && Array.isArray(b)) S[sp - 1] = a.concat(b); else throw new Guasto('CastError', `Non si può sommare ${vm.tipoDi(a)} con ${vm.tipoDi(b)}`); break; }
            case 25: /*IADD*/ { const r = S[sp - 2] + S[sp - 1]; sp--; if (r > MAX || r < -MAX) throw new Guasto('ArithmeticError', 'Numero intero troppo grande: usa double'); S[sp - 1] = r; break; }
            case 29: /*ISUB*/ { const r = S[sp - 2] - S[sp - 1]; sp--; if (r > MAX || r < -MAX) throw new Guasto('ArithmeticError', 'Numero intero troppo grande: usa double'); S[sp - 1] = r; break; }
            case 31: /*IMUL*/ { const r = S[sp - 2] * S[sp - 1]; sp--; if (r > MAX || r < -MAX) throw new Guasto('ArithmeticError', 'Numero intero troppo grande: usa double'); S[sp - 1] = r + 0; break; }
            case 26: /*CAT*/ { sp--; const r = S[sp - 1] + S[sp]; if (r.length > 1e8) throw new Guasto('RuntimeError', 'Testo troppo lungo'); S[sp - 1] = r; break; }
            case 27: /*LCAT*/ { sp--; nullo(S[sp], 'Stai unendo una List null'); nullo(S[sp - 1], 'Stai unendo una List null'); S[sp - 1] = S[sp - 1].concat(S[sp]); break; }
            case 28: /*SUB*/ sp--; S[sp - 1] -= S[sp]; break; case 30: /*MUL*/ sp--; S[sp - 1] *= S[sp]; break; case 32: /*DIV*/ sp--; S[sp - 1] /= S[sp]; break;
            case 33: /*IDIV*/ { const b = S[--sp]; if (b === 0) throw new Guasto('ArithmeticError', 'Divisione per zero'); S[sp - 1] = Math.trunc(S[sp - 1] / b) + 0; break; }
            case 34: /*MOD*/ sp--; S[sp - 1] %= S[sp]; break;
            case 35: /*IMOD*/ { const b = S[--sp]; if (b === 0) throw new Guasto('ArithmeticError', 'Divisione per zero'); S[sp - 1] = S[sp - 1] % b + 0; break; }
            case 36: /*NEG*/ S[sp - 1] = 0 - S[sp - 1]; break; case 37: /*NOT*/ S[sp - 1] = !S[sp - 1]; break; case 38: /*BNOT*/ S[sp - 1] = ~S[sp - 1]; break;
            case 39: /*SHL*/ sp--; S[sp - 1] <<= S[sp]; break; case 40: /*SHR*/ sp--; S[sp - 1] >>= S[sp]; break; case 41: /*BAND*/ sp--; S[sp - 1] &= S[sp]; break; case 42: /*BOR*/ sp--; S[sp - 1] |= S[sp]; break; case 43: /*BXOR*/ sp--; S[sp - 1] ^= S[sp]; break;
            case 44: /*EQ*/ { sp--; const a = S[sp - 1], b = S[sp]; S[sp - 1] = a === b || (a instanceof Obj && vm.uguali(a, b)); break; }
            case 45: /*NE*/ { sp--; const a = S[sp - 1], b = S[sp]; S[sp - 1] = !(a === b || (a instanceof Obj && vm.uguali(a, b))); break; }
            case 46: /*LT*/ case 47: /*LE*/ case 48: /*GT*/ case 49: /*GE*/ { const o = code[pc - 1]; sp--; const a = S[sp - 1], b = S[sp]; if (typeof a !== typeof b || (typeof a !== 'number' && typeof a !== 'string')) throw new Guasto(a === null || b === null ? 'NullError' : 'CastError', `Non si può confrontare ${vm.tipoDi(a)} con ${vm.tipoDi(b)}`); S[sp - 1] = o === 46/*LT*/ ? a < b : o === 47/*LE*/ ? a <= b : o === 48/*GT*/ ? a > b : a >= b; break; }
            case 50: /*JMP*/ { const d = code[pc]; if (d < pc && --conta < 0) { conta = 20000; if (fetta && performance.now() > fine) { pc = d; fr.pc = pc; q.sp = sp; return 'fetta'; } } pc = d; break; }
            case 51: /*JF*/ pc = S[--sp] === true ? pc + 1 : code[pc]; break;
            case 52: /*JT*/ { const d = code[pc]; if (S[--sp] === true) { if (d < pc && --conta < 0) { conta = 20000; if (fetta && performance.now() > fine) { pc = d; fr.pc = pc; q.sp = sp; return 'fetta'; } } pc = d; } else pc++; break; }
            case 53: /*JNN*/ pc = S[--sp] !== null ? code[pc] : pc + 1; break; case 54: /*JNULL*/ pc = S[--sp] === null ? code[pc] : pc + 1; break;
            case 55: /*CALL*/ { const f = code[pc], n = code[pc + 1]; pc += 2; if (--conta < 0) { conta = 20000; if (fetta && performance.now() > fine) { pc = qui; fr.pc = pc; q.sp = sp; return 'fetta'; } } { let z = n; const g = fns[f], me = null, su = VUOTO; if (!g || q.fr.length > 9000) vm.nonEntra(g); fr.pc = pc; while (z > g.np) { sp--; z--; } bp = sp - z; const fi = bp + g.nl; for (sp = bp + z; sp < fi; sp++) S[sp] = null; fr = new Quadro(g, bp, me, su, false); q.fr.push(fr); code = g.code; pc = 0; } break; }
            case 56: /*CALLV*/ { const n = code[pc++]; const f = S[sp - n - 1]; if (!(f instanceof Fn)) throw new Guasto(f === null ? 'NullError' : 'CastError', f === null ? 'Stai chiamando una funzione che è null' : `${vm.tipoDi(f)} non è una funzione`); const np = fns[f.f]?.np ?? 0; if (n < np) throw new Guasto('RuntimeError', `La funzione vuole ${np} valori, ma ne riceve ${n}`); { let z = n; const g = fns[f.f], me = f.self, su = f.up; if (!g || q.fr.length > 9000) vm.nonEntra(g); fr.pc = pc; while (z > g.np) { sp--; z--; } bp = sp - z; const fi = bp + g.nl; for (sp = bp + z; sp < fi; sp++) S[sp] = null; fr = new Quadro(g, bp, me, su, true); q.fr.push(fr); code = g.code; pc = 0; } break; }
            case 57: /*INVOKE*/ {
              const n = k[code[pc]], a = code[pc + 1]; pc += 2; const o = S[sp - a - 1]; if (o === null || o === undefined) throw new Guasto('NullError', `Stai chiamando ${n}() su un valore null`);
              if (o instanceof Obj) { const f = o.c.met[n]; if (f >= 0) { if (--conta < 0) { conta = 20000; if (fetta && performance.now() > fine) { pc = qui; fr.pc = pc; q.sp = sp; return 'fetta'; } } if (a < fns[f].np) throw new Guasto('RuntimeError', `${n}() vuole ${fns[f].np} valori, ma ne riceve ${a}`); { let z = a; const g = fns[f], me = o, su = VUOTO; if (!g || q.fr.length > 9000) vm.nonEntra(g); fr.pc = pc; while (z > g.np) { sp--; z--; } bp = sp - z; const fi = bp + g.nl; for (sp = bp + z; sp < fi; sp++) S[sp] = null; fr = new Quadro(g, bp, me, su, true); q.fr.push(fr); code = g.code; pc = 0; } break; } const i = o.c.ix[n]; if (i !== undefined && o.v[i] instanceof Fn) { { let z = a; const g = fns[o.v[i].f], me = o.v[i].self, su = o.v[i].up; if (!g || q.fr.length > 9000) vm.nonEntra(g); fr.pc = pc; while (z > g.np) { sp--; z--; } bp = sp - z; const fi = bp + g.nl; for (sp = bp + z; sp < fi; sp++) S[sp] = null; fr = new Quadro(g, bp, me, su, true); q.fr.push(fr); code = g.code; pc = 0; } break; } throw new Guasto('RuntimeError', `${o.c.n} non ha il metodo '${n}'`); }
              // valore di tipo any: il metodo si cerca in base a ciò che contiene
              const t = o instanceof Voce ? 'enum' : vm.tipoDi(o); if (n === 'toString') { sp -= a; S[sp - 1] = vm.testo(o); break; } const g = NATIVI[`${t}.${n}`] || (t === 'int' && NATIVI[`double.${n}`]); if (g) { const x = S.slice(sp - a, sp); sp -= a + 1; const r = g(vm, o, ...x); S[sp++] = r === undefined ? null : r; break; }
              const e = vm.fnNomi.get(`${t}_${n}`); if (e !== undefined) { { let z = a + 1; const g = fns[e], me = null, su = VUOTO; if (!g || q.fr.length > 9000) vm.nonEntra(g); fr.pc = pc; while (z > g.np) { sp--; z--; } bp = sp - z; const fi = bp + g.nl; for (sp = bp + z; sp < fi; sp++) S[sp] = null; fr = new Quadro(g, bp, me, su, false); q.fr.push(fr); code = g.code; pc = 0; } break; } throw new Guasto('RuntimeError', `${t} non ha il metodo '${n}'`);
            }
            case 58: /*CALLM*/ { const f = code[pc], n = code[pc + 1]; pc += 2; const o = S[sp - n - 1]; { let z = n; const g = fns[f], me = o, su = VUOTO; if (!g || q.fr.length > 9000) vm.nonEntra(g); fr.pc = pc; while (z > g.np) { sp--; z--; } bp = sp - z; const fi = bp + g.nl; for (sp = bp + z; sp < fi; sp++) S[sp] = null; fr = new Quadro(g, bp, me, su, true); q.fr.push(fr); code = g.code; pc = 0; } break; }
            case 59: /*NEW*/ { const c = vm.cl[code[pc++]]; if (!c) throw new Guasto('RuntimeError', 'Classe non disponibile nel browser'); fr.pc = pc; q.sp = sp; S[sp++] = vm.nuovo(c); vm.ora = q; break; }
            case 60: /*NAT*/ {
              const f = vm.nat[code[pc]], n = code[pc + 1]; pc += 2; sp -= n; fr.pc = pc; let r;
              switch (n) { case 0: r = f(vm); break; case 1: r = f(vm, S[sp]); break; case 2: r = f(vm, S[sp], S[sp + 1]); break; case 3: r = f(vm, S[sp], S[sp + 1], S[sp + 2]); break; default: r = f(vm, ...S.slice(sp, sp + n)); }
              if (typeof r === 'object' && r instanceof Promise) { q.attesa = r; fr.pc = pc; q.sp = sp; return 'attesa'; }
              S[sp++] = r === undefined ? null : r; break;
            }
            case 61: /*SVC*/ {
              const c = vm.cl[code[pc]], n = k[code[pc + 1]], a = code[pc + 2]; pc += 3;
              if (!vm.o.remoto || vm.o.locale?.(c.n)) { const o = vm.servizio(c); S[sp] = null; for (let i = 0; i < a; i++) S[sp - i] = S[sp - i - 1]; S[sp - a] = o; sp++; { let z = a; const g = fns[c.met[n]], me = o, su = VUOTO; if (!g || q.fr.length > 9000) vm.nonEntra(g); fr.pc = pc; while (z > g.np) { sp--; z--; } bp = sp - z; const fi = bp + g.nl; for (sp = bp + z; sp < fi; sp++) S[sp] = null; fr = new Quadro(g, bp, me, su, true); q.fr.push(fr); code = g.code; pc = 0; } break; }
              const x = S.slice(sp - a, sp); sp -= a; q.attesa = vm.o.remoto(c, n, x, q); fr.pc = pc; q.sp = sp; return 'attesa';
            }
            case 62: /*LIST*/ { const n = code[pc++]; sp -= n; S[sp] = n ? S.slice(sp, sp + n) : []; sp++; break; }
            case 63: /*MAP*/ { const n = code[pc++]; sp -= 2 * n; const m = new Map(); for (let i = 0; i < n; i++) m.set(S[sp + 2 * i], S[sp + 2 * i + 1]); S[sp++] = m; break; }
            case 64: /*IDX*/ {
              const i = S[--sp], o = S[sp - 1]; if (o === null) nullo(o, 'Stai usando [ ] su un valore null');
              if (Array.isArray(o)) { if (!(i >= 0 && i < o.length) || !Number.isInteger(i)) throw new Guasto('IndexError', `L'indice ${vm.testo(i)} non esiste: la lista ha ${o.length} ${o.length === 1 ? 'elemento' : 'elementi'}${o.length ? ` (da 0 a ${o.length - 1})` : ''}`); S[sp - 1] = o[i]; }
              else if (o instanceof Map) { if (!o.has(i)) throw new Guasto('KeyError', `La chiave '${vm.testo(i)}' non esiste nella Map: controlla con has() o usa getOr()`); S[sp - 1] = o.get(i); }
              else if (typeof o === 'string') { if (!(i >= 0 && i < o.length)) throw new Guasto('IndexError', `L'indice ${vm.testo(i)} non esiste: il testo ha ${o.length} caratteri`); S[sp - 1] = o[i]; } else throw new Guasto('CastError', `[ ] non si usa su ${vm.tipoDi(o)}`); break;
            }
            case 65: /*SETIDX*/ { const v = S[--sp], i = S[--sp], o = S[sp - 1]; if (o === null) nullo(o, 'Stai usando [ ] su un valore null'); if (Array.isArray(o)) { if (!(i >= 0 && i < o.length)) throw new Guasto('IndexError', `L'indice ${vm.testo(i)} non esiste: la lista ha ${o.length} elementi. Per aggiungere usa add()`); o[i] = v; } else if (o instanceof Map) o.set(i, v); else throw new Guasto('CastError', `[ ] = non si usa su ${vm.tipoDi(o)}`); S[sp - 1] = v; break; }
            case 66: /*LAMBDA*/ { const f = code[pc], n = code[pc + 1]; pc += 2; const up = new Array(n); for (let i = 0; i < n; i++) { up[i] = code[pc] ? fr.up[code[pc + 1]] : S[bp + code[pc + 1]]; pc += 2; } S[sp++] = new Fn(f, up, fr.self); break; }
            case 67: /*FUNV*/ S[sp++] = new Fn(code[pc++], VUOTO, null); break;
            case 68: /*BINDM*/ { const n = k[code[pc++]], o = S[sp - 1]; nullo(o, `Stai usando '${n}' di un valore null`); S[sp - 1] = new Fn(o.c.met[n], VUOTO, o); break; }
            case 69: /*RET*/ {
              const v = S[--sp]; sp = bp - (fr.via ? 1 : 0); q.fr.pop(); if (!q.fr.length) { q.val = v; q.sp = 0; return 'fine'; }
              fr = q.fr[q.fr.length - 1]; code = fr.code; pc = fr.pc; bp = fr.bp; S[sp++] = v; if (S.length > sp + 5000) S.length = sp + 100; break;
            }
            case 70: /*THROW*/ { const v = S[--sp]; nullo(v, 'throw ha ricevuto null'); throw new Lancio(v); }
            case 71: /*CAST*/ S[sp - 1] = vm.cast(S[sp - 1], k[code[pc++]]); break; case 72: /*IS*/ S[sp - 1] = vm.e(S[sp - 1], k[code[pc++]]); break;
            case 73: /*TRUNC*/ { const r = Math.trunc(S[sp - 1]) + 0; if (!Number.isSafeInteger(r)) throw new Guasto('ArithmeticError', `${S[sp - 1]} non sta in un int`); S[sp - 1] = r; break; }
            case 74: /*TOSTR*/ { const v = S[sp - 1]; if (typeof v !== 'string') { fr.pc = pc; S[sp - 1] = vm.testo(v); vm.ora = q; } break; }
            case 75: /*ENUM*/ S[sp++] = vm.en[code[pc]].v[code[pc + 1]]; pc += 2; break; case 76: /*ENUMV*/ S[sp++] = vm.en[code[pc++]].v.slice(); break;
            case 77: /*ITER*/ { const o = S[sp - 1]; nullo(o, 'Stai scorrendo un valore null'); if (!Array.isArray(o)) { if (o instanceof Map) S[sp - 1] = [...o.keys()]; else if (typeof o === 'string') S[sp - 1] = [...o]; else throw new Guasto('CastError', `Non si può scorrere ${vm.tipoDi(o)}`); } break; }
            case 78: /*NEXT*/ { const i = bp + code[pc], l = S[i], n = S[i + 1]; if (n < l.length) { S[i + 1] = n + 1; S[sp++] = l[n]; pc += 2; } else pc = code[pc + 1]; break; }
            case 79: /*SPAWN*/ { const f = S[--sp]; const z = vm.fibra(f.f, [], f.self, f.up, q.req); z.gruppo = q.gruppo; vm.avvia(z).catch(e => vm.o.erroreFibra ? vm.o.erroreFibra(e) : vm.o.stampa?.(vm.descriviErrore(e))); break; }
            case 80: /*INCL*/ { const i = bp + code[pc]; S[i] += code[pc + 1]; pc += 2; break; }
            default: throw new Error(`Istruzione sconosciuta ${code[pc - 1]}`);
          }
        }
      } catch (e) {
        // da errore a eccezione LION, poi si cerca il catch più vicino
        fr.pc = qui; let v;
        if (e instanceof Lancio) v = e.v; else if (e instanceof Guasto) v = vm.eccezione(e.classe, e.message, e.extra); else if (e instanceof Obj) v = e; else if (e instanceof RangeError && /stack/i.test(e.message)) v = vm.eccezione('StackError', 'Troppe chiamate una dentro l\'altra'); else v = vm.eccezione('RuntimeError', e?.message || String(e));
        if (v instanceof Obj && 'trace' in v.c.ix && !v.v[v.c.ix.trace]) v.v[v.c.ix.trace] = vm.traccia(q);
        let trovato = false;
        while (q.fr.length) {
          fr = q.fr[q.fr.length - 1]; const x = fr.f.exc, c = fr.pc;
          for (let i = 0; i < x.length; i += 4) { const a = q.fr.length && c; if (a >= x[i] && a < x[i + 1] && (x[i + 3] < 0 || vm.e(v, k[x[i + 3]]))) { code = fr.code; bp = fr.bp; sp = bp + fr.f.nl; S[sp++] = v; pc = x[i + 2]; trovato = true; break; } }
          if (trovato) break; q.fr.pop(); if (q.fr.length) q.fr[q.fr.length - 1].pc--; // il pc salvato è dopo la chiamata
        }
        if (!trovato) { q.err = v; q.sp = 0; return 'errore'; }
      }
    }
  }
}

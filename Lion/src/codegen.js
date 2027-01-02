// LION – generazione del bytecode dall'albero già controllato. © Roberto Di Flumeri
import { OP, ARITA } from './bytecode.js';
import { ErroreLion } from './lexer.js';
import { desc } from './checker.js';

export class Genera {
  constructor(ctrl, nome) { this.c = ctrl; this.p = { nome, web: false, k: [], file: [], nat: [], fn: [], cl: [], en: [], gl: [], main: -1 }; this.kk = new Map(); this.kn = new Map(); }
  k(x) { const q = typeof x + ':' + (Object.is(x, -0) ? '-0' : x); let i = this.kk.get(q); if (i === undefined) { i = this.p.k.push(x) - 1; this.kk.set(q, i); } return i; }
  nat(n) { let i = this.kn.get(n); if (i === undefined) { i = this.p.nat.push(n) - 1; this.kn.set(n, i); } return i; }
  fl(n) { let i = this.p.file.indexOf(n); if (i < 0) i = this.p.file.push(n) - 1; return i; }

  esegui() {
    const { p, c } = this; let i = 0;
    for (const k of c.classi.values()) { k.id = i++; p.cl.push(null); } i = 0;
    for (const e of c.enumi.values()) { e.id = i++; p.en.push({ n: e.nome, v: e.voci }); }
    for (const g of c.glob.values()) { g.id = p.gl.push({ n: g.nome, f: -1, t: desc(g.t) }) - 1; }
    for (const k of c.classi.values()) for (const f of k.campi) if (f.statico) f.id = p.gl.push({ n: `${k.nome}.${f.nome}`, f: -1, t: desc(f.t) }) - 1;
    for (const f of c.funz.values()) f.fid = this.posto();
    for (const k of c.classi.values()) { for (const m of k.metodi) m.fid = m.corpo ? this.posto() : -1; if (k.cost) k.cost.fid = this.posto(); k.campi.filter(f => !f.statico).forEach((f, j) => { f.pos = j; }); }
    // le posizioni dei campi continuano quelle della classe base
    const base = k => { if (k.nc !== undefined) return k.nc; const b = k.padre ? base(k.padre) : 0; const l = k.campi.filter(f => !f.statico); l.forEach((f, j) => { f.pos = b + j; }); return (k.nc = b + l.length); }; for (const k of c.classi.values()) base(k);
    for (const k of c.classi.values()) this.classe(k);
    for (const f of c.funz.values()) this.fun(f.fid, f.nome, f.par, f.corpo, f);
    for (const g of c.glob.values()) p.gl[g.id].f = this.valore(g, g.nome, g.val, g.t);
    for (const k of c.classi.values()) for (const f of k.campi) if (f.statico) p.gl[f.id].f = this.valore(f, `${k.nome}.${f.nome}`, f.val, f.t);
    const m = [...c.funz.values()].find(f => f.nome === 'main' && !f.lib); if (m) p.main = m.fid;
    return p;
  }
  posto() { return this.p.fn.push(null) - 1; }
  valore(d, n, val, t) { if (!val) return -1; const id = this.posto(); this.corpo(id, `${n} =`, [], d.file, () => { this.ex(val); this.op(val, 'RET'); }); return id; }
  classe(k) {
    const met = {}; for (const m of k.metodi) met[m.nome] = m.fid;
    const cam = k.campi.filter(f => !f.statico); let init = -1;
    // valori iniziali dei campi
    if (cam.length) { init = this.posto(); this.corpo(init, `${k.nome} (campi)`, [], k.file, () => { for (const f of cam) { this.op(f, 'THIS'); if (f.val) this.ex(f.val); else this.zero(f.t, f); this.op(f, 'FSET', f.pos); this.op(f, 'POP'); } this.op(k, 'NULL'); this.op(k, 'RET'); }); }
    if (k.cost) this.fun(k.cost.fid, `new ${k.nome}`, k.cost.par, k.cost.corpo, k.cost, k);
    for (const m of k.metodi) if (m.corpo) this.fun(m.fid, `${k.nome}.${m.nome}`, m.par, m.corpo, m);
    let info = null;
    if (k.pagina) info = { pagina: k.pagina, titolo: k.titolo };
    if (k.genere === 'service') {
      info = { svc: true, porta: k.porta || 0, rotte: [], eventi: [] };
      for (const m of k.metodi) {
        if (m.rotta) info.rotte.push({ n: m.nome, v: m.rotta.v, p: m.rotta.p, par: m.par.map(q => ({ n: q.nome, t: desc(q.t), d: q.def ? this.valore(q, `${m.nome}:${q.nome}`, q.def, q.t) : -1 })), ret: desc(m.tRet) });
        if (m.evento) info.eventi.push({ n: m.nome, a: m.evento, t: desc(m.par[0].t) });
      }
    }
    this.p.cl[k.id] = { n: k.nome, base: k.padre ? k.padre.id : -1, ifs: (k.tBase || []).map(t => this.c.classi.get(t.n)).filter(q => q.genere === 'interface').map(q => q.id), fl: (k.record ? 1 : 0) | (k.genere === 'service' ? 2 : 0) | (k.astratta || k.genere === 'interface' ? 4 : 0) | (k.lib ? 8 : 0), campi: cam.map(f => ({ n: f.nome, t: desc(f.t), p: f.priv || f.prot })), met, init, cost: k.cost ? k.cost.fid : -1, info };
  }
  fun(id, n, par, corpo, f, classeCost) {
    this.corpo(id, n, par, f.file, () => {
      if (classeCost?.padre) { const s = corpo.st[0]; const ha = s?.n === 'espr' && s.e.n === 'chiama' && s.e.f.n === 'super'; const c = this.c.costDi(classeCost.padre); if (!ha && c) { this.op(f, 'THIS'); for (const p of c.par) this.ex(p.def); this.op(f, 'CALLM', c.fid, c.par.length); this.op(f, 'POP'); } }
      this.st(corpo); this.op({ riga: f.fineRiga || f.riga, file: f.file }, 'NULL'); this.op(f, 'RET', undefined, undefined, true);
    });
  }
  corpo(id, n, par, file, fai) {
    const su = this.f; const f = this.f = { su, code: [], righe: [], exc: [], nl: 0, cicli: [], fin: [], ups: [], ultima: -1, file };
    for (const p of par) { p.v ??= {}; p.v.fc = f; p.v.pos = f.nl++; } for (const p of par) if (p.v.catturata) this.op(p, 'CELL', p.v.pos);
    fai(); this.f = su; this.p.fn[id] = { n, file: this.fl(file), np: par.length, nl: f.nl, code: Int32Array.from(f.code), righe: f.righe, exc: f.exc }; return f;
  }
  // ---------- emissione ----------
  op(nodo, nome, a, b, muto) {
    const f = this.f; if (nodo?.riga && !muto && nodo.riga !== f.ultima) { f.righe.push(f.code.length, nodo.riga); f.ultima = nodo.riga; }
    const o = OP[nome]; if (o === undefined) throw new Error('istruzione ' + nome); f.code.push(o); if (ARITA[o] > 0) f.code.push(a); if (ARITA[o] > 1) f.code.push(b); return f.code.length;
  }
  salto(n, nome, a) { if (ARITA[OP[nome]] === 2) { this.op(n, nome, a, 0); } else this.op(n, nome, 0); return this.f.code.length - 1; }
  qui(l) { for (const x of [].concat(l)) this.f.code[x] = this.f.code.length; }
  get pc() { return this.f.code.length; }
  zero(t, n) { if (t.k === 'int' || t.k === 'double') this.op(n, 'INT', 0); else if (t.k === 'bool') this.op(n, 'FALSE'); else if (t.k === 'string') this.op(n, 'CONST', this.k('')); else this.op(n, 'NULL'); }

  // ---------- istruzioni ----------
  nuova(v) { v.fc = this.f; v.pos = this.f.nl++; return v.pos; }
  st(s) {
    const f = this.f;
    switch (s.n) {
      case 'blocco': case 'piu': for (const x of s.st) this.st(x); return;
      case 'locale': {
        const p = this.nuova(s.v);
        if (s.val?.n === 'lambda' && s.v.catturata) { this.op(s, 'NULL'); this.op(s, 'STORE', p); this.op(s, 'CELL', p); this.ex(s.val); this.op(s, 'STOREC', p); return; }
        if (s.val) this.ex(s.val); else this.zero(s.v.t, s); this.op(s, 'STORE', p); if (s.v.catturata) this.op(s, 'CELL', p); return;
      }
      case 'espr': this.ex(s.e, true); return;
      case 'if': { const a = this.falso(s.c); this.st(s.a); if (s.b) { const b = finale(f) ? -1 : this.salto(null, 'JMP'); this.qui(a); this.st(s.b); if (b >= 0) this.qui(b); } else this.qui(a); return; }
      case 'while': { const i = this.pc; const a = this.falso(s.c); this.ciclo(() => this.st(s.a), () => i); this.op(s, 'JMP', i); this.qui(a); this.chiudi(); return; }
      case 'do': { const i = this.pc; const c = this.ciclo(() => this.st(s.a)); this.qui(c.cont); this.ex(s.c); this.op(s, 'JT', i); this.chiudi(); return; }
      case 'for': {
        if (s.ini) this.st(s.ini); const i = this.pc; const a = s.c ? this.falso(s.c) : []; const c = this.ciclo(() => this.st(s.a)); this.qui(c.cont);
        // ogni giro ha la sua copia delle variabili catturate dalle funzioni
        for (const v of s.ini?.n === 'piu' ? s.ini.st : s.ini?.n === 'locale' ? [s.ini] : []) if (v.v.catturata) this.op(s, 'CELLCOPY', v.v.pos);
        for (const x of s.agg) this.ex(x, true); this.op(s, 'JMP', i); this.qui(a); this.chiudi(); return;
      }
      case 'foreach': {
        this.ex(s.e); this.op(s, 'ITER'); const l = f.nl; f.nl += 2; this.op(s, 'STORE', l); this.op(s, 'INT', 0); this.op(s, 'STORE', l + 1);
        const i = this.pc; const a = this.salto(s, 'NEXT', l); if (s.cast) this.op(s, 'CAST', this.k(s.cast)); const p = this.nuova(s.v.v); this.op(s, 'STORE', p); if (s.v.v.catturata) this.op(s, 'CELL', p);
        this.ciclo(() => this.st(s.a), () => i); this.op(s, 'JMP', i); this.qui(a); this.chiudi(); return;
      }
      case 'break': case 'continue': { const c = f.cicli[f.cicli.length - 1]; this.finali(c.fin); if (s.n === 'break') c.br.push(this.salto(s, 'JMP')); else if (c.inizio) this.op(s, 'JMP', c.inizio()); else c.cont.push(this.salto(s, 'JMP')); return; }
      case 'return':
        if (s.e) this.ex(s.e, false); else this.op(s, 'NULL');
        if (f.fin.length) { const t = f.nl++; this.op(s, 'STORE', t); this.finali(0); this.op(s, 'LOAD', t); } this.op(s, 'RET'); return;
      case 'throw': this.ex(s.e); this.op(s, 'THROW'); return;
      case 'spawn': this.ex(s.l); this.op(s, 'SPAWN'); return;
      case 'try': {
        const q = { b: s.fin, buchi: [] }; f.fin.push(q); const esce = []; const i = this.pc; this.st(s.a); const fa = this.pc; const buchiA = q.buchi.slice(); if (!s.fin) f.fin.pop();
        if (!finale(f)) esce.push(this.salto(null, 'JMP'));
        // per i catch si escludono i tratti di finally copiati dentro il blocco
        const regioni = (da, a, buchi, g, t) => { let x = da; for (const [u, v] of [...buchi, [a, a]]) { if (u > x) f.exc.push(x, u, g, t); x = Math.max(x, v); } };
        const iniCatch = this.pc;
        for (const c of s.catt) { const g = this.pc; regioni(i, fa, buchiA, g, this.k(c.t)); const p = this.nuova(c.v.v); this.op(c, 'STORE', p); if (c.v.v.catturata) this.op(c, 'CELL', p); this.st(c.a); if (!finale(f)) esce.push(this.salto(null, 'JMP')); }
        if (s.fin) { f.fin.pop(); const fine = this.pc; const g = this.pc; regioni(i, fa, q.buchi.filter(b => b[0] < fa), g, -1); regioni(iniCatch, fine, q.buchi.filter(b => b[0] >= iniCatch), g, -1); const t = f.nl++; this.op(s.fin, 'STORE', t); this.st(s.fin); this.op(s.fin, 'LOAD', t); this.op(null, 'THROW'); this.qui(esce); this.st(s.fin); } else this.qui(esce);
        return;
      }
      case 'sswitch': { const t = this.casi(s, a => this.st(a)); if (s.def) this.st(s.def); this.qui(t); return; }
    }
    throw new Error('codegen ' + s.n);
  }
  finali(da) { const f = this.f; const l = f.fin; for (let i = l.length - 1; i >= da; i--) { if (!l[i].b) continue; const a = this.pc; f.fin = l.slice(0, i); this.st(l[i].b); f.fin = l; for (let j = i; j < l.length; j++) l[j].buchi.push([a, this.pc]); } if (l.length > da) { /* il salto o il RET che segue resta fuori dalle regioni */ } }
  ciclo(corpo, inizio) { const c = { br: [], cont: [], inizio, fin: this.f.fin.length }; this.f.cicli.push(c); corpo(); return c; }
  chiudi() { this.qui(this.f.cicli.pop().br); }
  casi(s, f) {
    this.ex(s.e); const t = this.f.nl++; this.op(s, 'STORE', t); const fine = [];
    for (const c of s.casi) { const si = []; for (const v of c.vals) { this.op(c, 'LOAD', t); this.ex(v); this.op(c, 'EQ'); si.push(this.salto(c, 'JT')); } const no = this.salto(c, 'JMP'); this.qui(si); f(c.a); fine.push(this.salto(c, 'JMP')); this.qui(no); } return fine;
  }
  // salta se la condizione è falsa; ritorna i salti da sistemare
  falso(c) { if (c.n === 'bool' && c.v) return []; if (c.n === 'bin' && c.op === '&&' && !c.cast) { const a = this.falso(c.a), b = this.falso(c.b); return [...a, ...b]; } this.ex(c); return [this.salto(c, 'JF')]; }

  // ---------- espressioni ----------
  ex(e, scarta) { const v = this.ex_(e, scarta); if (e.cast) this.op(e, 'CAST', this.k(e.cast)); if (scarta && v !== 'niente') this.op(e, 'POP'); }
  num(e, x) { if (Number.isInteger(x) && Math.abs(x) < 2 ** 31 && !Object.is(x, -0)) this.op(e, 'INT', x); else this.op(e, 'CONST', this.k(x)); }
  // variabile: locale, cella o catturata
  acc(v0) {
    const v = v0.vera || v0; if (v.fc === this.f) return [v.catturata ? 'C' : 'L', v.pos];
    const sale = f => { let i = f.ups.findIndex(u => u.v === v); if (i >= 0) return i; const da = f.su === v.fc ? [0, v.pos] : [1, sale(f.su)]; return f.ups.push({ v, da }) - 1; }; return ['U', sale(this.f)];
  }
  leggiVar(e, v) { const [m, p] = this.acc(v); this.op(e, m === 'L' ? 'LOAD' : m === 'C' ? 'LOADC' : 'UP', p); }
  scriviVar(e, v) { const [m, p] = this.acc(v); this.op(e, m === 'L' ? 'STORE' : m === 'C' ? 'STOREC' : 'STUP', p); }
  arg(e, f = e.firma) { e.arg.forEach(a => this.ex(a)); let n = e.arg.length; for (const p of f?.par.slice(n) || []) { this.ex(p.def); n++; } return n; }
  ex_(e, scarta) {
    switch (e.n) {
      case 'int': case 'double': this.num(e, e.v); return;
      case 'str': this.op(e, 'CONST', this.k(e.v)); return;
      case 'bool': this.op(e, e.v ? 'TRUE' : 'FALSE'); return; case 'null': this.op(e, 'NULL'); return; case 'this': this.op(e, 'THIS'); return;
      case 'tpl': { let n = 0; for (const p of e.parti) { if (p === '') continue; if (typeof p === 'string') this.op(e, 'CONST', this.k(p)); else { this.ex(p); if (p.ty.k !== 'string') this.op(e, 'TOSTR'); else this.op(e, 'TOSTR'); } if (n++) this.op(e, 'CAT'); } return; }
      case 'nome': case 'membro': this.leggi(e); return;
      case 'indice': this.ex(e.o); this.ex(e.i); this.op(e, 'IDX'); return;
      case 'lista': e.v.forEach(x => this.ex(x)); this.op(e, 'LIST', e.v.length); return;
      case 'mappa': for (const [k, v] of e.v) { this.ex(k); this.ex(v); } this.op(e, 'MAP', e.v.length); return;
      case 'bin': this.bin(e); return;
      case 'un': this.ex(e.e); this.op(e, e.op === '!' ? 'NOT' : e.op === '~' ? 'BNOT' : 'NEG'); return;
      case 'is': this.ex(e.e); this.op(e, 'IS', this.k(e.d)); return;
      case 'as': this.ex(e.e); if (e.conv) { if (e.conv === 'int') this.op(e, 'TRUNC'); } else this.op(e, 'CAST', this.k(e.d)); return;
      case 'cond': { const a = this.falso(e.c); this.ex(e.a); const b = this.salto(e, 'JMP'); this.qui(a); this.ex(e.b); this.qui(b); return; }
      case 'gia': return; // il valore è già sulla pila
      case 'assegna': return this.assegna(e, scarta);
      case 'incr': return this.incr(e, scarta);
      case 'lambda': this.lambda(e); return;
      case 'new':
        if (!e.classe) { this.op(e, e.tipo.nome === 'List' ? 'LIST' : 'MAP', 0); return; }
        this.op(e, 'NEW', e.classe.id); if (e.costr) { this.op(e, 'DUP'); const n = this.arg(e); this.op(e, 'CALLM', e.costr.fid, n); this.op(e, 'POP'); } return;
      case 'chiama': this.chiama(e); return;
      case 'segnaposto': return;
      case 'nullsafe': { this.ex(e.o); this.op(e, 'DUP'); const a = this.salto(e, 'JNULL'); this.ex(e.e); this.qui(a); return; }
      case 'switch': { const t = this.casi(e, a => this.ex(a)); if (e.def) this.ex(e.def); else this.op(e, 'NULL'); this.qui(t); return; }
    }
    throw new Error('codegen ' + e.n);
  }
  leggi(e) {
    if (e.enumVoce) { const q = this.c.enumi.get(e.enumVoce[0]); this.op(e, 'ENUM', q.id, q.voci.indexOf(e.enumVoce[1])); return; }
    if (e.cost !== undefined) { this.num(e, e.cost); return; }
    if (e.v) { this.leggiVar(e, e.v); return; } if (e.g) { this.op(e, 'GGET', e.g.id); return; } if (e.fun) { this.op(e, 'FUNV', e.fun.fid); return; } if (e.classeV) { this.op(e, 'CONST', this.k(e.classeV)); return; }
    if (e.campo?.statico) { this.op(e, 'GGET', e.campo.id); return; } if (e.statFn || e.met?.statico) { this.op(e, 'FUNV', (e.statFn || e.met).fid); return; }
    if (e.n === 'nome') this.op(e, 'THIS'); else this.ex(e.o);
    if (e.campo) this.op(e, 'FGET', e.campo.pos); else if (e.met) this.op(e, 'BINDM', this.k(e.met.nome)); else this.op(e, 'FGETN', this.k(e.nome));
  }
  // prepara sulla pila l'oggetto da modificare; ritorna { dup, get, set }. set lascia il valore sulla pila.
  posto_(a) {
    if (a.v) return { dup() {}, get: () => this.leggiVar(a, a.v), set: s => { if (!s) this.op(a, 'DUP'); this.scriviVar(a, a.v); return s; } };
    const g = a.g || (a.campo?.statico ? a.campo : null); if (g) return { dup() {}, get: () => this.op(a, 'GGET', g.id), set: s => { if (!s) this.op(a, 'DUP'); this.op(a, 'GSET', g.id); return s; } };
    if (a.n === 'indice') { this.ex(a.o); this.ex(a.i); return { dup: () => this.op(a, 'DUP2'), get: () => this.op(a, 'IDX'), set: () => { this.op(a, 'SETIDX'); return false; } }; }
    if (a.n === 'nome') this.op(a, 'THIS'); else this.ex(a.o); const [x, y, z] = a.campo ? ['FGET', 'FSET', a.campo.pos] : ['FGETN', 'FSETN', this.k(a.nome)];
    return { dup: () => this.op(a, 'DUP'), get: () => this.op(a, x, z), set: () => { this.op(a, y, z); return false; } };
  }
  assegna(e, scarta) {
    const p = this.posto_(e.a);
    if (e.op === '=') { this.ex(e.b); return p.set(scarta) ? 'niente' : undefined; }
    p.dup(); p.get();
    if (e.op === '??=') { const t = this.f.nl++; this.op(e, 'STORE', t); this.op(e, 'LOAD', t); const a = this.salto(e, 'JNN'); this.ex(e.b); this.op(e, 'STORE', t); this.qui(a); this.op(e, 'LOAD', t); return p.set(scarta) ? 'niente' : undefined; }
    this.ex(e.bin); return p.set(scarta) ? 'niente' : undefined;
  }
  incr(e, scarta) {
    const d = e.op === '++' ? 1 : -1, intero = e.ty.k === 'int';
    if (e.e.v && scarta && intero) { const [m, q] = this.acc(e.e.v); if (m === 'L') { this.op(e, 'INCL', q, d); return 'niente'; } }
    const p = this.posto_(e.e); p.dup(); p.get(); let t; if (!e.prima && !scarta) { t = this.f.nl++; this.op(e, 'DUP'); this.op(e, 'STORE', t); }
    this.op(e, 'INT', d); this.op(e, intero ? 'IADD' : 'ADD'); const via = p.set(scarta || t !== undefined); if (t !== undefined) { if (!via) this.op(e, 'POP'); this.op(e, 'LOAD', t); return; } return via ? 'niente' : undefined;
  }
  bin(e) {
    const { op, a, b } = e; const I = e.ty.k === 'int';
    if (op === '&&' || op === '||') { this.ex(a); this.op(e, 'DUP'); const s = this.salto(e, op === '&&' ? 'JF' : 'JT'); this.op(e, 'POP'); this.ex(b); this.qui(s); return; }
    if (op === '??') { const t = this.f.nl++; this.ex(a); this.op(e, 'STORE', t); this.op(e, 'LOAD', t); const s = this.salto(e, 'JNN'); this.ex(b); this.op(e, 'STORE', t); this.qui(s); this.op(e, 'LOAD', t); return; }
    this.ex(a); if (op === '+' && e.ty.k === 'string' && a.ty.k !== 'string') this.op(a, 'TOSTR');
    this.ex(b); if (op === '+' && e.ty.k === 'string' && b.ty.k !== 'string') this.op(b, 'TOSTR');
    const o = { '+': e.ty.k === 'string' ? 'CAT' : e.liste ? 'LCAT' : I ? 'IADD' : 'ADD', '-': I ? 'ISUB' : 'SUB', '*': I ? 'IMUL' : 'MUL', '/': I ? 'IDIV' : 'DIV', '%': I ? 'IMOD' : 'MOD', '<<': 'SHL', '>>': 'SHR', '&': 'BAND', '|': 'BOR', '^': 'BXOR', '==': 'EQ', '!=': 'NE', '<': 'LT', '<=': 'LE', '>': 'GT', '>=': 'GE' }[op]; this.op(e, o);
  }
  lambda(e) {
    const id = this.posto(); const f = this.corpo(id, 'funzione', e.par, e.file, () => { if (e.e) { this.ex(e.e); this.op(e.e, 'RET'); } else { this.st(e.corpo); this.op(null, 'NULL'); this.op(null, 'RET'); } });
    this.op(e, 'LAMBDA', id, f.ups.length);
    // [0,pos] = cella della funzione attuale, [1,i] = catturata anche da questa
    f.ups.forEach(u => this.f.code.push(u.da[0], u.da[1])); // operandi variabili: vedi LAMBDA nella macchina virtuale
  }
  chiama(e) {
    const f = e.f;
    switch (e.modo) {
      case 'superc': if (!e.costr) { this.op(e, 'NULL'); return; } this.op(e, 'THIS'); this.op(e, 'CALLM', e.costr.fid, this.arg(e)); return;
      case 'superm': this.op(e, 'THIS'); this.op(e, 'CALLM', e.met.fid, this.arg(e)); return;
      case 'stat': this.op(e, 'CALL', e.met.fid, this.arg(e)); return; case 'fun': this.op(e, 'CALL', e.fun.fid, this.arg(e)); return;
      case 'mio': this.op(e, 'THIS'); this.op(e, 'INVOKE', this.k(e.met.nome), this.arg(e)); return;
      case 'met': case 'din': this.ex(f.o); this.op(e, 'INVOKE', this.k(f.nome), this.arg(e)); return;
      case 'nat': if (e.nat === 'assert' && e.arg.length === 1) { this.ex(e.arg[0]); this.op(e, 'CONST', this.k('assert fallita')); this.op(e, 'NAT', this.nat('assert'), 2); return; } { const n = this.arg(e); this.op(e, 'NAT', this.nat(e.nat), n); return; }
      case 'natm': { this.ex(f.o); const n = this.arg(e); this.op(e, 'NAT', this.nat(e.nat), n + 1); return; }
      case 'ext': { this.ex(f.o); const n = this.arg(e); this.op(e, 'CALL', e.fun.fid, n + 1); return; }
      case 'tostr': this.ex(f.o); this.op(e, 'TOSTR'); return;
      case 'enumv': this.op(e, 'ENUMV', e.en.id); return;
      case 'svc': { const n = this.arg(e); this.op(e, 'SVC', e.svc.id, this.k(e.met.nome), n); this.f.code.push(n); return; }
      case 'val': this.ex(f); this.op(e, 'CALLV', this.arg(e)); return;
    }
    throw new Error('chiamata ' + e.modo);
  }
}
function finale(f) { return false; }

// Parte del programma che va nel browser: le pagine e ciò che usano. I service restano come semplici indirizzi,
// così il loro codice (e le eventuali password) non arriva mai al visitatore.
export function perIlBrowser(p, soloServer) {
  const fn = new Set(), cl = new Set(), gl = new Set(), k = new Set(), en = new Set(), coda = []; const nomi = new Map(p.cl.map((c, i) => [c?.n, i])), enn = new Map(p.en.map((c, i) => [c?.n, i])); const errori = [];
  const F = i => { if (i >= 0 && !fn.has(i)) { fn.add(i); coda.push(i); } };
  const T = t => { for (const n of String(t).split(/[<>,]/)) { if (nomi.has(n)) K(nomi.get(n)); if (enn.has(n)) en.add(enn.get(n)); } };
  const K = i => { if (i < 0 || cl.has(i)) return; cl.add(i); const c = p.cl[i]; if (c.fl & 2) { for (const r of c.info.rotte) { r.par.forEach(q => T(q.t)); T(r.ret); } return; } K(c.base); c.ifs.forEach(K); F(c.init); F(c.cost); Object.values(c.met).forEach(F); c.campi.forEach(f => T(f.t)); };
  p.cl.forEach((c, i) => { if (c.info?.pagina) K(i); else if (c.fl & 8 && /^(Exception|.*Error|View|Element)$/.test(c.n)) K(i); }); p.fn.forEach((f, i) => { if (/^__/.test(f.n)) F(i); });
  const v = i => `${p.fn[i].n}`;
  while (coda.length) {
    const i = coda.pop(), f = p.fn[i], c = f.code;
    for (let pc = 0; pc < c.length;) {
      const o = c[pc], a = c[pc + 1];
      switch (o) {
        case OP.CONST: case OP.FGETN: case OP.FSETN: case OP.INVOKE: case OP.BINDM: k.add(a); if (o === OP.CONST && nomi.has(p.k[a])) T(p.k[a]); break;
        case OP.CAST: case OP.IS: k.add(a); T(p.k[a]); break;
        case OP.CALL: case OP.CALLM: case OP.LAMBDA: case OP.FUNV: F(a); break; case OP.NEW: K(a); break; case OP.ENUM: case OP.ENUMV: en.add(a); break;
        case OP.GGET: case OP.GSET: if (!gl.has(a)) { gl.add(a); F(p.gl[a].f); T(p.gl[a].t); } break;
        case OP.SVC: K(a); k.add(c[pc + 2]); break;
        case OP.NAT: if (soloServer(p.nat[a])) { let r = 0; for (let j = 0; j < f.righe.length && f.righe[j] <= pc; j += 2) r = f.righe[j + 1]; errori.push(new ErroreLion(`${p.nat[a]} funziona solo sul server, ma '${v(i)}' gira nel browser: spostalo in un service`, p.file[f.file], r, 1)); } break;
      }
      pc += lungo(c, pc);
    }
    for (let j = 3; j < f.exc.length; j += 4) if (f.exc[j] >= 0) { k.add(f.exc[j]); T(p.k[f.exc[j]]); }
  }
  const q = { nome: p.nome, web: true, k: p.k.map((x, i) => k.has(i) ? x : null), file: p.file, nat: p.nat, fn: p.fn.map((f, i) => fn.has(i) ? f : null), en: p.en.map((x, i) => en.has(i) ? x : null), gl: p.gl.map((g, i) => gl.has(i) ? g : { n: '', f: -1, t: 'any' }), main: -1,
    cl: p.cl.map((c, i) => !cl.has(i) ? null : !(c.fl & 2) ? c : { ...c, campi: [], met: {}, init: -1, cost: -1, info: { svc: true, porta: 0, eventi: [], rotte: c.info.rotte.map(r => ({ ...r, par: r.par.map(x => ({ ...x, d: -1 })) })) } }) };
  return { prog: q, errori };
}
export function lungo(c, pc) { const o = c[pc]; return o === OP.LAMBDA ? 3 + 2 * c[pc + 2] : 1 + ARITA[o]; }

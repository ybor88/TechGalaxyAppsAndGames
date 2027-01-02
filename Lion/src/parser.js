// LION – analisi sintattica: dai simboli all'albero del programma. © Roberto Di Flumeri
import { simboli, ErroreLion } from './lexer.js';

const PREC = { '??': 1, '||': 2, '&&': 3, '|': 4, '^': 5, '&': 6, '==': 7, '!=': 7, '<': 8, '>': 8, '<=': 8, '>=': 8, is: 8, '<<': 9, '>>': 9, '+': 10, '-': 10, '*': 11, '/': 11, '%': 11 };
const ASSEGNA = new Set(['=', '+=', '-=', '*=', '/=', '%=', '??=', '<<=', '>>=']);

export function analizza(src, file) { return new Parser(simboli(src, file), file).programma(); }

class Parser {
  constructor(s, file) { this.s = s; this.file = file; this.i = 0; }
  get c() { return this.s[this.i]; }
  err(m, s = this.c) { throw new ErroreLion(m, this.file, s.riga, s.col, s.lung); }
  e(v) { const c = this.c; return (c.t === 'op' || c.t === 'kw') && c.v === v; }
  dopo(k, v) { const c = this.s[this.i + k]; return !!c && (c.t === 'op' || c.t === 'kw') && c.v === v; }
  prendi(v) { if (this.e(v)) return this.s[this.i++]; return null; }
  nomeSimbolo(c = this.c) { return c.t === 'eof' ? 'la fine del file' : c.t === 'str' || c.t === 'tpl' ? 'una stringa' : `'${c.v}'`; }
  vuole(v, dove = '') {
    if (this.e(v)) return this.s[this.i++];
    // il punto e virgola mancante si segnala alla fine della riga precedente
    const p = this.s[this.i - 1];
    if (p && (v === ';' || ((v === ')' || v === '}') && p.riga < this.c.riga))) throw new ErroreLion(`Manca '${v}'${dove}`, this.file, p.riga, p.col + p.lung, 1);
    this.err(`Qui serve '${v}'${dove}, invece c'è ${this.nomeSimbolo()}`);
  }
  nome(cosa = 'un nome') {
    if (this.c.t === 'id') return this.s[this.i++];
    this.err(this.c.t === 'kw' ? `'${this.c.v}' è una parola riservata di LION: scegli un altro nome` : `Qui serve ${cosa}, invece c'è ${this.nomeSimbolo()}`);
  }
  n(tipo, s, o) { return { n: tipo, riga: s.riga, col: s.col, lung: s.lung, file: this.file, ...o }; }
  prova(f) { const i = this.i; try { const r = f(); if (r) return r; } catch (e) { if (!(e instanceof ErroreLion)) throw e; } this.i = i; return null; }

  // ---------- tipi ----------
  tipo() {
    let t; const s = this.c;
    if (this.prendi('(')) {
      const par = []; if (!this.e(')')) do par.push(this.tipo()); while (this.prendi(','));
      this.vuole(')'); this.vuole('->'); const ret = this.prendi('void') ? this.n('T', s, { nome: 'void', arg: [] }) : this.tipo();
      return this.n('TF', s, { par, ret });
    }
    const id = this.nome('un tipo'); const arg = [];
    if (this.e('<')) {
      this.i++; do arg.push(this.tipo()); while (this.prendi(','));
      this.chiudiAngolo();
    }
    t = this.n('T', id, { nome: id.v, arg });
    while (this.e('[') && this.dopo(1, ']')) { this.i += 2; t = this.n('T', id, { nome: 'List', arg: [t] }); }
    return t;
  }
  chiudiAngolo() { this.vuole('>'); }
  tipoOVoid() { const s = this.prendi('void'); return s ? this.n('T', s, { nome: 'void', arg: [] }) : this.tipo(); }
  generici() { const g = []; if (this.prendi('<')) { do g.push(this.nome('un nome di tipo').v); while (this.prendi(',')); this.vuole('>'); } return g; }

  // ---------- dichiarazioni ----------
  programma() {
    const p = { file: this.file, importa: [], dich: [] };
    while (this.e('import')) {
      const s = this.s[this.i++];
      if (this.c.t === 'str') p.importa.push(this.n('import', this.c, { file2: this.s[this.i++].v }));
      else { const a = this.c; let v = this.nome('il nome di una libreria o di un file tra virgolette').v; while (this.prendi('.')) { if (this.e('service')) { this.i++; v += '.service'; } else v += '.' + this.nome().v; } p.importa.push(this.n('import', { ...a, lung: v.length }, { lib: v })); }
      this.vuole(';', ' alla fine dell\'import');
    }
    while (this.c.t !== 'eof') p.dich.push(this.dichiarazione());
    return p;
  }
  note() {
    const a = [];
    while (this.e('@')) {
      this.i++; const s = this.nome('il nome di un\'annotazione'); const arg = [];
      if (this.prendi('(')) { if (!this.e(')')) do { const c = this.s[this.i++]; if (!['str', 'int', 'double'].includes(c.t)) this.err('Nelle annotazioni vanno solo testi o numeri', c); arg.push(c.v); } while (this.prendi(',')); this.vuole(')'); }
      a.push(this.n('nota', s, { nome: s.v, arg }));
    }
    return a;
  }
  dichiarazione() {
    const note = this.note(); let astratta = false; const s0 = this.c;
    for (;;) { if (this.prendi('abstract')) astratta = true; else if (this.prendi('public') || (this.e('final') && this.dopo(1, 'class') && this.prendi('final'))) { /* ammesso */ } else break; }
    if (this.e('class') || this.e('service') || this.e('interface')) return this.classe(note, astratta);
    if (this.e('enum')) return this.enumera();
    if (this.c.t === 'id' && this.c.v === 'record' && this.s[this.i + 1].t === 'id' && (this.dopo(2, '(') || this.dopo(2, '<'))) return this.record(note);
    if (this.e('import')) this.err('Gli import vanno all\'inizio del file');
    if (['if', 'for', 'while', 'switch', 'try', 'return', 'do'].some(k => this.e(k))) this.err(`'${this.c.v}' va scritto dentro una funzione, per esempio dentro void main() { ... }`);
    if (note.length) this.err(`L'annotazione @${note[0].nome} va messa su una classe, un service o un metodo`, note[0]);
    const costante = !!(this.prendi('const') || this.prendi('final'));
    if (this.prendi('var')) return this.globale(null, this.nome(), costante);
    if (costante && this.c.t === 'id' && this.dopo(1, '=')) return this.globale(null, this.nome(), true);
    if (this.c.t === 'id' && (this.dopo(1, '(') || this.dopo(1, '.')) ) {
      if (this.prova(() => { this.nome(); this.vuole('('); this.parametri(); return this.e('{'); })) this.err(`Alla funzione '${s0.v}' manca il tipo di ritorno: scrivi per esempio void ${s0.v}(...)`, s0);
      this.err('Le istruzioni vanno scritte dentro una funzione, per esempio dentro void main() { ... }', s0);
    }
    const t = this.tipoOVoid(); const id = this.nome('il nome della funzione o della variabile');
    if (this.e('(') || this.e('<')) return this.funzione(id, t, {});
    return this.globale(t, id, costante);
  }
  globale(t, id, costante) { let val = null; if (this.prendi('=')) val = this.espr(); this.vuole(';'); return this.n('globale', id, { nome: id.v, tipo: t, val, costante }); }
  parametri() {
    const par = [];
    if (!this.e(')')) do {
      const s = this.c; const t = this.tipo(); const id = this.nome('il nome del parametro');
      const def = this.prendi('=') ? this.espr() : null;
      if (!def && par.length && par[par.length - 1].def) this.err('Dopo un parametro con valore predefinito, anche gli altri devono averlo', s);
      par.push(this.n('par', id, { nome: id.v, tipo: t, def }));
    } while (this.prendi(','));
    this.vuole(')'); return par;
  }
  funzione(id, ret, altro) {
    const gen = this.generici(); this.vuole('('); const par = this.parametri(); let corpo = null;
    if (this.e('{')) corpo = this.blocco();
    else if (this.prendi('->')) { const s = this.c; const e = this.espr(); this.vuole(';'); corpo = this.n('blocco', s, { st: [ret.nome === 'void' ? this.n('espr', s, { e }) : this.n('return', s, { e })] }); }
    else if (altro.senzaCorpo) this.vuole(';');
    else this.vuole('{', ` per aprire il corpo di '${id.v}'`);
    return this.n('funzione', id, { nome: id.v, gen, par, ret, corpo, ...altro, fineRiga: this.s[this.i - 1].riga });
  }
  classe(note, astratta) {
    const genere = this.s[this.i++].v; const id = this.nome(`il nome ${genere === 'class' ? 'della classe' : genere === 'service' ? 'del service' : 'dell\'interfaccia'}`);
    const k = this.n('classe', id, { genere, nome: id.v, note, astratta, gen: this.generici(), base: null, interfacce: [], campi: [], metodi: [], cost: null });
    if (this.prendi('extends')) { k.base = this.tipo(); if (genere === 'interface') { k.interfacce.push(k.base); k.base = null; while (this.prendi(',')) k.interfacce.push(this.tipo()); } }
    if (this.prendi('implements')) do k.interfacce.push(this.tipo()); while (this.prendi(','));
    this.vuole('{', ` per aprire '${id.v}'`);
    while (!this.e('}')) {
      if (this.c.t === 'eof') this.err(`Manca '}' per chiudere '${id.v}'`);
      this.membro(k);
    }
    this.i++; return k;
  }
  membro(k) {
    const note = this.note(); const m = { priv: false, prot: false, statico: false, finale: false, astratto: false, sovra: false };
    for (;;) {
      if (this.prendi('private')) m.priv = true; else if (this.prendi('protected')) m.prot = true; else if (this.prendi('public')) { /* predefinito */ }
      else if (this.prendi('static')) m.statico = true; else if (this.prendi('final') || this.prendi('const')) m.finale = true;
      else if (this.prendi('abstract')) m.astratto = true; else if (this.prendi('override')) m.sovra = true; else break;
    }
    if (this.c.t === 'id' && this.c.v === k.nome && this.dopo(1, '(')) {
      const id = this.s[this.i++]; if (k.cost) this.err(`'${k.nome}' ha già un costruttore: usa i valori predefiniti dei parametri`, id);
      if (k.genere !== 'class') this.err('Solo le classi hanno un costruttore', id);
      k.cost = this.funzione(id, this.n('T', id, { nome: 'void', arg: [] }), { ...m, note: [], cost: true }); return;
    }
    if (this.e('var')) this.err('Per i campi scrivi il tipo, per esempio int conta = 0;');
    const t = this.tipoOVoid(); const id = this.nome('il nome del campo o del metodo');
    if (this.e('(') || this.e('<')) { k.metodi.push(this.funzione(id, t, { ...m, note, senzaCorpo: m.astratto || k.genere === 'interface' })); return; }
    if (k.genere === 'interface') this.err('Un\'interfaccia contiene solo metodi', id);
    if (note.length) this.err(`@${note[0].nome} non si può usare su un campo`, note[0]);
    for (let x = id; ;) {
      const val = this.prendi('=') ? this.espr() : null; k.campi.push(this.n('campo', x, { nome: x.v, tipo: t, val, ...m }));
      if (!this.prendi(',')) break; x = this.nome();
    }
    this.vuole(';');
  }
  enumera() {
    this.i++; const id = this.nome('il nome dell\'enum'); this.vuole('{'); const voci = [];
    while (!this.e('}')) { const v = this.nome('il nome di una voce'); if (voci.includes(v.v)) this.err(`La voce '${v.v}' è ripetuta`, v); voci.push(v.v); if (!this.prendi(',')) break; }
    this.vuole('}'); this.prendi(';'); if (!voci.length) this.err('Un enum deve avere almeno una voce', id); return this.n('enum', id, { nome: id.v, voci });
  }
  record(note) {
    this.i++; const id = this.nome('il nome del record'); const gen = this.generici(); this.vuole('('); const par = this.parametri();
    const k = this.n('classe', id, { genere: 'class', record: true, nome: id.v, note, astratta: false, gen, base: null, interfacce: [], campi: par.map(p => ({ ...p, n: 'campo', def: undefined, val: null, finale: true })), metodi: [], cost: null });
    const st = par.map(p => this.n('espr', p, { e: this.n('assegna', p, { op: '=', a: this.n('membro', p, { o: this.n('this', p, {}), nome: p.nome }), b: this.n('nome', p, { nome: p.nome }) }) }));
    k.cost = this.n('funzione', id, { nome: id.v, gen: [], par, ret: this.n('T', id, { nome: 'void', arg: [] }), corpo: this.n('blocco', id, { st }), cost: true, note: [] });
    if (this.prendi('implements')) do k.interfacce.push(this.tipo()); while (this.prendi(','));
    if (this.prendi('{')) { while (!this.e('}')) { if (this.c.t === 'eof') this.err(`Manca '}' per chiudere '${id.v}'`); const s = this.c, a = k.campi.length; this.membro(k); if (k.campi.length > a) this.err('I campi di un record si scrivono tra le parentesi tonde', s); } this.i++; } else this.vuole(';');
    return k;
  }

  // ---------- istruzioni ----------
  blocco() {
    const s = this.vuole('{'); const st = [];
    while (!this.e('}')) { if (this.c.t === 'eof') this.err(`Manca '}' per chiudere il blocco aperto alla riga ${s.riga}`); st.push(this.istruzione()); }
    const f = this.s[this.i++]; return this.n('blocco', s, { st, fineRiga: f.riga });
  }
  corpo() { return this.e('{') ? this.blocco() : this.istruzione(); }
  locale() {
    const s = this.c; const costante = !!(this.prendi('const') || this.prendi('final'));
    if (this.prendi('var') || (costante && this.c.t === 'id' && this.dopo(1, '='))) { const id = this.nome(); return { id, tipo: null, costante }; }
    const r = this.prova(() => { const t = this.tipo(); if (this.c.t !== 'id') return null; const id = this.s[this.i++]; if (!['=', ';', ',', ':', 'in'].some(v => this.e(v))) return null; return { id, tipo: t, costante }; });
    if (!r && costante) this.err('Dopo const serve un nome, per esempio const PI = 3.14;', s);
    return r;
  }
  istruzione() {
    const s = this.c;
    if (s.t === 'op') { if (s.v === '{') return this.blocco(); if (s.v === ';') { this.i++; return this.n('blocco', s, { st: [] }); } }
    if (s.t === 'kw') switch (s.v) {
      case 'if': { this.i++; this.vuole('(', ' dopo if'); const c = this.espr(); this.vuole(')'); const a = this.corpo(); const b = this.prendi('else') ? this.corpo() : null; return this.n('if', s, { c, a, b }); }
      case 'while': { this.i++; this.vuole('(', ' dopo while'); const c = this.espr(); this.vuole(')'); return this.n('while', s, { c, a: this.corpo() }); }
      case 'do': { this.i++; const a = this.corpo(); this.vuole('while'); this.vuole('('); const c = this.espr(); this.vuole(')'); this.vuole(';'); return this.n('do', s, { c, a }); }
      case 'for': {
        this.i++; this.vuole('(', ' dopo for'); let ini = null;
        if (!this.prendi(';')) {
          const v = this.locale();
          if (v && (this.prendi('in') || this.prendi(':'))) { const e = this.espr(); this.vuole(')'); return this.n('foreach', s, { v: this.n('locale', v.id, { nome: v.id.v, tipo: v.tipo, costante: v.costante }), e, a: this.corpo() }); }
          if (v) { ini = this.restoLocale(v); } else { const e = this.espr(); ini = this.n('espr', e, { e }); this.vuole(';'); }
        }
        const c = this.e(';') ? null : this.espr(); this.vuole(';'); const agg = [];
        if (!this.e(')')) do agg.push(this.espr()); while (this.prendi(','));
        this.vuole(')'); return this.n('for', s, { ini, c, agg, a: this.corpo() });
      }
      case 'switch': { const e = this.scelta(false); this.prendi(';'); return e; }
      case 'break': case 'continue': this.i++; this.vuole(';'); return this.n(s.v, s, {});
      case 'return': { this.i++; const e = this.e(';') ? null : this.espr(); this.vuole(';'); return this.n('return', s, { e }); }
      case 'throw': { this.i++; const e = this.espr(); this.vuole(';'); return this.n('throw', s, { e }); }
      case 'spawn': { this.i++; const e = this.e('{') ? null : this.espr(); const b = e ? null : this.blocco(); if (e) this.vuole(';'); return this.n('spawn', s, { e, b }); }
      case 'try': {
        this.i++; const a = this.blocco(); const catt = []; let fin = null;
        while (this.e('catch')) { const q = this.s[this.i++]; this.vuole('('); const t = this.tipo(); const id = this.nome(); this.vuole(')'); catt.push(this.n('catch', q, { tipo: t, v: this.n('locale', id, { nome: id.v }), a: this.blocco() })); }
        if (this.prendi('finally')) fin = this.blocco();
        if (!catt.length && !fin) this.err('Dopo try serve catch oppure finally'); return this.n('try', s, { a, catt, fin });
      }
      case 'else': this.err('\'else\' senza un \'if\' prima');
      case 'class': case 'service': case 'interface': case 'enum': this.err(`'${s.v}' va scritto fuori dalle funzioni`);
    }
    const v = this.locale(); if (v) return this.restoLocale(v);
    const e = this.espr(); this.vuole(';');
    const utile = ['assegna', 'chiama', 'incr', 'new', 'switch', 'nullsafe', 'cond'].includes(e.n);
    return this.n('espr', s, { e, inutile: !utile });
  }
  restoLocale(v) {
    const l = []; let id = v.id;
    for (;;) { const val = this.prendi('=') ? this.espr() : null; l.push(this.n('locale', id, { nome: id.v, tipo: v.tipo, val, costante: v.costante })); if (!this.prendi(',')) break; id = this.nome(); }
    this.vuole(';'); return l.length === 1 ? l[0] : this.n('piu', l[0], { st: l });
  }
  scelta(espr) {
    const s = this.vuole('switch'); this.vuole('('); const e = this.espr(); this.vuole(')'); this.vuole('{'); const casi = []; let def = null;
    while (!this.prendi('}')) {
      const q = this.c; let vals = null;
      if (this.prendi('case')) { vals = []; do vals.push(this.ternario()); while (this.prendi(',')); }
      else if (!this.prendi('default')) this.err(`Dentro switch servono 'case' o 'default', invece c'è ${this.nomeSimbolo()}`);
      let a;
      if (this.e(':')) this.err('In LION si scrive case valore -> istruzione; (senza break)');
      this.vuole('->');
      if (espr) { a = this.espr(); this.vuole(';'); } else a = this.corpo();
      if (vals) casi.push(this.n('caso', q, { vals, a })); else { if (def) this.err('Un solo default per switch', q); def = a; }
    }
    return this.n(espr ? 'switch' : 'sswitch', s, { e, casi, def });
  }

  // ---------- espressioni ----------
  espr() {
    const s = this.c; const l = this.lambda(); if (l) return l;
    const a = this.ternario(); let op = this.c;
    if (op.t === 'op' && ASSEGNA.has(op.v)) {
      if (!['nome', 'membro', 'indice'].includes(a.n)) this.err('A sinistra di = serve una variabile, un campo o un elemento di lista', s);
      this.i++; return this.n('assegna', op, { op: op.v, a, b: this.espr() });
    }
    return a;
  }
  lambda() {
    const s = this.c;
    if (s.t === 'id' && this.dopo(1, '->')) { this.i += 2; return this.corpoLambda(s, [this.n('par', s, { nome: s.v, tipo: null })]); }
    if (!this.e('(')) return null;
    let liv = 0, j = this.i;
    for (; j < this.s.length; j++) { const c = this.s[j]; if (c.t === 'op') { if ('([{'.includes(c.v)) liv++; else if (')]}'.includes(c.v) && --liv === 0) break; } }
    const f = this.s[j + 1]; if (!f || f.t !== 'op' || f.v !== '->') return null;
    return this.prova(() => {
      this.i++; const par = [];
      if (!this.e(')')) do {
        if (this.c.t === 'id' && (this.dopo(1, ',') || this.dopo(1, ')'))) { const id = this.s[this.i++]; par.push(this.n('par', id, { nome: id.v, tipo: null })); }
        else { const t = this.tipo(); const id = this.nome(); par.push(this.n('par', id, { nome: id.v, tipo: t })); }
      } while (this.prendi(','));
      this.vuole(')'); this.vuole('->'); return { par };
    }) && this.ultimaLambda(s);
  }
  // rilegge i parametri dopo una prova riuscita: così gli errori nel corpo restano quelli veri
  ultimaLambda(s) {
    let j = this.i - 2, liv = 0; for (; ; j--) { const c = this.s[j]; if (c.t === 'op') { if (c.v === ')') liv++; else if (c.v === '(' && --liv === 0) break; } }
    const fine = this.i; this.i = j + 1; const par = [];
    while (!this.e(')')) { const t = (this.dopo(1, ',') || this.dopo(1, ')')) ? null : this.tipo(); const id = this.nome(); par.push(this.n('par', id, { nome: id.v, tipo: t })); this.prendi(','); }
    this.i = fine; return this.corpoLambda(s, par);
  }
  corpoLambda(s, par) { if (this.e('{')) return this.n('lambda', s, { par, corpo: this.blocco(), e: null }); return this.n('lambda', s, { par, corpo: null, e: this.espr() }); }
  ternario() {
    const c = this.binario(1); if (!this.e('?')) return c;
    const s = this.s[this.i++]; const a = this.espr(); this.vuole(':', ' nell\'operatore ? :'); return this.n('cond', s, { c, a, b: this.espr() });
  }
  binario(min) {
    let a = this.unario();
    for (;;) {
      const s = this.c; let v = s.t === 'op' || s.v === 'is' && s.t === 'kw' ? s.v : null, lung = 1;
      if (v === '>' && this.dopo(1, '>') && this.s[this.i + 1].pos === s.pos + 1) { v = '>>'; lung = 2; }
      const p = v && PREC[v]; if (!p || p < min) return a;
      this.i += lung;
      if (v === 'is') { a = this.n('is', s, { e: a, tipo: this.tipo() }); continue; }
      const b = this.binario(p + 1); a = this.n('bin', s, { op: v, a, b });
    }
  }
  unario() {
    const s = this.c;
    if (s.t === 'op' && ['-', '!', '~'].includes(s.v)) { this.i++; const e = this.unario(); if (s.v === '-' && (e.n === 'int' || e.n === 'double') && !e.neg) return { ...e, v: -e.v, neg: true }; return this.n('un', s, { op: s.v, e }); }
    if (s.t === 'op' && (s.v === '++' || s.v === '--')) { this.i++; const e = this.unario(); return this.incr(s, e, true); }
    let e = this.postfisso(this.primario());
    while (this.e('as')) { const q = this.s[this.i++]; e = this.postfisso(this.n('as', q, { e, tipo: this.tipo() })); }
    return e;
  }
  incr(s, e, prima) { if (!['nome', 'membro', 'indice'].includes(e.n)) this.err(`${s.v} si usa solo su una variabile`, s); return this.n('incr', s, { op: s.v, e, prima }); }
  argomenti() { const a = []; if (!this.e(')')) do a.push(this.espr()); while (this.prendi(',')); this.vuole(')'); return a; }
  postfisso(e) {
    for (;;) {
      const s = this.c; if (s.t !== 'op') return e;
      if (s.v === '.') { this.i++; const id = this.c.t === 'kw' && !this.e('this') ? { ...this.s[this.i++] } : this.nome('il nome di un campo o di un metodo'); e = this.n('membro', id, { o: e, nome: id.v }); }
      else if (s.v === '?.') { this.i++; const id = this.nome(); const m = this.n('membro', id, { o: this.n('segnaposto', s, {}), nome: id.v }); let x = m; if (this.e('(')) { const q = this.s[this.i++]; x = this.n('chiama', id, { f: m, arg: this.argomenti(), par: q }); } e = this.n('nullsafe', s, { o: e, e: x }); }
      else if (s.v === '(') { this.i++; e = this.n('chiama', e.n === 'membro' || e.n === 'nome' ? e : s, { f: e, arg: this.argomenti() }); }
      else if (s.v === '[') { this.i++; const i = this.espr(); this.vuole(']'); e = this.n('indice', s, { o: e, i }); }
      else if (s.v === '++' || s.v === '--') { this.i++; e = this.incr(s, e, false); }
      else return e;
    }
  }
  primario() {
    const s = this.c;
    switch (s.t) {
      case 'int': case 'double': case 'str': this.i++; return this.n(s.t, s, { v: s.v });
      case 'tpl': this.i++; return this.n('tpl', s, { parti: s.v.map(p => { if (typeof p === 'string') return p; const q = new Parser(p, this.file); const e = q.espr(); if (q.c.t !== 'eof') q.err(`Espressione non valida dentro \${}: ${q.nomeSimbolo()} inatteso`); return e; }) });
      case 'id': this.i++; return this.n('nome', s, { nome: s.v });
      case 'kw':
        switch (s.v) {
          case 'true': case 'false': this.i++; return this.n('bool', s, { v: s.v === 'true' });
          case 'null': this.i++; return this.n('null', s, {});
          case 'this': this.i++; return this.n('this', s, {});
          case 'super': {
            this.i++; if (this.prendi('(')) return this.n('chiama', s, { f: this.n('super', s, {}), arg: this.argomenti() });
            this.vuole('.'); const id = this.nome(); this.vuole('('); return this.n('chiama', id, { f: this.n('superm', id, { nome: id.v }), arg: this.argomenti() });
          }
          case 'new': { this.i++; const t = this.tipo(); this.vuole('('); return this.n('new', s, { tipo: t, arg: this.argomenti() }); }
          case 'switch': return this.scelta(true);
        }
        this.err(`'${s.v}' non può stare qui`); break;
      case 'op':
        if (s.v === '(') { this.i++; const e = this.espr(); this.vuole(')'); return e; }
        if (s.v === '[') { this.i++; const v = []; while (!this.e(']')) { v.push(this.espr()); if (!this.prendi(',')) break; } this.vuole(']'); return this.n('lista', s, { v }); }
        if (s.v === '{') { this.i++; const v = []; while (!this.e('}')) { const k = this.ternario(); this.vuole(':', ' tra chiave e valore'); v.push([k, this.espr()]); if (!this.prendi(',')) break; } this.vuole('}'); return this.n('mappa', s, { v }); }
    }
    this.err(`Qui serve un valore, invece c'è ${this.nomeSimbolo()}`);
  }
}

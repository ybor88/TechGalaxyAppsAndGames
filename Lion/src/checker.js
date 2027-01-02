// LION – controllo dei tipi e dei nomi: qui nascono gli errori di compilazione. © Roberto Di Flumeri
import { ErroreLion, simboli } from './lexer.js';
import { MODULI, FUNZIONI, METODI } from './firme.js';
import { analizza } from './parser.js';

const P = k => ({ k }); export const INT = P('int'), DOUBLE = P('double'), BOOL = P('bool'), STRING = P('string'), ANY = P('any'), VOID = P('void'), NULL = P('null'), NESSUNO = P('nessuno');
const PRIM = { int: INT, double: DOUBLE, bool: BOOL, string: STRING, any: ANY, void: VOID };
export const C = (n, ...a) => ({ k: 'c', n, a }); const F = (par, ret) => ({ k: 'f', par, ret }); const V = n => ({ k: 'v', n });
export function scrivi(t) {
  switch (t.k) { case 'c': return t.n + (t.a.length ? `<${t.a.map(scrivi).join(', ')}>` : ''); case 'v': return t.n; case 'f': return `(${t.par.map(scrivi).join(', ')}) -> ${scrivi(t.ret)}`; case 'nessuno': return 'any'; default: return t.k; }
}
// descrizione del tipo usata quando il programma gira (i tipi generici diventano any)
export function desc(t) { switch (t.k) { case 'c': return t.n + (t.a.length ? `<${t.a.map(desc).join(',')}>` : ''); case 'v': case 'nessuno': case 'null': return 'any'; case 'f': return 'fn'; default: return t.k; } }
const uguali = (a, b) => scrivi(a) === scrivi(b);
const num = t => t.k === 'int' || t.k === 'double';
export function sost(t, m) {
  if (!m) return t;
  switch (t.k) { case 'v': return m[t.n] || t; case 'c': return t.a.length ? { k: 'c', n: t.n, a: t.a.map(x => sost(x, m)) } : t; case 'f': return F(t.par.map(x => sost(x, m)), sost(t.ret, m)); default: return t; }
}
const contiene = t => (t.k === 'v' && t.n.endsWith('°')) || (t.k === 'c' && t.a.some(contiene)) || (t.k === 'f' && (t.par.some(contiene) || contiene(t.ret)));
const senzaVar = (t, nomi) => sost(t, Object.fromEntries(nomi.map(n => [n, ANY])));

// firme native → funzioni { nome, gen, par:[{nome,tipo,def}], ret, nat }
function leggiFirme(testo, prefisso) {
  const o = new Map();
  for (const f of testo.split(';').map(s => s.trim()).filter(Boolean)) {
    const p = analizza(f.replace(/\n/g, ' ') + ' { }', 'libreria').dich[0]; o.set(p.nome, { nome: p.nome, gen: p.gen, par: p.par, ret: p.ret, nat: prefisso + p.nome });
  }
  return o;
}
let NATIVE = null;
function native_() {
  if (NATIVE) return NATIVE;
  NATIVE = { mod: {}, met: {}, fun: leggiFirme(FUNZIONI, '') };
  for (const k in MODULI) NATIVE.mod[k] = { ...MODULI[k], nome: k, f: leggiFirme(MODULI[k].f, k + '.') };
  for (const k in METODI) NATIVE.met[k] = leggiFirme(METODI[k], k + '.');
  return NATIVE;
}
const simile = (n, l) => {
  let mi = null, mv = 3;
  for (const x of l) { const a = n.toLowerCase(), b = x.toLowerCase(); if (Math.abs(a.length - b.length) > 2) continue; const d = Array.from({ length: a.length + 1 }, (_, i) => [i]); for (let j = 1; j <= b.length; j++) d[0][j] = j; for (let i = 1; i <= a.length; i++) for (let j = 1; j <= b.length; j++) d[i][j] = Math.min(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + (a[i - 1] !== b[j - 1])); const v = d[a.length][b.length]; if (v < mv && v < Math.max(2, n.length / 2 + 0.5)) { mv = v; mi = x; } }
  return mi ? ` Forse volevi '${mi}'?` : '';
};
export const LIBRERIE = { 'lion.ui': 'ui.lion', 'lion.service': 'service.lion', 'lion.db': 'db.lion' };

export class Controllo {
  // alberi: [{file, importa, dich, lib}]
  constructor(alberi, libDiNome = () => null) { this.libDiNome = libDiNome;
    this.al = alberi; this.errori = []; this.N = native_(); this.classi = new Map(); this.funz = new Map(); this.glob = new Map(); this.enumi = new Map(); this.fn = null; this.sc = null; this.qui = null;
    this.libDi = new Map(); this.corrente = null;
  }
  err(m, n) { throw new ErroreLion(m, n.file, n.riga, n.col, n.lung || 1); }
  tenta(f) { try { return f(); } catch (e) { if (!(e instanceof ErroreLion)) throw e; if (this.errori.length < 60) this.errori.push(e); return null; } }

  esegui() {
    for (const a of this.al) { this.corrente = a; for (const d of a.dich) this.tenta(() => this.registra(d, a)); }
    for (const a of this.al) { this.corrente = a; for (const d of a.dich) if (d.n === 'classe') this.tenta(() => this.testa(d)); }
    for (const a of this.al) { this.corrente = a; for (const d of a.dich) this.tenta(() => this.firma(d)); }
    for (const k of this.classi.values()) { this.corrente = k.albero; this.tenta(() => this.eredita(k)); }
    for (const a of this.al) { this.corrente = a; for (const d of a.dich) this.tenta(() => this.corpoDich(d)); }
    return this.errori;
  }
  registra(d, a) {
    d.albero = a; d.lib = a.lib || null;
    if (this.N.mod[d.nome] || ['List', 'Map', 'Class', 'int', 'double', 'string', 'bool', 'any'].includes(d.nome)) this.err(`'${d.nome}' è un nome della libreria LION: scegline un altro`, d);
    const gia = this.classi.get(d.nome) || this.funz.get(d.nome) || this.glob.get(d.nome) || this.enumi.get(d.nome) || (this.N.fun.has(d.nome) ? {} : null);
    if (gia) this.err(`'${d.nome}' esiste già${gia.lib ? ` nella libreria ${gia.lib}` : gia.file && !gia.albero?.lib ? ` (${gia.file}, riga ${gia.riga})` : ' nella libreria LION'}`, d);
    (d.n === 'classe' ? this.classi : d.n === 'funzione' ? this.funz : d.n === 'enum' ? this.enumi : this.glob).set(d.nome, d);
  }
  visibile(d, n) { if (d.lib && d.lib !== 'core' && !this.corrente.lib && !this.corrente.libs.has(d.lib)) this.err(`Per usare '${d.nome}' aggiungi in cima al file: import ${d.lib};`, n); return d; }

  // ---------- tipi ----------
  tipo(t, gen = this.genAttivi || []) {
    if (t.n === 'TF') return F(t.par.map(x => this.tipo(x, gen)), this.tipo(t.ret, gen));
    const { nome, arg } = t; const q = k => { if (arg.length !== k) this.err(k ? `'${nome}' vuole ${k === 1 ? 'un tipo' : k + ' tipi'} tra < >, per esempio ${nome === 'Map' ? 'Map<string, int>' : nome + '<int>'}` : `'${nome}' non accetta tipi tra < >`, t); };
    if (PRIM[nome]) { q(0); return PRIM[nome]; }
    if (gen.includes(nome)) { q(0); return V(nome); }
    if (nome === 'List' || nome === 'Class') { q(1); return C(nome, this.tipo(arg[0], gen)); }
    if (nome === 'Map') { q(2); const k = this.tipo(arg[0], gen); if (!['string', 'int', 'v', 'any'].includes(k.k) && !(k.k === 'c' && this.enumi.has(k.n))) this.err('Le chiavi di una Map possono essere string, int o un enum', t); return C('Map', k, this.tipo(arg[1], gen)); }
    const k = this.classi.get(nome); if (k) { this.visibile(k, t); q(k.gen.length); return C(nome, ...arg.map(a => this.tipo(a, gen))); }
    if (this.enumi.has(nome)) { q(0); return C(nome); }
    const lb = this.libDiNome(nome); if (lb) this.err(`Per usare '${nome}' aggiungi in cima al file: import ${lb};`, t);
    const pari = { String: 'string', Int: 'int', Integer: 'int', integer: 'int', boolean: 'bool', Boolean: 'bool', float: 'double', long: 'int', char: 'string', Object: 'any', number: 'double', ArrayList: 'List', HashMap: 'Map', str: 'string' }[nome];
    this.err(`Il tipo '${nome}' non esiste.` + (pari ? ` In LION si scrive '${pari}'.` : simile(nome, [...Object.keys(PRIM), 'List', 'Map', ...this.classi.keys(), ...this.enumi.keys()])), t);
  }
  // da una classe (con argomenti) a un suo antenato; null se non lo è
  antenato(t, nome) {
    if (t.n === nome) return t; const k = this.classi.get(t.n); if (!k || !k.tBase) return null; const m = {}; k.gen.forEach((g, i) => { m[g] = t.a[i] || ANY; });
    for (const b of k.tBase) { const r = this.antenato(sost(b, m), nome); if (r) return r; } return null;
  }
  va(da, a) {
    if (a.k === 'any' || da.k === 'any' || da.k === 'nessuno') return da.k !== 'void';
    if (da.k === 'null') return !['int', 'double', 'bool', 'void'].includes(a.k);
    if (da.k === 'int' && a.k === 'double') return true;
    if (da.k !== a.k) return false;
    if (a.k === 'v') return da.n === a.n;
    if (a.k === 'c') { const x = this.antenato(da, a.n); return !!x && x.a.every((y, i) => this.va(y, a.a[i])); }
    if (a.k === 'f') return da.par.length <= a.par.length && da.par.every((p, i) => this.va(a.par[i], p)) && (a.ret.k === 'void' || this.va(da.ret, a.ret));
    return true;
  }
  // l'espressione e deve poter finire in un posto di tipo a
  metti(e, a, dove) {
    const da = this.ex(e, a);
    if (da.k === 'void') this.err('Questa chiamata non restituisce nessun valore', e);
    if (!this.va(da, a)) {
      let aiuto = ''; if (da.k === 'double' && a.k === 'int') aiuto = ' Usa .toInt() oppure Math.round(...).'; else if (da.k === 'string' && a.k === 'int') aiuto = ' Usa .toInt().'; else if (da.k === 'string' && a.k === 'double') aiuto = ' Usa .toDouble().'; else if (a.k === 'string' && num(da)) aiuto = ' Usa "${...}" per trasformarlo in testo.'; else if (da.k === 'null') aiuto = ` Il tipo ${scrivi(a)} non può essere null.`;
      this.err(`${dove}: serve ${scrivi(a)}, ma qui c'è ${scrivi(da)}.${aiuto}`, this.punto(e));
    }
    if (da.k === 'any' && a.k !== 'any' && a.k !== 'v') e.cast = desc(a);
    return da;
  }
  punto(e) { while (e.n === 'chiama' && e.f.n !== 'nome') e = e.f; return e; }
  comune(a, b) {
    if (a.k === 'nessuno') return b; if (b.k === 'nessuno') return a; if (uguali(a, b)) return a; if (num(a) && num(b)) return DOUBLE;
    if (a.k === 'null' && this.va(a, b)) return b; if (b.k === 'null' && this.va(b, a)) return a; if (a.k === 'any' || b.k === 'any') return ANY;
    if (this.va(a, b)) return b; if (this.va(b, a)) return a;
    if (a.k === 'c' && b.k === 'c') { let k = this.classi.get(a.n); const m = []; const giro = t => { for (const x of this.classi.get(t.n)?.tBase || []) { m.push(x); giro(x); } }; if (k) giro(a); for (const t of m) if (!t.a.length && this.va(b, t)) return t; }
    return null;
  }

  // ---------- dichiarazioni ----------
  testa(k) {
    k.tBase = []; k.tipoSe = C(k.nome, ...k.gen.map(V));
    if (k.genere === 'service' && (k.base || k.gen.length)) this.err('Un service non può estendere una classe né avere tipi generici', k);
    if (k.genere === 'service' && !this.corrente.lib && !this.corrente.libs.has('lion.service')) this.err('Per scrivere un service aggiungi in cima al file: import lion.service;', k);
    if (k.base) { const t = this.tipo(k.base, k.gen); const b = t.k === 'c' && this.classi.get(t.n); if (!b) this.err(`Non si può estendere ${scrivi(t)}`, k.base); if (b.genere === 'interface') this.err(`'${t.n}' è un'interfaccia: usa implements invece di extends`, k.base); if (b.genere === 'service' || b.record) this.err(`Non si può estendere ${b.record ? 'un record' : 'un service'}`, k.base); k.tBase.push(t); k.padre = b; }
    for (const i of k.interfacce) { const t = this.tipo(i, k.gen); const b = t.k === 'c' && this.classi.get(t.n); if (!b || b.genere !== 'interface') this.err(`'${scrivi(t)}' non è un'interfaccia`, i); k.tBase.push(t); }
    for (let p = k.padre, c = 0; p; p = p.base ? this.classi.get(p.base.nome) : null) if (p === k || ++c > 200) { k.padre = null; k.tBase = []; this.err(`La classe '${k.nome}' estende se stessa`, k); }
  }
  firmaFn(f, gen) {
    const g = [...gen, ...f.gen]; for (const x of f.gen) if (gen.includes(x)) this.err(`Il tipo '${x}' è già usato dalla classe`, f);
    const nomi = new Set(); for (const p of f.par) { if (nomi.has(p.nome)) this.err(`Il parametro '${p.nome}' è ripetuto`, p); nomi.add(p.nome); p.t = this.tipo(p.tipo, g); if (p.t.k === 'void') this.err('Un parametro non può essere void', p); }
    f.tRet = this.tipo(f.ret, g); f.genTutti = g;
  }
  firma(d) {
    if (d.n === 'funzione') { this.firmaFn(d, []); if (d.nome === 'main' && !d.albero.lib && (d.par.length || d.tRet.k !== 'void')) this.err('main si scrive void main() { ... }', d); }
    else if (d.n === 'globale') { if (d.tipo) d.t = this.tipo(d.tipo, []); }
    else if (d.n === 'classe') {
      d.membri = new Map();
      const agg = m => { if (d.membri.has(m.nome)) this.err(`'${m.nome}' è già presente in '${d.nome}'` + (m.n === 'funzione' ? ': in LION due metodi non possono avere lo stesso nome' : ''), m); m.di = d; d.membri.set(m.nome, m); };
      for (const f of d.campi) this.tenta(() => { f.t = this.tipo(f.tipo, f.statico ? [] : d.gen); if (f.t.k === 'void') this.err('Un campo non può essere void', f); if (d.genere === 'service' && f.statico) this.err('In un service i campi sono già unici: static non serve', f); agg(f); });
      for (const f of d.metodi) this.tenta(() => {
        this.firmaFn(f, f.statico ? [] : d.gen); agg(f); if (f.astratto && d.genere === 'class' && !d.astratta) this.err(`'${d.nome}' ha un metodo abstract: scrivi abstract class ${d.nome}`, f);
        for (const a of f.note) this.notaMetodo(a, f, d);
      });
      if (d.cost) this.tenta(() => { this.firmaFn(d.cost, d.gen); d.cost.di = d; });
      for (const a of d.note) this.notaClasse(a, d);
    }
  }
  notaMetodo(a, f, d) {
    const V = { Get: 'GET', Post: 'POST', Put: 'PUT', Delete: 'DELETE' };
    if (V[a.nome]) {
      if (d.genere !== 'service') this.err(`@${a.nome} si usa solo sui metodi di un service`, a);
      if (f.rotta) this.err('Un metodo può avere una sola rotta', a); if (f.priv) this.err('Un metodo private non può essere esposto', a); if (f.gen.length) this.err('Un metodo esposto non può avere tipi generici', a);
      let p = a.arg.length ? a.arg[0] : '/' + f.nome; if (typeof p !== 'string' || !/^\/[\w\-./:]*$/.test(p)) this.err('Il percorso deve iniziare con / e può contenere lettere, numeri e :parametri, per esempio "/todo/:id"', a);
      for (const s of p.split('/')) if (s[0] === ':') { const q = f.par.find(x => x.nome === s.slice(1)); if (!q) this.err(`Il percorso contiene ${s} ma il metodo non ha un parametro '${s.slice(1)}'`, a); if (!['string', 'int', 'double', 'bool'].includes(q.t.k) && !this.enumi.has(q.t.n)) this.err(`Il parametro '${q.nome}' nel percorso deve essere un testo o un numero`, a); }
      const uno = `${V[a.nome]} ${p.replace(/:[^/]+/g, ':')}`; d.rotte ??= new Map(); if (d.rotte.has(uno)) this.err(`La rotta ${a.nome} ${p} è già usata da '${d.rotte.get(uno)}'`, a); d.rotte.set(uno, f.nome);
      if (V[a.nome] === 'GET') for (const q of f.par) if (!p.includes(':' + q.nome) && !['string', 'int', 'double', 'bool'].includes(q.t.k) && !this.enumi.has(q.t.n)) this.err(`In un @Get il parametro '${q.nome}' deve essere un testo o un numero: per oggetti e liste usa @Post`, q);
      f.rotta = { v: V[a.nome], p };
    } else if (a.nome === 'On') { if (d.genere !== 'service') this.err('@On si usa solo nei service', a); if (typeof a.arg[0] !== 'string') this.err('Scrivi l\'argomento dell\'evento, per esempio @On("ordine.creato")', a); if (f.par.length !== 1) this.err('Un metodo @On riceve un solo parametro: i dati dell\'evento', f); f.evento = a.arg[0]; }
    else this.err(`L'annotazione @${a.nome} non esiste: sui metodi ci sono @Get, @Post, @Put, @Delete e @On`, a);
  }
  notaClasse(a, d) {
    if (a.nome === 'Page') { if (!this.discende(d, 'View')) this.err('@Page va messo su una classe che estende View', a); if (typeof a.arg[0] !== 'string' || a.arg[0][0] !== '/') this.err('Scrivi il percorso della pagina, per esempio @Page("/")', a); if (d.cost?.par.length) this.err('Una pagina deve avere un costruttore senza parametri', a); for (const k of this.classi.values()) if (k.pagina === a.arg[0] && k !== d) this.err(`La pagina "${a.arg[0]}" esiste già: '${k.nome}'`, a); d.pagina = a.arg[0]; d.titolo = typeof a.arg[1] === 'string' ? a.arg[1] : d.nome; }
    else if (a.nome === 'Port') { if (d.genere !== 'service') this.err('@Port va messo su un service', a); if (!(a.arg[0] > 0 && a.arg[0] < 65536)) this.err('La porta deve essere un numero tra 1 e 65535', a); d.porta = a.arg[0]; }
    else this.err(`L'annotazione @${a.nome} non esiste: sulle classi ci sono @Page e @Port`, a);
  }
  discende(k, nome) { for (let c = 0; k && c < 200; k = k.padre, c++) if (k.nome === nome) return true; return false; }
  // cerca un membro risalendo le classi; ritorna { m, sost }
  membro(t, nome) {
    const k = this.classi.get(t.n); if (!k || !k.membri) return null; const s = {}; k.gen.forEach((g, i) => { s[g] = t.a[i] || ANY; });
    const m = k.membri.get(nome); if (m) return { m, s };
    for (const b of k.tBase || []) { const r = this.membro(sost(b, s), nome); if (r) return r; } return null;
  }
  eredita(k) {
    if (!k.membri) return;
    for (const m of k.membri.values()) for (const b of k.tBase || []) {
      const r = this.membro(b, m.nome); if (!r) continue;
      if (r.m.n !== m.n) this.err(`'${m.nome}' è già ${r.m.n === 'campo' ? 'un campo' : 'un metodo'} di '${r.m.di.nome}'`, m);
      if (m.n === 'campo') this.err(`Il campo '${m.nome}' esiste già in '${r.m.di.nome}'`, m);
      if (r.m.finale) this.err(`'${m.nome}' è final in '${r.m.di.nome}' e non si può ridefinire`, m);
      const a = F(m.par.map(p => p.t), m.tRet), c = sost(F(r.m.par.map(p => p.t), r.m.tRet), r.s);
      if (m.par.length !== r.m.par.length || !a.par.every((p, i) => this.va(c.par[i], p)) || (c.ret.k === 'void') !== (a.ret.k === 'void') || !(c.ret.k === 'void' || this.va(a.ret, c.ret))) this.err(`'${m.nome}' deve avere la stessa forma che ha in '${r.m.di.nome}': ${scrivi(c)}`, m);
      m.ridefinisce = true;
    }
    for (const m of k.metodi) if (m.sovra && !m.ridefinisce) this.err(`'${m.nome}' è segnato override, ma non esiste nella classe base`, m);
    if (k.genere !== 'interface' && !k.astratta) {
      const giro = t => { const q = this.classi.get(t.n); for (const m of q?.metodi || []) if (!m.corpo && m !== this.membro(k.tipoSe, m.nome)?.m) { /* realizzato */ } else if (!m.corpo) this.err(`'${k.nome}' deve realizzare il metodo ${scrivi(m.tRet)} ${m.nome}(${m.par.map(p => `${scrivi(p.t)} ${p.nome}`).join(', ')}) di '${q.nome}'`, k); q?.tBase?.forEach(giro); };
      k.tBase.forEach(giro);
    }
  }
  corpoDich(d) {
    if (d.n === 'funzione') return this.corpoFn(d, null);
    if (d.n === 'globale') return this.glb(d);
    if (d.n !== 'classe' || !d.membri) return;
    for (const f of d.campi) if (f.val) this.tenta(() => this.inFn(f, d, f.statico, () => this.metti(f.val, f.t, `Il campo '${f.nome}'`)));
    const padre = d.padre;
    if (d.cost) { this.corpoFn(d.cost, d); const s = d.cost.corpo.st[0]; const ha = s?.n === 'espr' && s.e.n === 'chiama' && s.e.f.n === 'super'; if (!ha && padre && this.costDi(padre)?.par.some(p => !p.def)) this.tenta(() => this.err(`Il costruttore di '${d.nome}' deve iniziare con super(...), perché '${padre.nome}' vuole dei parametri`, d.cost)); }
    else if (padre && this.costDi(padre)?.par.some(p => !p.def)) d.costEredita = true;
    for (const f of d.metodi) if (f.corpo) this.corpoFn(f, d);
  }
  costDi(k) { for (let c = 0; k && c < 200; k = k.padre, c++) if (k.cost) return k.cost; return null; }
  glb(d) { if (d.fatto) return; if (d.inCorso) this.err(`'${d.nome}' dipende da se stessa`, d); d.inCorso = true; const q = this.corrente; this.corrente = d.albero; try { if (d.val) this.inFn(d, null, true, () => { if (d.t) this.metti(d.val, d.t, `La variabile '${d.nome}'`); else d.t = this.infer(d.val, d); }); else if (!d.t) this.err(`Scrivi il tipo di '${d.nome}' oppure dagli un valore`, d); } finally { d.t ??= ANY; d.fatto = true; d.inCorso = false; this.corrente = q; } }
  infer(val, n) { const t = this.ex(val, null); if (t.k === 'void') this.err('Questa chiamata non restituisce nessun valore', this.punto(val)); if (t.k === 'null') this.err(`Con null non si capisce il tipo di '${n.nome}': scrivilo, per esempio string ${n.nome} = null;`, n); return sostNessuno(t); }
  inFn(f, classe, statico, corpo) {
    const q = [this.fn, this.sc, this.classe, this.genAttivi]; f.ctx = { su: null, classe, statico, ret: VOID };
    this.fn = f.ctx; this.classe = classe; this.genAttivi = f.genTutti || (classe && !statico ? classe.gen : []); this.sc = new Map(); this.sc.su = null;
    try { return corpo(); } finally { [this.fn, this.sc, this.classe, this.genAttivi] = q; }
  }
  corpoFn(f, d) {
    for (const p of f.par) if (p.def) this.tenta(() => this.inFn({ }, null, true, () => this.metti(p.def, p.t, `Il valore predefinito di '${p.nome}'`)));
    this.inFn(f, d, f.statico || !d, () => {
      this.fn.ret = f.tRet; this.fn.cost = !!f.cost; for (const p of f.par) p.v = this.dich(p, p.t, false);
      this.blocco(f.corpo);
      if (f.tRet.k !== 'void' && !finisce(f.corpo) && !this.errori.some(e => e.file === f.file && e.riga >= f.riga && e.riga <= f.fineRiga)) this.tenta(() => this.err(`'${f.nome}' deve restituire ${scrivi(f.tRet)}, ma può finire senza return`, f));
    });
  }

  // ---------- istruzioni ----------
  dentro(f) { const q = this.sc; this.sc = new Map(); this.sc.su = q; try { return f(); } finally { this.sc = q; } }
  cerca(nome) { for (let s = this.sc; s; s = s.su) if (s.has(nome)) return s.get(nome); return null; }
  dich(n, t, costante) {
    for (let s = this.sc; s; s = s.su) if (s.has(n.nome) && s.get(n.nome).fn === this.fn) this.err(`La variabile '${n.nome}' esiste già qui (riga ${s.get(n.nome).riga})`, n);
    const v = { nome: n.nome, t, costante, fn: this.fn, riga: n.riga }; this.sc.set(n.nome, v); return v;
  }
  blocco(b) { if (b.n !== 'blocco') return this.dentro(() => this.tenta(() => this.st(b))); this.dentro(() => { for (const s of b.st) this.tenta(() => this.st(s)); }); }
  cond(e, dove) { this.metti(e, BOOL, dove); }
  // if (x is Cane) → dentro il blocco x è un Cane
  restringi(c, f) {
    const l = []; const giro = e => { if (e.n === 'bin' && e.op === '&&') { giro(e.a); giro(e.b); } else if (e.n === 'is' && e.e.n === 'nome' && e.e.v && e.tt) l.push([e.e.nome, e.e.v, e.tt]); }; giro(c);
    this.dentro(() => { for (const [n, v, t] of l) this.sc.set(n, { ...v, t, vera: v.vera || v, fn: null }); f(); });
  }
  st(s) {
    switch (s.n) {
      case 'blocco': return this.blocco(s);
      case 'piu': for (const x of s.st) this.st(x); return;
      case 'locale': {
        let t = s.tipo ? this.tipo(s.tipo) : null; if (t?.k === 'void') this.err('Una variabile non può essere void', s);
        // una lambda può richiamare se stessa se il tipo è scritto
        if (t && s.val?.n === 'lambda') { s.v = this.dich(s, t, s.costante); this.metti(s.val, t, `La variabile '${s.nome}'`); return; }
        try { if (s.val) { if (t) this.metti(s.val, t, `La variabile '${s.nome}'`); else t = this.infer(s.val, s); } else if (!t) this.err(`Dai un valore a '${s.nome}', per esempio var ${s.nome} = 0;`, s); else if (s.costante) this.err(`La costante '${s.nome}' deve avere un valore`, s); }
        catch (e) { this.tenta(() => this.dich(s, t || ANY, false)); throw e; }
        s.v = this.dich(s, t, s.costante); return;
      }
      case 'espr': this.ex(s.e, null, true); if (s.inutile) this.err('Questa espressione da sola non fa nulla: assegna il risultato a una variabile o chiama una funzione', s.e); return;
      case 'if': this.cond(s.c, 'La condizione di if'); this.restringi(s.c, () => this.blocco(s.a)); if (s.b) this.blocco(s.b); return;
      case 'while': this.cond(s.c, 'La condizione di while'); this.ciclo(() => this.restringi(s.c, () => this.blocco(s.a))); return;
      case 'do': this.ciclo(() => this.blocco(s.a)); this.cond(s.c, 'La condizione di while'); return;
      case 'for': this.dentro(() => { if (s.ini) this.st(s.ini); if (s.c) this.cond(s.c, 'La condizione di for'); for (const a of s.agg) this.ex(a, null, true); this.ciclo(() => this.blocco(s.a)); }); return;
      case 'foreach': {
        const t = this.ex(s.e, null); let el;
        if (t.k === 'c' && t.n === 'List') el = t.a[0]; else if (t.k === 'c' && t.n === 'Map') el = t.a[0]; else if (t.k === 'string') el = STRING; else if (t.k === 'any') el = ANY; else this.err(`Con for si scorrono List, Map e string, non ${scrivi(t)}`, this.punto(s.e));
        el = sostNessuno(el);
        this.dentro(() => { let d = el; if (s.v.tipo) { d = this.tipo(s.v.tipo); if (!this.va(el, d)) this.err(`Gli elementi sono ${scrivi(el)}, non ${scrivi(d)}`, s.v); if (el.k === 'any' && d.k !== 'any') s.cast = desc(d); } s.v.v = this.dich(s.v, d, s.v.costante); this.ciclo(() => this.blocco(s.a)); }); return;
      }
      case 'break': case 'continue': if (!this.fn.cicli) this.err(`'${s.n}' si usa solo dentro un ciclo`, s); return;
      case 'return': {
        const f = this.fn;
        if (f.lambda && !f.ret) { const t = s.e ? this.ex(s.e, null) : VOID; f.trovati.push([t, s]); return; }
        if (!s.e) { if (f.ret.k !== 'void') this.err(`Qui return deve restituire ${scrivi(f.ret)}`, s); return; }
        if (f.ret.k === 'void') { if (f.lambda) { this.ex(s.e, null); return; } this.err('Questa funzione è void: usa return; senza valore', s); }
        this.metti(s.e, f.ret, 'Il valore restituito'); return;
      }
      case 'throw': { const t = this.ex(s.e, null); if (t.k !== 'any' && !(t.k === 'c' && this.antenato(t, 'Exception'))) this.err('Con throw si lancia un\'eccezione, per esempio throw new Exception("messaggio");', s); return; }
      case 'spawn': s.l = { n: 'lambda', par: [], corpo: s.b || { n: 'blocco', st: [{ n: 'espr', e: s.e, riga: s.riga, col: s.col, file: s.file }] }, e: null, riga: s.riga, col: s.col, file: s.file }; this.ex(s.l, F([], VOID)); return;
      case 'try': {
        this.blocco(s.a);
        for (const c of s.catt) this.tenta(() => { const t = this.tipo(c.tipo); if (!(t.k === 'c' && this.antenato(t, 'Exception'))) this.err(`catch vuole un tipo di eccezione, non ${scrivi(t)}`, c.tipo); c.t = desc(t); this.dentro(() => { c.v.v = this.dich(c.v, t, false); this.blocco(c.a); }); });
        if (s.fin) this.blocco(s.fin); return;
      }
      case 'sswitch': this.casi(s, a => this.blocco(a)); if (s.def) this.blocco(s.def); return;
    }
    this.err(`Istruzione non prevista: ${s.n}`, s);
  }
  ciclo(f) { this.fn.cicli = (this.fn.cicli || 0) + 1; try { f(); } finally { this.fn.cicli--; } }
  casi(s, f) {
    const t = this.ex(s.e, null); const visti = new Set(); const en = t.k === 'c' && this.enumi.get(t.n); if (!['int', 'double', 'string', 'bool', 'any'].includes(t.k) && !en) this.err(`switch lavora su numeri, testi ed enum, non su ${scrivi(t)}`, this.punto(s.e));
    for (const c of s.casi) this.tenta(() => {
      for (const v of c.vals) {
        if (en && v.n === 'nome' && en.voci.includes(v.nome)) { v.enumVoce = [en.nome, v.nome]; v.ty = t; } else { const q = this.ex(v, t); if (!this.va(q, t) || (q.k === 'double' && t.k === 'int')) this.err(`Il caso è ${scrivi(q)}, ma switch lavora su ${scrivi(t)}`, this.punto(v)); }
        const ch = v.enumVoce ? v.enumVoce[1] : v.n === 'membro' ? v.nome : ['int', 'double', 'str', 'bool'].includes(v.n) ? JSON.stringify(v.v) : null; if (ch !== null) { if (visti.has(ch)) this.err(`Il caso ${ch} è ripetuto`, v); visti.add(ch); }
      }
      f(c.a);
    });
    s.completo = !!s.def || (en && en.voci.every(v => visti.has(v)));
  }

  // ---------- espressioni ----------
  ex(e, att, istr) { const t = this.ex_(e, att, istr); e.ty = t; return t; }
  ex_(e, att, istr) {
    switch (e.n) {
      case 'int': if (att?.k === 'double') return DOUBLE; return INT;
      case 'double': return DOUBLE; case 'str': return STRING; case 'bool': return BOOL; case 'null': return NULL;
      case 'tpl': for (const p of e.parti) if (typeof p !== 'string' && this.ex(p, null).k === 'void') this.err('Questa chiamata non restituisce nessun valore', this.punto(p)); return STRING;
      case 'this': if (!this.classe || this.fn.statico) this.err('\'this\' si usa solo dentro i metodi non static di una classe', e); return this.classe.tipoSe;
      case 'nome': return this.nome(e, att);
      case 'membro': return this.leggi(e, att);
      case 'indice': {
        const t = this.ex(e.o, null);
        if (t.k === 'c' && t.n === 'List') { this.metti(e.i, INT, 'L\'indice'); return sostNessuno(t.a[0]); } if (t.k === 'c' && t.n === 'Map') { this.metti(e.i, t.a[0], 'La chiave'); return sostNessuno(t.a[1]); }
        if (t.k === 'string') { this.metti(e.i, INT, 'L\'indice'); return STRING; } if (t.k === 'any') { this.ex(e.i, null); return ANY; } this.err(`[ ] si usa su List, Map e string, non su ${scrivi(t)}`, e);
      }
      case 'lista': {
        const el = att?.k === 'c' && att.n === 'List' && !haV(att) ? att.a[0] : null;
        if (el) { e.v.forEach(x => this.metti(x, el, 'Un elemento della lista')); return att; }
        let t = NESSUNO; for (const x of e.v) { const q = this.ex(x, null); if (q.k === 'void') this.err('Questa chiamata non restituisce nessun valore', this.punto(x)); t = this.comune(t, q) || ANY; } return C('List', t);
      }
      case 'mappa': {
        const q = att?.k === 'c' && att.n === 'Map' && !haV(att) ? att : null;
        if (q) { for (const [k, v] of e.v) { this.metti(k, q.a[0], 'La chiave'); this.metti(v, q.a[1], 'Il valore'); } return q; }
        let k = NESSUNO, v = NESSUNO; for (const [a, b] of e.v) { const ta = this.ex(a, null); if (!['string', 'int', 'any'].includes(ta.k) && !this.enumi.has(ta.n)) this.err('Le chiavi di una Map possono essere string, int o un enum', this.punto(a)); k = this.comune(k, ta) || ANY; const tb = this.ex(b, null); if (tb.k === 'void') this.err('Questa chiamata non restituisce nessun valore', this.punto(b)); v = this.comune(v, tb) || ANY; }
        return C('Map', k.k === 'nessuno' ? STRING : k, v);
      }
      case 'bin': return this.bin(e);
      case 'un': { const t = this.ex(e.e, null); if (e.op === '!') { if (t.k !== 'bool' && t.k !== 'any') this.err(`! vuole un bool, non ${scrivi(t)}`, e); if (t.k === 'any') e.e.cast = 'bool'; return BOOL; } if (e.op === '~') { if (t.k !== 'int') this.err('~ si usa solo sugli int', e); return INT; } if (!num(t) && t.k !== 'any') this.err(`Il segno - vuole un numero, non ${scrivi(t)}`, e); if (t.k === 'any') { e.e.cast = 'double'; return DOUBLE; } return t; }
      case 'incr': { const t = this.ex(e.e, null); if (!num(t)) this.err(`${e.op} vuole un numero, non ${scrivi(t)}`, e); this.scrivibile(e.e); return t; }
      case 'cond': { this.cond(e.c, 'La condizione'); let a, b; if (att && att.k !== 'any' && !haV(att)) { this.restringi(e.c, () => this.metti(e.a, att, 'Il valore')); this.metti(e.b, att, 'Il valore'); return att; } this.restringi(e.c, () => { a = this.ex(e.a, att); }); b = this.ex(e.b, att); if (a.k === 'void' && b.k === 'void' && istr) return VOID; const t = this.comune(a, b); if (!t || t.k === 'void') this.err(`I due valori di ? : hanno tipi diversi: ${scrivi(a)} e ${scrivi(b)}`, e); return t; }
      case 'is': { const t = this.ex(e.e, null); e.tt = this.tipo(e.tipo); if (!this.va(t, e.tt) && !this.va(e.tt, t)) this.err(`Un valore ${scrivi(t)} non può mai essere ${scrivi(e.tt)}`, e); e.d = desc(e.tt); return BOOL; }
      case 'as': { const t = this.ex(e.e, null); const a = this.tipo(e.tipo); if (num(t) && num(a)) { e.conv = a.k; return a; } if (!this.va(t, a) && !this.va(a, t)) this.err(`Un valore ${scrivi(t)} non si può trasformare in ${scrivi(a)}` + (t.k === 'string' && a.k === 'int' ? '. Usa .toInt().' : ''), e); e.d = desc(a); return a; }
      case 'assegna': {
        const t = this.ex(e.a, null); this.scrivibile(e.a);
        const v = e.a.v; const di = v?.vera ? v.vera.t : t;
        if (e.op === '=') { this.metti(e.b, di, e.a.nome ? `'${e.a.nome}'` : 'L\'elemento'); return di; }
        if (e.op === '??=') { this.metti(e.b, t, 'Il valore'); return t; }
        const b = { n: 'bin', op: e.op.slice(0, -1), a: { ...e.a, n: 'gia', ty: t }, b: e.b, riga: e.riga, col: e.col, lung: e.lung, file: e.file }; const r = this.ex(b, null); e.bin = b;
        if (!this.va(r, t) || (r.k === 'double' && t.k === 'int')) this.err(`Il risultato è ${scrivi(r)}, ma '${e.a.nome || 'l\'elemento'}' è ${scrivi(t)}` + (r.k === 'double' ? '. Usa .toInt() oppure Math.round(...).' : ''), e); if (r.k === 'any' && t.k !== 'any') b.cast = desc(t); return t;
      }
      case 'gia': return e.ty;
      case 'lambda': return this.lambda(e, att);
      case 'new': return this.nuovo(e, att);
      case 'chiama': return this.chiama(e, att);
      case 'nullsafe': { const t = this.ex(e.o, null); if (['int', 'double', 'bool', 'void'].includes(t.k)) this.err(`?. non serve su ${scrivi(t)}, che non è mai null`, e); let m = e.e.n === 'chiama' ? e.e.f : e.e; m.o.ty = t; const r = this.ex(e.e, null); if (['int', 'double', 'bool'].includes(r.k)) return ANY; return r; }
      case 'segnaposto': return e.ty;
      case 'switch': {
        let t = NESSUNO; const at = att && !haV(att) ? att : null; const ram = a => { if (at) { this.metti(a, at, 'Il valore del caso'); return; } const q = this.ex(a, att); const r = this.comune(t, q); if (!r) this.err(`I casi hanno tipi diversi: ${scrivi(t)} e ${scrivi(q)}`, this.punto(a)); t = r; };
        this.casi(e, ram); if (e.def) ram(e.def); if (!e.completo) this.err('Questo switch deve dare sempre un valore: aggiungi default -> ...', e); return at || t;
      }
    }
    this.err(`Espressione non prevista: ${e.n}`, e);
  }
  scrivibile(a) {
    if (a.n === 'nome' || a.n === 'membro') {
      if (a.v?.costante || a.g?.costante) this.err(`'${a.nome}' è una costante e non si può cambiare`, a);
      if (a.campo?.finale && !(this.fn.cost && this.classe === a.campo.di && (a.n === 'nome' || a.o.n === 'this'))) this.err(`'${a.nome}' è ${a.campo.di.record ? `un campo del record '${a.campo.di.nome}'` : 'final'} e non si può cambiare`, a);
      if (!a.v && !a.g && !a.campo && !(a.n === 'membro' && a.o.ty?.k === 'any')) this.err(`A '${a.nome}' non si può assegnare un valore`, a);
      if (a.v) { const v = a.v.vera || a.v; v.cambia = true; }
    } else if (a.n === 'indice' && a.o.ty.k === 'string') this.err('I caratteri di una string non si possono cambiare: crea una nuova string', a);
  }
  nome(e, att) {
    const n = e.nome; const v = this.cerca(n);
    if (v) { const w = v.vera || v; if (w.fn !== this.fn) { w.catturata = true; } e.v = v; return v.t; }
    if (this.classe) {
      const r = this.membro(this.classe.tipoSe, n);
      if (r) { if (r.m.n === 'campo') { if (!r.m.statico && this.fn.statico) this.err(`'${n}' è un campo dell'oggetto: qui siamo in un metodo static`, e); e.campo = r.m; return sost(r.m.t, r.s); }
        if (!r.m.statico && this.fn.statico) this.err(`'${n}' è un metodo dell'oggetto: qui siamo in un metodo static`, e); e.met = r.m; if (r.m.gen.length) this.err(`Chiama '${n}' con le parentesi`, e); return sost(F(r.m.par.map(p => p.t), r.m.tRet), r.s); }
    }
    const g = this.glob.get(n); if (g) { this.visibile(g, e); this.glb(g); e.g = g; return g.t; }
    const f = this.funz.get(n); if (f) { this.visibile(f, e); e.fun = f; if (!f.tRet) return ANY; return F(f.par.map(p => p.t), senzaVar(f.tRet, f.gen)); }
    const k = this.classi.get(n) || this.enumi.get(n); if (k) { this.visibile(k, e); if (att?.k === 'c' && att.n === 'Class') { e.classeV = n; return C('Class', C(n, ...(k.gen || []).map(() => ANY))); } this.err(k.n === 'enum' ? `'${n}' è un enum: scrivi ${n}.${k.voci[0]}` : `'${n}' è una classe: per creare un oggetto scrivi new ${n}(...)`, e); }
    if (this.N.fun.has(n)) this.err(`'${n}' è una funzione: chiamala con le parentesi`, e);
    if (this.N.mod[n]) this.err(`'${n}' è un modulo della libreria: scrivi ${n}.qualcosa(...)`, e);
    const lb = this.libDiNome(n); if (lb) this.err(`Per usare '${n}' aggiungi in cima al file: import ${lb};`, e);
    this.err(`'${n}' non esiste.` + simile(n, this.nomiVisibili()), e);
  }
  nomiVisibili() { const l = []; for (let s = this.sc; s; s = s.su) l.push(...s.keys()); if (this.classe) { const g = k => { if (k?.membri) { l.push(...k.membri.keys()); g(k.padre); } }; g(this.classe); } const vis = d => !d.lib || d.lib === 'core' || this.corrente.lib || this.corrente.libs.has(d.lib); for (const m of [this.glob, this.funz, this.classi, this.enumi]) for (const d of m.values()) if (vis(d) && !/^(List|Map|string)_|^__/.test(d.nome)) l.push(d.nome); l.push(...this.N.fun.keys()); for (const k in this.N.mod) { const q = this.N.mod[k]; if (!q.lib || this.corrente.libs?.has(q.lib)) l.push(k); } return l; }
  modulo(o) { if (o.n !== 'nome' || this.cerca(o.nome) || (this.classe && this.membro(this.classe.tipoSe, o.nome))) return null; const n = o.nome; if (this.glob.has(n)) return null; const m = this.N.mod[n]; if (m) { if (m.lib && !this.corrente.lib && !this.corrente.libs.has(m.lib)) this.err(`Per usare '${n}' aggiungi in cima al file: import ${m.lib};`, o); return { mod: m }; } const k = this.classi.get(n); if (k) { this.visibile(k, o); return { classe: k }; } const en = this.enumi.get(n); return en ? { en } : null; }
  leggi(e) {
    const q = this.modulo(e.o), n = e.nome;
    if (n === '__qui') { this.qui = q ? { q } : { t: this.ex(e.o, null) }; return ANY; }
    if (q) {
      if (q.mod) { const c = q.mod.c?.[n]; if (c) { e.cost = c[1]; return PRIM[c[0]]; } this.err(q.mod.f.has(n) ? `'${q.mod.nome}.${n}' è una funzione: chiamala con le parentesi` : `'${q.mod.nome}' non contiene '${n}'.` + simile(n, q.mod.f.keys()), e); }
      if (q.en) { if (!q.en.voci.includes(n)) this.err(`L'enum '${q.en.nome}' non ha la voce '${n}'.` + simile(n, q.en.voci), e); e.enumVoce = [q.en.nome, n]; return C(q.en.nome); }
      const m = q.classe.membri?.get(n); if (!m) this.err(`'${q.classe.nome}' non ha '${n}'.` + simile(n, q.classe.membri?.keys() || []), e);
      if (!m.statico) this.err(`'${n}' non è static: serve un oggetto di tipo ${q.classe.nome}`, e); this.accesso(m, e); if (m.n !== 'campo') { e.statFn = m; return F(m.par.map(p => p.t), m.tRet); } e.campo = m; return m.t;
    }
    const t = this.ex(e.o, null);
    if (t.k === 'any') return ANY;
    if (t.k === 'c' && this.classi.has(t.n)) {
      const r = this.membro(t, n); if (!r) this.err(`'${t.n}' non ha '${n}'.` + simile(n, this.membriDi(t)), e); this.accesso(r.m, e); if (r.m.statico) this.err(`'${n}' è static: scrivi ${r.m.di.nome}.${n}`, e);
      if (r.m.n === 'campo') { e.campo = r.m; return sost(r.m.t, r.s); } e.met = r.m; return sost(F(r.m.par.map(p => p.t), r.m.tRet), r.s);
    }
    if (t.k === 'null') this.err('null non ha campi né metodi', e);
    const ms = this.metodiNativi(t); this.err(ms?.has(n) || this.funz.has(`${t.n || t.k}_${n}`) ? `'${n}' è un metodo: chiamalo con le parentesi, ${n}()` : n === 'length' && t.n === 'List' ? 'Per contare gli elementi di una List usa .size()' : `${scrivi(t)} non ha '${n}'.` + simile(n, this.membriDi(t)), e);
  }
  membriDi(t) { const l = ['toString']; if (t.k === 'c' && this.classi.has(t.n)) { const g = k => { if (k?.membri) { l.push(...k.membri.keys()); for (const b of k.tBase || []) g(this.classi.get(b.n)); } }; g(this.classi.get(t.n)); } const m = this.metodiNativi(t); if (m) l.push(...m.keys()); const pre = (t.n || t.k) + '_'; for (const f of this.funz.keys()) if (f.startsWith(pre)) l.push(f.slice(pre.length)); return l; }
  metodiNativi(t) { return t.k === 'c' ? (this.enumi.has(t.n) ? this.N.met.enum : this.N.met[t.n]) : this.N.met[t.k]; }
  accesso(m, e) { if (m.priv && this.classe !== m.di) this.err(`'${e.nome}' è private in '${m.di.nome}'`, e); if (m.prot && !(this.classe && this.discende(this.classe, m.di.nome))) this.err(`'${e.nome}' è protected in '${m.di.nome}'`, e); }

  bin(e) {
    const { op } = e; const a = this.ex(e.a, null), b = this.ex(e.b, op === '??' ? a : null);
    for (const [t, x] of [[a, e.a], [b, e.b]]) if (t.k === 'void') this.err('Questa chiamata non restituisce nessun valore', this.punto(x));
    const no = () => this.err(`L'operatore ${op} non funziona tra ${scrivi(a)} e ${scrivi(b)}`, e), q = a.k === 'any' || b.k === 'any';
    switch (op) {
      case '+': if (a.k === 'string' || b.k === 'string') return STRING; if (num(a) && num(b)) return a.k === 'int' && b.k === 'int' ? INT : DOUBLE; if (a.k === 'c' && a.n === 'List' && b.n === 'List') { const t = this.comune(a, b); if (t) { e.liste = true; return t; } } if (q) return ANY; return no();
      case '-': case '*': case '%': case '/': if (num(a) && num(b)) return a.k === 'int' && b.k === 'int' ? INT : DOUBLE; if (q && (num(a) || a.k === 'any') && (num(b) || b.k === 'any')) { if (a.k === 'any') e.a.cast = 'double'; if (b.k === 'any') e.b.cast = 'double'; return DOUBLE; } return no();
      case '<<': case '>>': case '&': case '|': case '^': if (a.k === 'int' && b.k === 'int') return INT; if (a.k === 'bool' && b.k === 'bool') this.err(`Per i bool usa ${op === '&' ? '&&' : '||'}`, e); return no();
      case '<': case '>': case '<=': case '>=': if ((num(a) || a.k === 'any') && (num(b) || b.k === 'any')) return BOOL; if ((a.k === 'string' || q) && (b.k === 'string' || q)) return BOOL; return no();
      case '==': case '!=': if (!this.va(a, b) && !this.va(b, a)) { if (a.k === 'null' || b.k === 'null') this.err(`${scrivi(a.k === 'null' ? b : a)} non è mai null`, e); no(); } return BOOL;
      case '&&': case '||': { const r = (x, t) => { if (t.k !== 'bool' && t.k !== 'any') this.err(`${op} vuole dei bool, non ${scrivi(t)}`, this.punto(x)); if (t.k === 'any') x.cast = 'bool'; }; r(e.a, a); if (op === '&&') this.restringi(e.a, () => this.ex(e.b, null)); r(e.b, b); return BOOL; }
      case '??': { if (['int', 'double', 'bool'].includes(a.k)) this.err(`${scrivi(a)} non è mai null: ?? non serve`, e); if (a.k === 'any') return b.k === 'null' ? ANY : (e.a.cast = desc(b) === 'any' ? undefined : null, ANY); const t = this.comune(a, b); if (!t) no(); return t; }
    }
    return no();
  }
  lambda(e, att) {
    const f = att?.k === 'f' ? att : null; if (att && !f && att.k !== 'any' && att.k !== 'v') this.err(`Qui serve ${scrivi(att)}, non una funzione`, e);
    if (f && e.par.length > f.par.length) this.err(`Questa funzione riceve ${f.par.length} ${f.par.length === 1 ? 'valore' : 'valori'}, non ${e.par.length}`, e);
    const q = [this.fn, this.sc]; const ctx = { su: this.fn, lambda: true, classe: this.fn.classe, statico: this.fn.statico, trovati: [], ret: f && !haV(f.ret) ? f.ret : null }; e.ctx = ctx;
    const sc = new Map(); sc.su = this.sc; this.fn = ctx; this.sc = sc;
    try {
      const par = e.par.map((p, i) => { let t = p.tipo ? this.tipo(p.tipo) : f ? f.par[i] : null; if (!t || contiene(t)) t = p.tipo ? t : t ? senzaProvv(t) : ANY; t = sostNessuno(t); if (f && p.tipo && !haV(f.par[i]) && !this.va(f.par[i], t)) this.err(`Il parametro '${p.nome}' riceve ${scrivi(f.par[i])}, non ${scrivi(t)}`, p); p.v = this.dich(p, t, false); return t; });
      let ret;
      if (e.e) { if (ctx.ret && ctx.ret.k !== 'void') { this.metti(e.e, ctx.ret, 'Il valore della funzione'); ret = ctx.ret; } else { ret = this.ex(e.e, null, true); if (ctx.ret?.k === 'void') ret = VOID; else if (ret.k === 'null') ret = ANY; } }
      else {
        this.blocco(e.corpo);
        if (ctx.ret) { ret = ctx.ret; if (ret.k !== 'void' && !finisce(e.corpo)) this.err(`Questa funzione deve restituire ${scrivi(ret)}, ma può finire senza return`, e); }
        else { ret = null; for (const [t, s] of ctx.trovati) { const r = ret ? this.comune(ret, t) : t; if (!r) this.err(`I return hanno tipi diversi: ${scrivi(ret)} e ${scrivi(t)}`, s); ret = r; } ret ??= VOID; if (ret.k === 'null') ret = ANY; if (ret.k !== 'void' && !finisce(e.corpo)) this.err('Questa funzione può finire senza return', e); }
      }
      return F(par, sostNessuno(ret));
    } finally { [this.fn, this.sc] = q; }
  }
  nuovo(e, att) {
    const k0 = this.classi.get(e.tipo.nome);
    if (k0?.gen.length && !e.tipo.arg.length) {
      this.visibile(k0, e); const c = this.costDi(k0); const m = {}; if (att?.k === 'c' && att.n === k0.nome && !haV(att)) k0.gen.forEach((g, i) => { m[g] = att.a[i]; });
      this.argomenti(e, { nome: k0.nome, gen: k0.gen, par: c?.par || [], tRet: VOID }, {}, m); this.creabile(k0, e); e.classe = k0; e.costr = c; return C(k0.nome, ...k0.gen.map(g => sostNessuno(m[g] || ANY)));
    }
    const t = this.tipo(e.tipo); if (t.k !== 'c' || t.n === 'Class' || this.enumi.has(t.n)) this.err(`Non si può creare ${scrivi(t)} con new`, e);
    if (t.n === 'List' || t.n === 'Map') { if (e.arg.length) this.err(`new ${t.n}<...>() non vuole valori: usa ${t.n === 'List' ? '[1, 2, 3]' : '{"a": 1}'}`, e); return t; }
    const k = this.classi.get(t.n); this.creabile(k, e); const c = this.costDi(k); const s = {}; let a = c && c.di !== k ? this.antenato(t, c.di.nome) : t; (c?.di || k).gen.forEach((g, i) => { s[g] = a.a[i]; });
    this.argomenti(e, { nome: k.nome, gen: [], par: c?.par || [], tRet: VOID }, s); e.classe = k; e.costr = c; return t;
  }
  creabile(k, e) { if (k.genere === 'interface') this.err(`'${k.nome}' è un'interfaccia: crea una classe che la realizza`, e); if (k.genere === 'service') this.err(`'${k.nome}' è un service: esiste già, usalo con ${k.nome}.metodo(...)`, e); if (k.astratta) this.err(`'${k.nome}' è abstract: crea una classe che la estende`, e); }
  // controlla gli argomenti contro la firma f, ricavando i tipi generici; ritorna il tipo di ritorno
  argomenti(e, f, s = {}, m = {}) {
    const min = f.par.filter(p => !p.def).length, arg = e.arg;
    if (arg.length < min || arg.length > f.par.length) this.err(`'${f.nome}' vuole ${min === f.par.length ? min : `da ${min} a ${f.par.length}`} ${f.par.length === 1 ? 'valore' : 'valori'}${f.par.length ? ` (${f.par.map(p => `${scrivi(sost(this.tp(p, f), s))} ${p.nome}`).join(', ')})` : ''}, ma ne riceve ${arg.length}`, e);
    // i tipi generici della funzione chiamata prendono un nome provvisorio (T°), per non confonderli con quelli di chi chiama
    const gen = f.gen.map(g => g + '°'), ren = Object.fromEntries(f.gen.map(g => [g, V(g + '°')])), m0 = m; m = {}; for (const g of f.gen) if (m0[g]) m[g + '°'] = m0[g];
    const tp = f.par.map(p => sost(sost(this.tp(p, f), ren), s)); const ordine = arg.map((_, i) => i).sort((a, b) => (arg[a].n === 'lambda') - (arg[b].n === 'lambda') || a - b);
    for (const i of ordine) {
      const t = sost(tp[i], m); const resta = gen.length && usa(t, gen);
      if (!resta) { this.metti(arg[i], t, `'${f.par[i].nome}' di ${f.nome}`); continue; }
      const q = this.ex(arg[i], t); if (q.k === 'void') this.err('Questa chiamata non restituisce nessun valore', this.punto(arg[i])); this.unisci(t, q, m, gen); const t2 = sost(t, m); if (!this.va(q, senzaVar(t2, gen))) this.err(`'${f.par[i].nome}' di ${f.nome}: serve ${scrivi(t2)}, ma qui c'è ${scrivi(q)}`, this.punto(arg[i]));
    }
    for (const g of f.gen) if (m[g + '°']) m0[g] = m[g + '°'];
    e.firma = f; const r = sost(sost(f.tRet || this.tp({ tipo: f.ret }, f), ren), s); return sostNessuno(senzaVar(sost(r, m), gen));
  }
  tp(p, f) { return p.t || (p.t = this.tipo(p.tipo, [...(f.genTutti || f.gen), 'T', 'K', 'V'])); }
  unisci(p, a, m, gen) {
    if (p.k === 'v' && gen.includes(p.n)) { if (a.k === 'nessuno') return; if (!m[p.n]) m[p.n] = a; else m[p.n] = this.comune(m[p.n], a) || ANY; return; }
    if (p.k === 'c' && a.k === 'c') { const x = this.antenato(a, p.n); if (x) p.a.forEach((q, i) => this.unisci(q, x.a[i], m, gen)); } else if (p.k === 'f' && a.k === 'f') { a.par.forEach((q, i) => { if (p.par[i]) this.unisci(p.par[i], q, m, gen); }); this.unisci(p.ret, a.ret, m, gen); }
  }
  chiama(e, att) {
    const f = e.f;
    if (f.n === 'super') { if (!this.fn.cost || !this.classe?.padre) this.err('super(...) si usa solo nel costruttore di una classe che ne estende un\'altra', e); const c = this.costDi(this.classe.padre); const s = {}; if (c) { const a = this.antenato(this.classe.tipoSe, c.di.nome); c.di.gen.forEach((g, i) => { s[g] = a.a[i]; }); } this.argomenti(e, { nome: this.classe.padre.nome, gen: [], par: c?.par || [], tRet: VOID }, s); e.modo = 'superc'; e.costr = c; return VOID; }
    if (f.n === 'superm') { const p = this.classe?.tBase?.find(b => this.membro(b, f.nome)); const r = p && this.membro(p, f.nome); if (!r || !r.m.corpo) this.err(`La classe base non ha un metodo '${f.nome}'`, f); e.modo = 'superm'; e.met = r.m; return this.argomenti(e, r.m, r.s); }
    if (f.n === 'nome' && !this.cerca(f.nome)) {
      const n = f.nome; const r = this.classe && this.membro(this.classe.tipoSe, n);
      if (r && r.m.n === 'funzione') { if (!r.m.statico && this.fn.statico) this.err(`'${n}' è un metodo dell'oggetto: qui siamo in un metodo static`, f); this.accesso(r.m, f); e.modo = r.m.statico ? 'stat' : 'mio'; e.met = r.m; return this.argomenti(e, r.m, r.s); }
      if (!r) {
        const g = this.funz.get(n); if (g) { this.visibile(g, f); e.modo = 'fun'; e.fun = g; if (!g.tRet) return ANY; return this.argomenti(e, g, {}, this.primaAttesa(g, att)); }
        if (this.N.fun.has(n)) { e.modo = 'nat'; const q = this.N.fun.get(n); e.nat = q.nat; return this.argomenti(e, q); }
        if (n === 'int' || n === 'string' || n === 'double') this.err(n === 'int' ? 'Per convertire usa .toInt()' : n === 'double' ? 'Per convertire usa .toDouble()' : 'Per trasformare in testo usa "${valore}"', f);
        if (this.classi.has(n) && this.classi.get(n).genere === 'class') this.err(`Per creare un oggetto scrivi new ${n}(...)`, f);
        if (n === 'println') this.err('In LION si scrive print(...)', f);
      }
    }
    if (f.n === 'membro') {
      const q = this.modulo(f.o), n = f.nome;
      if (n === '__qui') { this.leggi(f); e.arg.forEach(a => this.ex(a, null)); e.modo = 'din'; return ANY; }
      if (q?.mod) { const s = q.mod.f.get(n); if (!s) this.err(`'${q.mod.nome}' non contiene '${n}'.` + simile(n, q.mod.f.keys()), f); e.modo = 'nat'; e.nat = s.nat; e.mod = q.mod; return this.argomenti(e, s); }
      if (q?.en) { if (n !== 'values' || e.arg.length) this.err(`L'enum '${q.en.nome}' ha solo le voci e values()`, f); e.modo = 'enumv'; e.en = q.en; return C('List', C(q.en.nome)); }
      if (q?.classe) {
        const m = q.classe.membri?.get(n); if (!m) this.err(`'${q.classe.nome}' non ha '${n}'.` + simile(n, q.classe.membri?.keys() || []), f);
        if (q.classe.genere === 'service') { if (m.n !== 'funzione') this.err(`I campi di un service si leggono solo dall'interno: aggiungi un metodo @Get`, f); if (!m.rotta && this.classe !== q.classe) this.err(`'${n}' non è esposto: aggiungi @Get("/${n}") o @Post("/${n}") sopra il metodo`, f); e.modo = this.classe === q.classe ? 'mio' : 'svc'; e.svc = q.classe; e.met = m; return this.argomenti(e, m); }
        if (m.n === 'funzione') { if (!m.statico) this.err(`'${n}' non è static: serve un oggetto di tipo ${q.classe.nome}`, f); this.accesso(m, f); e.modo = 'stat'; e.met = m; return this.argomenti(e, m); }
      } else {
        const t = this.ex(f.o, null);
        if (t.k === 'void') this.err('Questa chiamata non restituisce nessun valore', this.punto(f.o)); if (t.k === 'null') this.err('null non ha metodi', f);
        if (n === 'toString' && !(t.k === 'c' && this.classi.has(t.n) && this.membro(t, n))) { if (e.arg.length) this.err('toString() non vuole valori', f); e.modo = 'tostr'; return STRING; }
        if (t.k === 'any') { e.arg.forEach(a => { if (this.ex(a, null).k === 'void') this.err('Questa chiamata non restituisce nessun valore', a); }); e.modo = 'din'; return ANY; }
        if (t.k === 'c' && this.classi.has(t.n)) { const r = this.membro(t, n); if (!r) this.err(`'${t.n}' non ha il metodo '${n}'.` + simile(n, this.membriDi(t)), f); if (r.m.n === 'funzione') { this.accesso(r.m, f); if (r.m.statico) this.err(`'${n}' è static: scrivi ${r.m.di.nome}.${n}(...)`, f); e.modo = 'met'; e.met = r.m; return this.argomenti(e, r.m, r.s); } }
        else if (t.k !== 'f' && t.k !== 'v') {
          const base = t.n || t.k; const s = {}; if (t.k === 'c') { if (base === 'List') s.T = t.a[0]; if (base === 'Map') { s.K = t.a[0]; s.V = t.a[1]; } }
          const nm = this.metodiNativi(t)?.get(n); if (nm) { if (nm.nome === 'sorted' && !['int', 'double', 'string', 'any', 'nessuno'].includes(s.T.k)) this.err(`Per ordinare ${scrivi(t)} usa .sortBy(x -> x.campo) oppure .sort((a, b) -> ...)`, f); e.modo = 'natm'; e.nat = nm.nat === 'Map.get' && ['int', 'double', 'bool'].includes(s.V.k) ? 'Map.take' : nm.nat; if (s.T?.k === 'nessuno') s.T = ANY; return this.argomenti(e, nm, s); }
          const g = this.funz.get(`${base}_${n}`); if (g) { e.modo = 'ext'; e.fun = g; const m = {}; this.unisci(g.par[0].t, t, m, g.gen); return this.argomenti(e, { ...g, nome: n, par: g.par.slice(1) }, {}, m); }
          this.err(n === 'length' && base === 'List' ? 'Per contare gli elementi di una List usa .size()' : n === 'size' && base === 'string' ? 'Per la lunghezza di una string usa .length()' : `${scrivi(t)} non ha il metodo '${n}'.` + simile(n, this.membriDi(t)), f);
        } else if (t.k === 'v') this.err(`Del tipo generico ${t.n} non si conoscono i metodi: usa toString() o "is"`, f);
      }
    }
    const t = this.ex(f, null); if (t.k === 'any') { e.arg.forEach(a => this.ex(a, null)); e.modo = 'val'; return ANY; }
    if (t.k !== 'f') this.err(`${f.nome ? `'${f.nome}'` : scrivi(t)} non è una funzione`, f);
    e.modo = 'val'; return this.argomenti(e, { nome: f.nome || 'la funzione', gen: [], par: t.par.map((p, i) => ({ nome: 'valore ' + (i + 1), t: p })), tRet: t.ret });
  }
  primaAttesa() { return {}; }
}
const usa = (t, g) => t.k === 'v' ? g.includes(t.n) : t.k === 'c' ? t.a.some(x => usa(x, g)) : t.k === 'f' ? t.par.some(x => usa(x, g)) || usa(t.ret, g) : false;
function senzaProvv(t) { return t.k === 'v' ? (t.n.endsWith('°') ? ANY : t) : t.k === 'c' ? { ...t, a: t.a.map(senzaProvv) } : t.k === 'f' ? F(t.par.map(senzaProvv), senzaProvv(t.ret)) : t; }
function haV(t) { return contiene(t); }
function sostNessuno(t) { return t.k === 'nessuno' ? ANY : t.k === 'c' && t.a.length ? { ...t, a: t.a.map(sostNessuno) } : t; }
export function finisce(s) {
  if (!s) return false;
  switch (s.n) { case 'return': case 'throw': return true; case 'blocco': return s.st.some(finisce); case 'if': return !!s.b && finisce(s.a) && finisce(s.b); case 'while': return s.c.n === 'bool' && s.c.v && !haBreak(s.a); case 'try': return finisce(s.fin) || (finisce(s.a) && s.catt.every(c => finisce(c.a))); case 'sswitch': return !!s.completo && s.casi.every(c => finisce(c.a)) && (!s.def || finisce(s.def)); }
  return false;
}
function haBreak(s) { if (!s) return false; switch (s.n) { case 'break': return true; case 'blocco': return s.st.some(haBreak); case 'if': return haBreak(s.a) || haBreak(s.b); case 'try': return haBreak(s.a) || s.catt.some(c => haBreak(c.a)) || haBreak(s.fin); case 'sswitch': return s.casi.some(c => haBreak(c.a)) || haBreak(s.def); } return false; }

// LION – prove automatiche: node test/prova.js. © Roberto Di Flumeri
import fs from 'node:fs'; import path from 'node:path'; import { fileURLToPath } from 'node:url';
import { compila } from '../src/compilatore.js'; import { codifica, decodifica, OP } from '../src/bytecode.js'; import { Vm } from '../src/vm.js'; import { MODULI, METODI, FUNZIONI } from '../src/firme.js'; import { NATIVI } from '../src/libreria.js'; import { nativiComputer } from '../node/ospite.js'; import { Instrada } from '../src/servizi.js';
const Q = path.dirname(fileURLToPath(import.meta.url)), lib = f => fs.readFileSync(path.join(Q, '../lib', f), 'utf8'); let ok = 0, ko = 0; const prova = (n, c, d = '') => { if (c) ok++; else { ko++; console.log(`✗ ${n}${d ? '\n    ' + d : ''}`); } };
const comp = (s, altri = {}) => compila('main.lion', f => f === 'main.lion' ? s : altri[f] ?? null, lib);
async function gira(s, altri) { const r = comp(s, altri); if (r.errori.length) return 'COMPILAZIONE ' + r.errori.map(e => `${e.riga}: ${e.message}`).join(' | '); const o = []; const vm = new Vm(decodifica(codifica(r.prog)), { stampa: t => o.push(t) }); try { await vm.principale(); } catch (e) { o.push('ERRORE ' + vm.descriviErrore(e)); } return o.join('\n'); }
const M = c => `void main() { ${c} }`;

// numeri delle istruzioni scritti nella macchina virtuale
for (const m of fs.readFileSync(path.join(Q, '../src/vm.js'), 'utf8').matchAll(/(\d+)(?:: )?\/\*(\w+)\*\//g)) prova(`istruzione ${m[2]}`, OP[m[2]] === +m[1]);
// ogni firma ha la sua realizzazione
const pc = nativiComputer({ dir: '.' }); const extra = new Set(['Server', 'Cluster', 'Events', 'Nav', 'Browser']); for (const k in MODULI) if (!extra.has(k)) for (const f of MODULI[k].f.split(';')) { const n = `${k}.${/([\w]+)(<\w+>)?\(/.exec(f)[1]}`; prova('nativa ' + n, NATIVI[n] || pc[n]); } for (const k in METODI) for (const f of METODI[k].split(';').filter(Boolean)) { const n = `${k}.${/(\w+)\(/.exec(f)[1]}`; prova('metodo ' + n, NATIVI[n]); } for (const f of FUNZIONI.split(';')) { const n = /(\w+)(<\w+>)?\(/.exec(f)[1]; prova('funzione ' + n, NATIVI[n]); }

const atteso = path.join(Q, 'casi/base.txt'), base = await gira(fs.readFileSync(path.join(Q, 'casi/base.lion'), 'utf8')); if (process.argv.includes('--scrivi')) fs.writeFileSync(atteso, base); prova('programma base', base === fs.readFileSync(atteso, 'utf8').replace(/\r\n/g, '\n'), base.slice(0, 300));

// programma → uscita
for (const [s, a] of [
  ['int x = 9007199254740991; try { x = x + 1; } catch (ArithmeticError e) { print("ok"); }', 'ok'],
  ['for (int i = 0; i < 3; i++) { try { if (i == 1) continue; print(i); } finally { print("f"); } }', '0\nf\nf\n2\nf'],
  ['while (true) { try { break; } finally { print("esco"); } } print("dopo");', 'esco\ndopo'],
  ['try { try { throw new Exception("a"); } finally { print("1"); } } catch (Exception e) { print(e.message); }', '1\na'],
  ['try { try { throw new Exception("a"); } catch (Exception e) { throw new Exception("b"); } finally { print("1"); } } catch (Exception e) { print(e.message); }', '1\nb'],
  ['int a = 5; a -= 2; a *= 3; a /= 2; a %= 3; print(a); a <<= 3; print(a);', '1\n8'],
  ['var l = [1, 2, 3]; l[1] += 5; l[0]++; print(l); print(l[2]--); print(l);', '[2, 7, 3]\n3\n[2, 7, 2]'],
  ['bool b = true; bool c = !b && 1 < 2 || b; print(c); print(b ? "s" : "n");', 'true\ns'],
  ['double d = 1; d += 0.5; print(d); print(1 / 2.0); print(5 / 2 * 2.0);', '1.5\n0.5\n4'],
  ['string s = "abc"; for (var c in s) Console.write(c + "-"); print(s[1]); print(s.sub(1)); print("à".upper());', 'a-\nb-\nc-\nb\nbc\nÀ'],
  ['any a = 5; try { string s = a; } catch (CastError e) { print("cast"); } int n = a; print(n + 1); print(a is int); print(a is string);', 'cast\n6\ntrue\nfalse'],
  ['Map<string, List<int>> m = {}; m.put("a", [1]); m["a"].add(2); print(m); print(m.get("z") == null); print(m["a"].size());', '{a: [1, 2]}\ntrue\n2'],
  ['Map<string, int> m = {"a": 1}; try { int x = m.get("z"); } catch (KeyError e) { print("manca"); } print(m.getOr("z", 7));', 'manca\n7'],
  ['(int) -> int f = x -> x; f = n -> n < 2 ? 1 : n * f(n - 1); print(f(5)); (int) -> int g = n -> n == 0 ? 0 : g(n - 1) + 1; print(g(50));', '120\n50'],
  ['int i = 0; spawn { sleep(5); i = 9; print("dentro"); } print("fuori"); sleep(30); print(i);', 'fuori\ndentro\n9'],
  ['var l = [3, 1, 2]; print(l.sort((a, b) -> b - a)); print(l.maxBy(x -> x)); print(l.find(x -> x > 5)); print(l.any(x -> x == 1)); print(l.sum(x -> x));', '[3, 2, 1]\n3\nnull\ntrue\n6'],
  ['string t = null; print(t ?? "z"); print(t == null); print("a${null}b"); print("\\u{1F981} \\u00e8 \\$");', 'z\ntrue\nanullb\n🦁 è $'],
  ['print(0.1 + 0.2 == 0.3); print(Math.roundTo(2.345, 1)); print((0 - 1234.5).format(1)); print((0 - 7) % 3); print((0.0 - 0.001).format());', 'false\n2.3\n-1.234,5\n-1\n0,00'],
  ['int x = 2; switch (x) { case 1 -> print("a"); case 2 -> { int y = 3; print(y); } default -> print("d"); } print(switch ("k") { case "k" -> 1; default -> 2; });', '3\n1'],
  ['do { print("una"); } while (false); int k = 3; while (k > 0) k--; print(k);', 'una\n0'],
  ['List<List<int>> g = [[1], [2, 3]]; for (var r in g) for (int c : r) Console.write(c); any z = {"n": {"k": [1, 2]}}; print(z.n.k.size()); z.n.nuovo = 4; print(z.n.nuovo);', '1\n2\n3\n2\n4'],
  ['print(Json.stringify({"a": [1, 2.5, null, true], "b": "x\\"y"})); try { Json.read("{"); } catch (JsonError e) { print("json"); }', '{"a":[1,2.5,null,true],"b":"x\\"y"}\njson'],
  ['throw new Exception("fine");', 'ERRORE Exception: fine\n    in main (main.lion:1)'],
]) { const r = await gira(M(s)); prova(s.slice(0, 70), r === a, `atteso ${JSON.stringify(a)}\n    avuto  ${JSON.stringify(r)}`); }
for (const [s, a] of [
  ['int r(int n) { return r(n + 1); } void main() { try { r(0); } catch (StackError e) { print("pila"); } }', 'pila'],
  ['class A { int x = 1; A su(int n) { x += n; return this; } } class B extends A { int y = x + 1; B() { x = 10; } string toString() { return "B${x},${y}"; } } void main() { var b = new B(); b.su(2).su(3); print(b); print([b]); }', 'B15,2\n[B15,2]'],
  ['class A { private int n; A(int n = 4) { this.n = n; } int get() -> n; } class B extends A { B() { super(7); } int get() { return super.get() * 2; } } void main() { print(new A().get()); print(new B().get()); A a = new B(); print(a.get()); }', '4\n14\n14'],
  ['class C { static int n = 3; static int piu() { return ++n; } } void main() { print(C.piu() + C.n); C.n = 0; print(C.n); }', '8\n0'],
  ['class Nodo<T> { T v; Nodo<T> su; Nodo(T v, Nodo<T> su = null) { this.v = v; this.su = su; } } class Pila<T> { private Nodo<T> cima; void metti(T x) { cima = new Nodo<T>(x, cima); } T togli() { var v = cima.v; cima = cima.su; return v; } bool vuota() -> cima == null; } void main() { var p = new Pila<string>(); p.metti("a"); p.metti("b"); while (!p.vuota()) print(p.togli().upper()); }', 'B\nA'],
  ['import "b.lion"; void main() { print(doppio(4)); print(K); }', '8\n3', { 'b.lion': 'const K = 3; int doppio(int x) -> x * 2;' }],
  ['var a = b + 1; var b = 2; void main() { print(a); }', '1'],
  ['enum E { A, B } class T { E e = E.B; List<E> l = [E.A]; Map<E, int> m = {E.A: 1}; } void main() { var t = Json.parse(Json.stringify(new T()), T); print(t.e == E.B); print(t.l[0].index()); print(t.m[E.A]); }', 'true\n0\n1'],
  ['interface F { int f(); } class A implements F { int f() { return 1; } } int usa(F x) -> x.f(); void main() { F a = new A(); print(usa(a)); if (a is A) print("A"); var g = a.f; print(g()); }', '1\nA\n1'],
]) { const r = await gira(s, arguments_(s)); prova(s.slice(0, 70), r === a, `atteso ${JSON.stringify(a)}\n    avuto  ${JSON.stringify(r)}`); }
function arguments_(s) { return s.includes('b.lion') ? { 'b.lion': 'const K = 3; int doppio(int x) -> x * 2;' } : {}; }

// errori di compilazione: programma → parte del messaggio
for (const [s, a] of [
  [M('int x = "a";'), 'serve int, ma qui c\'è string'], [M('int x = 1.5;'), 'Math.round'], [M('print(y);'), '\'y\' non esiste'], [M('int conta = 1; print(cotna);'), 'Forse volevi \'conta\''], [M('string s = 5;'), 'Usa "${...}"'], [M('var l = [1]; l.ad(2);'), 'Forse volevi \'add\''], [M('print(1)'), 'Manca \';\''], ['int f() { }\n' + M(''), 'può finire senza return'],
  [M('const int A = 1; A = 2;'), 'è una costante'], [M('if (1) { }'), 'serve bool'], [M('break;'), 'solo dentro un ciclo'], [M('1 + 2;'), 'non fa nulla'], [M('int x = 1; int x = 2;'), 'esiste già'], ['class A { private int x; }\n' + M('print(new A().x);'), 'è private'], ['abstract class A { }\n' + M('new A();'), 'è abstract'], ['interface I { void a(); } class B implements I { }\n' + M(''), 'deve realizzare'],
  ['class A extends A { }\n' + M(''), 'estende se stessa'], [M('var x = null;'), 'non si capisce il tipo'], [M('Title("a");'), 'import lion.ui'], [M('String s = "a";'), 'si scrive \'string\''], [M('print(\'a\');'), 'virgolette doppie'], [M('int x = null;'), 'non può essere null'], [M('Math.sqrt();'), 'vuole 1 valore'], ['enum E { A, B }\n' + M('var s = switch (E.A) { case A -> 1; };'), 'aggiungi default'],
  ['import lion.service; service S { void x() {} }\n' + M('S.x();'), 'non è esposto'], ['import lion.ui; @Page("/") class P extends View { Element render() { Files.read("a"); return Text(""); } }\n' + M(''), 'solo sul server'], ['import lion.service; service S { @Get("/:id") int x() { return 1; } }\n' + M(''), 'non ha un parametro'], ['print("a");', 'dentro una funzione'], [M('var f = (x) -> x + 1; f("a", 2);'), 'vuole 1 valore'], ['class A { int f() { return 1; } } class B extends A { string f() { return ""; } }\n' + M(''), 'stessa forma'], [M('List<int> l = ["a"];'), 'serve int'], [M('string s = "a'), 'non chiusa'], [M('int a = 1; a.b();'), 'non ha il metodo'],
]) { const r = comp(s); const t = r.errori.map(e => e.message).join(' | '); prova('errore: ' + s.slice(0, 60), t.includes(a) && r.errori.every(e => e.riga > 0 && e.col > 0), `atteso «${a}», avuto «${t}»`); }

// il codice dei service non arriva al browser
{ const r = comp('import lion.ui; import lion.service; service S { private string chiave = "SEGRETO-1"; @Get("/") string a() { return chiave + "SEGRETO-2"; } } @Page("/") class P extends View { string t = ""; void start() { t = S.a(); } Element render() { return Text(t + "VISIBILE"); } } void main() { Server.start(1); print("SEGRETO-3"); }'); const t = Buffer.from(codifica(r.web)).toString('latin1'); prova('segreti fuori dal browser', !t.includes('SEGRETO') && t.includes('VISIBILE') && !t.includes('chiave')); }
// rotte
{ const r = comp('import lion.service; class D { int n; private string p = "x"; } service S { @Get("/a/:id") int a(int id, int k = 5) { return id + k; } @Get("/a/fisso") string b() { return "f"; } @Post("/d") D d(D x) { x.n++; return x; } @Post("/e") int e(int q, string t) { return 10 / q; } @Get("/v") void v() {} } ' + M('')); const o = []; const vm = new Vm(r.prog, { stampa: t => o.push(t) }); await vm.inizio(); const i = new Instrada(vm); const c = async (m, u, b) => { const x = new URL(u, 'http://x'); const z = await i.gestisci({ metodo: m, percorso: x.pathname, query: x.searchParams, corpo: b, testate: {} }); return `${z.stato} ${z.corpo}`; };
  for (const [m, u, b, a] of [['GET', '/api/s/a/3', '', '200 8'], ['GET', '/api/s/a/3?k=1', '', '200 4'], ['GET', '/api/s/a/fisso', '', '200 "f"'], ['POST', '/api/s/d', '{"n":1,"p":"hack"}', '200 {"n":2}'], ['POST', '/api/s/e', '{"q":0,"t":""}', '500 {"error":"Errore interno in S.e"}'], ['POST', '/api/s/e', '{"q":1}', '400 {"error":"Il parametro \'t\' manca"}'], ['POST', '/api/s/e', '{', '400 {"error":"Il corpo della richiesta non è un JSON valido"}'], ['GET', '/api/s/v', '', '200 {"ok":true}'], ['PUT', '/api/s/v', '', '405 {"error":"Metodo PUT non ammesso qui"}'], ['GET', '/api/s/%zz', '', '400 {"error":"Indirizzo non valido"}']]) { const r2 = await c(m, u, b); prova(`${m} ${u}`, r2 === a, `atteso ${a}\n    avuto  ${r2}`); } }
// i file rovinati danno un errore leggibile, mai un blocco
{ const b = codifica(comp(fs.readFileSync(path.join(Q, 'casi/base.lion'), 'utf8')).prog); let strani = 0; for (let i = 0; i < 300; i++) { const c = b.slice(0, i % 2 ? b.length : 1 + (i * 37) % b.length); if (i % 2) c[4 + (i * 131) % 200] ^= 0xff; try { decodifica(c); } catch (e) { if (!(e instanceof Error) || e instanceof TypeError) strani++; } } prova('file rovinati', strani === 0, `${strani} errori non previsti`); }
// gli esempi compilano
for (const e of JSON.parse(fs.readFileSync(path.join(Q, '../esempi/esempi.json'), 'utf8'))) { const d = path.join(Q, '../esempi', e.id); const r = compila('main.lion', f => { try { return fs.readFileSync(path.join(d, f), 'utf8'); } catch { return null; } }, lib); prova('esempio ' + e.id, !r.errori.length, r.errori[0]?.message); }
// ogni esempio del manuale compila
{ const h = fs.readFileSync(path.join(Q, '../manuale/index.html'), 'utf8'); const pulito = t => t.replace(/<[^>]+>/g, '').replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&amp;/g, '&'); let n = 0; for (const m of h.matchAll(/<pre class="(prog|frag)">([\s\S]*?)<\/pre>/g)) { const t = pulito(m[2]); const r = comp(m[1] === 'prog' ? t : `void main() {\n${t}\n}`); n++; prova(`manuale ${n}`, !r.errori.length, r.errori.map(e => `${e.riga}: ${e.message}`).join('\n    ')); } prova('manuale letto', n > 12); }
console.log(`${ok} prove superate, ${ko} fallite`); process.exit(ko ? 1 : 0);

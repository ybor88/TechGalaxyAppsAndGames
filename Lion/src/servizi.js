// LION – microservizi: rotte HTTP, chiamate tra service ed eventi. Uguale su server, IDE online e browser. © Roberto Di Flumeri
import { Obj, Guasto } from './vm.js';

export const baseDi = c => `/api/${c.n.toLowerCase()}`;
const sempl = t => ['int', 'double', 'bool', 'string'].includes(t);
function daTesto(vm, s, t, nome) {
  if (t === 'string') return s; if (t === 'bool') { if (s === 'true' || s === '1') return true; if (s === 'false' || s === '0' || s === '') return false; }
  else if (t === 'int' || t === 'double') { const n = Number(s); if (s.trim() !== '' && Number.isFinite(n) && (t === 'double' || Number.isSafeInteger(n))) return n; } else return vm.daJson(s, t, nome);
  throw new Guasto('JsonError', `${nome}: serve ${t}, ma c'è '${s.slice(0, 40)}'`);
}
// i parametri che non stanno nel percorso arrivano dalla query (Get, Delete) o dal corpo JSON (Post, Put)
const fuori = r => r.par.filter(q => !r.p.split('/').includes(':' + q.n));
const corpoIntero = (r, f) => f.length === 1 && !sempl(f[0].t);

export class Instrada {
  constructor(vm, solo) {
    this.vm = vm; this.solo = solo || null; this.rotte = [];
    for (const c of vm.cl) if (c?.info?.svc && (!solo || solo.includes(c.n))) for (const r of c.info.rotte) { const parti = (baseDi(c) + (r.p === '/' ? '' : r.p)).split('/').slice(1); this.rotte.push({ c, r, parti, peso: parti.reduce((a, x) => a * 2 + (x[0] === ':' ? 0 : 1), 1) }); }
    this.rotte.sort((a, b) => b.peso - a.peso);
  }
  // richiesta: { metodo, percorso, query: URLSearchParams, corpo: testo, testate } → { stato, corpo: testo JSON }
  async gestisci(q) {
    const { vm } = this; const ko = (stato, m) => ({ stato, corpo: JSON.stringify({ error: m }) }); let parti; try { parti = q.percorso.replace(/\/+$/, '').split('/').slice(1).map(decodeURIComponent); } catch { return ko(400, 'Indirizzo non valido'); }
    const uguali = this.rotte.filter(x => x.parti.length === parti.length && x.parti.every((p, i) => p[0] === ':' || p === parti[i])); const x = uguali.find(y => y.r.v === q.metodo);
    if (!x) return uguali.length ? ko(405, `Metodo ${q.metodo} non ammesso qui`) : ko(404, `Nessun service risponde a ${q.percorso}`);
    const { c, r } = x; const args = [];
    try {
      const f = fuori(r); let j; if (f.length && (r.v === 'POST' || r.v === 'PUT')) { if (q.corpo) { try { j = JSON.parse(q.corpo); } catch { return ko(400, 'Il corpo della richiesta non è un JSON valido'); } } }
      for (const p of r.par) {
        const i = x.parti.indexOf(':' + p.n); const nome = `Il parametro '${p.n}'`; let v;
        if (i >= 0) v = daTesto(vm, parti[i], p.t, nome);
        else if (r.v === 'GET' || r.v === 'DELETE') { const s = q.query?.get(p.n); if (s !== null && s !== undefined) v = daTesto(vm, s, p.t, nome); }
        else if (corpoIntero(r, f)) { if (j !== undefined) v = vm.daJson(j, p.t, nome); } else if (j && typeof j === 'object' && Object.hasOwn(j, p.n)) v = vm.daJson(j[p.n], p.t, nome);
        if (v === undefined) { if (p.d >= 0) v = await vm.avvia(vm.fibra(p.d)); else return ko(400, `${nome} manca`); }
        args.push(v);
      }
    } catch (e) { if (e instanceof Guasto) return ko(400, e.message); throw e; }
    try { const v = await vm.avvia(vm.fibra(c.met[r.n], args, vm.servizio(c), undefined, q)); return { stato: 200, corpo: r.ret === 'void' ? '{"ok":true}' : JSON.stringify(vm.aJson(v)) }; }
    catch (e) {
      if (e instanceof Obj && e.c.n === 'HttpError' && !e.v[e.c.ix.remoto]) { const s = e.v[e.c.ix.status]; return ko(s >= 400 && s < 600 ? s : 500, e.v[e.c.ix.message]); }
      (vm.o.stampaErrore || vm.o.stampa)?.(`[${c.n}.${r.n}] ${vm.descriviErrore(e)}`); return ko(500, `Errore interno in ${c.n}.${r.n}`);
    }
  }
  async evento(argomento, dati) {
    const { vm } = this; for (const c of vm.cl) if (c?.info?.svc) for (const e of c.info.eventi) if (e.a === argomento && this.rotteDi(c)) { try { await vm.avvia(vm.fibra(c.met[e.n], [vm.daJson(dati, e.t, `I dati dell'evento '${argomento}'`)], vm.servizio(c))); } catch (x) { (vm.o.stampaErrore || vm.o.stampa)?.(`[${c.n}.${e.n}] ${vm.descriviErrore(x)}`); } }
  }
  rotteDi(c) { return !this.solo || this.solo.includes(c.n); }
}
// prepara una chiamata remota: { metodo, percorso, corpo }
export function prepara(vm, c, nome, args) {
  const r = c.info.rotte.find(x => x.n === nome); const f = fuori(r); const val = Object.fromEntries(r.par.map((p, i) => [p.n, vm.aJson(args[i] ?? null)]));
  let percorso = baseDi(c) + (r.p === '/' ? '' : r.p.split('/').map(x => x[0] === ':' ? encodeURIComponent(val[x.slice(1)]) : x).join('/')), corpo;
  if (r.v === 'GET' || r.v === 'DELETE') { const q = new URLSearchParams(); for (const p of f) if (val[p.n] !== null) q.set(p.n, val[p.n]); const s = q.toString(); if (s) percorso += '?' + s; } else corpo = JSON.stringify(corpoIntero(r, f) ? val[f[0].n] : Object.fromEntries(f.map(p => [p.n, val[p.n]])));
  return { metodo: r.v, percorso, corpo, ret: r.ret };
}
export function risposta(vm, c, nome, stato, testo, ret) {
  let j; try { j = JSON.parse(testo); } catch { throw new Guasto('NetworkError', `${c.n}.${nome}: risposta non leggibile (${stato})`); }
  if (stato >= 400) throw new Guasto('HttpError', j?.error || `Errore ${stato}`, { status: stato }); return ret === 'void' ? null : vm.daJson(j, ret, `${c.n}.${nome}`);
}
// chiamata via HTTP con un secondo tentativo per le letture
export async function viaHttp(vm, base, c, nome, args, testate = {}) {
  const p = prepara(vm, c, nome, args); let r, t; for (let i = 0; ; i++) { try { r = await fetch(base + p.percorso, { method: p.metodo, body: p.corpo, headers: { ...testate, ...(p.corpo !== undefined ? { 'Content-Type': 'application/json' } : {}) }, signal: AbortSignal.timeout(15000) }); t = await r.text(); if (r.status < 502 || p.metodo !== 'GET' || i >= 2) break; } catch (e) { if (p.metodo !== 'GET' || i >= 2) throw new Guasto('NetworkError', `${c.n} non risponde`); } await new Promise(k => setTimeout(k, 250 * (i + 1))); }
  return risposta(vm, c, nome, r.status, t, p.ret);
}

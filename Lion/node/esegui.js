// LION – esecuzione di un programma compilato, con server web e gruppo di microservizi. © Roberto Di Flumeri
import fs from 'node:fs'; import path from 'node:path'; import http from 'node:http'; import crypto from 'node:crypto'; import { spawn } from 'node:child_process'; import { fileURLToPath } from 'node:url';
import { Vm, Guasto } from '../src/vm.js'; import { Instrada, viaHttp, baseDi } from '../src/servizi.js'; import { codifica } from '../src/bytecode.js'; import { perIlBrowser } from '../src/codegen.js'; import { nativiComputer } from './ospite.js';

const QUI = path.dirname(fileURLToPath(import.meta.url)), SRC = path.join(QUI, '..', 'src'); const MIME = { '.html': 'text/html; charset=utf-8', '.js': 'text/javascript; charset=utf-8', '.css': 'text/css; charset=utf-8', '.json': 'application/json; charset=utf-8', '.png': 'image/png', '.jpg': 'image/jpeg', '.jpeg': 'image/jpeg', '.gif': 'image/gif', '.webp': 'image/webp', '.svg': 'image/svg+xml', '.ico': 'image/x-icon', '.txt': 'text/plain; charset=utf-8', '.pdf': 'application/pdf', '.woff2': 'font/woff2', '.mp3': 'audio/mpeg', '.mp4': 'video/mp4' };
const FILE_WEB = ['vm.js', 'bytecode.js', 'libreria.js', 'servizi.js', 'schermo.js', 'avvio.js', 'lion-ui.css'];
const LIMITE = 2 * 1024 * 1024;
export const mime = f => MIME[path.extname(f).toLowerCase()] || 'application/octet-stream';
const esc = s => s.replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' })[c]);
export function corpo(req, max = LIMITE) { return new Promise((ok, no) => { let n = 0; const p = []; req.on('data', d => { n += d.length; if (n > max) { no(Object.assign(new Error('troppo grande'), { troppo: true })); req.destroy(); } else p.push(d); }); req.on('end', () => ok(Buffer.concat(p).toString('utf8'))); req.on('error', no); }); }
const rispondi = (res, stato, testo, tipo = MIME['.json'], altro = {}) => { res.writeHead(stato, { 'Content-Type': tipo, 'X-Content-Type-Options': 'nosniff', 'Cache-Control': 'no-store', ...altro }); res.end(testo); };
// le richieste che cambiano dati devono venire dalla stessa pagina: un altro sito non può usarle di nascosto
const estranea = req => { const o = req.headers.origin; if (!o) return false; try { return new URL(o).host !== req.headers.host; } catch { return true; } };

export async function esegui(prog, { dir, file, argomenti = [], solo = null, porta = 0 }) {
  const cluster = process.env.LION_CLUSTER ? JSON.parse(process.env.LION_CLUSTER) : null; delete process.env.LION_CLUSTER;
  let indirizzo = '127.0.0.1', statici = null, server = null; const nativi = nativiComputer({ dir, argomenti }); let vm, instrada; const gruppo = { porte: null, figli: [], gw: 0, token: '' };
  const erroreFibra = e => process.stderr.write(vm.descriviErrore(e) + '\n'); let pagina = null, app = null;
  const preparaWeb = () => { if (app) return; const w = perIlBrowser(prog, () => false).prog; app = codifica(w); };
  const html = p => `<!doctype html><html lang="it"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>${esc(p)}</title><link rel="icon" href="/_lion/icona.png"><link rel="stylesheet" href="/_lion/lion-ui.css"><style>html,body{margin:0;height:100%;background:#0d0c0a}#app{min-height:100%}</style></head><body><div id="app"></div><noscript>Per questa pagina serve JavaScript.</noscript><script type="module" src="/_lion/avvio.js"></script></body></html>`;
  const sicurezza = { 'Content-Security-Policy': "default-src 'self'; img-src * data: blob:; style-src 'self' 'unsafe-inline'; connect-src *; frame-ancestors 'self' http://localhost:* http://127.0.0.1:*", 'Referrer-Policy': 'same-origin' };

  const gestore = async (req, res) => {
    let u; try { u = new URL(req.url, 'http://x'); } catch { return rispondi(res, 400, '{"error":"Indirizzo non valido"}'); } const p = u.pathname;
    if (p === '/health') return rispondi(res, 200, JSON.stringify(gruppo.porte ? { status: gruppo.figli.every(f => f.vivo) ? 'ok' : 'degraded', services: Object.fromEntries(gruppo.figli.map(f => [f.nome, { status: f.vivo ? 'ok' : 'down', port: f.porta, restarts: f.riavvii }])) } : { status: 'ok', services: instrada ? [...new Set(instrada.rotte.map(r => r.c.n))] : [] }));
    if (p === '/_lion/events' && req.method === 'POST') {
      const t = cluster?.token || gruppo.token; if (!t || req.headers['x-lion-token'] !== t) return rispondi(res, 403, '{"error":"Vietato"}'); const q = await corpo(req); rispondi(res, 200, '{"ok":true}');
      if (gruppo.porte) { for (const f of gruppo.figli) if (f.vivo) fetch(`http://127.0.0.1:${f.porta}/_lion/events`, { method: 'POST', headers: { 'x-lion-token': gruppo.token }, body: q, signal: AbortSignal.timeout(5000) }).catch(() => process.stderr.write(`[lion] ${f.nome} non ha ricevuto un evento\n`)); } else { const e = JSON.parse(q); await instrada.evento(e.a, e.d); } return;
    }
    if (p.startsWith('/api/')) {
      if (req.method !== 'GET' && estranea(req)) return rispondi(res, 403, '{"error":"Richiesta da un altro sito"}'); const t = await corpo(req); if (t && !/^application\/json/i.test(req.headers['content-type'] || '')) return rispondi(res, 415, '{"error":"Il corpo deve essere application/json"}');
      if (gruppo.porte) return inoltra(req, res, u, t); const r = await instrada.gestisci({ metodo: req.method, percorso: p, query: u.searchParams, corpo: t, testate: req.headers }); return rispondi(res, r.stato, r.corpo);
    }
    if (req.method !== 'GET' && req.method !== 'HEAD') return rispondi(res, 405, '{"error":"Metodo non ammesso"}'); if (cluster) return rispondi(res, 404, '{"error":"Non trovato"}');
    if (p === '/_lion/app.lionc') { preparaWeb(); return rispondi(res, 200, Buffer.from(app), 'application/octet-stream'); } if (p === '/_lion/icona.png' || p === '/favicon.ico') return rispondi(res, 200, fs.readFileSync(path.join(SRC, 'icona.png')), 'image/png');
    if (p.startsWith('/_lion/')) { const f = p.slice(7); return FILE_WEB.includes(f) ? rispondi(res, 200, fs.readFileSync(path.join(SRC, f)), mime(f)) : rispondi(res, 404, 'Non trovato', MIME['.txt']); }
    if (statici) { let f; try { f = path.resolve(statici, '.' + decodeURIComponent(p)); } catch { f = null; } if (f && f.startsWith(statici + path.sep)) { try { if (fs.statSync(f).isFile()) return rispondi(res, 200, fs.readFileSync(f), mime(f)); } catch { /* si prova con le pagine */ } } }
    if (/\.\w{1,6}$/.test(p)) return rispondi(res, 404, 'Non trovato', MIME['.txt']); return rispondi(res, 200, html(prog.nome), MIME['.html'], sicurezza);
  };
  const inoltra = async (req, res, u, t) => {
    const f = gruppo.figli.find(x => u.pathname === x.base || u.pathname.startsWith(x.base + '/')); if (!f) return rispondi(res, 404, `{"error":"Nessun service risponde a questo indirizzo"}`); const h = {}; for (const k of ['authorization', 'cookie', 'content-type', 'accept-language']) if (req.headers[k]) h[k] = req.headers[k]; for (const k in req.headers) if (k.startsWith('x-') && k !== 'x-lion-token') h[k] = req.headers[k];
    try { const r = await fetch(`http://127.0.0.1:${f.porta}${u.pathname}${u.search}`, { method: req.method, headers: h, body: t || undefined, signal: AbortSignal.timeout(15000) }); rispondi(res, r.status, await r.text()); } catch { rispondi(res, 503, JSON.stringify({ error: `Il service ${f.nome} non risponde` })); }
  };
  const ascolta = (porta, dove) => new Promise((ok, no) => {
    const s = http.createServer((q, r) => gestore(q, r).catch(e => { if (!e.troppo) process.stderr.write(`[lion] ${vm.descriviErrore(e)}\n`); if (!r.headersSent) rispondi(r, e.troppo ? 413 : 500, e.troppo ? '{"error":"Richiesta troppo grande"}' : '{"error":"Errore interno"}'); }));
    s.once('error', e => no(new Guasto('NetworkError', e.code === 'EADDRINUSE' ? `La porta ${porta} è già occupata: chiudi l'altro programma o scegli un'altra porta` : e.code === 'EACCES' ? `Non ho il permesso di usare la porta ${porta}` : e.message))); s.listen(porta, dove, () => { server = s; ok(); });
  });
  const annuncia = porta => process.stdout.write(`LION attivo su http://localhost:${porta}\n`);
  Object.assign(nativi, {
    'Server.host': (v, a) => { indirizzo = a; }, 'Server.staticFiles': (v, c) => { statici = path.resolve(dir, c); }, 'Server.start': async (v, p) => { if (server) throw new Guasto('RuntimeError', 'Il server è già attivo'); await ascolta(p, indirizzo); annuncia(p); return null; }, 'Server.stop': () => new Promise(r => { if (!server) return r(null); gruppo.fine = true; gruppo.figli.forEach(f => f.proc?.kill()); server.closeAllConnections(); server.close(() => r(null)); server = null; }),
    'Events.publish': (v, a, d) => { const j = JSON.stringify({ a, d: v.aJson(d) }); const gw = cluster?.gw || gruppo.gw; if (gw) return fetch(`http://127.0.0.1:${gw}/_lion/events`, { method: 'POST', headers: { 'x-lion-token': cluster?.token || gruppo.token }, body: j, signal: AbortSignal.timeout(5000) }).then(() => null, () => { throw new Guasto('NetworkError', 'Gli eventi non sono raggiungibili'); }); const e = JSON.parse(j); setImmediate(() => instrada.evento(e.a, e.d).catch(erroreFibra)); return null; },
    'Cluster.start': async (v, p) => {
      if (server) throw new Guasto('RuntimeError', 'Il server è già attivo'); const svc = prog.cl.filter(c => c?.info?.svc); if (!svc.length) throw new Guasto('RuntimeError', 'Cluster.start: nel programma non c\'è nessun service'); gruppo.token = crypto.randomBytes(24).toString('hex'); gruppo.porte = new Map(); let q = p + 1; const usate = new Set(svc.map(c => c.info.porta).filter(Boolean)); if (usate.has(p)) throw new Guasto('RuntimeError', `La porta ${p} è usata sia dal gateway sia da un service`);
      await ascolta(p, indirizzo); gruppo.gw = p; for (const c of svc) { let n = c.info.porta; if (!n) { while (usate.has(q)) q++; n = q++; } const f = { nome: c.n, base: baseDi(c), porta: n, vivo: false, riavvii: 0, proc: null }; gruppo.figli.push(f); accendi(f, p); }
      const fine = Date.now() + 15000; while (gruppo.figli.some(f => !f.vivo) && Date.now() < fine) { await new Promise(r => setTimeout(r, 100)); await Promise.all(gruppo.figli.map(salute)); } for (const f of gruppo.figli) process.stdout.write(`  ${f.vivo ? '●' : '○'} ${f.nome.padEnd(16)} porta ${f.porta}${f.vivo ? '' : '  non risponde'}\n`); annuncia(p); const t = setInterval(() => gruppo.figli.forEach(salute), 3000); t.unref(); return null;
    },
  });
  const salute = async f => { try { f.vivo = (await fetch(`http://127.0.0.1:${f.porta}/health`, { signal: AbortSignal.timeout(2000) })).ok && f.proc?.exitCode === null; } catch { f.vivo = false; } };
  const accendi = (f, gw) => {
    f.proc = spawn(process.execPath, [...process.execArgv, path.join(QUI, 'lion.js'), 'run', file, '--service', f.nome, '--port', String(f.porta)], { cwd: dir, env: { ...process.env, LION_CLUSTER: JSON.stringify({ gw, token: gruppo.token }) }, stdio: ['ignore', 'pipe', 'pipe'], windowsHide: true }); const s = (a, b) => { let r = ''; a.setEncoding('utf8'); a.on('data', d => { r += d; const l = r.split('\n'); r = l.pop(); for (const x of l) b.write(`[${f.nome}] ${x}\n`); }); a.on('end', () => { if (r) b.write(`[${f.nome}] ${r}\n`); }); }; s(f.proc.stdout, process.stdout); s(f.proc.stderr, process.stderr);
    f.proc.on('exit', c => { f.vivo = false; if (gruppo.fine) return; if (f.riavvii++ > 8) { process.stderr.write(`[lion] ${f.nome} si ferma di continuo: non lo riavvio più\n`); return; } process.stderr.write(`[lion] ${f.nome} si è fermato (codice ${c}): lo riavvio\n`); setTimeout(() => { if (!gruppo.fine) accendi(f, gw); }, 500 * f.riavvii); });
  };
  process.on('exit', () => { gruppo.fine = true; gruppo.figli.forEach(f => f.proc?.kill()); }); for (const s of ['SIGINT', 'SIGTERM']) process.on(s, () => process.exit(0));

  vm = new Vm(prog, { nativi, dove: 'sul server', stampa: (t, senza) => process.stdout.write(senza ? t : t + '\n'), stampaErrore: t => process.stderr.write(t + '\n'), erroreFibra, locale: n => cluster ? solo.includes(n) : !gruppo.porte, remoto: (c, n, a, q) => { const h = {}; if (q.req?.testate?.authorization) h.authorization = q.req.testate.authorization; return viaHttp(vm, `http://127.0.0.1:${cluster?.gw || gruppo.gw}`, c, n, a, h); } });
  instrada = new Instrada(vm, solo);
  if (solo) { const m = solo.find(n => !vm.nomi.get(n)?.info?.svc); if (m) throw new Error(`Il service '${m}' non esiste`); await vm.inizio(); for (const n of solo) vm.servizio(vm.nomi.get(n)); await ascolta(porta, '127.0.0.1'); if (cluster) setInterval(async () => { try { await fetch(`http://127.0.0.1:${cluster.gw}/health`, { signal: AbortSignal.timeout(3000) }); cluster.k = 0; } catch { if (++cluster.k > 2 || cluster.k === undefined) process.exit(0); cluster.k ||= 1; } }, 4000); return; }
  try { await vm.principale(); } catch (e) { process.stderr.write(vm.descriviErrore(e) + '\n'); process.exitCode = 1; if (!server) process.exit(1); }
}

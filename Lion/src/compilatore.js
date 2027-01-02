// LION – il compilatore: sorgenti .lion → programma pronto per la macchina virtuale. © Roberto Di Flumeri
import { analizza } from './parser.js';
import { ErroreLion } from './lexer.js';
import { Controllo, LIBRERIE, scrivi } from './checker.js';
import { Genera, perIlBrowser } from './codegen.js';
import { MODULI } from './firme.js';

// leggi(percorso) → testo o null; lib(nome) → testo della libreria. Ritorna { errori, prog, ctrl }
export function compila(principale, leggi, lib, soloControllo = false) {
  const errori = [], alberi = [], visti = new Map(); const metti = e => { if (e instanceof ErroreLion) errori.push(e); else throw e; };
  const libreria = (nome, file) => { const q = 'lion/' + file; if (visti.has(q)) return; visti.set(q, 1); const a = analizza(lib(file), q); a.lib = nome; a.libs = new Set(); alberi.push(a); };
  const carica = (file, da) => {
    if (visti.has(file)) return; visti.set(file, 1); const src = leggi(file);
    if (src === null || src === undefined) { metti(new ErroreLion(`Non trovo il file "${file}"`, da?.file || file, da?.riga || 1, da?.col || 1, da?.lung || 1)); return; }
    let a; try { a = analizza(src, file); } catch (e) { metti(e); return; }
    a.libs = new Set(); const miei = [];
    for (const i of a.importa) {
      if (i.lib) { if (!LIBRERIE[i.lib]) { metti(new ErroreLion(`La libreria '${i.lib}' non esiste. Ci sono: ${Object.keys(LIBRERIE).join(', ')}`, file, i.riga, i.col, i.lung)); continue; } a.libs.add(i.lib); libreria(i.lib, LIBRERIE[i.lib]); }
      else { const p = unisci(file, i.file2); if (p === null) metti(new ErroreLion('Un import non può uscire dalla cartella del progetto', file, i.riga, i.col, i.lung)); else miei.push([p, i]); }
    }
    alberi.push(a); for (const [p, i] of miei) carica(p, i);
  };
  libreria('core', 'core.lion'); carica(principale, null);
  if (errori.length) return { errori: ordina(errori), prog: null, ctrl: null };
  const ctrl = new Controllo(alberi, n => { if (/^__/.test(n)) return null; for (const l in LIBRERIE) if (new RegExp(`^(?:[\\w<>\\[\\]]+ ${n}(?:<[^>]*>)?\\(|(?:abstract )?class ${n}\\b)`, 'mu').test(lib(LIBRERIE[l]))) return l; return null; }); ctrl.esegui(); errori.push(...ctrl.errori);
  if (errori.length || soloControllo) return { errori: ordina(errori), prog: null, ctrl };
  const prog = new Genera(ctrl, principale.replace(/^.*\//, '').replace(/\.lion$/, '')).esegui();
  const w = perIlBrowser(prog, n => !!MODULI[n.split('.')[0]]?.srv);
  return { errori: ordina(w.errori), prog: w.errori.length ? null : prog, web: w.prog, ctrl };
}
const ordina = l => l.sort((a, b) => a.file === b.file ? a.riga - b.riga || a.col - b.col : 0);
export function unisci(da, p) { const a = da.split('/').slice(0, -1); for (const x of p.replace(/\\/g, '/').split('/')) { if (x === '..') { if (!a.length) return null; a.pop(); } else if (x && x !== '.') a.push(x); } return a.join('/'); }
// errore con la riga di codice e la freccia
export function mostraErrore(e, src) { const r = src?.split('\n')[e.riga - 1]; let t = `${e.file}:${e.riga}:${e.col}: errore: ${e.message}`; if (r !== undefined) { const q = r.replace(/\r$/, ''); t += `\n    ${q}\n    ${q.slice(0, e.col - 1).replace(/[^\t]/g, ' ')}${'^'.repeat(Math.max(1, Math.min(e.lung || 1, q.length - e.col + 2)))}`; } return t; }

// suggerimenti dell'IDE: cosa si può scrivere nella posizione data
export function suggerisci(principale, leggi, lib, file, pos) {
  const src = leggi(file) ?? ''; const prima = src.slice(0, pos), m = /(\.\s*)?([\p{L}_][\p{L}\d_]*)?$/u.exec(prima); const parola = m[2] || ''; const inizio = pos - parola.length;
  const dopo = src.slice(pos).match(/^[\p{L}\d_]*/u)[0].length; const coda = src.slice(pos + dopo); const resto = /^[^\n]*/.exec(coda)[0].trim();
  let nuovo = src.slice(0, inizio) + (m[1] ? '__qui' : '__vuoto') + (resto === '' ? (m[1] ? '()' : ' = 0') + ';' : '') + coda; const l2 = f => f === file ? nuovo : leggi(f);
  // un errore di scrittura in un'altra riga non deve togliere i suggerimenti: si ignora quella riga
  const mia = prima.split('\n').length; let r; for (let g = 0; g < 5; g++) { try { r = compila(principale, l2, lib, true); } catch { return { inizio, parola, voci: [] }; } const k = r.ctrl ? null : r.errori.find(x => x.file === file && x.riga !== mia); if (!k) break; const l = nuovo.split('\n'); if (!(l[k.riga - 1] || '').trim()) break; l[k.riga - 1] = l[k.riga - 1].replace(/[^{}]/g, ''); nuovo = l.join('\n'); }
  const c = r.ctrl; const voci = []; const firma = (f, salta = 0) => `(${f.par.slice(salta).map(p => `${p.t ? scrivi(p.t) : scriviT(p.tipo)} ${p.nome}`).join(', ')})${f.tRet || f.ret ? ' → ' + (f.tRet ? scrivi(f.tRet) : scriviT(f.ret)) : ''}`;
  if (m[1]) {
    const q = c?.qui; if (!q) return { inizio, parola, voci };
    if (q.q) {
      if (q.q.mod) { for (const [n, f] of q.q.mod.f) voci.push({ n, d: firma(f), t: 'f' }); for (const n in q.q.mod.c || {}) voci.push({ n, d: q.q.mod.c[n][0], t: 'v' }); }
      else if (q.q.en) { q.q.en.voci.forEach(n => voci.push({ n, d: q.q.en.nome, t: 'v' })); voci.push({ n: 'values', d: '()', t: 'f' }); }
      else for (const x of q.q.classe.membri?.values() || []) if (x.statico || (q.q.classe.genere === 'service' && x.rotta)) voci.push(x.n === 'campo' ? { n: x.nome, d: scrivi(x.t), t: 'v' } : { n: x.nome, d: firma(x), t: 'f' });
    } else {
      const t = q.t; if (t.k === 'c' && c.classi.has(t.n)) { const g = (k, v) => { if (!k?.membri || v.has(k)) return; v.add(k); for (const x of k.membri.values()) if (!x.statico && !x.nome.startsWith('__') && !voci.some(y => y.n === x.nome)) voci.push(x.n === 'campo' ? { n: x.nome, d: scrivi(x.t) + (x.priv ? ' (private)' : ''), t: 'v' } : { n: x.nome, d: firma(x), t: 'f' }); for (const b of k.tBase || []) g(c.classi.get(b.n), v); }; g(c.classi.get(t.n), new Set()); }
      const nm = c.metodiNativi(t); if (nm) for (const [n, f] of nm) voci.push({ n, d: firma(f), t: 'f' }); const pre = `${t.n || t.k}_`; for (const f of c.funz.values()) if (f.nome.startsWith(pre)) voci.push({ n: f.nome.slice(pre.length), d: firma(f, 1), t: 'f' });
    }
  } else {
    let libs = new Set(); try { for (const x of src.matchAll(/^\s*import\s+([\w.]+)\s*;/gm)) libs.add(x[1]); } catch { /* nessuna */ }
    const vis = d => !d.lib || d.lib === 'core' || libs.has(d.lib);
    if (c) { for (const f of c.funz.values()) if (vis(f) && !/^(List|Map)_|^__/.test(f.nome) && f.nome !== '__vuoto') voci.push({ n: f.nome, d: firma(f), t: 'f' }); for (const k of c.classi.values()) if (vis(k)) voci.push({ n: k.nome, d: k.genere, t: 'c' }); for (const k of c.enumi.values()) voci.push({ n: k.nome, d: 'enum', t: 'c' }); for (const g of c.glob.values()) voci.push({ n: g.nome, d: g.t ? scrivi(g.t) : '', t: 'v' });
      for (const [n, f] of c.N.fun) if (n !== 'int_') voci.push({ n, d: firma(f), t: 'f' }); for (const n in c.N.mod) if (!c.N.mod[n].lib || libs.has(c.N.mod[n].lib)) voci.push({ n, d: 'modulo', t: 'c' }); }
    for (const x of new Set(src.match(/[\p{L}_][\p{L}\d_]{2,}/gu) || [])) if (x !== parola && !voci.some(v => v.n === x)) voci.push({ n: x, d: '', t: 'w' });
    for (const x of ['int', 'double', 'bool', 'string', 'any', 'List', 'Map', 'class', 'service', 'interface', 'enum', 'record', 'extends', 'implements', 'return', 'import', 'void', 'private', 'static', 'override', 'abstract', 'switch', 'while', 'continue', 'break', 'finally', 'catch', 'throw', 'spawn']) if (!voci.some(v => v.n === x && v.t !== 'w')) { const i = voci.findIndex(v => v.n === x); if (i >= 0) voci.splice(i, 1); voci.push({ n: x, d: '', t: 'k' }); }
  }
  const p = parola.toLowerCase(); return { inizio, parola, voci: voci.filter(v => v.n.toLowerCase().startsWith(p) || (p.length > 1 && v.n.toLowerCase().includes(p))).sort((a, b) => (b.n.toLowerCase().startsWith(p) - a.n.toLowerCase().startsWith(p)) || (a.t === 'w') - (b.t === 'w') || a.n.localeCompare(b.n)).slice(0, 60) };
}
const scriviT = t => t.n === 'TF' ? `(${t.par.map(scriviT).join(', ')}) -> ${scriviT(t.ret)}` : t.nome + (t.arg.length ? `<${t.arg.map(scriviT).join(', ')}>` : '');

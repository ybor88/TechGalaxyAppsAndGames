// LION – file dei progetti e compilazione su disco. © Roberto Di Flumeri
import fs from 'node:fs'; import path from 'node:path'; import { fileURLToPath } from 'node:url';
import { compila, mostraErrore } from '../src/compilatore.js'; import { codifica } from '../src/bytecode.js';
export const CASA = path.join(path.dirname(fileURLToPath(import.meta.url)), '..');
export const lib = f => fs.readFileSync(path.join(CASA, 'lib', f), 'utf8').replace(/^\ufeff/, '');
export function compilaFile(file, scrivi = true) {
  const dir = path.dirname(path.resolve(file)), nome = path.basename(file); const leggi = f => { try { return fs.readFileSync(path.join(dir, f), 'utf8'); } catch { return null; } };
  const t0 = performance.now(); const r = compila(nome, leggi, lib); const testo = r.errori.map(e => mostraErrore(e, e.file.startsWith('lion/') ? lib(e.file.slice(5)) : leggi(e.file))).join('\n\n'); let uscita = null, byte = 0;
  if (r.prog && scrivi) { const b = codifica(r.prog); uscita = path.join(dir, 'build', r.prog.nome + '.lionc'); fs.mkdirSync(path.dirname(uscita), { recursive: true }); fs.writeFileSync(uscita, b); byte = b.length; }
  return { ...r, testo, uscita, byte, ms: Math.round(performance.now() - t0) };
}
export const MODELLI = JSON.parse(fs.readFileSync(path.join(CASA, 'esempi', 'esempi.json'), 'utf8'));
export function creaProgetto(dir, modello) { const m = MODELLI.find(x => x.id === modello); if (!m) throw new Error(`Modello '${modello}' inesistente. Ci sono: ${MODELLI.map(x => x.id).join(', ')}`); if (fs.existsSync(dir) && fs.readdirSync(dir).length) throw new Error(`La cartella '${dir}' esiste già e non è vuota`); fs.mkdirSync(dir, { recursive: true }); for (const f of m.file) fs.copyFileSync(path.join(CASA, 'esempi', m.id, f), path.join(dir, f)); return m; }

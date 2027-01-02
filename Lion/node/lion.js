// LION – comando principale: compila, esegue, apre l'IDE. © Roberto Di Flumeri
import fs from 'node:fs'; import path from 'node:path';
import { decodifica, smonta } from '../src/bytecode.js'; import { compilaFile, creaProgetto, MODELLI, CASA } from './progetto.js';
const VERS = JSON.parse(fs.readFileSync(path.join(CASA, 'package.json'), 'utf8')).version; const arg = process.argv.slice(2); const cmd = arg.shift() || 'aiuto';
const fuori = (m, c = 1) => { console.error(m); process.exit(c); }; const opz = n => { const i = arg.indexOf('--' + n); return i >= 0 ? arg.splice(i, 2)[1] : null; };
const sorgente = f => { if (!f) f = fs.existsSync('main.lion') ? 'main.lion' : fuori('Indica il file, per esempio: lion run main.lion'); if (fs.existsSync(f) && fs.statSync(f).isDirectory()) f = path.join(f, 'main.lion'); if (!fs.existsSync(f)) fuori(`Non trovo il file '${f}'`); return f; };
const compilaO = (f, w = true) => { if (!f.endsWith('.lion')) fuori('Il sorgente deve avere estensione .lion'); const r = compilaFile(f, w); if (r.errori.length) fuori(`${r.testo}\n\n${r.errori.length === 1 ? '1 errore' : r.errori.length + ' errori'}: non ho compilato ${path.basename(f)}`); return r; };
try {
  switch (cmd) {
    case 'run': {
      const solo = opz('service'), porta = Number(opz('port') || 0); let f = sorgente(arg.shift()); const dir = f.endsWith('.lionc') && path.basename(path.dirname(path.resolve(f))) === 'build' ? path.dirname(path.dirname(path.resolve(f))) : path.dirname(path.resolve(f));
      let prog; if (f.endsWith('.lionc')) prog = decodifica(new Uint8Array(fs.readFileSync(f))); else { const r = compilaO(f); prog = decodifica(new Uint8Array(fs.readFileSync(r.uscita))); f = r.uscita; }
      const { esegui } = await import('./esegui.js'); await esegui(prog, { dir, file: path.resolve(f), argomenti: arg, solo: solo ? solo.split(',') : null, porta }); break;
    }
    case 'build': { const f = sorgente(arg.shift()); const r = compilaO(f); console.log(`Compilato ${path.basename(f)} → ${path.relative(process.cwd(), r.uscita) || r.uscita} (${r.byte.toLocaleString('it-IT')} byte, ${r.ms} ms)`); break; }
    case 'check': { const f = sorgente(arg.shift()); compilaO(f, false); console.log('Nessun errore'); break; }
    case 'dis': { const f = sorgente(arg.shift()); const tutto = arg.includes('--all'); console.log(smonta(f.endsWith('.lionc') ? decodifica(new Uint8Array(fs.readFileSync(f))) : compilaO(f, false).prog, tutto)); break; }
    case 'new': { const n = arg.shift() || fuori('Scrivi il nome: lion new MioProgetto [modello]'); const m = creaProgetto(path.resolve(n), arg.shift() || 'ciao'); console.log(`Creato ${n} (${m.nome}). Ora: lion run ${path.join(n, 'main.lion')}`); break; }
    case 'ide': { const { ide } = await import('./ide.js'); await ide({ cartella: opz('folder'), porta: Number(opz('port') || 0), apri: !arg.includes('--no-open') }); break; }
    case 'version': case '--version': case '-v': console.log(`LION ${VERS} – Code like a king\n© Roberto Di Flumeri`); break;
    default: console.log(`LION ${VERS} – Code like a king\n\n  lion ide                     apre l'ambiente di sviluppo\n  lion new <nome> [modello]    crea un progetto (${MODELLI.map(m => m.id).join(', ')})\n  lion check <file.lion>       controlla gli errori\n  lion build <file.lion>       compila in build/<nome>.lionc\n  lion run <file.lion|.lionc>  esegue (i sorgenti vengono prima compilati)\n  lion dis <file>              mostra il bytecode\n  lion version                 versione\n\n© Roberto Di Flumeri`); if (!['aiuto', 'help', '--help', '-h'].includes(cmd)) { console.error(`\nComando '${cmd}' sconosciuto`); process.exitCode = 1; }
  }
} catch (e) { fuori(e.message); }

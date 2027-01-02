// LION – avvio di una pagina nel browser. © Roberto Di Flumeri
import { decodifica } from './bytecode.js'; import { Schermo } from './schermo.js';
const app = document.getElementById('app');
try { const r = await fetch('/_lion/app.lionc'); if (!r.ok) throw new Error('Il programma non risponde'); await new Schermo(decodifica(new Uint8Array(await r.arrayBuffer())), app).avvia(location.pathname + location.search); }
catch (e) { app.textContent = 'Errore: ' + e.message; app.style.cssText = 'color:#ffd9d1;padding:24px;font:16px system-ui'; }

// LION – colora gli esempi del manuale (si può ripetere). © Roberto Di Flumeri
import fs from 'node:fs'; import { colora } from '../ide/editor.js'; const f = new URL('../manuale/index.html', import.meta.url); let h = fs.readFileSync(f, 'utf8');
h = h.replace(/<pre class="(prog|frag)">([\s\S]*?)<\/pre>/g, (_, c, t) => `<pre class="${c}">${colora(t.replace(/<[^>]+>/g, '').replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&amp;/g, '&'))}</pre>`); fs.writeFileSync(f, h);

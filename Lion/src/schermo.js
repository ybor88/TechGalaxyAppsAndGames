// LION – la parte di lion.ui che disegna nel browser: dagli Element di LION alla pagina. © Roberto Di Flumeri
import { Vm, Obj } from './vm.js';
import { viaHttp } from './servizi.js';

const TAG = { column: 'div', row: 'div', grid: 'div', card: 'section', page: 'main', space: 'div', divider: 'hr', title: 'h1', subtitle: 'h2', text: 'p', small: 'small', code: 'pre', badge: 'span', alert: 'div', button: 'button', items: 'ul', item: 'li', table: 'table', tr: 'tr', th: 'th', td: 'td', navbar: 'nav', brand: 'strong', tabs: 'div', tab: 'button', dialog: 'div', spinner: 'div', image: 'img', link: 'a', nulla: 'span', canvas: 'canvas', progress: 'progress', chart: 'figure', input: 'label', textarea: 'label', checkbox: 'label', select: 'label', slider: 'label' };
const CSS_NO = /url\s*\(\s*['"]?\s*(?!https?:|data:image|\/|\.)|expression\s*\(/i;
const sicuro = u => /^(https?:|mailto:|tel:|\/|#|\.|data:image\/|[\w\-./]+$)/i.test(u) ? u : '#';
const SVG = 'http://www.w3.org/2000/svg';
const COL = ['#d4a43a', '#3a8dd4', '#3ab58a', '#d4633a', '#8a6fe0', '#d43a7a', '#7ab53a', '#5ac8d4'];

export class Schermo {
  // dove: elemento della pagina; opz: { remoto(vm, c, n, args), vai(percorso), percorso, stampa, doc }
  constructor(prog, dove, opz = {}) {
    this.dove = dove; this.opz = opz; this.doc = dove.ownerDocument; this.win = this.doc.defaultView; this.pagine = []; this.params = {}; this.giro = 0; this.tasti = new Set(); this.vista = null; this.daFare = false; this.inCorso = false;
    const w = this.win, io = this; const nativi = {
      'Nav.go': (vm, p) => { io.vai(p); }, 'Nav.back': () => { io.indietro(); }, 'Nav.param': (vm, n) => io.params[n] ?? '', 'Nav.path': () => io.percorso,
      'Browser.toast': (vm, t) => { io.avviso(t); }, 'Browser.title': (vm, t) => { io.doc.title = t; }, 'Browser.theme': (vm, n) => { io.dove.dataset.tema = n; }, 'Browser.color': (vm, c) => { io.dove.style.setProperty('--oro', c); },
      'Browser.save': (vm, k, v) => { io.memoria().setItem('lion:' + k, v); }, 'Browser.load': (vm, k) => io.memoria().getItem('lion:' + k) ?? '', 'Browser.width': () => io.dove.clientWidth, 'Browser.height': () => w.innerHeight, 'Browser.refresh': () => { io.ridisegna(); }, 'Browser.key': (vm, k) => io.tasti.has(k),
      'Browser.download': (vm, n, t) => { const a = io.doc.createElement('a'); a.href = w.URL.createObjectURL(new Blob([t])); a.download = n; a.click(); setTimeout(() => w.URL.revokeObjectURL(a.href), 5000); },
    };
    this.vm = new Vm(prog, { nativi, fetta: 12, dove: 'nel browser', stampa: opz.stampa || (t => console.log(t)), remoto: (c, n, a) => opz.remoto ? opz.remoto(this.vm, c, n, a) : viaHttp(this.vm, '', c, n, a), allaPausa: q => { if (!q.disegno) this.ridisegna(); }, erroreFibra: e => this.errore(e) });
    for (const c of this.vm.cl) if (c?.info?.pagina) this.pagine.push({ c, parti: c.info.pagina.split('/').filter(Boolean) });
    this.pagine.sort((a, b) => a.parti.filter(x => x[0] === ':').length - b.parti.filter(x => x[0] === ':').length);
    this.giu = e => this.tasti.add(e.key); this.su = e => this.tasti.delete(e.key); this.pop = () => this.apri(w.location.pathname); this.doc.addEventListener('keydown', this.giu); this.doc.addEventListener('keyup', this.su); if (!opz.vai) w.addEventListener('popstate', this.pop); dove.classList.add('lion');
  }
  memoria() { try { return this.opz.memoria || this.win.localStorage; } catch { return (this.ram ??= { d: {}, setItem(k, v) { this.d[k] = v; }, getItem(k) { return this.d[k] ?? null; } }); } }
  async avvia(percorso) { try { await this.vm.inizio(); } catch (e) { this.errore(e); return; } await this.apri(percorso); }
  chiudi() { this.vm.spegni(); this.doc.removeEventListener('keydown', this.giu); this.doc.removeEventListener('keyup', this.su); this.win.removeEventListener('popstate', this.pop); this.dove.replaceChildren(); }
  vai(p) { if (/^https?:/i.test(p)) { this.win.open(p, '_blank', 'noopener'); return; } (this.storia ??= []).push(this.percorso); if (this.opz.vai) this.opz.vai(p); else this.win.history.pushState(null, '', p); this.apri(p); }
  indietro() { if (!this.opz.vai) { this.win.history.back(); return; } const p = this.storia?.pop(); if (p) { this.opz.vai(p); this.apri(p); } }
  async apri(p) {
    const puro = p.split(/[?#]/)[0]; this.percorso = puro; const a = puro.split('/').filter(Boolean); const x = this.pagine.find(q => q.parti.length === a.length && q.parti.every((z, i) => z[0] === ':' || z === a[i]));
    this.vm.gruppo = ++this.giro; this.vm.svuotaGruppo(this.giro); this.errori = null; if (!x) { this.vista = null; this.dove.replaceChildren(); const d = this.doc.createElement('div'); d.className = 'l-page'; d.textContent = this.pagine.length ? `La pagina ${puro} non esiste` : 'Questo programma non ha pagine: aggiungi una classe con @Page("/") che estende View'; this.dove.append(d); this.vecchio = null; return; }
    this.params = {}; x.parti.forEach((z, i) => { if (z[0] === ':') { try { this.params[z.slice(1)] = decodeURIComponent(a[i]); } catch { this.params[z.slice(1)] = a[i]; } } }); for (const [k, v] of new URLSearchParams(p.split('?')[1] || '')) this.params[k] ??= v;
    if (!this.opz.vai) this.doc.title = x.c.info.titolo; try { this.vista = this.vm.nuovo(x.c, []); } catch (e) { this.errore(e); return; } this.ridisegna(); if (this.win.scrollTo && !this.opz.vai) this.win.scrollTo(0, 0);
  }
  ridisegna() { if (this.daFare || !this.vista) return; this.daFare = true; queueMicrotask(() => this.disegna()); }
  async disegna() {
    if (this.inCorso) { this.daFare = false; this.ancora = true; return; } this.daFare = false; this.inCorso = true; const giro = this.giro;
    try { const q = this.vm.fibra(this.vm.fnNomi.get('__espandi'), [this.vista]); q.disegno = true; const r = await this.vm.avvia(q); if (giro === this.giro && !this.errori) { const n = this.nodo(r); if (this.vecchio) this.vecchio = this.aggiorna(this.dove, this.vecchio, n); else { this.dove.replaceChildren(); this.vecchio = n; this.dove.append(this.crea(n)); } } }
    catch (e) { this.errore(e); } finally { this.inCorso = false; if (this.ancora || giro !== this.giro) { this.ancora = false; this.ridisegna(); } }
  }
  errore(e) { const t = this.vm.descriviErrore(e); (this.opz.errore || this.opz.stampa || console.error)(t); this.errori = t; const d = this.doc.createElement('div'); d.className = 'l-errore'; d.textContent = t; const b = this.doc.createElement('button'); b.textContent = 'Chiudi'; b.onclick = () => { d.remove(); this.errori = null; this.vecchio = null; this.ridisegna(); }; d.append(b); this.dove.querySelector('.l-errore')?.remove(); this.dove.append(d); }
  avviso(t) { let b = this.dove.querySelector(':scope > .l-avvisi'); if (!b) { b = this.doc.createElement('div'); b.className = 'l-avvisi'; b.setAttribute('role', 'status'); this.dove.append(b); } const d = this.doc.createElement('div'); d.textContent = t; b.append(d); setTimeout(() => d.remove(), 3200); }

  // ---------- albero ----------
  nodo(o) { const g = n => o.v[o.c.ix[n]]; return { tag: g('tag'), text: g('text'), key: g('key'), p: g('props') || new Map(), css: g('css') || new Map(), ev: g('events') || new Map(), fi: (g('children') || []).filter(x => x instanceof Obj).map(x => this.nodo(x)), el: null }; }
  chiama(n, ev, ...a) { const f = n.ev.get(ev); if (!f) return; this.vm.chiama(f, a).catch(e => this.errore(e)); }
  crea(n) {
    const d = this.doc; const t = TAG[n.tag] || 'div'; const el = n.el = d.createElement(t); el.className = `l-${n.tag}`; el._n = n; const ev = (e, f) => el.addEventListener(e, x => f(x, el._n));
    if (['input', 'textarea', 'select', 'slider', 'checkbox'].includes(n.tag)) {
      const c = d.createElement(n.tag === 'textarea' ? 'textarea' : n.tag === 'select' ? 'select' : 'input'); const s = d.createElement('span'); el._c = c; el._s = s; if (n.tag === 'checkbox') { c.type = 'checkbox'; el.append(c, s); } else el.append(s, c); if (n.tag === 'slider') { c.type = 'range'; c.step = 'any'; }
      c.addEventListener(n.tag === 'checkbox' || n.tag === 'select' ? 'change' : 'input', () => { const m = el._n; if (n.tag === 'checkbox') this.chiama(m, 'check', c.checked); else if (m.ev.has('number')) { const v = parseFloat(c.value.replace(',', '.')); if (Number.isFinite(v)) this.chiama(m, 'number', v); } else this.chiama(m, 'input', c.value); });
      c.addEventListener('keydown', e => { if (e.key === 'Enter' && n.tag !== 'textarea') this.chiama(el._n, 'enter'); });
    } else if (n.tag === 'link') ev('click', (x, m) => { const h = String(m.p.get('href') || ''); if (m.ev.has('click')) { x.preventDefault(); this.chiama(m, 'click'); } else if (h[0] === '/') { x.preventDefault(); this.vai(h); } });
    else if (n.tag === 'canvas') ev('pointerdown', (x, m) => { const r = el.getBoundingClientRect(); if (m.ev.has('point')) this.chiama(m, 'point', (x.clientX - r.left) * m.p.get('w') / r.width, (x.clientY - r.top) * m.p.get('h') / r.height); else this.chiama(m, 'click'); });
    else { if (t === 'button') el.type = 'button'; if (n.tag === 'dialog') { el.setAttribute('role', 'dialog'); el.setAttribute('aria-modal', 'true'); ev('click', (x, m) => { if (x.target === el) this.chiama(m, 'close'); }); } else ev('click', (x, m) => { if (m.ev.has('click')) { x.stopPropagation(); this.chiama(m, 'click'); } }); }
    this.applica(el, { p: new Map(), css: new Map(), text: '', ev: new Map() }, n); if (!el._c && n.tag !== 'chart') for (const f of n.fi) el.append(this.crea(f)); return el;
  }
  applica(el, a, n) {
    const P = n.p, d = this.doc; if (n.text !== a.text && !el._c) { if (el._t) el._t.data = n.text; else { el._t = d.createTextNode(n.text); el.prepend(el._t); } }
    for (const k of a.css.keys()) if (!n.css.has(k)) el.style.removeProperty(k); for (const [k, v] of n.css) if (a.css.get(k) !== v && !CSS_NO.test(v)) el.style.setProperty(k, v);
    el.title = P.get('title') || ''; if (!el.title) el.removeAttribute('title'); el.dataset.kind = P.get('kind') || ''; if (!P.get('kind')) delete el.dataset.kind;
    if (n.ev.has('click') && !['button', 'tab', 'link'].includes(n.tag)) el.classList.add('l-clic');
    const c = el._c;
    if (c) {
      const l = P.get('label') || ''; if (el._s.textContent !== l) el._s.textContent = l; c.disabled = P.get('disabled') === true; if (n.tag === 'input') { const t = P.get('type') || 'text'; if (c.type !== t) c.type = t; if (t === 'number') c.step = 'any'; }
      if (n.tag === 'select') { const o = P.get('options') || []; if (JSON.stringify(o) !== el._o) { el._o = JSON.stringify(o); c.replaceChildren(...o.map(x => new this.win.Option(x, x))); } } if (n.tag === 'slider') { c.min = P.get('min'); c.max = P.get('max'); }
      if (n.tag === 'checkbox') c.checked = P.get('checked') === true; else { const v = String(P.get('value') ?? ''); const sta = d.activeElement === c; if (c.value !== v && !(sta && c.type === 'number' && parseFloat(c.value) === parseFloat(v))) c.value = v; } if (P.get('placeholder')) c.placeholder = P.get('placeholder'); return;
    }
    switch (n.tag) {
      case 'button': el.disabled = P.get('disabled') === true; break; case 'tab': el.setAttribute('aria-selected', P.get('active') === true); break;
      case 'image': el.src = sicuro(String(P.get('src'))); el.alt = P.get('alt') || ''; el.loading = 'lazy'; break; case 'grid': el.style.setProperty('--col', P.get('columns')); break;
      case 'link': { const h = sicuro(String(P.get('href') || '#')); el.href = h; if (/^https?:/i.test(h)) { el.target = '_blank'; el.rel = 'noopener noreferrer'; } if (P.get('nav')) el.classList.toggle('l-qui', h === this.percorso); break; }
      case 'progress': el.max = P.get('max'); el.value = P.get('value'); break; case 'chart': this.grafico(el, n); break; case 'canvas': this.tela(el, n); break;
    }
  }
  aggiorna(padre, a, n) {
    if (a.tag !== n.tag || a.key !== n.key) { const el = this.crea(n); a.el.replaceWith(el); return n; }
    const el = n.el = a.el; el._n = n; this.applica(el, a, n); if (el._c || n.tag === 'chart') return n;
    if (n.fi.some(f => f.key) || a.fi.some(f => f.key)) { // elementi con chiave: si spostano senza perdere lo stato
      const v = new Map(a.fi.map((f, i) => [f.key || '#' + i, f])); n.fi.forEach((f, i) => { const q = v.get(f.key || '#' + i); if (q && q.tag === f.tag) { v.delete(f.key || '#' + i); this.aggiorna(el, q, f); } else this.crea(f); }); for (const q of v.values()) q.el.remove(); let p = el._t ? el._t.nextSibling : el.firstChild; for (const f of n.fi) { if (f.el === p) p = p.nextSibling; else el.insertBefore(f.el, p); } return n;
    }
    for (let i = 0; i < n.fi.length; i++) if (i < a.fi.length) this.aggiorna(el, a.fi[i], n.fi[i]); else el.append(this.crea(n.fi[i])); for (let i = n.fi.length; i < a.fi.length; i++) a.fi[i].el.remove(); return n;
  }
  tela(el, n) {
    const w = Number(n.p.get('w')), h = Number(n.p.get('h')), r = Math.min(2, this.win.devicePixelRatio || 1); if (el._w !== w || el._h !== h) { el.width = w * r; el.height = h * r; el._w = w; el._h = h; el.style.aspectRatio = `${w}/${h}`; el.style.maxWidth = '100%'; if (!n.css.has('width')) el.style.width = w + 'px'; } const g = el.getContext('2d'); g.setTransform(r, 0, 0, r, 0, 0); g.clearRect(0, 0, w, h);
    for (const o of n.p.get('ops') || []) { const [k, c, ...a] = o; g.beginPath(); switch (k) { case 'clear': g.fillStyle = c; g.fillRect(0, 0, w, h); break; case 'rect': g.fillStyle = c; g.fillRect(...a); break; case 'box': g.strokeStyle = c; g.lineWidth = a[0]; g.strokeRect(...a.slice(1)); break; case 'circle': g.fillStyle = c; g.arc(a[0], a[1], Math.max(0, a[2]), 0, 7); g.fill(); break; case 'ring': g.strokeStyle = c; g.lineWidth = a[0]; g.arc(a[1], a[2], Math.max(0, a[3]), 0, 7); g.stroke(); break; case 'line': g.strokeStyle = c; g.lineWidth = a[0]; g.lineCap = 'round'; g.moveTo(a[1], a[2]); g.lineTo(a[3], a[4]); g.stroke(); break; case 'poly': g.fillStyle = c; for (let i = 0; i + 1 < a[0].length; i += 2) g[i ? 'lineTo' : 'moveTo'](a[0][i], a[0][i + 1]); g.fill(); break; case 'text': g.fillStyle = c; g.font = `${a[3]}px system-ui, sans-serif`; g.textBaseline = 'middle'; g.fillText(a[0], a[1], a[2]); break; } }
  }
  grafico(el, n) {
    const nomi = (n.p.get('labels') || []).map(String), val = (n.p.get('values') || []).map(x => Number(x) || 0), tipo = n.p.get('type'), firma = JSON.stringify([nomi, val, tipo]); if (el._g === firma) return; el._g = firma; const d = this.doc; const W = 520, H = 260;
    const s = (t, a, x) => { const e = d.createElementNS(SVG, t); for (const k in a) e.setAttribute(k, a[k]); if (x !== undefined) e.textContent = x; return e; }; const f = v => v.toLocaleString('it-IT', { maximumFractionDigits: 2 }); const svg = s('svg', { viewBox: `0 0 ${W} ${H}`, role: 'img', 'aria-label': nomi.map((x, i) => `${x}: ${f(val[i] || 0)}`).join(', ') }); const m = Math.min(nomi.length, val.length);
    if (tipo === 'pie') {
      const tot = val.slice(0, m).reduce((a, b) => a + Math.max(0, b), 0) || 1; let a = -Math.PI / 2; for (let i = 0; i < m; i++) { const q = Math.max(0, val[i]) / tot * Math.PI * 2, b = a + q; const P = z => `${130 + 105 * Math.cos(z)} ${130 + 105 * Math.sin(z)}`; const c = COL[i % COL.length]; const e = q > 6.283 ? s('circle', { cx: 130, cy: 130, r: 105, fill: c }) : s('path', { d: `M130 130L${P(a)}A105 105 0 ${q > Math.PI ? 1 : 0} 1 ${P(b)}Z`, fill: c, class: 'l-fetta' }); e.append(s('title', {}, `${nomi[i]}: ${f(val[i])}`)); svg.append(e); a = b; if (i < 9) { svg.append(s('rect', { x: 262, y: 26 + i * 24, width: 12, height: 12, rx: 3, fill: c }), s('text', { x: 282, y: 36 + i * 24, class: 'l-eti' }, `${nomi[i].slice(0, 20)} · ${f(val[i])}`)); } }
    } else {
      const su = Math.max(0, ...val), giu = Math.min(0, ...val); const e = 10 ** Math.floor(Math.log10((su - giu) || 1)); let p = e; while ((su - giu) / p > 5) p *= 2; while ((su - giu) / p < 2.5) p /= 2; const A = Math.ceil(su / p) * p || p, B = Math.floor(giu / p) * p; const x0 = 52, y = v => 16 + (A - v) / (A - B) * (H - 56), L = (W - x0 - 12) / Math.max(1, m);
      for (let v = B; v <= A + p / 2; v += p) svg.append(s('line', { x1: x0, x2: W - 12, y1: y(v), y2: y(v), class: 'l-riga' }), s('text', { x: x0 - 8, y: y(v) + 4, 'text-anchor': 'end', class: 'l-eti' }, f(Number(v.toFixed(6))))); const ogni = Math.ceil(m / 10);
      const pts = []; for (let i = 0; i < m; i++) { const cx = x0 + L * (i + 0.5); if (tipo === 'bar') { const w = Math.min(56, L * 0.66), a = y(Math.max(0, val[i])), b = y(Math.min(0, val[i])); const r = s('rect', { x: cx - w / 2, y: a, width: w, height: Math.max(1, b - a), rx: 4, class: 'l-barra' }); r.append(s('title', {}, `${nomi[i]}: ${f(val[i])}`)); svg.append(r); } pts.push([cx, y(val[i])]); if (i % ogni === 0) svg.append(s('text', { x: cx, y: H - 12, 'text-anchor': 'middle', class: 'l-eti' }, nomi[i].slice(0, Math.max(4, Math.floor(L * ogni / 7))))); }
      if (tipo === 'line' && m) { svg.append(s('polyline', { points: pts.map(q => q.join(',')).join(' '), class: 'l-linea' })); pts.forEach((q, i) => { const c = s('circle', { cx: q[0], cy: q[1], r: m > 40 ? 2 : 4, class: 'l-punto' }); c.append(s('title', {}, `${nomi[i]}: ${f(val[i])}`)); svg.append(c); }); }
    } el.replaceChildren(svg);
  }
}

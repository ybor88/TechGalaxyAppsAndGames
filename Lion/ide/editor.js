// LION IDE – l'editor: colori, numeri di riga, errori sottolineati e suggerimenti. © Roberto Di Flumeri
const KW = new Set('import class interface enum service extends implements abstract static final const private public protected override void var if else while do for in switch case default break continue return try catch finally throw new this super null true false is as spawn'.split(' ')), TY = new Set(['int', 'double', 'bool', 'string', 'any', 'List', 'Map']);
const esc = s => s.replace(/[&<>]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;' })[c]);
const RE = /(\/\/[^\n]*|\/\*[\s\S]*?(?:\*\/|$))|("""[\s\S]*?(?:"""|$)|"(?:\\.|\$\{[^}\n]*\}|[^"\\\n])*"?)|(@[A-Za-z]\w*)|(\b\d[\w.]*)|([\p{L}_][\p{L}\d_]*)/gu;
export function colora(s) {
  let o = '', i = 0;
  for (const m of s.matchAll(RE)) { o += esc(s.slice(i, m.index)); i = m.index + m[0].length; const t = esc(m[0]); if (m[1]) o += `<span class="c">${t}</span>`; else if (m[2]) o += `<span class="s">${t.replace(/\$\{([^}\n]*)\}/g, '<span class="u">${$1}</span>')}</span>`; else if (m[3]) o += `<span class="a">${t}</span>`; else if (m[4]) o += `<span class="n">${t}</span>`; else if (KW.has(m[5]) || (m[5] === 'record' && /^\s+\p{L}[\p{L}\d_]*\s*[(<]/u.test(s.slice(i, i + 80)))) o += `<span class="k">${t}</span>`; else if (TY.has(m[5]) || /^\p{Lu}/u.test(m[5])) o += `<span class="t">${t}</span>`; else o += t; }
  return o + esc(s.slice(i));
}
export class Editor {
  constructor(dove, { cambia, sposta, suggerisci }) {
    this.dove = dove; this.cambia = cambia; this.sugg = suggerisci; this.errori = []; dove.innerHTML = '<div class="ed"><div class="nr" aria-hidden="true"></div><div class="area"><pre aria-hidden="true"></pre><textarea spellcheck="false" autocapitalize="off" autocomplete="off" autocorrect="off" aria-label="Codice sorgente" wrap="off"></textarea></div></div>';
    this.nr = dove.querySelector('.nr'); this.pre = dove.querySelector('pre'); this.ta = dove.querySelector('textarea'); const t = this.ta;
    t.addEventListener('input', e => { this.disegna(); this.cambia(t.value); if (e.inputType === 'insertText' && /[\p{L}\d_.]/u.test(e.data || '')) this.proponi(); else this.chiudi(); }); t.addEventListener('keydown', e => this.tasto(e)); t.addEventListener('blur', () => setTimeout(() => this.chiudi(), 180));
    const pos = () => { const [r, c] = this.rc(t.selectionStart); sposta(r, c); }; for (const e of ['keyup', 'click', 'input']) t.addEventListener(e, pos); t.addEventListener('click', () => this.chiudi()); this.pos = pos;
  }
  rc(p) { const s = this.ta.value.slice(0, p); const r = s.split('\n'); return [r.length, r[r.length - 1].length + 1]; }
  metti(s, blocca) { this.ta.value = s; this.ta.disabled = !!blocca; this.errori = []; this.chiudi(); this.disegna(); this.dove.scrollTop = this.dove.scrollLeft = 0; this.ta.setSelectionRange(0, 0); this.pos(); }
  segnala(l) { this.errori = l; this.disegna(); }
  disegna() {
    const s = this.ta.value; let h = colora(s); const ko = new Map(this.errori.map(e => [e.riga, e])); if (ko.size) { const r = s.split('\n'), c = h.split('\n'); let multi = 0; for (const [n, e] of ko) if (c[n - 1] !== undefined) { const q = r[n - 1], a = Math.min(e.col - 1, Math.max(0, q.length - 1)); const b = Math.max(a + 1, a + (e.lung || 1)); const aperti = (c[n - 1].match(/<span/g) || []).length === (c[n - 1].match(/<\/span/g) || []).length; if (aperti) c[n - 1] = colora(q.slice(0, a)) + `<span class="er">${colora(q.slice(a, b) || ' ')}</span>` + colora(q.slice(b)); multi++; } h = c.join('\n'); }
    this.pre.innerHTML = h + '\n'; const n = s.split('\n').length; let o = ''; for (let i = 1; i <= n; i++) o += (ko.has(i) ? `<span class="e">${i}</span>` : i) + '\n'; this.nr.innerHTML = o;
  }
  vai(r, c = 1) { const l = this.ta.value.split('\n'); let p = 0; for (let i = 0; i < r - 1 && i < l.length; i++) p += l[i].length + 1; p += Math.min(c - 1, (l[r - 1] || '').length); this.ta.focus({ preventScroll: true }); this.ta.setSelectionRange(p, p); const h = parseFloat(getComputedStyle(this.dove).lineHeight); this.dove.scrollTop = Math.max(0, (r - 1) * h - this.dove.clientHeight / 3); this.dove.scrollLeft = 0; this.pos(); }
  scrivi(s) { this.ta.focus(); if (!document.execCommand('insertText', false, s)) { const t = this.ta; t.setRangeText(s, t.selectionStart, t.selectionEnd, 'end'); t.dispatchEvent(new Event('input')); } }
  tasto(e) {
    const t = this.ta, v = t.value, a = t.selectionStart, b = t.selectionEnd;
    if (this.box) { if (e.key === 'ArrowDown' || e.key === 'ArrowUp') { e.preventDefault(); this.scelta((this.sel + (e.key === 'ArrowDown' ? 1 : -1) + this.voci.length) % this.voci.length); return; } if (e.key === 'Tab' || (e.key === 'Enter' && !e.ctrlKey)) { e.preventDefault(); this.usa(this.sel); return; } if (e.key === 'Escape') { e.preventDefault(); this.chiudi(); return; } if (['ArrowLeft', 'ArrowRight', 'Home', 'End'].includes(e.key)) this.chiudi(); }
    if (e.ctrlKey && e.key === ' ') { e.preventDefault(); this.proponi(true); return; }
    const ini = v.lastIndexOf('\n', a - 1) + 1;
    if ((e.ctrlKey || e.metaKey) && (e.key === '/' || e.code === 'Slash' || e.code === 'NumpadDivide')) { e.preventDefault(); this.righe(l => l.every(r => !r.trim() || /^\s*\/\//.test(r)) ? l.map(r => r.replace(/^(\s*)\/\/ ?/, '$1')) : l.map(r => r.trim() ? r.replace(/^(\s*)/, '$1// ') : r)); return; }
    if (e.key === 'Tab' && !e.ctrlKey && !e.altKey) { if (a === b && !e.shiftKey) { e.preventDefault(); this.scrivi('  '); } else { e.preventDefault(); this.righe(l => l.map(r => e.shiftKey ? r.replace(/^ {1,2}|^\t/, '') : '  ' + r)); } return; }
    if (e.key === 'Enter' && !e.ctrlKey) { e.preventDefault(); const r = v.slice(ini, a), i = /^\s*/.exec(r)[0], ap = /[{[(]\s*$/.test(r), ch = /^\s*[}\])]/.test(v.slice(b)); this.scrivi('\n' + i + (ap ? '  ' : '') + (ap && ch ? '\n' + i : '')); if (ap && ch) { const p = t.selectionStart - i.length - 1; t.setSelectionRange(p, p); } return; }
    const cop = { '(': ')', '[': ']', '{': '}', '"': '"' }; if (!e.ctrlKey && !e.altKey || e.getModifierState?.('AltGraph')) {
      if (cop[e.key] && (a !== b || (/^[\s)\]};,]?$/.test(v[b] || '') && !(e.key === '"' && (v[a - 1] === '"' || (v.slice(ini, a).split('"').length % 2 === 0)))))) { if (e.key === '"' && v[b] === '"' && a === b) return; e.preventDefault(); this.scrivi(e.key + v.slice(a, b) + cop[e.key]); t.setSelectionRange(a + 1, b + 1); return; }
      if (a === b && Object.values(cop).includes(e.key) && v[a] === e.key) { e.preventDefault(); t.setSelectionRange(a + 1, a + 1); return; }
      if (e.key === '}' && !v.slice(ini, a).trim() && a - ini >= 2) { e.preventDefault(); t.setSelectionRange(a - 2, b); this.scrivi('}'); return; }
      if (e.key === 'Backspace' && a === b && cop[v[a - 1]] && v[a] === cop[v[a - 1]]) { e.preventDefault(); t.setSelectionRange(a - 1, a + 1); document.execCommand('delete'); }
    }
  }
  righe(f) { const t = this.ta, v = t.value; const a = v.lastIndexOf('\n', t.selectionStart - 1) + 1; let b = v.indexOf('\n', Math.max(a, t.selectionEnd - (t.selectionEnd > t.selectionStart ? 1 : 0))); if (b < 0) b = v.length; const n = f(v.slice(a, b).split('\n')).join('\n'); t.setSelectionRange(a, b); this.scrivi(n); t.setSelectionRange(a, a + n.length); }
  proponi(forza) { clearTimeout(this.tp); this.tp = setTimeout(() => { const t = this.ta; if (t.selectionStart !== t.selectionEnd) return; const p = t.selectionStart, pr = t.value.slice(0, p); const riga = pr.slice(pr.lastIndexOf('\n') + 1); if (!forza && (/\/\//.test(riga) || riga.replace(/\$\{[^}]*$/, '').split('"').length % 2 === 0 && !/\$\{[^}]*$/.test(riga) || /\d\.?$/.test(riga) || !/(\.|[\p{L}_][\p{L}\d_]+)$/u.test(riga))) { this.chiudi(); return; } const r = this.sugg(p); if (!r || !r.voci.length || (r.voci.length === 1 && r.voci[0].n === r.parola)) { this.chiudi(); return; } this.mostra(r); }, forza ? 0 : 90); }
  mostra(r) {
    this.chiudi(); this.ini = r.inizio; this.voci = r.voci; const b = this.box = document.createElement('div'); b.className = 'sugg'; b.setAttribute('role', 'listbox'); r.voci.forEach((v, i) => { const d = document.createElement('div'); d.setAttribute('role', 'option'); const s = document.createElement('span'), m = document.createElement('small'); s.textContent = v.n; m.textContent = v.d; d.append(s, m); d.addEventListener('pointerdown', e => { e.preventDefault(); this.usa(i); }); b.append(d); });
    const [rr, c] = this.rc(r.inizio); const h = parseFloat(getComputedStyle(this.dove).lineHeight); this.cw ??= (() => { const s = document.createElement('span'); s.textContent = 'M'.repeat(50); s.style.visibility = 'hidden'; this.pre.append(s); const w = s.getBoundingClientRect().width / 50; s.remove(); return w; })(); const x = this.nr.offsetWidth + 6 + (c - 1) * this.cw; b.style.left = Math.max(this.dove.scrollLeft + 4, Math.min(x, this.dove.scrollLeft + this.dove.clientWidth - 474)) + 'px'; this.dove.querySelector('.ed').append(b); const y = 10 + rr * h; b.style.top = (y + b.offsetHeight > this.dove.scrollTop + this.dove.clientHeight && y - h - b.offsetHeight > this.dove.scrollTop ? y - h - b.offsetHeight : y) + 'px'; this.scelta(0);
  }
  scelta(i) { this.sel = i; [...this.box.children].forEach((d, j) => d.setAttribute('aria-selected', j === i)); this.box.children[i].scrollIntoView({ block: 'nearest' }); }
  usa(i) { const v = this.voci[i], t = this.ta; const p = t.selectionStart; this.chiudi(); t.setSelectionRange(this.ini, p); const f = v.t === 'f' && t.value[p] !== '('; this.scrivi(v.n + (f ? '()' : '')); if (f && !v.d.startsWith('()')) { const q = t.selectionStart - 1; t.setSelectionRange(q, q); } }
  chiudi() { clearTimeout(this.tp); this.box?.remove(); this.box = null; }
}

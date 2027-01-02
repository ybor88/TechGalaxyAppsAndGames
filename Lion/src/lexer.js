// LION – analisi lessicale: dal testo ai simboli. © Roberto Di Flumeri
export class ErroreLion extends Error {
  constructor(msg, file, riga, col, lung = 1) { super(msg); this.file = file; this.riga = riga; this.col = col; this.lung = lung; }
}
export const PAROLE = new Set(('import class interface enum service extends implements abstract static final const private public protected override ' +
  'void var if else while do for in switch case default break continue return try catch finally throw new this super null true false is as spawn').split(' '));
export const TIPI = new Set(['int', 'double', 'bool', 'string', 'any', 'List', 'Map']);
const OPS = ['>>=', '<<=', '??=', '...', '->', '++', '--', '+=', '-=', '*=', '/=', '%=', '==', '!=', '<=', '>=', '&&', '||', '??', '?.', '<<',
  '+', '-', '*', '/', '%', '=', '<', '>', '!', '?', ':', ';', ',', '.', '(', ')', '{', '}', '[', ']', '@', '&', '|', '^', '~'];
const inizia = c => (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c === '_' || c > '\u007f' && /\p{L}/u.test(c);
const cifra = c => c >= '0' && c <= '9';

// Ogni simbolo: { t: 'id'|'kw'|'int'|'double'|'str'|'tpl'|'op'|'eof', v, riga, col, fine, sp }
export function simboli(src, file = '?', riga0 = 1, col0 = 1) {
  const out = []; let i = 0, riga = riga0, inizioRiga = 1 - col0;
  const err = (m, l = 1, a = i) => { throw new ErroreLion(m, file, riga, a - inizioRiga + 1, l); };
  const n = src.length;
  while (i < n) {
    const c = src[i];
    if (c === '\n') { riga++; i++; inizioRiga = i; continue; }
    if (c === ' ' || c === '\t' || c === '\r' || c === '\ufeff') { i++; continue; }
    if (c === '/' && src[i + 1] === '/') { while (i < n && src[i] !== '\n') i++; continue; }
    if (c === '/' && src[i + 1] === '*') {
      const a = i; i += 2;
      while (i < n && !(src[i] === '*' && src[i + 1] === '/')) { if (src[i] === '\n') { riga++; inizioRiga = i + 1; } i++; }
      if (i >= n) err('Commento /* non chiuso', 2, a);
      i += 2; continue;
    }
    const s = { t: '', v: null, riga, col: i - inizioRiga + 1, pos: i, lung: 1 };
    const spinto = () => { s.lung = Math.max(1, s.riga === riga ? i - s.pos : 1); s.fine = i; out.push(s); };
    if (inizia(c)) {
      let j = i + 1; while (j < n && (inizia(src[j]) || cifra(src[j]))) j++;
      s.v = src.slice(i, j); s.t = PAROLE.has(s.v) ? 'kw' : 'id'; i = j; spinto(); continue;
    }
    if (cifra(c)) {
      let m = /^0[xX][0-9a-fA-F_]+|^0[bB][01_]+/.exec(src.slice(i, i + 80));
      if (m) { s.t = 'int'; s.v = Number(m[0].replace(/_/g, '')); i += m[0].length; }
      else {
        m = /^\d[\d_]*(\.\d[\d_]*)?([eE][+-]?\d+)?/.exec(src.slice(i, i + 80));
        s.t = m[1] || m[2] ? 'double' : 'int'; s.v = Number(m[0].replace(/_/g, '')); i += m[0].length;
      }
      if (s.t === 'int' && !Number.isSafeInteger(s.v)) err('Numero intero troppo grande', 1, s.pos);
      if (i < n && inizia(src[i])) err(`Carattere '${src[i]}' inatteso dopo un numero`);
      spinto(); continue;
    }
    if (c === '"') {
      const lungo = src.startsWith('"""', i), a = i; i += lungo ? 3 : 1;
      if (lungo) { if (src[i] === '\r') i++; if (src[i] === '\n') { i++; riga++; inizioRiga = i; } }
      const parti = []; let testo = '';
      for (;;) {
        if (i >= n || (!lungo && src[i] === '\n')) { riga = s.riga; inizioRiga = a - s.col + 1; err('Stringa non chiusa: manca "', 1, a); }
        const k = src[i];
        if (lungo ? src.startsWith('"""', i) : k === '"') { i += lungo ? 3 : 1; break; }
        if (k === '\\') {
          const e = src[i + 1]; const mp = { n: '\n', t: '\t', r: '\r', '"': '"', '\\': '\\', $: '$', 0: '\0', "'": "'" };
          if (e === 'u') {
            const h = /^\{([0-9a-fA-F]{1,6})\}|^([0-9a-fA-F]{4})/.exec(src.slice(i + 2, i + 11));
            const cp = h ? parseInt(h[1] || h[2], 16) : NaN;
            if (!(cp <= 0x10ffff)) err('Codice \\u non valido: scrivi \\u00e8 oppure \\u{1F981}', 2);
            testo += String.fromCodePoint(cp); i += 2 + h[0].length; continue;
          }
          if (!(e in mp)) err(`Sequenza \\${e ?? ''} non riconosciuta`, 2);
          testo += mp[e]; i += 2; continue;
        }
        if (k === '$' && src[i + 1] === '{') {
          parti.push(testo); testo = ''; i += 2; const r0 = riga, c0 = i - inizioRiga + 1, da = i; let liv = 1;
          while (i < n) {
            if (src[i] === '"') { i++; while (i < n && src[i] !== '"' && src[i] !== '\n') { if (src[i] === '\\') i++; i++; } }
            else if (src[i] === '{') liv++;
            else if (src[i] === '}') { if (--liv === 0) break; }
            else if (src[i] === '\n') { riga++; inizioRiga = i + 1; }
            i++;
          }
          if (i >= n) { riga = r0; inizioRiga = da - c0 + 1; err('${ non chiuso nella stringa', 2, da - 2); }
          const dentro = simboli(src.slice(da, i), file, r0, c0);
          if (dentro.length === 1) { riga = r0; inizioRiga = da - c0 + 1; err('${} vuoto: scrivi un\'espressione tra le graffe', 3, da - 2); }
          parti.push(dentro); i++; continue;
        }
        if (k === '\n') { riga++; inizioRiga = i + 1; }
        if (k !== '\r') testo += k;
        i++;
      }
      parti.push(testo);
      if (parti.length === 1) { s.t = 'str'; s.v = testo; } else { s.t = 'tpl'; s.v = parti; }
      spinto(); continue;
    }
    if (c === "'") err('Le stringhe si scrivono tra virgolette doppie: "testo"');
    const op = OPS.find(o => src.startsWith(o, i));
    if (!op) err(`Carattere '${c}' non riconosciuto`);
    s.t = 'op'; s.v = op; i += op.length; spinto();
  }
  out.push({ t: 'eof', v: 'fine del file', riga, col: n - inizioRiga + 1, pos: n, fine: n, lung: 1 });
  return out;
}

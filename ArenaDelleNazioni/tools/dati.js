// Arena delle Nazioni — prepara i dati della mappa: confini (Natural Earth, pubblico dominio) semplificati e bandiere in un unico atlante.
// Uso: node dati.js <cartella world-atlas> <cartella flag-icons> <modulo playwright>
// © Roberto Di Flumeri
const fs = require('fs'), path = require('path');
const [, , ATLAS, FLAGS, PW] = process.argv, OUT = path.join(__dirname, '../../AIForge/pwa/ArenaDelleNazioni/assets');
const ISO = { // numerico → alfa-2, membri e osservatori ONU
  '004': 'af', '008': 'al', '012': 'dz', '020': 'ad', '024': 'ao', '028': 'ag', '032': 'ar', '051': 'am', '036': 'au', '040': 'at', '031': 'az', '044': 'bs', '048': 'bh', '050': 'bd', '052': 'bb', 112: 'by', '056': 'be', '084': 'bz', 204: 'bj', '064': 'bt', '068': 'bo', '070': 'ba', '072': 'bw', '076': 'br', '096': 'bn', 100: 'bg', 854: 'bf', 108: 'bi', 132: 'cv', 116: 'kh', 120: 'cm', 124: 'ca', 140: 'cf', 148: 'td', 152: 'cl', 156: 'cn', 170: 'co', 174: 'km', 188: 'cr', 191: 'hr', 192: 'cu', 196: 'cy', 203: 'cz', 384: 'ci', 180: 'cd', 208: 'dk', 262: 'dj', 212: 'dm', 214: 'do', 218: 'ec', 818: 'eg', 222: 'sv', 226: 'gq', 232: 'er', 233: 'ee', 748: 'sz', 231: 'et', 583: 'fm', 242: 'fj', 246: 'fi', 250: 'fr', 266: 'ga', 270: 'gm', 268: 'ge', 276: 'de', 288: 'gh', 300: 'gr', 308: 'gd', 320: 'gt', 324: 'gn', 624: 'gw', 328: 'gy', 332: 'ht', 336: 'va', 340: 'hn', 348: 'hu', 352: 'is', 356: 'in', 360: 'id', 364: 'ir', 368: 'iq', 372: 'ie', 376: 'il', 380: 'it', 388: 'jm', 392: 'jp', 400: 'jo', 398: 'kz', 404: 'ke', 296: 'ki', 414: 'kw', 417: 'kg', 418: 'la', 428: 'lv', 422: 'lb', 426: 'ls', 430: 'lr', 434: 'ly', 438: 'li', 440: 'lt', 442: 'lu', 450: 'mg', 454: 'mw', 458: 'my', 462: 'mv', 466: 'ml', 470: 'mt', 584: 'mh', 478: 'mr', 480: 'mu', 484: 'mx', 498: 'md', 492: 'mc', 496: 'mn', 499: 'me', 504: 'ma', 508: 'mz', 104: 'mm', 516: 'na', 520: 'nr', 524: 'np', 528: 'nl', 554: 'nz', 558: 'ni', 562: 'ne', 566: 'ng', 408: 'kp', 807: 'mk', 578: 'no', 512: 'om', 586: 'pk', 585: 'pw', 591: 'pa', 598: 'pg', 600: 'py', 604: 'pe', 608: 'ph', 616: 'pl', 620: 'pt', 634: 'qa', 178: 'cg', 642: 'ro', 643: 'ru', 646: 'rw', 659: 'kn', 662: 'lc', 670: 'vc', 882: 'ws', 674: 'sm', 678: 'st', 682: 'sa', 686: 'sn', 688: 'rs', 690: 'sc', 694: 'sl', 702: 'sg', 703: 'sk', 705: 'si', '090': 'sb', 706: 'so', 710: 'za', 410: 'kr', 728: 'ss', 724: 'es', 144: 'lk', 275: 'ps', 729: 'sd', 740: 'sr', 752: 'se', 756: 'ch', 760: 'sy', 762: 'tj', 834: 'tz', 764: 'th', 626: 'tl', 768: 'tg', 776: 'to', 780: 'tt', 788: 'tn', 795: 'tm', 798: 'tv', 792: 'tr', 800: 'ug', 804: 'ua', 784: 'ae', 826: 'gb', 840: 'us', 858: 'uy', 860: 'uz', 548: 'vu', 862: 've', 704: 'vn', 887: 'ye', 894: 'zm', 716: 'zw',
};
const TERR = { 304: 'dk', 234: 'dk', 630: 'us', 540: 'fr', 260: 'fr', 238: null, 248: 'fi', 10: null }; // territori colorati con il loro stato
const topo = JSON.parse(fs.readFileSync(path.join(ATLAS, 'countries-50m.json'))), { scale: k, translate: t } = topo.transform;
// semplificazione di Visvalingam arco per arco: i confini restano combacianti
const arcs = topo.arcs.map((a) => { let x = 0, y = 0; return a.map(([dx, dy]) => [(x += dx) * k[0] + t[0], (y += dy) * k[1] + t[1]]); });
const area = (a, b, c) => Math.abs((b[0] - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (b[1] - a[1])) / 2 * Math.cos(b[1] * Math.PI / 180);
function slim(p, min) { p = p.slice(); for (;;) { let m = min, i = -1; for (let j = 1; j < p.length - 1; j++) { const s = area(p[j - 1], p[j], p[j + 1]); if (s < m) { m = s; i = j; } } if (i < 0 || p.length <= 4) return p; p.splice(i, 1); } }
const Q = 100, out = arcs.map((a) => { let px = 0, py = 0; const r = []; for (const [x, y] of slim(a, .035)) { const X = Math.round(x * Q), Y = Math.round(y * Q); if (r.length && X === px && Y === py) continue; r.push(X - px, Y - py); px = X; py = Y; } return r; });
const ringPts = (ring) => ring.flatMap((i) => i >= 0 ? arcs[i] : arcs[~i].slice().reverse());
const size = (r) => { let s = 0; const p = ringPts(r); for (let i = 0; i < p.length; i++) { const [a, b] = p[i], [c, d] = p[(i + 1) % p.length]; s += a * d - c * b; } return Math.abs(s / 2) * Math.cos(p[0][1] * Math.PI / 180); };
const shapes = [], pos = {};
for (const g of topo.objects.countries.geometries) {
  const c = ISO[g.id] || TERR[+g.id] || '', own = !!ISO[g.id];
  const polys = g.type === 'Polygon' ? [g.arcs] : g.arcs || []; if (!polys.length) continue;
  const big = polys.map((p) => [size(p[0]), p]).sort((a, b) => b[0] - a[0]);
  shapes.push([c, big.filter(([s], i) => i === 0 || s > .02).map(([, p]) => p)]);
  if (own) { const p = ringPts(big[0][1][0]); let A = 0, X = 0, Y = 0; for (let i = 0; i < p.length; i++) { const [a, b] = p[i], [d, e] = p[(i + 1) % p.length], w = a * e - d * b; A += w; X += (a + d) * w; Y += (b + e) * w; } pos[c] = A ? [X / 3 / A, Y / 3 / A, big[0][0]] : [p[0][0], p[0][1], 0]; }
}
Object.assign(pos, { au: [134, -25.5, 690], ru: [95, 62, 1600], us: [-98, 39, 900], tv: pos.tv || [179.2, -8.5, 0], cl: [-71, -33, 60], no: [9, 61.5, 60], hr: [16, 45.6, 6], vn: [106, 16.3, 25], so: [45.5, 3.5, 50], ki: [173, 1.4, 0], fj: [178, -17.8, 1], it: [12.6, 42.8, 30], jp: [138, 36, 35], nz: [175.5, -39, 25] });
const codes = Object.values(ISO).sort(); console.log('nazioni', codes.length, 'senza posizione', codes.filter((c) => !pos[c]));
fs.writeFileSync(path.join(OUT, 'mondo.json'), JSON.stringify({ q: Q, arcs: out, shapes, pos: Object.fromEntries(codes.map((c) => [c, pos[c].map((v) => +v.toFixed(2))])) }));
console.log('mondo.json', fs.statSync(path.join(OUT, 'mondo.json')).size, 'punti', out.reduce((s, a) => s + a.length / 2, 0));
(async () => {
  const { chromium } = require(PW), b = await chromium.launch(), g = await b.newPage(); await g.goto('about:blank');
  const svg = codes.map((c) => 'data:image/svg+xml;base64,' + fs.readFileSync(path.join(FLAGS, 'flags/4x3', c + '.svg')).toString('base64'));
  const r = await g.evaluate(async (svg) => {
    const W = 144, H = 108, N = 14, c = document.createElement('canvas'); c.width = W * N; c.height = H * Math.ceil(svg.length / N); const x = c.getContext('2d'), cols = [];
    for (let i = 0; i < svg.length; i++) {
      const m = new Image(); m.src = svg[i]; await m.decode(); const X = i % N * W, Y = (i / N | 0) * H; x.drawImage(m, X, Y, W, H);
      const d = x.getImageData(X, Y, W, H).data, n = {}; for (let p = 0; p < d.length; p += 16) { const k = [d[p], d[p + 1], d[p + 2]].map((v) => Math.round(v / 24)).join(); const e = n[k] || (n[k] = [0, 0, 0, 0]); e[0]++; e[1] += d[p]; e[2] += d[p + 1]; e[3] += d[p + 2]; }
      const l = Object.values(n).sort((a, b) => b[0] - a[0]).map((e) => e.slice(1).map((v) => v / e[0] | 0)), res = [];
      for (const q of l) if (res.every((o) => Math.hypot(o[0] - q[0], o[1] - q[1], o[2] - q[2]) > 90)) res.push(q);
      cols.push(res.slice(0, 3).map((q) => '#' + q.map((v) => v.toString(16).padStart(2, '0')).join('')));
    }
    return { u: c.toDataURL('image/webp', .86), cols };
  }, svg);
  fs.writeFileSync(path.join(OUT, 'bandiere.webp'), Buffer.from(r.u.split(',')[1], 'base64'));
  fs.writeFileSync(path.join(OUT, 'bandiere.json'), JSON.stringify(Object.fromEntries(codes.map((c, i) => [c, r.cols[i]]))));
  console.log('bandiere', fs.statSync(path.join(OUT, 'bandiere.webp')).size); await b.close();
})();

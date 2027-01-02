// ScoutTable Game — il volto della foto sulla testa 3D: si proietta di fronte, allineando occhi, naso, bocca e mento del modello a quelli dell'ovale.
// Tutto sul telefono: la foto non viene inviata e non viene modificata. © Roberto Di Flumeri
import { proteggi } from './giocatore.js';
// quote del modello a riposo (metri) e della foto inquadrata nell'ovale (pixel su 300 × 360): mento, bocca, base del naso, occhi, attaccatura
const TESTA = { m: { y: [1.586, 1.6255, 1.6455, 1.699, 1.768], ox: .0335 }, f: { y: [1.5435, 1.5825, 1.6045, 1.6565, 1.722], ox: .035 } };
export const PUNTI = { mento: 303, bocca: 250, naso: 221, occhi: 163, fronte: 76, dx: 37 };
const lin = (v) => (v <= .04045 ? v / 12.92 : ((v + .055) / 1.055) ** 2.4), med = (l) => l.sort((a, b) => a - b)[l.length >> 1] || 0, pronte = new Map();
function carica(T, foto) {
  if (pronte.has(foto)) return pronte.get(foto); const p = new Promise((ok, no) => { const i = new Image(); i.onload = () => ok(i); i.onerror = no; i.src = foto; }).then((i) => {
    const c = document.createElement('canvas'); c.width = 300; c.height = 360; const x = c.getContext('2d', { willReadFrequently: true }); x.drawImage(i, 0, 0, 300, 360); const r = [[], [], []]; for (const [a, b, l, h] of [[92, 188, 28, 36], [180, 188, 28, 36], [122, 96, 56, 24]]) { const d = x.getImageData(a, b, l, h).data; for (let k = 0; k < d.length; k += 16) for (let q = 0; q < 3; q++) r[q].push(d[k + q]); }
    const d = x.getImageData(0, 0, 300, 360).data, sf = (X, y) => { const s = [0, 0, 0]; let n = 0; for (let b = -6; b <= 6; b += 3) for (let a = 0; a < 12; a += 3) { const k = (Math.min(359, Math.max(0, y + b)) * 300 + X + a) * 4; for (let q = 0; q < 3; q++) s[q] += d[k + q]; n++; } return s.map((v) => v / n); };
    // vicino al bordo dell'ovale lo sfondo non deve finire sulle guance: la trasparenza dice dove c'è davvero il volto
    for (let y = 0; y < 360; y++) { const A = sf(4, y), B = sf(284, y); for (let X = 0; X < 300; X++) { const k = (y * 300 + X) * 4, e = Math.hypot((X - 150) / 79, (y - 175) / 127), S = X < 150 ? A : B, D = Math.hypot(d[k] - S[0], d[k + 1] - S[1], d[k + 2] - S[2]); d[k + 3] = e < .66 ? 255 : Math.round(255 * Math.min(1, Math.max(0, (D - 22) / 34) + Math.max(0, 1 - (e - .66) / .1))); } } const t = new T.DataTexture(new Uint8Array(d.buffer.slice(0)), 300, 360); t.colorSpace = T.SRGBColorSpace; t.magFilter = T.LinearFilter; t.minFilter = T.LinearMipmapLinearFilter; t.generateMipmaps = true; t.anisotropy = 4; t.needsUpdate = true; return { t, pelle: r.map((l) => Math.max(.02, lin(med(l) / 255))) };
  }); pronte.set(foto, p); if (pronte.size > 3) { const k = pronte.keys().next().value; pronte.get(k).then((z) => z.t.dispose()).catch(() => {}); pronte.delete(k); } return p;
}
/** Colore medio delle guance nella pelle del modello: il volto deve avere la stessa tinta del collo. */
function guance(M, geo, y) {
  const p = geo.attributes.position, uv = geo.attributes.uv, im = M.map && M.map.image, r = [[], [], []]; if (!uv || !im) return [.78, .6, .45]; const c = document.createElement('canvas'); c.width = c.height = 256; const x = c.getContext('2d', { willReadFrequently: true }); try { x.drawImage(im, 0, 0, 256, 256); const d = x.getImageData(0, 0, 256, 256).data; for (let i = 0; i < p.count; i++) { if (Math.abs(p.getY(i) - y) > .03 || p.getZ(i) < .03 || Math.abs(Math.abs(p.getX(i)) - .045) > .02) continue; const u = ((uv.getX(i) % 1) + 1) % 1, v = ((uv.getY(i) % 1) + 1) % 1, k = (Math.min(255, (M.map.flipY ? 1 - v : v) * 256 | 0) * 256 + Math.min(255, u * 256 | 0)) * 4; for (let q = 0; q < 3; q++) r[q].push(d[k + q]); } } catch (e) { return [.78, .6, .45]; } return r[0].length ? r.map((l) => lin(med(l) / 255)) : [.78, .6, .45];
}
/** Mette il volto sulla figura. Va chiamata subito dopo la creazione, prima di fondere i pezzi. */
export async function applicaVolto(T, G, foto, femminile) {
  let F; try { F = await carica(T, foto); } catch (e) { return false; } const Q = TESTA[femminile ? 'f' : 'm'], P = PUNTI, U = { uFoto: { value: F.t }, uTY: { value: Q.y }, uFY: { value: [P.mento, P.bocca, P.naso, P.occhi, P.fronte].map((v) => v / 360) }, uFX: { value: P.dx / 300 / Q.ox }, uGuad: { value: new T.Vector3(1, 1, 1) } }, via = [];
  G.f.root.traverse((m) => {
    if (!m.isMesh) return; const corpo = /^superhero/i.test(m.name), occhi = m.name === 'Eyes'; if (m.name === 'Eyebrows') { via.push(m); return; } if (!corpo && !occhi) return; const M = m.material; if (corpo) { const c = M.color, BASE = guance(M, m.geometry, Q.y[2] + .012); const L = F.pelle[0] * .3 + F.pelle[1] * .59 + F.pelle[2] * .11, e = Math.min(1.5, Math.max(.75, Math.min(.56, Math.max(.05, L * .92)) / L)); M.color.setRGB(...F.pelle.map((v, k) => Math.min(1.25, v * e / BASE[k]))); U.uGuad.value.setScalar(e); } if (occhi) { M.roughness = .35; proteggi(M); }
    const f = M.onBeforeCompile, k = M.customProgramCacheKey.bind(M); M.onBeforeCompile = (s, r) => {
      f.call(M, s, r); Object.assign(s.uniforms, U); if (occhi) { s.vertexShader = 'varying vec3 vP, vNn;\n' + s.vertexShader.replace('#include <begin_vertex>', '#include <begin_vertex>\n vP = position; vNn = normal;'); }
      s.fragmentShader = `uniform sampler2D uFoto; uniform float uTY[5], uFY[5], uFX; uniform vec3 uGuad; ${occhi ? 'varying vec3 vP, vNn;' : ''}\n` + s.fragmentShader.replace('#include <color_fragment>', `#include <color_fragment>
        if (vP.y > uTY[0] - .03 && vP.z > 0.) { float y = vP.y, v = uFY[0] + (uTY[0] - y) * 1.6; for (int i = 0; i < 4; i++) if (y >= uTY[i]) v = mix(uFY[i], uFY[i + 1], (y - uTY[i]) / (uTY[i + 1] - uTY[i]));
          vec2 u = vec2(.5 + vP.x * uFX, v), e = (u - vec2(.5, .487)) / vec2(.262, .352); float bordo = 1. - smoothstep(.72, 1.02, length(e)), k = bordo * ${occhi ? '1.' : 'smoothstep(.02, .42, normalize(vNn).z)'};
          vec4 ft = texture2D(uFoto, u); diffuseColor.rgb = mix(diffuseColor.rgb, ft.rgb * uGuad, k * smoothstep(.2, .9, ft.a)); }`);
    }; M.customProgramCacheKey = () => k() + 'volto' + (occhi ? 'o' : 'c'); M.needsUpdate = true;
  }); for (const m of via) m.removeFromParent(); G.volto = true; return true;
}

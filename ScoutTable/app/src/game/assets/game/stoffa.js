// ScoutTable Game — stoffa simulata: reti delle porte, retine dei canestri, bandierine e drappi.
// Ogni nodo ha massa e velocità, i fili tengono la lunghezza, la palla spinge davvero la maglia. © Roberto Di Flumeri
const K = 1e4;
export class Stoffa {
  /** geo: forma a riposo; o: {fissi(x, y, z) → vero se il nodo è legato, giri, freno, peso, vento, terra, sonno: secondi prima di fermarsi} */
  constructor(T, geo, o) {
    this.o = { giri: 4, freno: 1.2, peso: 9.8, vento: 0, terra: null, sonno: 3.5, ...o }; this.geo = geo; const P = geo.attributes.position, I = geo.index, m = new Map(), v = this.vi = new Uint16Array(P.count), q = [];
    for (let i = 0; i < P.count; i++) { const k = `${Math.round(P.getX(i) * K / 20)},${Math.round(P.getY(i) * K / 20)},${Math.round(P.getZ(i) * K / 20)}`; if (!m.has(k)) { m.set(k, q.length / 3); q.push(P.getX(i), P.getY(i), P.getZ(i)); } v[i] = m.get(k); }
    const n = this.n = q.length / 3; this.p = new Float32Array(q); this.r = this.p.slice(); this.s = new Float32Array(n * 3); this.q = this.p.slice(); this.w = new Float32Array(n); for (let i = 0; i < n; i++) this.w[i] = this.o.fissi(q[i * 3], q[i * 3 + 1], q[i * 3 + 2]) ? 0 : 1;
    const e = new Map(), a = (i, j) => { if (i === j) return; const k = i < j ? i * 65536 + j : j * 65536 + i; if (e.has(k)) return; const d = Math.hypot(q[i * 3] - q[j * 3], q[i * 3 + 1] - q[j * 3 + 1], q[i * 3 + 2] - q[j * 3 + 2]); if (this.w[i] + this.w[j] > 0) e.set(k, d); }; for (let i = 0; i < I.count; i += 3) { const x = v[I.getX(i)], y = v[I.getX(i + 1)], z = v[I.getX(i + 2)]; a(x, y); a(y, z); a(z, x); }
    this.f = new Uint16Array(e.size * 2); this.l = new Float32Array(e.size); let k = 0; for (const [c, d] of e) { this.f[k * 2] = c / 65536 | 0; this.f[k * 2 + 1] = c % 65536; this.l[k++] = d * (this.o.lasco || 1); }
    this.t = 0; this.sveglia = this.o.vento ? 1e9 : 1.2; P.setUsage(T.DynamicDrawUsage); geo.attributes.normal?.setUsage(T.DynamicDrawUsage);
  }
  /** Spinta improvvisa attorno a un punto (coordinate della stoffa). */
  spingi(x, y, z, vx, vy, vz, raggio = .7) { const { p, s, w } = this; for (let i = 0; i < this.n; i++) if (w[i]) { const d = (p[i * 3] - x) ** 2 + (p[i * 3 + 1] - y) ** 2 + (p[i * 3 + 2] - z) ** 2, k = Math.exp(-d / (raggio * raggio)); if (k > .01) { s[i * 3] += vx * k; s[i * 3 + 1] += vy * k; s[i * 3 + 2] += vz * k; } } this.sveglia = Math.max(this.sveglia, this.o.sonno); }
  /** palla: {a: prima, b: adesso, r} nelle coordinate della stoffa, oppure null. */
  passo(dt, palla) {
    this.t += dt; if (palla) { const g = this.scatola ??= this.cerca(), b = palla.b, m = palla.r + .35; if (b.x > g[0] - m && b.x < g[3] + m && b.y > g[1] - m && b.y < g[4] + m && b.z > g[2] - m && b.z < g[5] + m) this.sveglia = Math.max(this.sveglia, this.o.sonno); else palla = null; }
    if (this.sveglia <= 0 || dt <= 0) return false; this.sveglia -= dt; const pa = this.o.filo ? .0125 : .017, n = Math.min(this.o.filo ? 3 : 2, Math.ceil(dt / pa)), h = Math.min(.0167, dt / n); for (let i = 0; i < n; i++) this.sub(h, palla, i / n, (i + 1) / n); this.scrivi(); return true;
  }
  cerca() { const r = this.r, g = [1e9, 1e9, 1e9, -1e9, -1e9, -1e9]; for (let i = 0; i < r.length; i++) { const c = i % 3; if (r[i] < g[c]) g[c] = r[i]; if (r[i] > g[c + 3]) g[c + 3] = r[i]; } return g; }
  sub(h, B, k0, k1) {
    const { p, q, s, w, f, l, o } = this, n = this.n, fr = Math.exp(-o.freno * h), t = this.t; let bx = 0, by = 0, bz = 0, ux = 0, uy = 0, uz = 0, len = 0, R = 0; if (B) { const a = B.a, b = B.b; ux = b.x - a.x; uy = b.y - a.y; uz = b.z - a.z; bx = a.x + ux * k1; by = a.y + uy * k1; bz = a.z + uz * k1; len = Math.hypot(ux, uy, uz); R = B.r + .015; if (len > 1e-6) { ux /= len; uy /= len; uz /= len; } len *= k1 - k0; }
    for (let i = 0; i < n; i++) { const j = i * 3; q[j] = p[j]; q[j + 1] = p[j + 1]; q[j + 2] = p[j + 2]; if (!w[i]) continue; s[j + 1] -= o.peso * h; if (o.vento) { const g = Math.sin(t * 2.1 + p[j] * 1.7) * .5 + Math.sin(t * 5.3 + p[j + 1] * 4.1 + p[j] * 6.) * .35 + .75; s[j] += o.vento * g * h; s[j + 2] += o.vento * (Math.sin(t * 3.7 + p[j] * 7.3) * .7) * h; } s[j] *= fr; s[j + 1] *= fr; s[j + 2] *= fr; p[j] += s[j] * h; p[j + 1] += s[j + 1] * h; p[j + 2] += s[j + 2] * h; }
    for (let g = 0; g < o.giri; g++) {
      for (let e = 0; e < l.length; e++) { const a = f[e * 2], b = f[e * 2 + 1], i = a * 3, j = b * 3, dx = p[j] - p[i], dy = p[j + 1] - p[i + 1], dz = p[j + 2] - p[i + 2], d = Math.sqrt(dx * dx + dy * dy + dz * dz) || 1e-6, c = d - l[e]; if (o.filo && c < 0) continue; const k = c / d / (w[a] + w[b]) * (o.duro || 1), ka = k * w[a], kb = k * w[b]; p[i] += dx * ka; p[i + 1] += dy * ka; p[i + 2] += dz * ka; p[j] -= dx * kb; p[j + 1] -= dy * kb; p[j + 2] -= dz * kb; }
      if (B) for (let i = 0; i < n; i++) { if (!w[i]) continue; const j = i * 3; let dx = p[j] - bx, dy = p[j + 1] - by, dz = p[j + 2] - bz; const d2 = dx * dx + dy * dy + dz * dz; if (d2 < R * R && !o.infila) { const d = Math.sqrt(d2) || 1e-4, k = (R - d) / d; p[j] += dx * k; p[j + 1] += dy * k; p[j + 2] += dz * k; } else if (d2 < R * R) { const d = Math.hypot(dx, dz) || 1e-4, lim = Math.sqrt(Math.max(0, R * R - dy * dy)); if (d < lim) { p[j] += dx / d * (lim - d); p[j + 2] += dz / d * (lim - d); } p[j + 1] += uy * len * .18; } else if (!o.infila && len > .02) { const av = dx * ux + dy * uy + dz * uz; if (av < 0 && av > -len - R) { const lx = dx - ux * av, ly = dy - uy * av, lz = dz - uz * av, la = lx * lx + ly * ly + lz * lz; if (la < R * R) { const k = Math.sqrt(R * R - la) - av; p[j] += ux * k; p[j + 1] += uy * k; p[j + 2] += uz * k; } } } }
      if (o.terra != null) for (let i = 1; i < p.length; i += 3) if (p[i] < o.terra) p[i] = o.terra;
    }
    const lim = 26; for (let i = 0; i < n; i++) if (w[i]) { const j = i * 3; for (let c = 0; c < 3; c++) { let v = (p[j + c] - q[j + c]) / h; if (!(v > -1e3 && v < 1e3)) { p[j + c] = this.r[j + c]; v = 0; } s[j + c] = v > lim ? lim : v < -lim ? -lim : v; } }
  }
  scrivi() { const P = this.geo.attributes.position, a = P.array, { vi, p } = this; for (let i = 0; i < vi.length; i++) { const j = vi[i] * 3; a[i * 3] = p[j]; a[i * 3 + 1] = p[j + 1]; a[i * 3 + 2] = p[j + 2]; } P.needsUpdate = true; if (!this.o.filo || !(this.giroN = ((this.giroN || 0) + 1) % 6)) this.geo.computeVertexNormals(); }
}

/** Drappo appeso o bandiera: griglia di nodi pronta da simulare. o: {w, h, nx, ny, lato: 'sinistra' | 'alto', ...Stoffa} */
export function drappo(T, mat, o) {
  const g = new T.PlaneGeometry(o.w, o.h, o.nx || 10, o.ny || 7).translate(o.w / 2, -o.h / 2, 0), m = new T.Mesh(g, mat), e = .004, s = new Stoffa(T, g, { fissi: o.lato === 'alto' ? (x, y) => y > -e : (x) => x < e, freno: 1.4, peso: 5, giri: 5, ...o }); m.frustumCulled = false; return { m, s };
}

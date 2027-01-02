// ScoutTable Game — chi arbitra: segue il gioco senza intralciarlo, fischia, indica e mostra il cartellino.
// © Roberto Di Flumeri


export async function direttore(V, calcio) {
  const rgb = (h) => [1, 3, 5].map((i) => parseInt(h.slice(i, i + 2), 16)), lon = (a, b) => Math.hypot(...rgb(a).map((v, i) => v - rgb(b)[i])), col = ['#cfe83a', '#20242e', '#f0609a', '#62d2ea'].map((c) => [Math.min(...V.divise.map((d) => lon(c, d.maglia))), c]).sort((a, b) => b[0] - a[0])[0][1];
  const divisa = calcio ? { sport: 'calcio', disegno: 'unita', n: 0, maglia: col, altro: '#12151b', pantaloni: '#12151b', calze: '#12151b', testo: col } : { sport: 'calcio', disegno: 'unita', n: 0, maglia: '#8f98a6', altro: '#12151b', pantaloni: '#12151b', calze: '#12151b', testo: '#8f98a6' };
  const G = await V.persona({ nome: '', sport: 'calcio', club: '', femminile: false }, { pelle: 1.5, capelli: 'rasati', colore: '#2a2523', barba: 0, altezza: 181, numero: '', muscle: .3, belly: .04 }, divisa, 0, { stemma: null, mister: !calcio, scarpe: '#101216' });
  G.s = 2; return new Arbitro(V, G);
}
class Arbitro {
  constructor(V, G) {
    this.V = V; this.G = G; this.o = { x: 0, z: 0, v: 3 }; this.cmd = null; V.scena.add(G.g); const T = V.T, m = this.carta = new T.Mesh(new T.BoxGeometry(.078, .108, .004), new T.MeshStandardMaterial({ color: '#ffd21f', roughness: .5, emissive: '#ffd21f', emissiveIntensity: .35 })); m.visible = false; m.castShadow = true; m.position.set(0, .15, 0); G.f.bones.hand_r.add(m); V.postoArbitro(this.o); G.metti(this.o.x, this.o.z, 0);
  }
  /** Fischio: braccio in alto o indicazione, rivolto verso il punto del fallo. */
  fischia(posa, verso, t = 2.2) { const V = this.V, s = { x: verso.x, z: verso.z }; if (this.cmd && this.cmd.sta) { Object.assign(this.cmd, { posa: 'fischia', poi: posa, cambio: V.t + .45, smette: V.t + t }); return; } this.cmd = { posa: 'fischia', poi: posa, cambio: V.t + .45, fino: V.t + t, verso: s, vicino: V.basket ? 0 : 3.2 }; }
  /** Fermo in un punto finché non riparte il gioco. */
  fermo(p, verso, t = 60) { this.G.metti(p.x, p.z, Math.atan2(verso.x - p.x, verso.z - p.z)); this.cmd = { sta: p, verso, fino: this.V.t + t }; }
  cartellino(colore, verso) { this.carta.material.color.set(colore); this.carta.material.emissive.set(colore); this.cmd = { posa: 'manoSu', carta: true, fino: this.V.t + 2.6, verso, vicino: 1.5, corri: 6.5 }; }
  libera() { this.cmd = null; }
  passo(dt) {
    const V = this.V, G = this.G, o = this.o, vis = !V.inScena && !V.coppaInScena; G.g.visible = vis; if (!vis) return; let c = this.cmd; if (c && V.t > c.fino) c = this.cmd = null; V.postoArbitro(o); let verso = V.p, posa = null; o.guarda = null;
    if (c) { verso = c.verso; posa = c.smette && V.t > c.smette ? null : c.cambio && V.t > c.cambio ? c.poi : c.posa; if (c.sta) { o.x = c.sta.x; o.z = c.sta.z; } else if (c.vicino) { const dx = G.pos.x - verso.x, dz = G.pos.z - verso.z, l = Math.hypot(dx, dz) || 1; if (l > c.vicino) { o.x = verso.x + dx / l * c.vicino; o.z = verso.z + dz / l * c.vicino; o.v = c.corri || 5; } else { o.x = G.pos.x; o.z = G.pos.z; } } else { o.x = G.pos.x; o.z = G.pos.z; } }
    if (V.taglioCam && !c) G.metti(o.x, o.z, Math.atan2(verso.x - o.x, verso.z - o.z));
    // gira al largo da chi gioca
    let x = o.x, z = o.z; for (const Q of V.g) { const dx = G.pos.x - Q.pos.x, dz = G.pos.z - Q.pos.z, l = Math.hypot(dx, dz); if (l < 1.5 && l > .01 && !(c && c.vicino)) { x += dx / l * (1.5 - l) * 2; z += dz / l * (1.5 - l) * 2; } }
    const d = Math.hypot(x - G.pos.x, z - G.pos.z); if (d > (this.va ? .3 : 1.4) || (c && d > .3)) { this.va = true; G.verso(x, z, d > 6 ? Math.max(o.v, 5.4) : d > 2.5 ? Math.min(o.v, 4) : 1.7, dt, 7); } else { this.va = false; G.vx *= .86; G.vz *= .86; }
    G.guardaVerso(verso.x, verso.z); G.preciso = !!c; const pronto = !c || !c.carta || d < .8; G.stile(posa && pronto ? posa : null); this.carta.visible = !!(c && c.carta && pronto && G.posaK > .5); const q = V.cam.position; this.att = (this.att || 0) + dt; if (!c && (this.n = (this.n || 0) + 1) % (G.fuori ? 5 : 2)) { G.pos.x += G.vx * dt; G.pos.z += G.vz * dt; G.g.position.x = G.pos.x; G.g.position.z = G.pos.z; this.gia = true; return; } const da = this.att; this.att = 0; if (this.gia) { G.pos.x += G.vx * dt; G.pos.z += G.vz * dt; } G.aggiorna(da, Math.hypot(G.pos.x - q.x, G.pos.z - q.z) > 70, this.gia); this.gia = false;
  }
  togli() { this.carta.geometry.dispose(); this.carta.material.dispose(); this.G.togli(); }
}

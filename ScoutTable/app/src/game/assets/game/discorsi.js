// ScoutTable Game — che cosa dice chi allena: frasi scelte da ciò che è successo davvero nella partita fino a quel momento.
// © Roberto Di Flumeri
const orario = (s) => `${Math.max(0, s) / 60 | 0}:${String(Math.max(0, s) % 60 | 0).padStart(2, '0')}`, lato = (z) => (z > 0 ? 'destra' : 'sinistra');
/** Conta tiri, palle perse, punti e cartellini negli eventi già giocati. */
function conta(E, n) {
  const S = [0, 1].map(() => ({ t2: 0, m2: 0, t3: 0, m3: 0, perse: 0, off: 0, tiri: 0, porta: 0, poss: 0, angoli: 0, p: {}, gol: {}, gialli: [], falli: {} }));
  for (let i = 0; i < n; i++) { const e = E[i]; if (e.tipo !== 'azione' || e.serie) continue; const a = S[e.sq], b = S[1 - e.sq]; a.poss += e.dur || 0;
    if (e.fine === 'tiro') { a.tiri++; if (e.esito === 'gol' || e.esito === 'parata') a.porta++; if (e.esito === 'gol') a.gol[e.tiratore] = (a.gol[e.tiratore] || 0) + 1; if (e.q) { if (!e.fallo || e.dentro) a[e.tre ? 't3' : 't2']++; if (e.dentro) { a[e.tre ? 'm3' : 'm2']++; a.p[e.tiratore] = (a.p[e.tiratore] || 0) + (e.tre ? 3 : 2); } if (e.liberi) a.p[e.lunetta] = (a.p[e.lunetta] || 0) + e.liberi.filter(Boolean).length; if (e.fallo) b.falli[e.falloDi] = (b.falli[e.falloDi] || 0) + 1; if (e.rimb && e.rimb.off) S[e.rimb.s].off++; } } else if (e.q) a.perse++;
    if (e.poi && e.poi.inizio === 'corner') a.angoli++; if (e.cartellino === 'giallo') b.gialli.push(e.falloDi); }
  return S;
}
const primo = (o) => { const l = Object.entries(o).sort((a, b) => b[1] - a[1])[0]; return l ? { i: +l[0], v: l[1] } : null; };
/** La frase più importante non ancora detta a questa squadra. */
function scegli(V, s, L) { const d = (V.detti ??= [new Set(), new Set()])[s], x = L.filter((q) => q && !d.has(q[0])).sort((a, b) => b[1] - a[1])[0] || L.filter(Boolean)[0]; if (!x) return null; d.add(x[0]); return x[2]; }

/** L'azione che la squadra giocherà davvero alla ripresa: è quella che finisce sulla lavagnetta. */
export function schema(V, e, s) {
  const E = V.sim.eventi, i = E.indexOf(e), n = E.slice(i + 1, i + 9).find((x) => x.tipo === 'azione' && x.sq === s), five = (e.campo || E.slice(i).find((x) => x.campo)?.campo || V.sim.quintetti)[s]; if (n && n.fine === 'tiro' && five.includes(n.tiratore)) { const as = n.assist != null && five.includes(n.assist) ? n.assist : null; return { five, tir: n.tiratore, as, ang: n.ang, dist: n.dist, modo: n.modo, tre: n.tre }; }
  const p = five.slice().sort((a, b) => V.squadre[s].giocatori[b].pti - V.squadre[s].giocatori[a].pti); return { five, tir: p[0], as: five.find((x) => x !== p[0]), ang: .4, dist: 4.6, modo: 'tiro', tre: false };
}
/** Le frasi di una pausa di basket: [{t, dove}], dove indica l'inquadratura. */
export function parlaBasket(V, e, s, sc) {
  const S = conta(V.sim.eventi, V.sim.eventi.indexOf(e)), a = S[s], b = S[1 - s], N = V.ui.nome, d = e.P[s] - e.P[1 - s], tutti = V.squadre[s].femminile ? 'ragazze' : 'ragazzi', L = [], tb = primo(b.p), ta = primo(a.p), fal = Object.entries(a.falli).map(([i, v]) => ({ i: +i, v })).filter((x) => sc.five.includes(x.i)).sort((x, y) => y.v - x.v)[0], lim = V.sim.Q >= 720 ? 6 : 5, pc = (m, t) => Math.round(m / t * 100);
  const stato = d === 0 ? 'Siamo pari' : d > 0 ? `Siamo avanti di ${d}` : `Siamo sotto di ${-d}`;
  const apre = e.motivo === 'parziale' ? `Ci hanno fatto ${e.subito} a 0. Adesso respirate: si riparte dalla difesa.` : e.motivo === 'finale' ? `${stato}, mancano ${orario(e.clock)}. ${d < 0 ? 'C’è tempo: una cosa alla volta.' : 'Testa fredda e niente falli inutili.'}` : e.motivo === 'distacco' ? `${stato}: non si recupera tutto in un’azione. Un possesso per volta, ${tutti}.` : e.motivo === 'fiato' ? `Bevete e ascoltate. ${stato}, il ritmo lo decidiamo noi.` : e.q >= 4 ? 'Cinque minuti in più: li vince chi ha ancora voglia di correre.' : `${stato} dopo ${e.q === 1 ? 'un quarto' : e.q === 2 ? 'metà partita' : 'tre quarti'}. ${d < 0 ? 'La partita è lunga, ma serve più intensità.' : 'Bene così, ma non è ancora finita.'}`;
  L.push({ t: apre, dove: 'coach' });
  const nota = scegli(V, s, [
    fal && fal.v >= lim - 2 && ['f' + fal.i, 9, `${N(s, fal.i)}, hai ${fal.v} falli: difendi con le gambe, non con le mani.`],
    tb && tb.v >= 8 && ['m' + tb.i, 4 + tb.v * .22, `${N(1 - s, tb.i)} ha già ${tb.v} punti: appena mette palla a terra, raddoppiamo.`],
    a.perse >= 5 && a.perse > b.perse && ['perse' + (a.perse / 5 | 0), 4 + (a.perse - b.perse) * .7, `Già ${a.perse} palle perse: due mani sul pallone e passaggi semplici.`],
    a.t3 >= 7 && a.m3 / a.t3 < .27 && ['tre', 5.5, `Da tre siamo ${a.m3} su ${a.t3}: smettiamo di accontentarci, attaccate il ferro.`],
    b.off >= 4 && b.off > a.off && ['rimb', 5 + (b.off - a.off) * .4, `Gli abbiamo lasciato ${b.off} rimbalzi in attacco: tagliafuori tutti, anche i piccoli.`],
    b.t3 >= 6 && b.m3 / b.t3 > .42 && ['loro3', 6, `Tirano da tre con il ${pc(b.m3, b.t3)}%: uscite forti sui tiratori.`],
    ta && ta.v >= 8 && ['nostro' + ta.i, 3 + ta.v * .15, `${N(s, ta.i)} è in serata, ${ta.v} punti: cerchiamo i suoi blocchi.`],
    ['difesa', 1, 'In difesa parlate: chi aiuta chiama, chi è lontano ruota.'], ['ritmo', .8, 'Quando rubiamo palla, correre subito. Non lasciamoli schierare.'], ['pazienza', .7, 'Muoviamo la palla: un passaggio in più e il tiro è libero.'],
  ]); if (nota) L.push({ t: nota, dove: 'squadra' });
  const T = N(s, sc.tir), A = sc.as != null ? N(s, sc.as) : null, z = Math.abs(sc.ang) > 1.15 ? `dall’angolo a ${lato(sc.ang)}` : Math.abs(sc.ang) < .3 ? 'da davanti' : `da ${lato(sc.ang)}`;
  L.push({ t: sc.modo === 'schiacciata' ? `Guardate qui: ${A ? `${A} penetra e alza la palla, ` : ''}${T} taglia e va sopra il ferro.` : sc.modo === 'entrata' ? `Guardate qui: ${A ? `palla da ${A}, ` : 'spazio per l’uno contro uno, '}${T} attacca il canestro.` : sc.modo === 'gancio' ? `Guardate qui: palla dentro a ${T}, spalle a canestro. Gli altri larghi.` : `Guardate qui: ${A ? `${A} con la palla, ` : ''}${T} esce dal blocco e tira ${sc.tre ? 'da tre ' : ''}${z}.`, dove: 'lavagna' });
  L.push({ t: `Mani al centro! Uno, due, tre… ${V.squadre[s].nome}!`, dove: 'insieme' }); return L;
}
/** Il piano per il secondo tempo, dal risultato e dai numeri: decide frecce e parole. */
export function parlaCalcio(V, e, s) {
  const S = conta(V.sim.eventi, V.sim.eventi.indexOf(e)), a = S[s], b = S[1 - s], N = V.ui.nome, d = e.P[s] - e.P[1 - s], poss = Math.round(a.poss / (a.poss + b.poss || 1) * 100), L = [], tb = primo(b.gol), ta = primo(a.gol), inCampo = new Set(V.di(s).map((G) => G.i)), am = a.gialli.find((i) => inCampo.has(i)), ris = `${Math.max(...e.P)} a ${Math.min(...e.P)}`, tutti = V.squadre[s].femminile ? 'ragazze' : 'ragazzi';
  const piano = d < 0 ? (a.tiri < b.tiri ? 'pressing' : 'fasce') : d > 0 ? (d > 1 || poss >= 50 ? 'possesso' : 'ripartenza') : poss < 46 ? 'pressing' : 'fasce';
  L.push({ t: d < 0 ? (d < -1 ? `Sotto ${ris}. Testa alta, ${tutti}: il prossimo gol riapre tutto.` : `Sotto ${ris}, ma siamo dentro la partita. Un episodio e la giriamo.`) : d > 0 ? `Avanti ${ris}: bravi, ma il secondo tempo riparte da zero.`.replace('bravi', V.squadre[s].femminile ? 'brave' : 'bravi') : `${e.P[0] ? `Pari, ${e.P[s]} a ${e.P[1 - s]}` : 'Zero a zero'}: la decidiamo noi nel secondo tempo.`, dove: 'mister' });
  const nota = scegli(V, s, [
    tb && ['m' + tb.i, 5 + tb.v * 2, `${N(1 - s, tb.i)} ci ha ${tb.v > 1 ? `segnato ${tb.v} gol` : 'già fatto male'}: mai solo in area, sempre un uomo addosso.`],
    am != null && ['g' + am, 6, `${N(s, am)}, sei già sul taccuino dell’arbitro: niente scivolate.`],
    a.tiri >= 5 && a.porta / a.tiri < .34 && ['mira', 5.5, `${a.tiri} tiri e ${a.porta === 1 ? 'uno solo' : a.porta || 'nessuno'} in porta: calma, scegliete l’angolo.`],
    a.tiri <= 3 && ['poco', 5, `Abbiamo tirato ${a.tiri === 1 ? 'una volta' : a.tiri ? a.tiri + ' volte' : 'zero volte'}: serve più gente in area.`],
    poss < 44 && ['palla', 4.5, `Palla nostra solo il ${poss}%: più vicini, così la riprendiamo subito.`],
    ta && ['n' + ta.i, 4, `${N(s, ta.i)} sta trovando spazio: appena recuperiamo, cercatelo subito.`.replace('cercatelo', V.squadre[s].femminile ? 'cercatela' : 'cercatelo')],
    ['voce', 1, 'Voglio sentirvi parlare: la linea si alza e si abbassa insieme.'],
  ]); if (nota) L.push({ t: nota, dove: 'squadra' });
  L.push({ t: { pressing: 'Guardate la lavagna: li andiamo a prendere alti, tutta la squadra dieci metri più avanti.', fasce: 'Guardate la lavagna: allarghiamo il gioco, i terzini salgono e si crossa.', possesso: 'Guardate la lavagna: facciamo girare la palla, li facciamo correre a vuoto.', ripartenza: 'Guardate la lavagna: linee strette, si recupera e si riparte in verticale.' }[piano], dove: 'lavagna' });
  const c = (e.cambiIn || []).filter((x) => x.sq === s); if (c.length) L.push({ t: c.length > 1 ? `Due cambi: dentro ${c.map((x) => N(s, x.entra)).join(' e ')}. Fuori ${c.map((x) => N(s, x.esce)).join(' e ')}, bel lavoro.` : `Un cambio: dentro ${N(s, c[0].entra)}, fuori ${N(s, c[0].esce)}. Bel lavoro.`, dove: 'squadra', cambi: c });
  L.push({ t: `Quarantacinque minuti insieme. Forza ${V.squadre[s].nome}!`, dove: 'insieme' }); return { L, piano };
}

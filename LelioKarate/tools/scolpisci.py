# Scultore dei personaggi di Lelio Karate e Saverio Parkour: forme morbide fuse insieme, trasformate in una maglia con ossa,
# colori e ombre di contatto. MESHOPT=cartella con il pacchetto npm meshoptimizer; python scolpisci.py cartella_uscita [lelio maestro saverio]   © Roberto Di Flumeri
import sys, json, os, subprocess, numpy as np
from PIL import Image, ImageDraw
OUT = sys.argv[1]; CHI = sys.argv[2:] or ['lelio', 'maestro', 'saverio']
A3 = lambda *v: np.array(v, float); G = np.pi / 180; lerp = lambda a, b, t: a + (b - a) * t
ss = lambda a, b, x: (lambda t: t * t * (3 - 2 * t))(np.clip((x - a) / (b - a), 0, 1))
def smin(a, b, k): h = np.clip(.5 + .5 * (b - a) / k, 0, 1); return b * (1 - h) + a * h - k * h * (1 - h)
def smax(a, b, k): return -smin(-a, -b, k)
def cap(P, a, b, r0, r1=None, sx=1, sz=1):  # capsula conica
    a, b = np.asarray(a, float), np.asarray(b, float); r1 = r0 if r1 is None else r1; d = b - a; t = np.clip(((P - a) @ d) / max(d @ d, 1e-9), 0, 1); q = P - a - t[:, None] * d; return np.sqrt((q[:, 0] / sx) ** 2 + q[:, 1] ** 2 + (q[:, 2] / sz) ** 2) * min(sx, sz, 1) - lerp(r0, r1, t) * min(sx, sz, 1)
def ell(P, c, r): r = np.asarray(r, float); q = (P - np.asarray(c, float)); k = np.linalg.norm(q / r, axis=1); g = np.linalg.norm(q / r ** 2, axis=1); return k * (k - 1) / np.maximum(g, 1e-6)
def box(P, c, h, r): q = abs(P - np.asarray(c, float)) - (np.asarray(h, float) - r); return np.linalg.norm(np.maximum(q, 0), axis=1) + np.minimum(q.max(1), 0) - r
def poli(P, pts):  # distanza da una spezzata, con il parametro 0-1
    pts = np.asarray(pts, float); bd = np.full(len(P), 9.); bt = np.zeros(len(P)); n = len(pts) - 1
    for i in range(n):
        d = pts[i + 1] - pts[i]; t = np.clip(((P - pts[i]) @ d) / (d @ d), 0, 1); q = np.linalg.norm(P - pts[i] - t[:, None] * d, axis=1); m = q < bd; bd[m] = q[m]; bt[m] = (i + t[m]) / n
    return bd, bt
def curva(ys, vs):  # profilo liscio
    Y = np.linspace(min(ys) - .1, max(ys) + .1, 600); v = np.interp(Y, ys, vs); k = np.exp(-np.linspace(-2.5, 2.5, 41) ** 2); k /= k.sum(); v = np.convolve(np.pad(v, 20, 'edge'), k, 'valid'); return lambda y: np.interp(y, Y, v)
def piega(P, d, f, a, w=1.7, s=0., e=(3, 5, 4)): f = f * .62; w = w * 1.7; d = np.asarray(d, float); u = P @ d * f + w * np.sin(P @ np.asarray(e, float) * 3.3 + s) + s; z = .35 + .65 * np.sin(P @ A3(11, 9, -13) + 2 * s) ** 2; return a * 1.35 * z * (np.sqrt(np.sin(u) ** 2 + .03) - .65)
def spline(p, n=40): p = np.asarray(p, float); q = np.vstack([2 * p[0] - p[1], p, 2 * p[-1] - p[-2]]); o = []; m = len(p) - 1; 
def rete(f, lo, hi, h):  # superficie di livello zero: reti di superficie, poi proiezione esatta
    lo, hi = np.asarray(lo, float), np.asarray(hi, float); n = np.ceil((hi - lo) / h).astype(int) + 1; ax = [lo[i] + np.arange(n[i]) * h for i in range(3)]; D = np.empty(n, np.float32); Y, Z = np.meshgrid(ax[1], ax[2], indexing='ij')
    for i in range(0, n[0], 8):
        xs = ax[0][i:i + 8]; P = np.stack([np.repeat(xs, Y.size), np.tile(Y.ravel(), len(xs)), np.tile(Z.ravel(), len(xs))], 1); D[i:i + 8] = f(P).reshape(len(xs), n[1], n[2])
    S = D < 0; c = np.zeros(n - 1, int)
    for a in (0, 1):
        for b in (0, 1):
            for d in (0, 1): c += S[a:n[0] - 1 + a, b:n[1] - 1 + b, d:n[2] - 1 + d]
    act = (c > 0) & (c < 8); idx = -np.ones(n - 1, int); I = np.argwhere(act); idx[act] = np.arange(len(I)); V = np.zeros((len(I), 3)); K = np.zeros(len(I))
    for ax_ in range(3):
        for a in (0, 1):
            for b in (0, 1):
                o0 = np.zeros(3, int); o0[(ax_ + 1) % 3] = a; o0[(ax_ + 2) % 3] = b; o1 = o0.copy(); o1[ax_] = 1; p, q = I + o0, I + o1; d0, d1 = D[tuple(p.T)], D[tuple(q.T)]; m = (d0 < 0) != (d1 < 0); t = np.where(m, d0 / np.where(m, d0 - d1, 1), 0); v = p.astype(float); v[:, ax_] += t; V[m] += v[m]; K[m] += 1
    V = lo + V / K[:, None] * h; F = []
    for ax_ in range(3):
        u, w = (ax_ + 1) % 3, (ax_ + 2) % 3; s0 = [slice(None)] * 3; s1 = [slice(None)] * 3; s0[ax_] = slice(0, -1); s1[ax_] = slice(1, None); X = S[tuple(s0)] != S[tuple(s1)]; E = np.argwhere(X); E = E[(E[:, u] > 0) & (E[:, w] > 0) & (E[:, u] < n[u] - 1) & (E[:, w] < n[w] - 1)]; ins = S[tuple(E.T)]
        def at(du, dw): q = E.copy(); q[:, u] -= du; q[:, w] -= dw; return idx[tuple(q.T)]
        a, b, c_, d = at(1, 1), at(0, 1), at(0, 0), at(1, 0); Q = np.stack([a, b, c_, d], 1); Q[~ins] = Q[~ins][:, ::-1]; F.append(Q)
    Q = np.vstack(F); g = lambda P: np.stack([f(P + e) - f(P - e) for e in np.eye(3) * h * .35], 1) / (h * .7)
    for _ in range(3): q = g(V); l = np.maximum((q * q).sum(1), .2); st = f(V) / l; V -= q * np.clip(st, -h, h)[:, None] * .8
    N_ = g(V); N_ /= np.maximum(np.linalg.norm(N_, axis=1), 1e-6)[:, None]
    d0 = np.linalg.norm(V[Q[:, 0]] - V[Q[:, 2]], axis=1); d1 = np.linalg.norm(V[Q[:, 1]] - V[Q[:, 3]], axis=1); m = d0 <= d1; T = np.vstack([Q[m][:, [0, 1, 2]], Q[m][:, [0, 2, 3]], Q[~m][:, [0, 1, 3]], Q[~m][:, [1, 2, 3]]])
    return V, N_, T
RGB = lambda s: A3(*[int(s[i:i + 2], 16) for i in (1, 3, 5)]) / 255
OSSA = ['bacino', 'torso', 'collo', 'capo', 'bL', 'gL', 'pL', 'bR', 'gR', 'pR', 'cL', 'kL', 'fL', 'cR', 'kR', 'fR', 'cap1', 'cap-1']; OI = {n: i for i, n in enumerate(OSSA)}

def snellisci(v, n, c, t, quanti, err):
    f = f'{OUT}/_tmp'; open(f, 'wb').write(np.array([len(v), len(t), quanti], '<u4').tobytes() + np.array([err], '<f4').tobytes() + np.hstack([v, n, c]).astype('<f4').tobytes() + t.astype('<u4').tobytes())
    subprocess.run(['node', os.path.join(os.path.dirname(os.path.abspath(__file__)), 'semplifica.mjs'), os.environ['MESHOPT'], f, f + 'o'], check=True); t = np.fromfile(f + 'o', '<u4').reshape(-1, 3).astype(int); u, i = np.unique(t, return_inverse=True); [os.remove(f + x) for x in ('', 'o')]; return v[u], n[u], c[u], i.reshape(-1, 3)
def misure(n):
    if n == 'lelio': m = dict(lt=.205, ls=.2, bt=.165, bs=.155, tor=.33, sh=.140, hx=.072, q=1., testa=1.05, hy=.186, tx=1., tz=1., mano=1.22)
    if n == 'saverio': m = dict(lt=.245, ls=.235, bt=.175, bs=.165, tor=.335, sh=.132, hx=.062, q=.9, testa=.88, hy=.172, tx=.9, tz=.92, mano=1.12)
    if n == 'maestro': m = dict(lt=.30, ls=.30, bt=.205, bs=.19, tor=.41, sh=.205, hx=.09, q=1.3, testa=.88, hy=.170, tx=1.45, tz=1.34, mano=1.5)
    return m
class Corpo:
    def __init__(s, n):
        s.n = n; s.m = m = misure(n); s.ad = n == 'maestro'; s.gi = n != 'saverio'; s.hip = m['lt'] + m['ls'] + .06; s.T = A3(0, s.hip + .03, 0); s.BR, s.GA = 52, 7; s.parti = []
        s.H = s.T + A3(0, m['tor'] + .025 + m['hy'], .012); s.S = {}; 
        for k, sg in (('L', 1), ('R', -1)):
            J = s.T + A3(sg * m['sh'], m['tor'] - .075, 0); a = sg * s.BR * G; d = A3(np.sin(a), -np.cos(a), 0); s.S['b' + k] = (J, a); s.S['g' + k] = (J + d * m['bt'], a); s.S['p' + k] = (J + d * (m['bt'] + m['bs']), a)
            J = A3(sg * m['hx'], s.hip, 0); a = sg * s.GA * G; d = A3(np.sin(a), -np.cos(a), 0); s.S['c' + k] = (J, a); s.S['k' + k] = (J + d * m['lt'], a); s.S['f' + k] = (J + d * (m['lt'] + m['ls']), a)
    def loc(s, P, o): J, a = s.S[o]; q = P - J; c, n = np.cos(a), np.sin(a); return np.stack([q[:, 0] * c + q[:, 1] * n, -q[:, 0] * n + q[:, 1] * c, q[:, 2]], 1)
    def mon(s, P, o): J, a = s.S[o]; c, n = np.cos(a), np.sin(a); return np.stack([P[:, 0] * c - P[:, 1] * n, P[:, 0] * n + P[:, 1] * c, P[:, 2]], 1) + J
    # --- profilo del busto: y dal bacino al collo, raggi larghezza e profondita'
    def prof(s, P, rx, rz): r = np.sqrt((P[:, 0] / rx) ** 2 + (P[:, 2] / rz) ** 2); return (r - 1) * np.minimum(rx, rz) * (r + .3) / (r * 1.0 + .3)
    # --- testa ---
    def cranio(s, P):
        if s.ad: d = ell(P, (0, .05, -.012), (.154, .158, .165)); d = smin(d, ell(P, (0, -.09, .012), (.130, .138, .135)), .06); d = smin(d, ell(P, (0, -.19, .06), (.062, .045, .06)), .05); return d
        v = s.n == 'saverio'; d = ell(P, (0, .032, -.012), (.186, .182, .188)); d = smin(d, ell(P, (0, -.085, .022), (.140 if v else .150, .118, .142)), .06)
        for g in (1, -1): d = smin(d, ell(P, (g * .082, -.085, .085), (.078, .07, .075)), .05)
        return smin(d, ell(P, (0, -.168, .085), (.05 if v else .058, .04, .052)), .05)
    def testa_(s, P):
        d = s.cranio(P); ex, ey = (.066, .012) if s.ad else (.083, -.015)
        for g in (1, -1):
            d = smax(d, -ell(P, (g * ex, ey + .004, .215 if not s.ad else .185), (.048, .042, .045)), .03); d = smin(d, ell(P, (g * ex, ey, .138 if not s.ad else .112), (.046, .044, .034)), .012)
            d = smin(d, cap(P, (g * (ex - .035), ey + .058, .165 if not s.ad else .14), (g * (ex + .04), ey + .055, .135 if not s.ad else .115), .016), .03)
            # orecchie
            k = .95 if s.ad else 1.34 if s.n == 'lelio' else 1.08; ga = g * (.62 if s.ad else .50); q = P - A3(g * (.190 if not s.ad else .153), -.028 if s.ad else -.040, -.008); c, n = np.cos(ga), np.sin(ga); q = np.stack([q[:, 0] * c + q[:, 2] * n, q[:, 1], -q[:, 0] * n + q[:, 2] * c], 1) / k; e = ell(q, (g * .012, 0, 0), (.019, .050, .034)); e = smax(e, -ell(q, (g * .030, .006, .004), (.018, .034, .021)), .010); e = smin(e, ell(q, (g * .016, -.036, .006), (.012, .014, .012)), .01); e = smin(e, ell(q, (g * .012, -.004, .018), (.010, .012, .008)), .008); d = smin(d, e * k, .014)
        if s.ad: d = smin(d, cap(P, (0, .01, .145), (0, -.045, .172), .014, .020), .024); d = smin(d, ell(P, (0, -.048, .168), (.024, .019, .022)), .01); [d := smin(d, ell(P, (g * .020, -.052, .156), (.013, .012, .014)), .008) for g in (1, -1)]
        else: d = smin(d, cap(P, (0, -.03, .165), (0, -.066, .186), .010, .015), .026); d = smin(d, ell(P, (0, -.070, .186), (.022, .0175, .020)), .012); [d := smin(d, ell(P, (g * .019, -.075, .178), (.012, .010, .012)), .008) for g in (1, -1)]
        by = -.106 if s.ad else -.14; d = smin(d, ell(P, (0, by, .135 if s.ad else .148), (.052, .030, .024)), .03); d = smax(d, -ell(P, (0, by - .034, .205 if not s.ad else .178), (.05, .012, .022)), .025); return d
    def pelle_testa(s, P):
        m = s.m; Q = (P - s.H) / m['testa']; d = s.testa_(Q) * m['testa']; T = P - s.T; q = m['q']; t = m['tor']; d = smin(d, cap(T, (0, t - .07, -.012), (0, t + .07, .0), .056 * q, .05 * q), .03); return d
    def petto(s, P):  # la pelle che si vede nello scollo
        T = P - s.T; d = s.busto(T) + .010; k = s.m['tor'] / .33; return smax(smax(d, -(T[:, 1] - .05), .01), abs(T[:, 0]) - .030 * s.m['tx'] - np.maximum(0, T[:, 1] - .165 * k) * .5 * s.m['tx'] / k, .004)
    def busto(s, T):
        m = s.m; k = m['tor'] / .33; y = T[:, 1] / k
        if not hasattr(s, 'rx'):
            ys = [-.2, -.14, -.05, .02, .09, .17, .23, .275, .305, .35]
            if s.ad: s.rx = curva(ys, [.140, .136, .125, .122, .126, .136, .138, .115, .078, .05]); s.rz = curva(ys, [.140, .134, .120, .117, .116, .112, .102, .086, .066, .05])
            elif s.gi: s.rx = curva(ys, [.172, .163, .142, .122, .124, .130, .128, .112, .084, .058]); s.rz = curva(ys, [.140, .134, .118, .104, .104, .103, .097, .086, .070, .057])
            else: s.rx = curva(ys, [.156, .154, .148, .132, .124, .128, .128, .112, .084, .056]); s.rz = curva(ys, [.132, .131, .126, .112, .104, .104, .098, .086, .070, .056])
        return s.prof(T, s.rx(y) * m['tx'], s.rz(y) * m['tz'])
    # --- kimono ---
    def giacca(s, P):
        m = s.m; q = m['q']; T = P - s.T; k = m['tor'] / .33; b = s.busto(T); sotto = -.155 * k; d = smax(b, T[:, 1] - m['tor'] - .002, .02); d = smax(d, sotto + .012 * np.cos(T[:, 0] * 22) - T[:, 1], .006)
        pp = piega(T, (.55, 1, 0), 62 / k, .0042 * q, 1.5, 1.) * ss(.02, .07, abs(T[:, 1] - .02)) + piega(T, (1, .25, .6), 58 / k, .0038 * q, 1.2, 2.) * ss(0, -.06, T[:, 1]); d = d + pp
        d = smax(d, -smax(b + .019 * q, T[:, 1] + .035, .01), .004)  # gonnellino cavo
        for g in (1, -1): x = g * T[:, 0]; d = smax(d, -smax(smax(abs(T[:, 2] + .01) - .006 - (-.06 - T[:, 1]) * .16, .07 - x, .004), T[:, 1] + .075 * k, .004), .004)
        for o in 'LR':
            L = s.loc(P, 'b' + o); l = m['bt'] + m['bs'] * .74; r0, r1 = (.048 if s.ad else .058) * q, .066 * q; t = np.clip(-L[:, 1] / l, 0, 1); a = cap(L, (0, .0, 0), (0, -l - .05, 0), r0, r1 * 1.05); el = np.exp(-((L[:, 1] + m['bt']) / .06) ** 2)
            a = a + piega(L, (.5, 1, .35), 78 / q ** .5, .0052 * q, 1.5, 3. + (o == 'L')) * (.35 + .65 * el) * ss(0, .25, t); a = smax(a, -l - L[:, 1], .005); a = smax(a, -smax(cap(L, (0, -l + .06, 0), (0, -l - .2, 0), r1 - .017 * q, r1 * 1.08), 0 * t - .01 - .0 - (-L[:, 1] - l + .09), .01), .004)
            d = smin(d, a, .045 * q * (1.3 if s.ad else 1))
        d = smax(d, -s.scollo(T), .006); w, top = s.baveri(T); return smin(d, w, .004)
    def scollo(s, T):  # apertura a V, poco profonda
        k = s.m['tor'] / .33; kx = s.m['tx']; y = T[:, 1]; yv = .165 * k; v = abs(T[:, 0] - .004) - (y - yv) * (.50 * kx / k) ; v = smax(v, -T[:, 2] - .005, .01); return smax(smax(v, -(s.busto(T) + .016), .004), -(y - yv), .004)
    def baveri(s, T):
        k = s.m['tor'] / .33; kx, kz = s.m['tx'], s.m['tz']; b = s.busto(T); W = .0185 * (1 + .25 * (kx - 1)); R = 9; top = None
        for g, al in ((-1, .0065), (1, .0125)):
            pts = [(0, .318 * k, -.072 * kz), (g * .040 * kx, .318 * k, -.056 * kz), (g * .066 * kx, .312 * k, -.012 * kz), (g * .066 * kx, .290 * k, .05 * kz), (g * .050 * kx, .250 * k, .092 * kz), (g * .004 * kx, .155 * k, .106 * kz), (-g * .050 * kx, .045 * k, .100 * kz), (-g * .078 * kx, -.03 * k, .102 * kz), (-g * .094 * kx, -.16 * k, .13 * kz)]
            pts = np.array(pts); tt = np.linspace(0, 1, len(pts)); u = np.linspace(0, 1, 33); sm = np.stack([np.interp(u, tt, pts[:, i]) for i in range(3)], 1); sm[1:-1] = (sm[:-2] + 2 * sm[1:-1] + sm[2:]) / 4
            dd, _ = poli(T * [1, 1, .55], sm * [1, 1, .55]); w = smax(dd - W, abs(b - al * .3) - al, .004); w = smax(w, -(T[:, 1] + .15 * k), .004); cu = .0016 * np.exp(-((dd - W * .55) / .0016) ** 2); w = w + cu; top = w if top is None else np.minimum(top + .0, w)
        return top, None
    def calzoni(s, P):
        m = s.m; q = m['q']; d = ell(P, (0, s.hip + .0, 0), (.128 * m['tx'] ** .8, .085 * q, .098 * m['tz'])); d = smax(d, P[:, 1] - s.hip - .045, .01); l = m['lt'] + m['ls'] * (.84 if s.gi else .93); fine = .066 if s.gi else .050
        for o in 'LR':
            L = s.loc(P, 'c' + o); t = -L[:, 1] / l; r0, r1 = .074 * q, fine * q; rk = (.064 if s.gi else .057) * q; kn = -m['lt']; a = np.where(L[:, 1] > kn, cap(L, (0, 0, 0), (0, kn, 0), r0, rk), cap(L, (0, kn, 0), (0, -l - .04, 0), rk, r1)); gin = np.exp(-((L[:, 1] - kn) / .05) ** 2); cav = ss(.72, 1, t)
            a = a + piega(L, (.45, 1, .3), 66 / q ** .5, .0052 * q, 1.6, 1. + 2 * (o == 'L')) * (.3 + .5 * gin + (.9 if not s.gi else .55) * cav) * ss(.05, .3, t); a = smax(a, -l - L[:, 1], .006)
            if s.gi: a = smax(a, -smax(cap(L, (0, -l + .05, 0), (0, -l - .2, 0), r1 - .017 * q), -L[:, 1] * 0 - (-L[:, 1] - l + .07), .01), .004)
            d = smin(d, a, .03)
        return d
    def cintura(s, P):
        T = P - s.T; k = s.m['tor'] / .33; q = s.m['q'] ** .5; yb = .012; b = s.busto(T); d = smax(abs(b - .006) - .0085, abs(T[:, 1] - yb - .0) - .0195 * q, .006); d = d + .0012 * np.cos((T[:, 1] - yb) * 900) * .6; z = s.rz(yb / k) * s.m['tz'] + .016; kn = ell(T - A3(0, yb, z), (0, 0, 0), (.027 * q, .025 * q, .017 * q)); kn = smax(kn, -(abs((T[:, 0] * .8 + (T[:, 1] - yb)) - .0) - .002), .006); return smin(d, kn, .005)
    def capo_cintura(s, P, g):
        T = P - s.T; q = s.m['q'] ** .5; L_ = .150 if not s.ad else .25; z = s.rz(.012) * s.m['tz'] + .016; a = A3(g * .010, .006, z + .004); d = A3(g * .36, -1, .18 if not s.ad else .1); d /= np.linalg.norm(d); w = T - a; t = w @ d; l = w - t[:, None] * d; x = l[:, 0]; zz = l[:, 2] + .004 * np.sin(t * 40 + g); r = smax(smax(abs(x) - .0165 * q, abs(zz) - .0048, .003), smax(-t, t - L_, .002), .002); return r
    # --- mani e piedi ---
    def pugno(s, P, o):
        g = 1 if o == 'L' else -1; k = s.m['mano']; L = s.loc(P, 'p' + o) / k; L = L * [g, 1, 1]  # x positivo = fuori, palmo verso dentro
        d = ell(L, (.004, -.022, 0), (.0195, .027, .033)); d = smin(d, cap(L, (0, .035, 0), (0, -.005, 0), .0195, .021), .012)
        for i in range(4):
            z = .0255 - i * .0165; r = .0118 - (.0012 if i == 3 else 0); y = -.050 + (.003 if i in (0, 3) else 0); f = cap(L, (.012, y + .006, z), (-.012, y - .001, z * .97), r); f = smin(f, cap(L, (-.014, y, z * .97), (-.0185, y + .022, z * .95), r * .98), .004); f = smin(f, cap(L, (-.0185, y + .022, z * .95), (-.006, y + .027, z * .95), r * .9), .004); d = smin(d, f, .0045)
        t = cap(L, (.002, -.008, .030), (-.013, -.024, .037), .0125, .0120); t = smin(t, cap(L, (-.013, -.024, .037), (-.0300, -.038, .016), .0115, .0100), .006); return smin(d, t, .005) * k
    def aperta(s, P, o):
        g = 1 if o == 'L' else -1; k = s.m['mano']; L = s.loc(P, 'p' + o) / k; L = L * [g, 1, 1]; d = ell(L, (.0, -.026, 0), (.0145, .030, .031)); d = smin(d, cap(L, (0, .03, 0), (0, -.01, 0), .0175, .018), .012)
        for i in range(4):
            z = .0235 - i * .0155; l = [.030, .035, .032, .024][i]; f = cap(L, (.002, -.046, z), (-.002, -.050 - l * .55, z * 1.15), .0094, .0090); f = smin(f, cap(L, (-.002, -.050 - l * .55, z * 1.15), (-.012, -.050 - l, z * 1.15), .0088, .0080), .004); d = smin(d, f, .005)
        t = cap(L, (-.002, -.010, .024), (-.010, -.030, .043), .0112, .0100); t = smin(t, cap(L, (-.010, -.030, .043), (-.014, -.048, .046), .0095, .0085), .005); return smin(d, t, .007) * k
    def piede(s, P, o):
        g = 1 if o == 'L' else -1; k = s.m['q']; L = s.loc(P, 'f' + o) / k; a = s.GA * G; c, n = np.cos(-a * g), np.sin(-a * g); L = np.stack([L[:, 0] * c + L[:, 1] * n, -L[:, 0] * n + L[:, 1] * c, L[:, 2]], 1) * [g, 1, 1]; b = -.060 / k if not s.ad else -.046
        d = cap(L, (0, .06, -.006), (0, -.01, -.006), .026, .029); d = smin(d, ell(L, (0, b + .030, -.016), (.031, .031, .034)), .02); d = smin(d, cap(L, (0, b + .034, .01), (.002, b + .018, .070), .028, .021, 1.28), .02)
        for i in range(5): z = .098 - i * i * .0017; x = -.021 + i * .0118; r = .0128 if i == 0 else .0092 - i * .0005; d = smin(d, cap(L, (x * .95, b + .013, z - .020), (x, b + .010, z), r), .0045)
        return smax(d, b + .002 - L[:, 1], .004) * k
    # --- vestiti di Saverio ---
    def maglia(s, P): T = P - s.T; d = s.busto(T) + .008; d = smax(d, T[:, 1] - .315, .006); d = smax(d, -.055 - T[:, 1], .01); d = d + piega(T, (.5, 1, 0), 46, .0026, 2.2, .6); d = smax(d, smax(abs(T[:, 0]) - .066 - .02 * ss(.2, .28, T[:, 1]), -T[:, 2] - .01 - ss(.24, .28, T[:, 1]), .01), .004); r, _ = poli(T, [(.055 * np.cos(a), .300 + .012 * -np.sin(a), .004 + .060 * np.sin(a)) for a in np.linspace(0, 2 * np.pi, 25)]); d = smax(d, -cap(T, (0, .30, .004), (0, .4, .004), .050), .004); return smin(d, r - .0115, .004)
    def felpa(s, P):
        m = s.m; q = m['q']; T = P - s.T; b = s.busto(T) - .011; x, y = T[:, 0], T[:, 1]; d = smax(b, y - .315, .012); d = smax(d, -.088 - y, .01); d = d + piega(T, (.5, 1, .2), 64, .0045, 1.6, 1.1) * ss(-.05, .0, y); d = d - .004 * np.exp(-((y + .072) / .02) ** 2) + .0022 * np.sin(np.arctan2(x, T[:, 2]) * 60) * (y < -.052) * .7
        ap = .046 + .030 * ss(.10, .30, y) + .022 * ss(.06, -.08, y); front = smax(abs(x) - ap, -T[:, 2], .006); d = smax(d, -front, .008); d = smax(d, -(b + .016), .004)
        for o in 'LR':
            L = s.loc(P, 'b' + o); l = m['bt'] + m['bs'] * .90; t = np.clip(-L[:, 1] / l, 0, 1); a = cap(L, (0, 0, 0), (0, -l, 0), .058 * q, .046 * q); el = np.exp(-((L[:, 1] + m['bt']) / .055) ** 2); a = a + piega(L, (.45, 1, .3), 84, .0056, 1.5, 2. + (o == 'L')) * (.35 + .5 * el + .7 * ss(.72, .9, t)) * ss(.02, .25, t); a = smax(a, -l + .022 - L[:, 1], .012); c = smax(cap(L, (0, -l + .03, 0), (0, -l - .05, 0), .0385 * q), -l - .004 - L[:, 1], .005) + .0012 * np.sin(np.arctan2(L[:, 0], L[:, 2]) * 26); a = smin(a, c, .006); a = smax(a, -cap(L, (0, -l + .0, 0), (0, -l - .2, 0), .029 * q), .003); d = smin(d, a, .04)
        # cappuccio raccolto dietro al collo e risvolto davanti
        pts = [(.056, .175, .110), (.072, .235, .096), (.082, .282, .060), (.078, .306, .005), (.055, .318, -.055), (0, .318, -.085), (-.055, .318, -.055), (-.078, .306, .005), (-.082, .282, .060), (-.072, .235, .096), (-.056, .175, .110)]; u = np.linspace(0, 1, 41); pt = np.array(pts); ps = np.stack([np.interp(u, np.linspace(0, 1, len(pt)), pt[:, i]) for i in range(3)], 1); ps[1:-1] = (ps[:-2] + 2 * ps[1:-1] + ps[2:]) / 4; r, t = poli(T, ps); rr = .010 + .024 * np.sin(np.pi * np.clip(t, 0, 1)) ** 1.5; c = r - rr + piega(T, (1, .6, .5), 70, .003, 1.2, 2.); c = smin(c, ell(T, (0, .262, -.118), (.082, .062, .042)) + piega(T, (.3, 1, 0), 75, .0035, 1.4), .03); return smin(d, c, .010)
    def zaino(s, P):
        T = P - s.T; d = box(T, (0, .155, -.165), (.088, .112, .046), .038); d = smin(d, box(T, (0, .105, -.215), (.066, .05, .026), .02), .008); d = d + piega(T, (.3, 1, .2), 50, .002); d = smin(d, smax(abs(box(T, (0, .215, -.165), (.090, .03, .050), .03)) - .003, .0 * d - 1, .01), .004); b = s.busto(T) - .013
        for g in (1, -1):
            pts = [(g * .070, .26, -.10), (g * .080, .312, -.03), (g * .082, .300, .035), (g * .088, .24, .085), (g * .098, .15, .088), (g * .116, .07, .04), (g * .092, .06, -.12)]; u = np.linspace(0, 1, 30); pt = np.array(pts); ps = np.stack([np.interp(u, np.linspace(0, 1, 7), pt[:, i]) for i in range(3)], 1); ps[1:-1] = (ps[:-2] + 2 * ps[1:-1] + ps[2:]) / 4; r, _ = poli(T, ps); d = smin(d, smax(r - .0165, abs(b - .006) - .0075, .004), .004)
        return d
    def scarpa(s, P, o):
        g = 1 if o == 'L' else -1; L = s.loc(P, 'f' + o); a = s.GA * G; c, n = np.cos(-a * g), np.sin(-a * g); L = np.stack([L[:, 0] * c + L[:, 1] * n, -L[:, 0] * n + L[:, 1] * c, L[:, 2]], 1) * [g, 1, 1]; b = -.060; u = cap(L, (0, .012, -.012), (0, -.018, -.012), .035, .040); u = smin(u, cap(L, (0, -.014, -.012), (.001, -.032, .088), .041, .034, 1.08), .022); u = smax(u, b + .020 - L[:, 1], .004); lin = smax(ell(L, (0, .004, .034), (.019, .040, .034)), b + .02 - L[:, 1], .004); u = smin(u, lin, .008)
        for i in range(4): z = .022 + i * .0175; y = .024 - i * .0125; u = smin(u, cap(L, (-.021, y - .006, z - .002), (.021, y - .006, z + .004), .0052), .002)
        w = np.sqrt((L[:, 0] / 1.) ** 2 + 0) ; so = cap(L * [1, 0, 1], (0, 0, -.018), (.001, 0, .092), .0445, .0415); so = smax(so, abs(L[:, 1] - b - .0125) - .0125, .006); so = so + .0016 * np.sin(L[:, 2] * 260) * (L[:, 1] < b + .010); return smin(u, so, .003)
    def polsino(s, P): L = s.loc(P, 'gR'); l = s.m['bs']; return smax(cap(L, (0, -l + .012, 0), (0, -l - .012, 0), .0262), abs(L[:, 1] + l - .002) - .0125, .004)

def capelli(s):  # ciuffi: nastri bombati che seguono la testa, dalla radice alla punta
    R = np.random.default_rng(5 if s.n == 'lelio' else 11 if s.n == 'saverio' else 3); f = s.cranio; n = s.n; V, N_, T, C = [], [], [], []; s.fili = []
    col = RGB({'lelio': '#4a3022', 'saverio': '#7c4c2e', 'maestro': '#2c1f1a'}[n]); gr = lambda P: (lambda g: g / np.linalg.norm(g, axis=1)[:, None])(np.stack([f(P + e) - f(P - e) for e in np.eye(3) * 1e-3], 1))
    def posa(P, h): 
        for _ in range(4): P = P - gr(P) * (f(P) - h - vol(P))[:, None]
        return P
    az = lambda P: np.arctan2(P[:, 0], P[:, 2])
    def linea(a):  # attaccatura: altezza al variare dell'angolo (0 davanti)
        a = abs(a)
        if n == 'maestro': return np.interp(a, [0, .35, .7, .95, 1.12, 1.3, 1.55, 1.8, 2.3, 3.2], [.152, .142, .128, .118, -.01, -.03, .035, -.02, -.085, -.10])
        return np.interp(a, [0, .5, .85, 1.05, 1.22, 1.38, 1.6, 1.85, 2.3, 3.2], [.190, .176, .130, .05, -.045, -.03, .050, -.02, -.095, -.115] if n == 'lelio' else [.158, .150, .118, .05, -.045, -.03, .038, -.03, -.095, -.115])
    s.linea = linea
    def vol(P):  # quanto stanno alti i capelli sopra la testa: poco ai lati, di piu' in cima, niente all'attaccatura
        if n == 'maestro': return 0 * P[:, 0]
        y = P[:, 1]; al = y - linea(az(P)); tp = ss(.02, .22, y); d = np.exp(-(az(P) / .9) ** 2); h = (.020 + .030 * tp) if n == 'lelio' else (.026 + .038 * tp + .012 * ss(.1, .2, y) * ss(-.05, .1, P[:, 0])); return h * ss(-.005, .075, al) * (1 - .35 * d * ss(.16, .10, y))
    s.vol = vol
    def calotta(P): d = f(P) - vol(P) - (.007 if n != 'maestro' else .006) ; b = (linea(az(P)) - P[:, 1]) * .8; return smax(smax(d, b, .012), -(f(P) - vol(P) * .5 + .012), .004)
    s.calotta = calotta
    crown = A3(.02, .195, -.095) if n != 'maestro' else A3(0, .2, -.08); tot = {'lelio': 520, 'saverio': 430, 'maestro': 190}[n]; k = 0; i = 0
    while k < tot and i < 4000:
        i += 1; u = (i * .7548776662) % 1; v = (i * .5698402910) % 1; y = 1 - u * 1.62; a = v * 2 * np.pi; r = np.sqrt(max(0, 1 - y * y)); p = posa(A3(np.sin(a) * r, y, np.cos(a) * r)[None] * .19 + A3(0, .03, -.01), .004)[0]; aa = np.arctan2(p[0], p[2]); ym = linea(aa); alto = p[1] - ym
        if alto < .004: continue
        nn = gr(p[None])[0]; out = p - crown; fl = out - (out @ nn) * nn; fl /= max(np.linalg.norm(fl), 1e-4); davanti = np.exp(-(aa / .75) ** 2) * ss(-.02, .1, p[1]); rnd = R.normal(size=3)
        if n == 'lelio': fl = fl + A3(.28, 0, .25) * davanti + rnd * .10; lung = .088 + .035 * R.random() + .01 * davanti; larg = .0100 + .0060 * R.random(); alza = .004 + .005 * R.random(); punta = (.004 + .020 * R.random() ** 3) * (1 - .8 * davanti); lung = lung * (1.35 if abs(aa) > 1.1 else 1); lung = min(lung, max(.022, alto + (.0 if abs(aa) < .95 else .018 * (.4 + R.random()))))
        elif n == 'saverio': top = ss(.12, .2, p[1]); fl = fl + A3(1.0, .05, .1) * davanti + A3(.45, 0, .15) * top + rnd * .12; lung = .115 + .045 * R.random() + .02 * davanti; larg = .0125 + .0075 * R.random(); alza = .006 + .008 * R.random(); punta = (.004 + .050 * R.random() ** 3 * ss(-.05, .1, p[0])) * (.25 + top) * (1 - .6 * davanti); lung = min(lung, max(.028, alto + (.004 if abs(aa) < .95 else .028 * (.5 + R.random()))) * (1.5 if abs(aa) < 1 and alto > .05 else 1))
        else: fl = fl + rnd * .12 + A3(0, 0, .3) * davanti; lung = .050 + .016 * R.random(); larg = .0095; alza = .003 + .004 * R.random(); punta = .004 * davanti; lung = min(lung, alto + .008)
        fl -= (fl @ nn) * nn; fl /= np.linalg.norm(fl); k += 1; M = 5; P = [p]; d = fl
        for j in range(M):
            q = P[-1] + d * lung / M; t = (j + 1) / M; h = .004 + alza * np.sin(np.pi * min(1, t * .75 + .1)) + punta * t ** 3; q = posa(q[None], h)[0]; g = gr(q[None])[0]; d = d + A3(0, -.05 if n != 'maestro' else 0, 0); d = d - (d @ g) * g * (1 - .5 * t); d /= np.linalg.norm(d); P.append(q)
        P = np.array(P); K = 5; base = sum(len(x) for x in V); caso = .85 * R.random(); tono = .91 + .2 * R.random(); vs, ns, cs = [], [], []
        for j in range(M + 1):
            t = j / M; g = gr(P[j][None])[0]; tan = P[min(M, j + 1)] - P[max(0, j - 1)]; tan /= np.linalg.norm(tan); b = np.cross(g, tan); b /= np.linalg.norm(b); g = np.cross(tan, b); w = larg * (.95 + .25 * np.sin(np.pi * t)) * (1 - t ** 2.6) ** .75 + .0005; z = w * (.40 if n == 'maestro' else .24)
            for q in range(K): a = q / K * 2 * np.pi; co, si = np.cos(a), np.sin(a); cr = 1 + .10 * np.cos(3 * a); s.fili.append((caso + .14 * (.5 + .5 * co), t) if n != 'maestro' else (.5 + .5 * co, t)); vs.append(P[j] + b * co * w * cr + g * si * z); v_ = b * co / w + g * si / z; ns.append(v_ / np.linalg.norm(v_)); cs.append(col * tono * lerp(.86, 1.06, ss(0, .6, t)) * lerp(.78, 1.03, ss(-.6, .5, si)) * (1 + .22 * max(0, t - .6) * (n != 'maestro')))
        V.append(np.array(vs)); N_.append(np.array(ns)); C.append(np.array(cs)); ff = []
        for j in range(M):
            for q in range(K): a, b_, c, e = base + j * K + q, base + j * K + (q + 1) % K, base + (j + 1) * K + (q + 1) % K, base + (j + 1) * K + q; ff += [(a, b_, c), (a, c, e)]
        T.append(np.array(ff))
    def ciuffo(pts, larg):
        q_ = np.asarray(pts, float); q_ = np.vstack([2 * q_[0] - q_[1], q_, 2 * q_[-1] - q_[-2]]); p = np.array([.5 * (2 * q_[i] + (q_[i + 1] - q_[i - 1]) * u + (2 * q_[i - 1] - 5 * q_[i] + 4 * q_[i + 1] - q_[i + 2]) * u * u + (3 * q_[i] - q_[i - 1] - 3 * q_[i + 1] + q_[i + 2]) * u ** 3) for i in range(1, len(q_) - 2) for u in np.linspace(0, 1, 5)[:-1]] + [q_[-2]]); M = len(p) - 1; K = 6; base = sum(len(x) for x in V); caso = .85 * R.random(); vs, ns, cs, ff = [], [], [], []
        for j in range(M + 1):
            t = j / M; tan = p[min(M, j + 1)] - p[max(0, j - 1)]; tan /= np.linalg.norm(tan); g = p[j] - A3(0, .05, -.02); g -= (g @ tan) * tan; g /= np.linalg.norm(g); b = np.cross(g, tan); w = larg * np.sin(np.pi * (.22 + .78 * t)) ** .8 + .0005; z = w * .45
            for q in range(K): a = q / K * 2 * np.pi; co, si = np.cos(a), np.sin(a); s.fili.append((caso + .14 * (.5 + .5 * co), t)); vs.append(p[j] + b * co * w + g * si * z); v_ = b * co / w + g * si / z; ns.append(v_ / np.linalg.norm(v_)); cs.append(col * lerp(.9, 1.35, t))
        for j in range(M):
            for q in range(K): a, b_, c, e = base + j * K + q, base + j * K + (q + 1) % K, base + (j + 1) * K + (q + 1) % K, base + (j + 1) * K + q; ff += [(a, b_, c), (a, c, e)]
        V.append(np.array(vs)); N_.append(np.array(ns)); C.append(np.array(cs)); T.append(np.array(ff))
    if n == 'saverio':
        for pts, l in [([(-.05, .21, .03), (-.085, .275, .03), (-.075, .315, .04), (-.02, .335, .05)], .030), ([(-.08, .19, .02), (-.135, .24, .02), (-.145, .29, .03), (-.11, .325, .04)], .018), ([(.02, .225, .06), (.08, .27, .07), (.12, .285, .07), (.15, .315, .06)], .026), ([(.05, .215, .05), (.12, .25, .05), (.17, .26, .05), (.205, .29, .04)], .026), ([(.08, .195, .03), (.15, .225, .03), (.20, .22, .03), (.235, .245, .02)], .024), ([(.10, .17, .07), (.16, .195, .07), (.205, .18, .06), (.235, .195, .05)], .020)]: ciuffo(pts, l)
    if n == 'lelio':
        for pts, l in [([(-.02, .225, .03), (-.07, .258, .04), (-.12, .262, .04)], .016), ([(.05, .225, .03), (.01, .262, .05), (-.04, .272, .05)], .016), ([(.07, .21, .02), (.12, .242, .02), (.16, .238, .02)], .016), ([(.10, .18, .02), (.155, .205, .02), (.195, .19, .02)], .015)]: ciuffo(pts, l)
    V, N_, T, C = map(np.vstack, (V, N_, T, C)); v, nn, t = rete(calotta, (-.27, -.16, -.28), (.27, .32, .27), .0125); c = np.tile(col * .82, (len(v), 1)); s.fili += [(abs((x * 2.2) % 2 - 1), np.clip(r * 2.2, 0, 1)) for x, r in zip(az(v), np.linalg.norm(v - crown, axis=1))]; T = np.vstack([T, t + len(V)]); V = np.vstack([V, v]); N_ = np.vstack([N_, nn]); C = np.vstack([C, c]); m = s.m['testa']
    e1, e2 = V[T[:, 1]] - V[T[:, 0]], V[T[:, 2]] - V[T[:, 0]]; gira = (np.cross(e1, e2) * N_[T].sum(1)).sum(1) < 0; T[gira] = T[gira][:, ::-1]
    return V * m + s.H, N_, T, C

def crea(n):
    s = Corpo(n); m = s.m; q = m['q']; P_ = []; pelle = RGB({'lelio': '#eea072', 'maestro': '#dba27a', 'saverio': '#f3aa7e'}[n]); bianco = RGB('#f6f2ea'); hc = .0108 if not s.ad else .0132
    def agg(nome, f, lo, hi, h, colore, ossa, gruppo='corpo', tipo=0, uv=None, r=.52): v, nn, t = rete(f, lo, hi, h * r); v, nn, c, t = snellisci(v, nn, colore(v, nn), t, int(len(t) * r * r * .62), .02); P_.append(dict(nome=nome, f=f, v=v, n=nn, t=t, c=c, ossa=ossa, g=gruppo, tipo=tipo, uv=uv)); print(' ', nome, len(v))
    Wx = m['sh'] + (m['bt'] + m['bs'] + .14 * q) * np.sin(s.BR * G); H = s.H; tt = m['testa']; cost = lambda c: (lambda v, nn: np.tile(c, (len(v), 1)))
    def ctesta(v, nn):
        L = (v - H) / tt; c = np.tile(pelle, (len(v), 1)); rosso = RGB('#e0705a'); o = ss(.172, .20, abs(L[:, 0])) if not s.ad else ss(.14, .165, abs(L[:, 0])); c = lerp(c, rosso, (o * (.28 if s.ad else .42))[:, None]); c[:] *= 1
        if s.ad: a = abs(np.arctan2(L[:, 0], L[:, 2])); y = L[:, 1]; ba = ss(.06, -.10, y + .0 * a) * ss(-.27, -.235, y) * ss(.80, .95, a) * ss(1.45, 1.25, a) + ss(-.165, -.20, y) * ss(1.3, .9, a) * ss(-.255, -.225, y) * ss(.02, .05, L[:, 2]); c = lerp(c, RGB('#4a342a'), np.clip(ba, 0, 1)[:, None] * .78)
        return c
    agg('testa', s.pelle_testa, (-.25 * tt, s.T[1] + m['tor'] - .06, -.25 * tt), (.25 * tt, H[1] + .25 * tt, .25 * tt), .0098 * tt, ctesta, ['capo', 'collo', 'torso'], 'testa', 1)
    for o in 'LR':
        g = 1 if o == 'L' else -1; c0 = s.mon(A3(0, -.03, 0)[None], 'p' + o)[0]; r = .078 * m['mano']; agg('mano' + o, (lambda P, o=o: (s.pugno if s.gi else s.aperta)(P, o)), c0 - r, c0 + r, .0046 * m['mano'], lambda v, nn, o=o: lerp(np.tile(pelle, (len(v), 1)), RGB('#e58468'), (.22 * ss(-.03, -.062, s.loc(v, 'p' + o)[:, 1] / m['mano']))[:, None]), ['p' + o, 'g' + o], tipo=1)
        c0 = s.S['f' + o][0]
        if s.gi: agg('piede' + o, (lambda P, o=o: s.piede(P, o)), c0 + A3(-.06, -.075, -.06) * q, c0 + A3(.06, .08, .125) * q, .0056 * q, lambda v, nn: np.tile(pelle, (len(v), 1)), ['f' + o, 'k' + o], tipo=1)
    if s.gi:
        k = m['tor'] / .33; agg('petto', s.petto, s.T + A3(-.1 * m['tx'], .10 * k, 0), s.T + A3(.1 * m['tx'], .34 * k, .13 * m['tz']), .011 * k, cost(pelle * .97), ['torso', 'collo'], tipo=1)
        agg('giacca', s.giacca, (-Wx, s.T[1] - .20 * k, -.17 * m['tz']), (Wx, s.T[1] + m['tor'] + .04, .17 * m['tz']), hc, cost(bianco), ['torso', 'bacino', 'bL', 'gL', 'bR', 'gR', 'cL', 'cR'], uv='giacca')
        agg('calzoni', s.calzoni, (-.24 * q, .02, -.13 * q), (.24 * q, s.hip + .07, .13 * q), hc, cost(bianco), ['bacino', 'cL', 'kL', 'cR', 'kR'])
        agg('cintura', s.cintura, s.T + A3(-.2 * m['tx'], -.04, -.17 * m['tz']), s.T + A3(.2 * m['tx'], .06, .18 * m['tz']), .0072 * q ** .5, cost(A3(1, 1, 1)), ['torso'], 'cintura')
        for g in (1, -1): agg(f'cap{g}', (lambda P, g=g: s.capo_cintura(P, g)), s.T + A3(-.13, -.28, .06), s.T + A3(.13, .04, .22), .0066, cost(A3(1, 1, 1)), [f'cap{g}'], 'cintura')
    else:
        blu, scuro, nav, ara, mar = RGB('#1b7ad6'), RGB('#0f55a6'), RGB('#1d2742'), RGB('#f0701c'), RGB('#9a5f33')
        def cf(v, nn):
            T = v - s.T; c = np.tile(blu, (len(v), 1)); b = s.busto(T); dentro = (nn[:, 0] * T[:, 0] + nn[:, 2] * T[:, 2] < -.02) & (abs(T[:, 0]) < .12) & (T[:, 1] < .2); c[T[:, 1] < -.055] = scuro
            r = np.hypot(T[:, 0], T[:, 2]); inn = (T[:, 1] > .26) & (nn[:, 0] * T[:, 0] + nn[:, 2] * T[:, 2] < -.25 * r); c[inn] = ara; ap = .046 + .030 * ss(.10, .30, T[:, 1]) + .022 * ss(.06, -.08, T[:, 1]); z = (abs(abs(T[:, 0]) - ap) < .010) & (T[:, 2] > .03) & (T[:, 1] < .17); c[z] = lerp(blu, A3(1, 1, 1), .55); c[dentro & ~z] = scuro
            for o in 'LR': L = s.loc(v, 'b' + o); l = m['bt'] + m['bs'] * .9; c[(abs(T[:, 0]) > m['sh'] + .06) & (L[:, 1] < -l + .028) & (L[:, 1] > -l - .03) & (np.hypot(L[:, 0], L[:, 2]) < .07)] = nav
            return c
        agg('maglia', s.maglia, s.T + A3(-.14, -.08, -.13), s.T + A3(.14, .34, .14), .0108, lambda v, nn: np.where((np.linalg.norm((v - s.T) - A3(0, .30, .004), axis=1)[:, None] < .074) & ((v - s.T)[:, 1:2] > .262), nav, A3(.97, .965, .95)), ['torso', 'bacino'], uv='maglia')
        agg('felpa', s.felpa, (-Wx, s.T[1] - .11, -.19), (Wx, s.T[1] + .37, .16), .0102, cf, ['torso', 'bacino', 'bL', 'gL', 'bR', 'gR'], uv='felpa')
        agg('calzoni', s.calzoni, (-.2, .02, -.12), (.2, s.hip + .07, .12), .0105, lambda v, nn: np.where(np.any([(s.loc(v, 'c' + o)[:, 0] * g > .025) & (abs(s.loc(v, 'c' + o)[:, 2] - .004) < .0075) for o, g in (('L', 1), ('R', -1))], 0)[:, None], A3(.93, .94, .96), nav), ['bacino', 'cL', 'kL', 'cR', 'kR'])
        def cz(v, nn): T = v - s.T; c = np.tile(ara, (len(v), 1)); c[(T[:, 2] < -.205)] = mar; c[(T[:, 2] > -.10)] = mar; c[(T[:, 1] > .195) & (T[:, 2] < -.118)] = blu; return c
        agg('zaino', s.zaino, s.T + A3(-.14, .02, -.26), s.T + A3(.14, .35, .13), .0098, cz, ['torso'])
        for o in 'LR':
            c0 = s.S['f' + o][0]; g = 1 if o == 'L' else -1
            def cs(v, nn, o=o, g=g):
                L = s.loc(v, 'f' + o); x, y, z = L[:, 0] * g, L[:, 1], L[:, 2]; c = np.tile(A3(.95, .96, .97), (len(v), 1)); c[(y > -.036) & (z < -.012)] = blu; c[(y > -.030) & (z > .078)] = blu; c[(abs(y + .006 + (z - .02) * .55 + .0) < .009) & (abs(x) > .022) & (z > -.01) & (z < .07)] = ara; c[(y > -.012) & (abs(x) < .024) & (z > .012)] = ara; c[y < -.050] = ara; return c
            agg('scarpa' + o, (lambda P, o=o: s.scarpa(P, o)), c0 + A3(-.07, -.075, -.07), c0 + A3(.07, .07, .15), .0062, cs, ['f' + o])
        c0 = s.S['pR'][0]; agg('polsino', s.polsino, c0 - .05, c0 + .05, .006, cost(nav), ['gR'])
    v, nn, t, c = capelli(s); P_.append(dict(nome='capelli', f=lambda P: s.calotta((P - H) / tt) * tt, v=v, n=nn, t=t, c=c, ossa=['capo'], g='capelli', tipo=2, uv=None)); print('  capelli', len(v))
    # --- ossa: peso secondo la distanza dal segmento, poi ammorbidito lungo la maglia ---
    J = {k: a[0] for k, a in s.S.items()}; seg = {'bacino': [(A3(-.045 * m['tx'], s.hip, 0), A3(.045 * m['tx'], s.hip, 0))], 'torso': [(s.T, s.T + A3(0, m['tor'] - .07, 0)), (s.T + A3(-m['sh'] * .68, m['tor'] - .085, 0), s.T + A3(m['sh'] * .68, m['tor'] - .085, 0))], 'collo': [(s.T + A3(0, m['tor'] - .01, 0), H - A3(0, .15 * tt, .02))], 'capo': [(H - A3(0, .09 * tt, 0), H + A3(0, .1, 0))]}
    for o in 'LR': seg['b' + o] = [(lerp(J['b' + o], J['g' + o], .24), J['g' + o])]; seg['g' + o] = [(J['g' + o], J['p' + o])]; seg['p' + o] = [(J['p' + o], s.mon(A3(0, -.08, 0)[None], 'p' + o)[0])]; seg['c' + o] = [(lerp(J['c' + o], J['k' + o], .22), J['k' + o])]; seg['k' + o] = [(J['k' + o], J['f' + o])]; seg['f' + o] = [(J['f' + o], J['f' + o] + A3(0, -.03, .06))]
    def dist(P, k): return np.min([np.linalg.norm(P - a - np.clip(((P - a) @ (b - a)) / ((b - a) @ (b - a)), 0, 1)[:, None] * (b - a), axis=1) for a, b in seg[k]], 0)
    for p in P_:
        W = np.zeros((len(p['v']), len(OSSA)))
        if len(p['ossa']) == 1: W[:, OI[p['ossa'][0]]] = 1
        else:
            for k in p['ossa']: W[:, OI[k]] = (np.maximum(dist(p['v'], k), .012) * (1.35 if k == 'collo' else 1)) ** -6.
            if p['nome'] == 'testa': y = (p['v'][:, 1] - H[1]) / tt; f = ss(-.24, -.17, y + .25 * (p['v'][:, 2] - H[2])); W[:, OI['collo']] = (1 - f) * ss(-.34, -.27, y); W[:, OI['torso']] = (1 - f) * (1 - ss(-.34, -.27, y)); W[:, OI['capo']] = f; 
            W /= W.sum(1)[:, None]; E = np.vstack([p['t'][:, [0, 1]], p['t'][:, [1, 2]], p['t'][:, [2, 0]]]); E = np.vstack([E, E[:, ::-1]]); g = np.bincount(E[:, 0], minlength=len(W))[:, None]
            for _ in range(5):
                S_ = np.stack([np.bincount(E[:, 0], W[E[:, 1], j], len(W)) for j in range(W.shape[1])], 1); W = .5 * W + .5 * S_ / np.maximum(g, 1)
        I = np.argsort(-W, 1)[:, :4]; w = np.take_along_axis(W, I, 1); w /= w.sum(1)[:, None]; w8 = np.round(w * 255).astype(int); w8[:, 0] += 255 - w8.sum(1); p['i'], p['w'] = I, w8
    # --- ombre di contatto: quanto spazio libero c'e' davanti a ogni punto ---
    tutti = [p['f'] for p in P_]
    for p in P_:
        ao = np.ones(len(p['v']))
        for d in (.012, .03, .065): X = p['v'] + p['n'] * d; D = np.min([np.clip(f(X), -.02, d) for f in tutti], 0); ao *= 1 - np.clip((d - D) / d, 0, 1) * {.012: .30, .03: .38, .065: .30}[d]
        p['ao'] = np.clip(ao, .18, 1)
        # coordinate del disegno: viso, stampa davanti, toppe
        v = p['v']; uv = np.tile(A3(.995, .995), (len(v), 1)); T = v - s.T
        if p['g'] == 'testa': L = (v - H) / tt; z = ss(.12, .40, p['n'][:, 2]); uv = np.stack([(L[:, 0] + .24) / .48, (.21 - L[:, 1]) / .48], 1); uv = np.clip(uv, .01, .99)
        elif p['g'] == 'capelli': uv = np.array(s.fili)
        elif p['uv']: k = m['tor'] / .33; X = .16 * m['tx']; u = (T[:, 0] + X) / (2 * X); u = np.where(p['n'][:, 2] < .1, np.where(T[:, 0] > 0, .99, .01), u); w = (T[:, 1] + .06) / (.40 * k); uv = np.stack([np.clip(u, .01, .99) * .5, 1 - np.clip(w, .01, .99)], 1)
        if p['uv'] in ('giacca', 'felpa'): # manica: la toppa sta sul lato esterno, in alto
            for o, g in (('L', 1), ('R', -1)): L = s.loc(v, 'b' + o); sl = (g * v[:, 0] > m['sh'] + .012); u = L[:, 2] * g / .16 + .5; w = (L[:, 1] + m['bt'] * .5) / .16 + .5; nl = s.loc(p['n'] + s.S['b' + o][0], 'b' + o)[:, 0] * g; u = np.where(nl < .15, np.where(u > .5, .99, .01), u); uv[sl] = np.stack([.5 + .5 * np.clip(u, .01, .99), 1 - np.clip(w, .01, .99)], 1)[sl]
        if p['uv']:  # i triangoli a cavallo fra due zone del disegno restano senza stampa
            t = p['t']; rotti = (np.ptp(uv[t], axis=1).max(1) > .36) | ((uv[t][..., 0].min(1) < .5) & (uv[t][..., 0].max(1) > .5)); q_ = t[rotti].ravel()
            if len(q_): u, i = np.unique(q_, return_inverse=True); t[rotti] = (len(uv) + i).reshape(-1, 3); uv = np.vstack([uv, np.tile(A3(.998, .998), (len(u), 1))]); [p.__setitem__(k, np.concatenate([p[k], p[k][u]])) for k in ('v', 'n', 'c', 'i', 'w', 'ao')]
        p['uvv'] = uv
    buf = b''; info = dict(n=n, misure={k: round(float(v), 4) for k, v in m.items()}, BR=s.BR, GA=s.GA, ossa=OSSA, gruppi=[])
    for g in ('testa', 'corpo', 'cintura', 'capelli'):
        L = [p for p in P_ if p['g'] == g]
        if not L: continue
        off = np.cumsum([0] + [len(p['v']) for p in L]); V = np.vstack([p['v'] for p in L]); lo, hi = V.min(0), V.max(0); pos = np.round((V - lo) / (hi - lo) * 65535).astype('<u2'); pos = np.hstack([pos, np.zeros((len(V), 1), '<u2')]); nn = np.hstack([np.round(np.vstack([p['n'] for p in L]) * 127).astype('i1'), np.zeros((len(V), 1), 'i1')]); c = np.vstack([p['c'] for p in L]).clip(0, 1); c = np.hstack([np.round(c * 255).astype('u1'), np.concatenate([np.round(p['ao'] * 255) for p in L]).astype('u1')[:, None]]); uv = np.round(np.vstack([p['uvv'] for p in L]) * 65535).astype('<u2'); I = np.vstack([p['i'] for p in L]).astype('u1'); W = np.vstack([p['w'] for p in L]).astype('u1'); ti = np.concatenate([np.full(len(p['v']), p['tipo']) for p in L]).astype('u1'); T = np.vstack([p['t'] + off[i] for i, p in enumerate(L)]).astype('<u4' if len(V) > 65535 else '<u2')
        nn[:, 3] = ti; d = dict(g=g, v=len(V), t=len(T), i32=len(V) > 65535, lo=[round(float(x), 5) for x in lo], hi=[round(float(x), 5) for x in hi], off={})
        for nome, a in (('pos', pos), ('nor', nn), ('col', c), ('uv', uv), ('ossa', I), ('pesi', W), ('ind', T)): buf += b'\0' * (-len(buf) % 4); d['off'][nome] = len(buf); buf += a.tobytes()
        info['gruppi'].append(d)
    h = json.dumps(info, separators=(',', ':')).encode(); h += b' ' * (-len(h) % 4); open(f'{OUT}/{n}.bin', 'wb').write(len(h).to_bytes(4, 'little') + h + buf); print(n, 'KB', (len(h) + len(buf)) // 1024, 'vertici', sum(d['v'] for d in info['gruppi']), 'triangoli', sum(d['t'] for d in info['gruppi']))
    # --- disegni sui vestiti ---
    W = 1024; im = Image.new('RGBA', (W * 2, W), (255, 255, 255, 0)); d = ImageDraw.Draw(im)
    if s.gi:
        x, y = W * .70, W * (1 - .60)
        if n == 'lelio':
            from PIL import ImageFont; ft = ImageFont.truetype('C:/Windows/Fonts/ariblk.ttf', 74); px_ = x - 112
            for ch, co in zip('LELIO', ('#2f9a3c', '#2f9a3c', '#f2b81f', '#e07a1c', '#c8202c')): d.text((px_, y - 60), ch, font=ft, fill=co); px_ += ft.getlength(ch)
            d.line((x - 108, y + 44, x + 108, y + 36), fill='#2f9a3c', width=6)
        else: d.ellipse((x - 58, y - 58, x + 58, y + 58), fill='#c8202c'); d.ellipse((x - 46, y - 46, x + 46, y + 46), outline='#ffffff', width=6); d.polygon([(x + 30 * np.sin(a * np.pi / 5) * (1 if a % 2 == 0 else .42), y - 30 * np.cos(a * np.pi / 5) * (1 if a % 2 == 0 else .42)) for a in range(10)], fill='#ffffff')
        x, y = W * 1.5, W * .42; d.rounded_rectangle((x - 120, y - 46, x + 120, y + 46), 22, fill='#c8202c'); [d.rounded_rectangle((x - 92 + i * 66, y - 20, x - 44 + i * 66, y + 20), 9, fill='#ffffff') for i in range(3)]
    else:
        B = [(14, -62), (-34, 10), (-4, 8), (-22, 64), (36, -14), (4, -10), (30, -62)]
        for (ox, oy, k, c) in ((92, 20, 6.4, '#1d2742'), (0, 0, 6.4, '#f0701c'), (-92, -10, 3.6, '#1d2742')): d.polygon([(W * .5 + ox + a * k, W * .47 + oy + b * k) for a, b in B], fill=c)
        x, y = W * 1.5, W * .46; d.polygon([(x + 210 * np.sin(a * np.pi / 5 + .25) * (1 if a % 2 == 0 else .42), y - 210 * np.cos(a * np.pi / 5 + .25) * (1 if a % 2 == 0 else .42)) for a in range(10)], fill='#ffffff')
    im.resize((1024, 512), Image.LANCZOS).save(f'{OUT}/vesti_{n}.webp', quality=88)
for n in CHI: crea(n)

# Visi di Lelio, del maestro e di Saverio presi dai loghi ingranditi: raddrizzati, puliti dai capelli, con otto espressioni.
# python visi.py cartella_loghi_ingranditi cartella_uscita   © Roberto Di Flumeri
import sys, numpy as np
from PIL import Image, ImageDraw, ImageFilter
SRC, OUT = sys.argv[1], sys.argv[2]
N = 1024; L = .48; X0, Y1 = -.24, .21  # riquadro del viso nelle misure della testa
px = lambda x, y: ((x - X0) / L * N, (Y1 - y) / L * N)
def fill(a, M):
    h, w = M.shape
    if min(h, w) < 12 or not M.any():
        b = a.copy()
        if M.any(): b[M] = a[~M].mean(0) if (~M).any() else 0
        return b
    H, W = (h + 1) // 2, (w + 1) // 2; pad = lambda z: np.pad(z, ((0, H * 2 - h), (0, W * 2 - w)) + ((0, 0),) * (z.ndim - 2)); k = (~M).astype(float)
    K = pad(k).reshape(H, 2, W, 2).sum((1, 3)); s = pad(a * k[..., None]).reshape(H, 2, W, 2, 3).sum((1, 3)) / np.maximum(K, 1)[..., None]
    s = fill(s, K == 0); b = a.copy(); b[M] = s.repeat(2, 0).repeat(2, 1)[:h, :w][M]
    for _ in range(30):
        q = np.pad(b, ((1, 1), (1, 1), (0, 0)), 'edge'); b[M] = ((q[:-2, 1:-1] + q[2:, 1:-1] + q[1:-1, :-2] + q[1:-1, 2:]) / 4)[M]
    return b
blur = lambda m, r: np.asarray(Image.fromarray((m.clip(0, 1) * 255).astype('uint8')).filter(ImageFilter.GaussianBlur(r))).astype(float) / 255
yy, xx = np.mgrid[0:N, 0:N]; GX = X0 + (xx + .5) / N * L; GY = Y1 - (yy + .5) / N * L
ell = lambda x, y, rx, ry, k=.25: np.clip((1 - ((GX - x) / rx) ** 2 - ((GY - y) / ry) ** 2) / k, 0, 1)
def raddrizza(f, e0, e1, ex, ey):  # occhi del disegno -> occhi della testa
    im = Image.open(f).convert('RGB'); (ax, ay), (bx, by) = e0, e1; dx, dy = (bx - ax) / (2 * ex), (by - ay) / (2 * ex); mx, my = (ax + bx) / 2, (ay + by) / 2
    # punto (x,y) della testa -> disegno: m + x*(dx,dy) + (ey-y)*(-dy,dx)
    u = L / N; c = lambda X, Y: (mx + X * dx + (ey - Y) * -dy, my + X * dy + (ey - Y) * dx); o = c(X0, Y1)
    return np.asarray(im.transform((N, N), Image.AFFINE, (dx * u, -dy * u, o[0], dy * u, dx * u, o[1]), Image.BICUBIC)).astype(float)
def bil(im, x, y):  # lettura morbida del disegno
    h, w = im.shape[:2]; x = np.clip(x, 0, w - 1.001); y = np.clip(y, 0, h - 1.001); a, b = x.astype(int), y.astype(int); u, v = x - a, y - b
    if im.ndim == 3: u, v = u[..., None], v[..., None]
    return (im[b, a] * (1 - u) + im[b, a + 1] * u) * (1 - v) + (im[b + 1, a] * (1 - u) + im[b + 1, a + 1] * u) * v
def poligono(im, pt, sfuma):
    m = Image.new('L', (im.shape[1], im.shape[0])); ImageDraw.Draw(m).polygon(pt, fill=255); return np.asarray(m.filter(ImageFilter.MinFilter(2 * sfuma + 1)).filter(ImageFilter.GaussianBlur(sfuma * .6))).astype(float) / 255
TESTE = { # occhi, rotazione della testa nel disegno (gradi), contorno di viso e capelli, ciocca campione
 'lelio': dict(f='lelio.png', giro=10, viso=[(545,1165),(547,1220),(565,1265),(595,1315),(635,1350),(680,1367),(735,1378),(780,1370),(830,1335),(870,1270),(882,1220),(887,1170),(897,1145),(905,1100),(905,1010),(875,965),(820,925),(750,888),(690,888),(630,902),(575,940),(515,980),(505,1045),(505,1100),(517,1145)], ciocca=((668,985),(790,975),(0,55)), scuro=98, bordo=15, tono=(82, 52, 36)),
 'saverio': dict(f='saverio.png', giro=-4, viso=[(600,752),(545,690),(505,600),(497,545),(527,482),(565,462),(587,440),(592,402),(650,356),(750,350),(830,356),(880,405),(918,445),(922,520),(928,560),(922,640),(932,690),(922,760),(888,848),(848,886),(800,886),(740,866),(680,826),(650,798)], ciocca=((640,462),(622,520),(190,40)), scuro=125, bordo=27, tono=(126, 82, 50)),
}
def proietta(n, X, Y, rx, ry, rz, cy):  # punti della testa (davanti) -> colore del disegno, con la parte nascosta presa a specchio
    t = TESTE[n]; im = np.asarray(Image.open(f"{SRC}/{t['f']}").convert('RGB')).astype(float); c = C[n]; (ax, ay), (bx, by) = c['e0'], c['e1']; ps = t['giro'] * np.pi / 180; ex, ey = c['ex'], c['ey']; S = np.hypot(bx - ax, by - ay) / (2 * ex * np.cos(ps)); r = np.arctan2(by - ay, bx - ax); zs = lambda x, y: rz * np.sqrt(np.maximum(.04, 1 - (x / rx) ** 2 - ((y - cy) / ry) ** 2)); ze = .172; P = poligono(im, t['viso'], 5); P2 = poligono(im, t['viso'], t['bordo'])
    def leggi(x):
        z = zs(x, Y); q = x * np.cos(ps) + (z - ze) * np.sin(ps); w = Y - ey; u = (ax + bx) / 2 + S * (q * np.cos(r) + w * np.sin(r)); v = (ay + by) / 2 + S * (q * np.sin(r) - w * np.cos(r)); nx, nz = x / rx ** 2, z / rz ** 2; k = (nz * np.cos(ps) - nx * np.sin(ps)) / np.sqrt(nx ** 2 + nz ** 2 + ((Y - cy) / ry ** 2) ** 2); return bil(im, u, v), np.where(Y > .04, bil(P, u, v), bil(P2, u, v)) * np.clip((k - .12) / .25, 0, 1)
    a, wa = leggi(X); b, wb = leggi(-X); wb = wb * (1 - wa); return (a * wa[..., None] + b * wb[..., None]) / np.maximum(wa + wb, 1e-3)[..., None], wa + wb
C = {
 'lelio': dict(f='lelio.png', e0=(656, 1188), e1=(811, 1188), ex=.083, ey=-.015, pelle=(238, 160, 114), fr=(.074, .09), occhio=(.047, .034), bocca=(0, -.140, .085, .036), ciglia=.045),
 'saverio': dict(f='saverio.png', e0=(686, 732), e1=(836, 663), ex=.083, ey=-.015, pelle=(243, 170, 126), fr=(.072, .086), occhio=(.050, .046), bocca=(0, -.140, .09, .05), ciglia=.055),
 'maestro': dict(f='lelio.png', e0=(1754, 246), e1=(1812.5, 238), ex=.066, ey=.012, pelle=(219, 162, 122), fr=(.095, .115), occhio=(.036, .026), bocca=(.004, -.106, .07, .026), ciglia=.055),
}
V = {}
for n, c in C.items():
    if n in TESTE:
        t_ = TESTE[n]
        a, w = proietta(n, GX, GY, .205, .29, .19, .02); lu = a @ np.array([.3, .59, .11]); cap_ = (lu < t_['scuro'] + 25) & (GY < .05) & (abs(GX) > .142); cap_ = np.asarray(Image.fromarray((cap_ * 255).astype('uint8')).filter(ImageFilter.MaxFilter(13))) > 0; ba = a.copy(); su = fill(a, w < .6); g = a[int(px(0, -.06)[1]):int(px(0, -.1)[1]), [int(px(-.12, 0)[0]), int(px(.12, 0)[0])]]; pe = np.array(c['pelle'], float); giu = fill(np.where((w < .6)[..., None] | cap_[..., None], pe, a), (w < .6) | cap_)
        giu = giu + (pe - giu) * (np.clip((abs(GX) - .140) / .036, 0, 1) * np.clip((.09 - GY) / .04, 0, 1)).clip(np.clip((-.205 - GY) / .03, 0, 1), 1)[..., None]; z = np.clip((GY - .03) / .05, 0, 1)[..., None]; a = giu * (1 - z) + su * z; tr = np.zeros((N, N)); ex, ey = c['ex'], c['ey']; ow, oh = c['occhio']; bx, by, bw, bh = c['bocca']
        for q in (-1, 1): tr = np.maximum(tr, ell(q * ex, ey, ow * 1.3, oh * 1.4)); tr = np.maximum(tr, ell(q * ex, c['ciglia'], .07, .024))
        tr = np.maximum(tr, ell(bx, by, bw, bh)); sk = fill(a, tr > .02); V[n] = (a, sk, c); g = a[int(px(0, -.06)[1]):int(px(0, -.1)[1]), [int(px(-.12, 0)[0]), int(px(.12, 0)[0])]]; print(n, 'pelle', np.median(g.reshape(-1, 3), 0).round())
        # capelli: vista davanti (sinistra) e ciocca campione (destra)
        t = TESTE[n]; Q = 768; L2 = .66; y2, x2 = np.mgrid[0:Q, 0:Q]; HX = -.33 + (x2 + .5) / Q * L2; HY = .37 - (y2 + .5) / Q * L2; h, w = proietta(n, HX, HY, .235, .30, .22, .03); lu = h @ np.array([.3, .59, .11]); no = (w < .7) | ((lu > t['scuro']) & (HY < .2)) | (HY < -.1) | ((HY < .035) & (abs(HX) < .18)); no = np.asarray(Image.fromarray((no * 255).astype('uint8')).filter(ImageFilter.MaxFilter(7))) > 0; h = fill(h, no)
        im = np.asarray(Image.open(f"{SRC}/{t['f']}").convert('RGB')).astype(float); (x0, y0), (x1, y1), (vx, vy) = t['ciocca']; u, v = (x2 + .5) / Q, (y2 + .5) / Q; k = bil(im, x0 + (x1 - x0) * u + vx * v, y0 + (y1 - y0) * u + vy * v); kl = np.dstack([np.asarray(Image.fromarray(k[..., i].astype('uint8')).filter(ImageFilter.GaussianBlur(110))).astype(float) for i in range(3)]); k = k * (kl.mean((0, 1)) / np.maximum(kl, 20)) ** .8; g = k @ np.array([.3, .59, .11]); g = g / g.mean(); k = np.array(t['tono'], float) * (1 + (g - 1) * .55)[..., None]; h = h * .8 + (h @ np.array([.3, .59, .11]))[..., None] * np.array([1.12, .97, .86]) * .2
        Image.fromarray(np.hstack([h, k]).clip(0, 255).astype('uint8')).resize((1024, 512), Image.LANCZOS).save(f'{OUT}/chioma_{n}.webp', quality=90, method=6); continue
    a = raddrizza(f"{SRC}/{c['f']}", c['e0'], c['e1'], c['ex'], c['ey']); b = np.array(c['pelle'], float); Image.fromarray(a.clip(0, 255).astype('uint8')).save(f'{SRC}/r_{n}.png')
    f0, f1 = c['fr']; half = .165 if n != 'maestro' else .135; bot = -.2 if n != 'maestro' else -.235
    ry = [-.3, *([-.20, -.17, -.13, -.08, -.02, .1] if n != 'maestro' else [-.215, -.18, -.13, -.07, .0, .1])]; rx = [0, *({'lelio': [.035, .085, .122, .143, .15, .15], 'saverio': [.02, .052, .092, .128, .142, .142], 'maestro': [.05, .09, .105, .108, .106, .106]}[n])]
    lar = np.interp(GY, ry, rx); ins = np.clip((lar - abs(GX)) / .012, 0, 1) * (GY > ry[1] - .004) * np.clip((f1 - GY) / (f1 - f0), 0, 1)
    dark = a.mean(2) < (95 if n != 'maestro' else 70); hair = dark & (GY > f0 - .02) & ~((abs(GY - .05) < .025)); 
    a = fill(a, (ins < .02) | hair)
    # luce del disegno resa uniforme, tenendo un po' di ombra dipinta
    tr = np.zeros((N, N)); ex, ey = c['ex'], c['ey']; ow, oh = c['occhio']; bx, by, bw, bh = c['bocca']
    for s in (-1, 1): tr = np.maximum(tr, ell(s * ex, ey, ow * 1.3, oh * 1.4)); tr = np.maximum(tr, ell(s * ex, c['ciglia'] - .0, .07, .024))
    tr = np.maximum(tr, ell(bx, by, bw, bh))
    if n == 'maestro': tr = np.maximum(tr, ((a.mean(2) < 120) & (GY < -.06)).astype(float))
    sk = fill(a, tr > .02); low = np.dstack([np.asarray(Image.fromarray(sk[..., i].clip(0, 255).astype('uint8')).filter(ImageFilter.GaussianBlur(46))).astype(float) for i in range(3)])
    k = .72 if n != 'maestro' else .6; g = (b / np.maximum(low, 30)) ** k; a = a * g; sk = sk * g
    m = blur((ins > .5).astype(float), 15)[..., None]; a = a * m + b * (1 - m); sk = sk * m + b * (1 - m); V[n] = (a, sk, c)
def strato(n, m): return V[n][0], m
def sopra(dst, src, m): return dst * (1 - m[..., None]) + src * m[..., None]
def sposta(a, dx, dy, rot, cx, cy, sc=1, sy=None):  # gira e sposta attorno a (cx,cy) in misure della testa
    sy = sy or sc; r = np.radians(rot); co, si = np.cos(r), np.sin(r); x, y = px(cx, cy); k = N / L; tx, ty = x + dx * k, y - dy * k
    M = (co / sc, si / sc, x - (co * tx + si * ty) / sc, -si / sy, co / sy, y - (-si * tx + co * ty) / sy)
    if a.ndim == 2: return np.asarray(Image.fromarray((a * 255).astype('uint8')).transform((N, N), Image.AFFINE, M, Image.BICUBIC)).astype(float) / 255
    return np.asarray(Image.fromarray(a.clip(0, 255).astype('uint8')).transform((N, N), Image.AFFINE, M, Image.BICUBIC)).astype(float)
def disegna(f, sf=2):
    im = Image.new('RGBA', (N * sf, N * sf), (0, 0, 0, 0)); d = ImageDraw.Draw(im); f(d, lambda x, y: tuple(v * sf for v in px(x, y)), N / L * sf); im = im.resize((N, N), Image.LANCZOS).filter(ImageFilter.GaussianBlur(1.2)); q = np.asarray(im).astype(float); return q[..., :3], q[..., 3] / 255
def linea(d, P, pts, w0, w1, col, K):  # tratto con spessore che cresce e cala
    T = np.linspace(0, 1, 60); p = [(1 - t) ** 2 * np.array(pts[0]) + 2 * t * (1 - t) * np.array(pts[1]) + t * t * np.array(pts[2]) for t in T]
    for t, q in zip(T, p): r = (w0 + (w1 - w0) * np.sin(np.pi * t)) * K / 2; x, y = P(*q); d.ellipse((x - r, y - r, x + r, y + r), fill=col)
def compone(n, e):
    a, sk, c = V[n]; ex, ey = c['ex'], c['ey']; ow, oh = c['occhio']; bx, by, bw, bh = c['bocca']; M = n == 'maestro'; out = sk.copy(); batte = e.startswith('batte') or e in ('chiusi', 'sforzo')
    if M: # barba e baffi restano sempre
        bb = blur(((GY < -.055) | (abs(GX) > .09) & (GY < .0)).astype(float), 8); out = sopra(out, a, bb)
    giu = {'deciso': (-.008, 9), 'sforzo': (-.014, 12), 'oh': (.018, -3), 'chiusi': (.006, -4), 'felice': (.005, -2)}.get(e, (0, 0))
    for s in (-1, 1):
        mc = blur(ell(s * ex, c['ciglia'] + (.004 if M else 0), .072 if not M else .056, .026), 5); mc *= (GY > ey + oh * .92); out = sopra(out, sposta(a, 0, giu[0], -s * giu[1], s * ex, c['ciglia']), sposta(mc, 0, giu[0], -s * giu[1], s * ex, c['ciglia']))
        if not batte:
            k = 1.13 if e == 'oh' else 1; sy = .86 if e == 'deciso' and not M else k; me = blur(ell(s * ex, ey, ow * 1.22, oh * 1.3, .3), 4); out = sopra(out, sposta(a, 0, 0, 0, s * ex, ey, k, sy), sposta(me, 0, 0, 0, s * ex, ey, k, sy))
        else:
            col = (52, 28, 20, 255)
            def occ(d, P, K):
                if e == 'sforzo': linea(d, P, [(s * (ex - ow * .9), ey - .006), (s * ex, ey - .002), (s * (ex + ow * .8), ey + .018)], .003, .010, col, K); linea(d, P, [(s * (ex - ow * .5), ey - .016), (s * ex, ey - .018), (s * (ex + ow * .5), ey - .008)], .001, .004, (150, 84, 60, 160), K)
                elif e in ('chiusi', 'battefelice'): linea(d, P, [(s * (ex - ow), ey - .012), (s * ex, ey + .032), (s * (ex + ow), ey - .012)], .003, .010, col, K)
                else: linea(d, P, [(s * (ex - ow), ey - .004), (s * ex, ey - .030), (s * (ex + ow * 1.05), ey + .002)], .003, .010, col, K)
                if e not in ('sforzo',): [linea(d, P, [(s * (ex + ow * q), ey - .008), (s * (ex + ow * q + .006), ey - .010), (s * (ex + ow * q + .012), ey - .006)], .001, .004, col, K) for q in (.7, .95)]
            q, al = disegna(occ); out = sopra(out, q, al)
    grande = e in ('felice', 'chiusi', 'battefelice')
    if M and e not in ('sforzo', 'oh'): out = sopra(out, a, blur(ell(bx, by, bw, bh), 6))
    elif grande: s = V['saverio'][0]; m = blur(ell(.0, -.138, .082, .043, .3), 5); out = sopra(out, s * (np.array(c['pelle']) / np.array(C['saverio']['pelle'])), m)
    elif e in ('sorriso', 'batte', 'deciso'): s = V['lelio'][0]; m = blur(ell(0, -.140, .078, .032, .3), 5); q = np.array(c['pelle']) / np.array(C['lelio']['pelle']); out = sopra(out, sposta(s * q, 0, 0, 0, 0, -.14, .86 if e == 'deciso' else 1), sposta(m, 0, 0, 0, 0, -.14, .86 if e == 'deciso' else 1))
    else:
        def boc(d, P, K):
            R = lambda x, y, rx, ry, col: d.ellipse((*P(x - rx, y + ry), *P(x + rx, y - ry)), fill=col)
            if e == 'oh': R(bx, by - .002, .024, .027, (176, 84, 62, 255)); R(bx, by - .002, .020, .023, (96, 28, 26, 255)); R(bx, by - .015, .013, .009, (214, 96, 90, 255)); 
            else:
                x0, y0 = P(bx - .034, by + .010); x1, y1 = P(bx + .034, by - .014); d.rounded_rectangle((x0 - 9, y0 - 9, x1 + 9, y1 + 9), 46, fill=(168, 74, 56, 255)); d.rounded_rectangle((x0, y0, x1, y1), 36, fill=(253, 250, 244, 255))
                for i in range(1, 5): x = x0 + (x1 - x0) * i / 5; d.line((x, y0 + 4, x, y1 - 4), fill=(228, 216, 206, 255), width=3)
                d.line((x0 + 8, (y0 + y1) / 2, x1 - 8, (y0 + y1) / 2), fill=(216, 200, 190, 255), width=3)
        q, al = disegna(boc); out = sopra(out, q, al)
    return out
ESPR = ['felice', 'sorriso', 'deciso', 'sforzo', 'oh', 'chiusi', 'batte', 'battefelice']
for n in C:
    q = Image.new('RGB', (2048, 1024))
    for i, e in enumerate(ESPR): q.paste(Image.fromarray(compone(n, e).clip(0, 255).astype('uint8')).resize((512, 512), Image.LANCZOS), (i % 4 * 512, i // 4 * 512))
    q.save(f'{OUT}/volto_{n}.webp', quality=90, method=6); print(n)

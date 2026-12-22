# Spiaggia Libera — costruisce i dati dell'app dalle spiagge di OpenStreetMap. © Roberto Di Flumeri
#
# Uso:  python build_data.py italy-latest.osm.pbf ../../AIForge/pwa/SpiaggiaLibera/data
# Estratto: https://download.geofabrik.de/europe/italy.html (dati © contributori OpenStreetMap, licenza ODbL).
# Serve pyosmium (pip install osmium). Le coordinate dei nodi vanno in un indice su disco (poca RAM).
#
# Cosa produce:
#   index.json   data, numeri, regioni e riquadri da 1° che contengono spiagge
#   places.json  località per la ricerca del Comune: [nome, lat, lon, regione, tipo]
#   t/<lat>_<lon>.json  spiagge del riquadro (lat e lon arrotondate per difetto)
#
# Tipi: L libera (fee=no, access=yes/public, "libera" nel nome) · A libera attrezzata (leisure=beach_resort con fee=no)
#       P probabilmente libera (nessuno stabilimento mappato) · M con stabilimenti (beach_resort dentro o a ridosso).
# Escluse: accesso privato o riservato, a pagamento (fee=yes), spiagge naturiste.

import json, math, os, pickle, re, sys, time, urllib.parse, urllib.request
from collections import defaultdict
import osmium

PBF, OUT = sys.argv[1], sys.argv[2]
IDX = os.path.join(os.path.dirname(os.path.abspath(PBF)), 'nodes.idx')

REGIONS = {'IT-21': 'Piemonte', 'IT-23': "Valle d'Aosta", 'IT-25': 'Lombardia', 'IT-32': 'Trentino-Alto Adige', 'IT-34': 'Veneto',
           'IT-36': 'Friuli-Venezia Giulia', 'IT-42': 'Liguria', 'IT-45': 'Emilia-Romagna', 'IT-52': 'Toscana', 'IT-55': 'Umbria',
           'IT-57': 'Marche', 'IT-62': 'Lazio', 'IT-65': 'Abruzzo', 'IT-67': 'Molise', 'IT-72': 'Campania', 'IT-75': 'Puglia',
           'IT-77': 'Basilicata', 'IT-78': 'Calabria', 'IT-82': 'Sicilia', 'IT-88': 'Sardegna'}
REG_NAMES = list(REGIONS.values()) + ['San Marino']
SERV_TAGS = {'shower': 'sh', 'toilets': 'wc', 'drinking_water': 'wa', 'parking': 'pk', 'bar': 'bar', 'cafe': 'bar',
             'ice_cream': 'bar', 'fast_food': 'bar', 'restaurant': 'rs'}
SERV_MAX = {'pk': 500}  # metri; gli altri servizi entro 400 m
PLACE_KIND = {'city': 0, 'town': 1, 'village': 2, 'suburb': 3, 'quarter': 3, 'hamlet': 3, 'locality': 3}
NO_ACCESS = {'private', 'no', 'customers', 'permit', 'members', 'delivery'}
NUDISM = {'yes', 'designated', 'customary', 'obligatory', 'permissive'}

def name_of(t):
    return (t.get('name:it') or t.get('name') or '').strip()[:90]

# ---------------------------------------------------------------- lettura del file OSM
beaches, resorts, servs, places, regions = [], [], [], [], {}
t0 = time.time()

def rings_of(area):
    out = []
    for ring in area.outer_rings():
        pts = [(n.lat, n.lon) for n in ring if n.location.valid()]
        if len(pts) >= 3:
            out.append(pts)
    return out

def keep_tags(o, keys):
    return {k: o.tags[k] for k in keys if k in o.tags}

CACHE = os.path.splitext(os.path.abspath(PBF))[0] + '.read.pickle'
if os.path.exists(CACHE) and os.path.getmtime(CACHE) > os.path.getmtime(PBF):
    with open(CACHE, 'rb') as f:
        beaches, resorts, servs, places, regions = pickle.load(f)
    print(f'Dati letti dalla cache: spiagge {len(beaches)}, servizi {len(servs)}', flush=True)
else:
    BEACH_KEYS = ('name', 'name:it', 'fee', 'access', 'surface', 'dog', 'wheelchair', 'supervised', 'lifeguard', 'nudism', 'naturism',
                  'wikidata', 'wikimedia_commons', 'image', 'shower', 'toilets', 'leisure', 'natural', 'charge')
    fp = (osmium.FileProcessor(PBF)
          .with_locations(osmium.index.create_map('sparse_file_array,' + IDX))
          .with_areas(osmium.filter.TagFilter(('natural', 'beach'), ('leisure', 'beach_resort'), ('admin_level', '4'), ('ISO3166-1', 'SM')))
          .with_filter(osmium.filter.KeyFilter('natural', 'leisure', 'amenity', 'emergency', 'place', 'admin_level', 'ISO3166-1')))
    count = 0
    for o in fp:
        count += 1
        if count % 2000000 == 0:
            print(f'  {count // 1000000}M oggetti, {time.time() - t0:.0f}s, spiagge {len(beaches)}', flush=True)
        t = o.tags
        if o.is_area():
            oid = ('w' if o.from_way() else 'r') + str(o.orig_id())
            if t.get('natural') == 'beach' or t.get('leisure') == 'beach_resort':
                rings = rings_of(o)
                if rings:
                    (beaches if t.get('natural') == 'beach' else resorts).append({'id': oid, 'tags': keep_tags(o, BEACH_KEYS), 'rings': rings})
            elif t.get('admin_level') == '4' and t.get('ISO3166-2') in REGIONS and t.get('boundary') == 'administrative':
                regions.setdefault(REGIONS[t['ISO3166-2']], []).extend(rings_of(o))
            elif t.get('ISO3166-1') == 'SM' and t.get('admin_level') == '2':
                regions.setdefault('San Marino', []).extend(rings_of(o))
            continue
        if o.is_node():
            lat, lon = o.location.lat, o.location.lon
            if t.get('natural') == 'beach':
                beaches.append({'id': 'n' + str(o.id), 'tags': keep_tags(o, BEACH_KEYS), 'rings': [], 'pt': (lat, lon)})
            elif t.get('leisure') == 'beach_resort':
                resorts.append({'id': 'n' + str(o.id), 'tags': keep_tags(o, BEACH_KEYS), 'rings': [], 'pt': (lat, lon)})
            elif t.get('amenity') in SERV_TAGS:
                servs.append((SERV_TAGS[t['amenity']], lat, lon, t.get('fee', '')))
            elif t.get('emergency') == 'lifeguard':
                servs.append(('lg', lat, lon, ''))
            elif t.get('place') in PLACE_KIND and name_of(t):
                places.append([name_of(t), lat, lon, PLACE_KIND[t['place']]])
        elif o.is_way():
            a = t.get('amenity')
            if a in SERV_TAGS or t.get('emergency') == 'lifeguard':
                pts = [(n.lat, n.lon) for n in o.nodes if n.location.valid()]
                if pts:
                    la, lo = sum(p[0] for p in pts) / len(pts), sum(p[1] for p in pts) / len(pts)
                    servs.append((SERV_TAGS.get(a, 'lg'), la, lo, t.get('fee', '')))
    print(f'Letti {count} oggetti in {time.time() - t0:.0f}s: spiagge {len(beaches)}, stabilimenti {len(resorts)}, servizi {len(servs)}, '
          f'località {len(places)}, regioni {len(regions)}', flush=True)


    with open(CACHE, 'wb') as f:
        pickle.dump((beaches, resorts, servs, places, regions), f, protocol=pickle.HIGHEST_PROTOCOL)

if os.environ.get('LIMIT'):  # solo per le prove: elabora le prime N spiagge
    beaches = beaches[:int(os.environ['LIMIT'])]
    places = places[:int(os.environ['LIMIT']) * 10]

# ---------------------------------------------------------------- geometria
def dist(a, b, c, d):
    x = (d - b) * math.cos(math.radians((a + c) / 2)) * 111320
    y = (c - a) * 110540
    return math.hypot(x, y)

def seg_dist(p, a, b):
    """Distanza in metri dal punto p al segmento ab (piano locale)."""
    k = math.cos(math.radians(p[0]))
    ax, ay = (a[1] - p[1]) * k * 111320, (a[0] - p[0]) * 110540
    bx, by = (b[1] - p[1]) * k * 111320, (b[0] - p[0]) * 110540
    dx, dy = bx - ax, by - ay
    L = dx * dx + dy * dy
    s = 0 if L == 0 else max(0, min(1, -(ax * dx + ay * dy) / L))
    return math.hypot(ax + s * dx, ay + s * dy)

def poly_dist(p, rings, pt):
    if not rings:
        return dist(p[0], p[1], pt[0], pt[1])
    if any(inside(p, r) for r in rings):
        return 0.0
    best = 1e12
    for r in rings:
        rr = r if r[0] == r[-1] else r + [r[0]]
        for i in range(len(rr) - 1):
            best = min(best, seg_dist(p, rr[i], rr[i + 1]))
    return best

def inside(p, ring):
    y, x = p
    c = False
    j = len(ring) - 1
    for i in range(len(ring)):
        yi, xi = ring[i]
        yj, xj = ring[j]
        if (yi > y) != (yj > y) and x < (xj - xi) * (y - yi) / (yj - yi + 1e-15) + xi:
            c = not c
        j = i
    return c

def centroid(ring):
    a = cx = cy = 0.0
    for i in range(len(ring)):
        y0, x0 = ring[i - 1]
        y1, x1 = ring[i]
        f = x0 * y1 - x1 * y0
        a += f; cx += (x0 + x1) * f; cy += (y0 + y1) * f
    if abs(a) < 1e-14:
        return sum(p[0] for p in ring) / len(ring), sum(p[1] for p in ring) / len(ring)
    c = (cy / (3 * a), cx / (3 * a))
    # un centro fuori dalla spiaggia (forme a mezzaluna) viene spostato sul vertice più vicino
    if not inside(c, ring):
        c = min(ring, key=lambda q: dist(c[0], c[1], q[0], q[1]))
    return c

def perimeter(ring):
    return sum(dist(*ring[i - 1], *ring[i]) for i in range(len(ring)))

def simplify(pts, tol):
    """Douglas-Peucker in gradi (tol ~ metri / 111000)."""
    if len(pts) < 4:
        return pts
    keep = [False] * len(pts)
    keep[0] = keep[-1] = True
    stack = [(0, len(pts) - 1)]
    while stack:
        s, e = stack.pop()
        a, b = pts[s], pts[e]
        dmax, idx = 0, None
        for i in range(s + 1, e):
            d = seg_dist(pts[i], a, b) / 111000
            if d > dmax:
                dmax, idx = d, i
        if idx is not None and dmax > tol:
            keep[idx] = True
            stack += [(s, idx), (idx, e)]
    return [p for p, k in zip(pts, keep) if k]

class Grid:
    def __init__(self, cell=0.01):
        self.cell, self.g = cell, defaultdict(list)
    def add(self, lat, lon, item):
        self.g[(int(lat // self.cell), int(lon // self.cell))].append(item)
    def box(self, bb, meters):
        m = meters / 110000
        for i in range(int((bb[0] - m) // self.cell), int((bb[1] + m) // self.cell) + 1):
            for j in range(int((bb[2] - m * 1.4) // self.cell), int((bb[3] + m * 1.4) // self.cell) + 1):
                yield from self.g.get((i, j), ())
    def near(self, lat, lon, meters):
        r = int(meters / (self.cell * 111000)) + 1
        ci, cj = int(lat // self.cell), int(lon // self.cell)
        for i in range(ci - r, ci + r + 1):
            for j in range(cj - r, cj + r + 1):
                yield from self.g.get((i, j), ())

# ---------------------------------------------------------------- regioni (punto nel poligono, con riquadri)
reg_polys = []
for name, rings in regions.items():
    for r in rings:
        if len(r) > 3000:
            r = r[::max(1, len(r) // 20000)] + [r[0]]
            r2 = simplify(r, 0.0008)
        else:
            r2 = r
        lats, lons = [p[0] for p in r2], [p[1] for p in r2]
        reg_polys.append((REG_NAMES.index(name), min(lats), max(lats), min(lons), max(lons), r2))
print(f'Regioni pronte, {time.time() - t0:.0f}s', flush=True)
_reg_cache = {}
def region_of(lat, lon):
    k = (round(lat, 2), round(lon, 2))  # ~1 km: basta per il nome della regione
    if k not in _reg_cache:
        _reg_cache[k] = _region_of(lat, lon)
    return _reg_cache[k]
def _region_of(lat, lon):
    for i, a, b, c, d, r in reg_polys:
        if a <= lat <= b and c <= lon <= d and inside((lat, lon), r):
            return i
    return -1

# ---------------------------------------------------------------- spiagge
def prep(b):
    if b['rings']:
        main = max(b['rings'], key=len)
        b['c'] = centroid(main)
        b['len'] = perimeter(main) / 2
    else:
        b['c'] = b['pt']
        b['len'] = 0
    lat_all = [p[0] for r in b['rings'] for p in r] or [b['c'][0]]
    lon_all = [p[1] for r in b['rings'] for p in r] or [b['c'][1]]
    b['bb'] = (min(lat_all), max(lat_all), min(lon_all), max(lon_all))
    b['dr'] = []
    for r in b['rings']:
        rr = r[::max(1, len(r) // 4000)] + [r[0]]
        g = simplify(rr, 0.00008)
        if len(g) >= 3:
            b['dr'].append(g)

def near_box(b, p, m):
    dl = m / 110000
    dlo = m / (111320 * math.cos(math.radians(p[0])))
    bb = b['bb']
    return bb[0] - dl <= p[0] <= bb[1] + dl and bb[2] - dlo <= p[1] <= bb[3] + dlo

def blocked(t):
    return (t.get('access') in NO_ACCESS or t.get('fee') == 'yes' or t.get('charge')
            or t.get('nudism') in NUDISM or t.get('naturism') in NUDISM)

def is_free(t):
    return (t.get('fee') == 'no' or t.get('access') in ('yes', 'public', 'permissive')
            or bool(re.search(r'\blibera\b|spiaggia pubblica|free beach', name_of(t), re.I)))

for b in beaches + resorts:
    prep(b)
print(f'Forme preparate, {time.time() - t0:.0f}s', flush=True)
paid = Grid(0.01)
free_resorts = []
for r in resorts:
    t = r['tags']
    if r['tags'].get('access') in NO_ACCESS:
        paid.add(*r['c'], r)
    elif re.search(r'\blibera\b', name_of(t), re.I) or (t.get('fee') == 'no' and t.get('access') in ('yes', 'public')):
        # libera attrezzata: solo se il nome lo dice o l'accesso è pubblico (fee=no da solo = ingresso gratis a un lido)
        if not blocked(t):
            free_resorts.append(r)
    else:
        paid.add(*r['c'], r)

sgrid = Grid(0.01)
for s in servs:
    sgrid.add(s[1], s[2], s)

SURF = {'sand': 'sabbia', 'fine_sand': 'sabbia', 'dirt': 'sabbia', 'pebblestone': 'ciottoli', 'gravel': 'ciottoli', 'shingle': 'ciottoli',
        'pebbles': 'ciottoli', 'fine_gravel': 'ciottoli', 'rock': 'scogli', 'stone': 'scogli', 'bare_rock': 'scogli', 'concrete': 'scogli',
        'paving_stones': 'scogli', 'mixed': 'misto', 'sand;pebblestone': 'misto', 'pebblestone;sand': 'misto', 'sand;gravel': 'misto'}

def commons_file(t):
    v = t.get('wikimedia_commons', '')
    if v.startswith('File:'):
        return v[5:]
    im = t.get('image', '')
    m = re.search(r'commons\.wikimedia\.org/wiki/File:([^?#]+)', im)
    if m:
        return urllib.parse.unquote(m.group(1)).replace('_', ' ')
    return None

out = []
for nb, b in enumerate(beaches + free_resorts):
    if nb % 1000 == 0:
        print(f'  spiaggia {nb}, {time.time() - t0:.0f}s', flush=True)
    t = b['tags']
    if blocked(t):
        continue
    is_resort = t.get('leisure') == 'beach_resort'
    c = b['c']
    rec = {'i': b['id'], 'la': round(c[0], 5), 'lo': round(c[1], 5)}
    nm = name_of(t)
    if nm:
        rec['n'] = nm
    # stabilimenti dentro la spiaggia o a meno di 40 m dal suo bordo
    nres = 0
    if not is_resort:
        for r in (paid.box(b['bb'], 60) if dist(b['bb'][0], b['bb'][2], b['bb'][1], b['bb'][3]) <= 30000 else []):
            if near_box(b, r['c'], 40) and poly_dist(r['c'], b['dr'], b['c']) <= 40:
                nres += 1
    if is_resort:
        rec['k'] = 'A'
    elif is_free(t):
        rec['k'] = 'L'
    elif nres:
        rec['k'] = 'M'
    else:
        rec['k'] = 'P'
    if nres:
        rec['r'] = nres
    s = SURF.get(t.get('surface', ''))
    if s:
        rec['s'] = s
    if b['rings']:
        main = max(b['dr'] or b['rings'], key=len)  # contorno già semplificato (~9 m)
        tol, g = 0.00008, main
        while len(g) > 48 and tol < 0.05:  # al massimo 48 punti per disegnarla sulla mappa
            tol *= 2
            g = simplify(main, tol)
        rec['g'] = [[round(p[0], 5), round(p[1], 5)] for p in g]
        if b['len'] >= 30:
            rec['m'] = int(round(b['len'], -1))
    d = t.get('dog', '')
    rec_d = {'yes': 'y', 'leashed': 'l', 'no': 'n', 'designated': 'y', 'unleashed': 'y'}.get(d)
    if rec_d:
        rec['d'] = rec_d
    w = {'yes': 'y', 'designated': 'y', 'limited': 'l', 'no': 'n'}.get(t.get('wheelchair', ''))
    if w:
        rec['w'] = w
    if t.get('supervised') == 'yes' or t.get('lifeguard') == 'yes':
        rec['lg'] = 1
    tg = {}
    if t.get('shower') in ('yes', 'hot', 'cold', 'outdoor'):
        tg['sh'] = 1
    if t.get('toilets') == 'yes':
        tg['wc'] = 1
    if tg:
        rec['tg'] = tg
    # servizi vicini: distanza minima dal bordo della spiaggia
    sv, pf = {}, None
    diag = dist(b['bb'][0], b['bb'][2], b['bb'][1], b['bb'][3])
    t_b = time.time()
    cand = sgrid.box(b['bb'], 520) if diag <= 30000 else []
    for kind, la, lo, fee in cand:
        lim = 300 if kind == 'lg' else SERV_MAX.get(kind, 400)
        if not near_box(b, (la, lo), lim):
            continue
        dd = poly_dist((la, lo), b['dr'], b['c'])
        if dd > lim:
            continue
        if kind == 'lg':
            if dd <= 150:
                rec['lg'] = 1
            continue
        if kind not in sv or dd < sv[kind]:
            sv[kind] = dd
            if kind == 'pk':
                pf = fee
    if sv:
        rec['sv'] = {k: int(round(v, -1)) for k, v in sv.items()}
        if pf in ('yes', 'no'):
            rec['pf'] = pf[0]
    if time.time() - t_b > 2:
        print(f'  lenta: {b["id"]} {nm} diag {diag:.0f} m, {time.time() - t_b:.1f}s', flush=True)
    ph = commons_file(t)
    if ph:
        rec['ph'] = ph
    if t.get('wikidata', '').startswith('Q'):
        rec['_wd'] = t['wikidata']
    rec['reg'] = region_of(c[0], c[1])
    out.append(rec)
print(f'Spiagge mostrate: {len(out)} (escluse {len(beaches) + len(free_resorts) - len(out)})', flush=True)

# ---------------------------------------------------------------- foto principali da Wikidata (P18)
need = sorted({r['_wd'] for r in out if '_wd' in r and 'ph' not in r})
wd_img = {}
for i in range(0, len(need), 50):
    ids = '|'.join(need[i:i + 50])
    url = 'https://www.wikidata.org/w/api.php?' + urllib.parse.urlencode({'action': 'wbgetentities', 'ids': ids, 'props': 'claims', 'format': 'json'})
    for attempt in range(4):
        try:
            req = urllib.request.Request(url, headers={'User-Agent': 'SpiaggiaLibera-data-build/1.0 (AIForge)'})
            ents = json.load(urllib.request.urlopen(req, timeout=60)).get('entities', {})
            for q, e in ents.items():
                p18 = e.get('claims', {}).get('P18')
                if p18:
                    v = p18[0].get('mainsnak', {}).get('datavalue', {}).get('value')
                    if isinstance(v, str):
                        wd_img[q] = v
            break
        except Exception as ex:
            print('  wikidata', ex, flush=True)
            time.sleep(5 * (attempt + 1))
    time.sleep(0.5)
for r in out:
    q = r.pop('_wd', None)
    if q and 'ph' not in r and q in wd_img:
        r['ph'] = wd_img[q]
print(f'Foto: {sum(1 for r in out if "ph" in r)} (Wikidata {len(wd_img)})', flush=True)

# ---------------------------------------------------------------- località più vicina (spiagge senza nome)
pgrid = Grid(0.05)
for name, lat, lon, kind in places:
    pgrid.add(lat, lon, (name, lat, lon, kind))
for r in out:
    if 'n' in r:
        continue
    best = None
    for name, lat, lon, kind in pgrid.near(r['la'], r['lo'], 5000):
        d = dist(r['la'], r['lo'], lat, lon) * (1 + 0.15 * min(kind, 3))  # a parità di distanza meglio città e paesi
        if d <= 6000 and (best is None or d < best[0]):
            best = (d, name)
    if best:
        r['nr'] = best[1]

# ---------------------------------------------------------------- località per la ricerca
bgrid = Grid(0.05)
for r in out:
    bgrid.add(r['la'], r['lo'], r)
def near_beach(lat, lon, m):
    return any(dist(lat, lon, r['la'], r['lo']) <= m for r in bgrid.near(lat, lon, m))
seen, plist = set(), []
for name, lat, lon, kind in places:
    if kind == 3 and not near_beach(lat, lon, 5000):
        continue
    reg = region_of(lat, lon)
    if reg < 0:
        continue
    key = (name.lower(), round(lat, 2), round(lon, 2))
    if key in seen:
        continue
    seen.add(key)
    plist.append([name, round(lat, 4), round(lon, 4), reg, kind])
plist.sort(key=lambda p: (p[4], p[0]))
print(f'Località: {len(plist)}', flush=True)

# ---------------------------------------------------------------- scrittura
os.makedirs(os.path.join(OUT, 't'), exist_ok=True)
for f in os.listdir(os.path.join(OUT, 't')):
    os.remove(os.path.join(OUT, 't', f))
tiles = defaultdict(list)
for r in out:
    tiles[f"{math.floor(r['la'])}_{math.floor(r['lo'])}"].append(r)
for k, items in tiles.items():
    with open(os.path.join(OUT, 't', k + '.json'), 'w', encoding='utf-8') as f:
        json.dump(items, f, ensure_ascii=False, separators=(',', ':'))
with open(os.path.join(OUT, 'places.json'), 'w', encoding='utf-8') as f:
    json.dump(plist, f, ensure_ascii=False, separators=(',', ':'))
stats = {k: sum(1 for r in out if r['k'] == k) for k in 'LAPM'}
osm_date = time.strftime('%Y-%m-%d', time.gmtime(os.path.getmtime(PBF)))
m = re.search(r'(\d{2})(\d{2})(\d{2})', os.path.basename(PBF))
if m:
    osm_date = f'20{m.group(1)}-{m.group(2)}-{m.group(3)}'
index = {'v': 1, 'date': osm_date, 'n': len(out), 'kinds': stats, 'regions': REG_NAMES,
         'tiles': {k: len(v) for k, v in sorted(tiles.items())}, 'places': len(plist),
         'photos': sum(1 for r in out if 'ph' in r)}
with open(os.path.join(OUT, 'index.json'), 'w', encoding='utf-8') as f:
    json.dump(index, f, ensure_ascii=False, separators=(',', ':'))
print(json.dumps({k: index[k] for k in ('date', 'n', 'kinds', 'places', 'photos')}, ensure_ascii=False))
print(f'Riquadri: {len(tiles)} · tempo totale {time.time() - t0:.0f}s')

# Ludoteche Vicine! — scarica da OpenStreetMap i posti dove giocare in Italia e li mette dentro l'app. © Roberto Di Flumeri
# Uso:  python aggiorna_dati.py            (circa un minuto; poi ricompilare l'APK e aumentare VERSION in sw.js)
#       python aggiorna_dati.py a.json b.json   usa due risposte di Overpass gia' scaricate
# Dati © contributori OpenStreetMap, licenza ODbL. Produce dati/luoghi.json: {data, n, l: [[lat, lon, tipo, nome, extra], ...]}
# Tipi: L ludoteca · C gioco al coperto · T trampolini · G parco giochi · M minigolf · A acquapark · D parco divertimenti · Z zoo e acquari · S musei per bambini · B biblioteche
import json, os, re, sys, time, urllib.parse, urllib.request
QUI = os.path.dirname(os.path.abspath(__file__)); FUORI = os.path.join(QUI, '../../AIForge/pwa/LudotecheVicine/dati/luoghi.json')
AREA = 'area["ISO3166-1"="IT"][admin_level=2]->.a;'
Q = ['[out:json][timeout:170];' + AREA + '(' + ''.join(f'nwr{f}(area.a);' for f in (
    '[amenity=toy_library]', '[leisure=indoor_play]', '[leisure=trampoline_park]', '[leisure=miniature_golf]', '[leisure=water_park]', '[tourism=theme_park]', '[tourism~"^(zoo|aquarium)$"]', '[amenity=library]', '[amenity=childcare][name]',
    '[tourism=museum][name~"bambin|ragazz|scienz|giocattol|natural",i]', '[name~"ludoteca|baby ?park|gonfiabili|bambinopoli",i]')) + ');out center tags;',
     '[out:json][timeout:280][maxsize:1000000000];' + AREA + 'nwr[leisure=playground](area.a);out center tags;']
def scarica(q):
    for k in range(4):
        try: return json.loads(urllib.request.urlopen(urllib.request.Request('https://overpass-api.de/api/interpreter', urllib.parse.urlencode({'data': q}).encode(), {'User-Agent': 'OSM data build script'}), timeout=300).read())
        except Exception as e: print('riprovo:', e); time.sleep(20 * (k + 1))
    sys.exit('Overpass non risponde: riprova piu\' tardi')
grezzi = [json.load(open(f, encoding='utf8')) for f in sys.argv[1:3]] if len(sys.argv) > 2 else [scarica(q) for q in Q]
STUDI = re.compile(r'universit|dipartiment|facolt|ateneo|archivi|seminari|diocesan|accademi|giuridic|politecnic|istituto|conservatorio|ordine degli|tribunale|ospedal|campus|centro studi|cnr\b|medic', re.I)
def tipo(t):
    n, am, le, to = t.get('name', ''), t.get('amenity'), t.get('leisure'), t.get('tourism'); b = n.lower()
    if t.get('access') in ('private', 'no') or any(k.startswith(('disused', 'abandoned', 'was:')) for k in t) or t.get('opening_hours') == 'closed': return None
    if am == 'toy_library' or 'ludoteca' in b: return None if t.get('highway') else 'L'
    if le == 'trampoline_park': return 'T'
    if le == 'indoor_play' or (le == 'playground' and t.get('indoor') in ('yes', 'room')) or re.search(r'baby ?park|gonfiabili|bambinopoli', b): return 'C'
    if le == 'playground': return 'G'
    if le == 'miniature_golf': return 'M'
    if le == 'water_park': return 'A'
    if to == 'theme_park': return 'D'
    if to in ('zoo', 'aquarium'): return 'Z'
    if to == 'museum': return 'S'
    if am == 'library' and n and not STUDI.search(n + ' ' + t.get('operator', '')) and t.get('operator:type') != 'university': return 'B'
    return None
def sito(u):
    u = (u or '').split(';')[0].strip(); return '' if not u else u if u.startswith('http') else 'https://' + u
luoghi, visti = [], set()
for g in grezzi:
    for e in g['elements']:
        k = e['type'][0] + str(e['id'])
        if k in visti: continue
        visti.add(k); t = e.get('tags', {}); c = tipo(t); p = e.get('center') or e
        if not c or 'lat' not in p: continue
        x = {}; via = ' '.join(v for v in (t.get('addr:street', ''), t.get('addr:housenumber', '')) if v); ind = ', '.join(v for v in (via, t.get('addr:city', '')) if v) or t.get('addr:full', '')
        tel = (t.get('phone') or t.get('contact:phone') or t.get('contact:mobile') or '').split(';')[0].strip()
        for a, v in (('i', ind), ('t', tel), ('w', sito(t.get('website') or t.get('contact:website') or t.get('url'))), ('o', t.get('opening_hours', '')), ('e', {'yes': 1, 'limited': 2, 'no': 3}.get(t.get('wheelchair'), 0)), ('f', {'no': 1, 'yes': 2}.get(t.get('fee'), 0)),
                     ('m', t.get('min_age', '')), ('x', t.get('max_age', '')), ('h', 1 if t.get('playground:wheelchair') == 'yes' or 'inclusiv' in (t.get('name', '') + t.get('description', '')).lower() else 0), ('c', 1 if t.get('access') == 'customers' else 0), ('r', 1 if c == 'B' and re.search(r'ragazz|bambin|nati per leggere', (t.get('name', '') + t.get('description', '')).lower()) else 0)):
            if v: x[a] = v
        luoghi.append([round(p['lat'], 5), round(p['lon'], 5), c, t.get('name', '')[:70], x] if x else [round(p['lat'], 5), round(p['lon'], 5), c, t.get('name', '')[:70]])
luoghi.sort(key=lambda r: (int(r[0] * 4), r[1])); os.makedirs(os.path.dirname(FUORI), exist_ok=True)
json.dump({'data': grezzi[0]['osm3s']['timestamp_osm_base'][:10], 'n': len(luoghi), 'l': luoghi}, open(FUORI, 'w', encoding='utf8'), ensure_ascii=False, separators=(',', ':'))
conti = {}
for r in luoghi: conti[r[2]] = conti.get(r[2], 0) + 1
print(len(luoghi), 'luoghi', conti, os.path.getsize(FUORI) // 1024, 'KB')

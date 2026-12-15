# Solenmar — generatore dei livelli delle isole: si disegnano con poche primitive e si esportano
# come righe di caratteri in web/src/06_levels.js. Legenda dei caratteri in web/src/04_island.js.
# © Roberto Di Flumeri
import json, os

class Lv:
    def __init__(s, w, h=26):
        s.w, s.h = w, h
        s.g = [[' '] * w for _ in range(h)]
    def fill(s, x0, y0, x1, y1, ch='#'):
        for y in range(max(0, y0), min(s.h - 1, y1) + 1):
            for x in range(max(0, x0), min(s.w - 1, x1) + 1):
                s.g[y][x] = ch
        return s
    def ground(s, x0, x1, top, ch='#'):
        return s.fill(x0, top, x1, s.h - 1, ch)
    def plat(s, x0, x1, y):
        return s.fill(x0, y, x1, y, '-')
    def put(s, x, y, txt):
        for i, ch in enumerate(txt):
            s.g[y][x + i] = ch
        return s
    def col(s, x, y, txt):
        for i, ch in enumerate(txt):
            s.g[y + i][x] = ch
        return s
    def rows(s):
        return [''.join(r).rstrip() for r in s.g]

LEVELS = []
def level(meta, lv):
    meta['rows'] = lv.rows()
    txt = ''.join(meta['rows'])
    cnt = lambda ch: txt.count(ch)
    assert cnt('@') == 1, meta['id'] + ': approdo'
    if meta.get('boss'): assert cnt('B') == 1 and cnt('b') == cnt('Q') >= 2 and cnt('X') >= 2, meta['id'] + ': boss'
    if 'piece' in meta: assert cnt('H') == 1, meta['id'] + ': frammento'
    if meta.get('tool'): assert cnt('T') == 1, meta['id'] + ': attrezzo'
    assert cnt('M') >= 2 and cnt('?') == len(meta.get('signs', [])), meta['id'] + ': rilievi/cartelli'
    LEVELS.append(meta)

# ======================================================================
# i1 — Rocca delle Campane: l'isola che insegna. Attrezzo: il rampino. Boss: il Ragno di Bronzo.
# ======================================================================
v = Lv(110)
v.ground(0, 22, 20)
v.put(3, 19, '@').put(6, 19, '?').put(10, 19, '?').put(12, 19, 'M')
v.plat(13, 16, 17).put(14, 16, '**')
v.plat(17, 20, 14).put(19, 13, 'e')
v.ground(18, 22, 18)
v.ground(27, 44, 18).put(34, 17, 'c')
v.plat(30, 34, 15).put(31, 14, 'q*j')
v.put(38, 17, '?').put(40, 17, '1')
v.fill(45, 8, 46, 14)
v.col(45, 15, 'DDD').col(46, 15, 'DDD')
v.ground(45, 60, 18)
v.put(48, 17, 'C').put(50, 17, '?')
v.fill(52, 16, 53, 17)
v.fill(55, 14, 57, 17).put(56, 13, 'T')
v.put(59, 17, 'M')
v.put(64, 12, 'o').put(70, 12, 'o').put(76, 12, 'o')
v.put(67, 14, '*').put(73, 14, '*')
v.ground(79, 92, 18)
v.put(80, 17, 'C').put(84, 17, 'c')
v.plat(83, 85, 15).plat(86, 90, 12)
v.put(87, 9, 'r').put(89, 11, 'M').put(87, 11, '*')
v.put(91, 17, '?')
# arena del ragno
v.fill(93, 0, 109, 3).fill(93, 4, 93, 14).fill(108, 4, 109, 17)
v.ground(93, 109, 18)
v.col(93, 15, 'XXX').col(107, 15, 'XXX')
v.put(100, 6, 'B')
v.put(96, 9, 'Q').put(100, 9, 'Q').put(104, 9, 'Q')
v.put(96, 17, 'b').put(100, 17, 'b').put(104, 17, 'b')
v.put(102, 16, 'H')
level(dict(id='i1', name='Rocca delle Campane', theme='bells', music='island', tool='grapple', piece=0, boss='spider', seed=11,
    signs=['Benvenuto sulla Rocca delle Campane! ← → per muoverti, Spazio per saltare. Tieni premuto Spazio mentre cadi per planare.',
           'Le pietre di rilievo disegnano la mappa: fermati accanto e premi E. Servono tutte, più tre quarti dell\'isola esplorata.',
           'Leve e porte dello stesso colore sono collegate. Premi E accanto alla leva.',
           'Il rampino: premi E vicino a un anello per agganciarti, poi Spazio per lanciarti oltre.',
           'Oltre il cancello dorme il Ragno di Bronzo. Dicono che non sopporti il suono delle campane…']), v)


# ======================================================================
# i2 — Bosco dei Mantici: buio, sfiati e ombre. Attrezzo: la lanterna. Boss: lo Sciame di Fuliggine.
# ======================================================================
v = Lv(120)
v.ground(0, 33, 20)
v.put(3, 19, '@').put(5, 19, '?').put(8, 19, 'M').put(10, 19, '?').put(12, 19, 'V')
v.put(5, 15, 'l').put(11, 15, 'l').put(17, 10, 'l')
v.plat(13, 20, 13).put(15, 12, '*').put(18, 12, 'T')
v.put(26, 19, '*').put(30, 15, 's')
v.ground(34, 47, 22).fill(34, 21, 47, 21, '~')
v.put(37, 14, 'o').put(43, 14, 'o').put(40, 16, '*')
v.ground(48, 61, 20)
v.put(49, 19, 'C').put(50, 19, '?').put(52, 19, 'x').put(55, 19, '4').put(56, 19, '#')
v.fill(60, 8, 61, 16).col(60, 17, 'DDD').col(61, 17, 'DDD')
v.ground(62, 86, 20)
v.put(66, 19, 'V').plat(67, 72, 11).put(68, 10, 'j').put(70, 10, 'M').put(71, 10, '*')
v.plat(74, 78, 8).put(76, 7, 'R').put(78, 7, 'e')
v.put(72, 15, 's').put(80, 12, 's').put(80, 19, 'q').put(83, 19, 'c').put(85, 19, '*')
v.ground(91, 99, 18)
v.put(92, 17, 'C').plat(94, 96, 15).put(95, 14, 'j').put(97, 17, 'M').put(98, 17, '?')
v.fill(100, 0, 119, 3).fill(100, 4, 100, 14).fill(118, 4, 119, 17)
v.ground(100, 119, 18)
v.col(100, 15, 'XXX').col(117, 15, 'XXX')
v.put(109, 10, 'B')
v.put(104, 4, 'Q').put(109, 4, 'Q').put(114, 4, 'Q')
v.put(104, 17, 'b').put(109, 17, 'b').put(114, 17, 'b')
v.put(111, 16, 'H')
level(dict(id='i2', name='Bosco dei Mantici', theme='grove', music='dark', dark=True, tool='lantern', piece=1, boss='swarm', seed=23,
    signs=['Il Bosco dei Mantici è avvolto nel buio. Le ombre temono la luce: cerca la lanterna, in alto sopra il mantice.',
           'Gli sfiati di vapore ti sollevano: entra nel getto e lasciati portare in alto.',
           'Spingi la cassa sulla piastra: la porta resta aperta finché qualcosa la preme.',
           'Lo Sciame di Fuliggine odia la luce del giorno. Apri le finestre del soffitto quando ci passa sotto!']), v)

# ======================================================================
# i3 — Faro Spento: una torre da scalare nel buio. Attrezzo: la chiave del vapore. Boss: il Guardiano a Molla.
# ======================================================================
v = Lv(64, 44)
v.ground(0, 63, 40).fill(0, 0, 1, 39).fill(62, 0, 63, 39)
v.put(4, 39, '@').put(7, 39, '?').put(10, 39, 'M').put(20, 39, '*').put(26, 39, 'c').put(33, 39, '*').put(40, 39, 'q')
v.fill(2, 34, 44, 35)
v.plat(45, 48, 37).plat(52, 55, 37)
v.put(42, 33, 'C').put(30, 33, 's').put(24, 33, 'j').put(16, 33, '*').put(10, 33, 'c').put(3, 33, 'V').put(6, 30, 'l')
v.fill(8, 27, 61, 28)
v.put(12, 26, '*').put(22, 26, 's').put(30, 26, 'T').put(36, 26, '?').put(40, 26, '7').put(48, 26, 'e').put(58, 26, 'U')
v.fill(2, 20, 52, 21)
v.put(50, 19, 'C').put(44, 19, '*').put(40, 19, 'M').fill(20, 19, 34, 19, '~')
v.put(31, 16, 'o').put(26, 16, 'o').put(21, 16, 'o').put(28, 18, '*')
v.put(16, 19, 'j').put(12, 19, 's').put(9, 19, '8').put(5, 19, 'V').put(3, 19, 'q')
v.fill(2, 13, 61, 14).put(4, 13, 'FFF').put(4, 14, 'FFF')
v.put(7, 12, '?').fill(9, 2, 9, 9).col(9, 10, 'XXX').col(60, 10, 'XXX')
v.fill(2, 0, 61, 4)
v.put(35, 9, 'B')
v.plat(16, 18, 9).plat(28, 30, 9).plat(40, 42, 9)
v.put(17, 8, 'b').put(29, 8, 'b').put(41, 8, 'b')
v.put(20, 12, 'Q').put(32, 12, 'Q').put(44, 12, 'Q')
v.put(36, 11, 'H').put(52, 12, 'M').put(56, 12, '*')
level(dict(id='i3', name='Faro Spento', theme='light', music='dark', dark=True, tool='key', piece=2, boss='guardian', seed=37,
    signs=['Il Faro Spento guidava le navi del cielo. Sali fino in cima, dove il Guardiano a Molla fa la ronda.',
           'Valvole del vapore: serve la chiave per girarle. Ogni valvola alimenta sfiati e portelli del suo colore.',
           'Il Guardiano cammina sugli sfiati del pavimento. Leva in alto, vapore in basso: colpiscilo quando ci passa sopra!']), v)

# ======================================================================
# i4 — Serre Sospese: piattaforme, casse e valvole. Boss: la Pianta di Ferro.
# ======================================================================
v = Lv(120, 28)
v.ground(0, 18, 22)
v.put(3, 21, '@').put(6, 21, '?').put(10, 21, 'M').put(14, 21, '*')
v.ground(19, 41, 22)
v.put(22, 21, 'x').put(25, 21, '?').put(30, 21, '6').put(31, 21, '#').put(35, 21, 'c')
v.fill(40, 10, 41, 17).col(40, 18, 'GGGG').col(41, 18, 'GGGG')
v.ground(42, 62, 22).fill(52, 21, 58, 21, '~')
v.plat(44, 48, 19).plat(50, 54, 16).plat(56, 60, 13).plat(48, 52, 10)
v.put(45, 21, 'c').put(50, 9, 'R').put(52, 9, '*').put(58, 12, 'M').put(53, 15, '*')
v.ground(63, 76, 22)
v.put(64, 21, '?').put(66, 21, '7').put(68, 21, 'C').put(70, 21, 'U')
v.plat(71, 76, 13).put(73, 12, 'j').put(75, 12, 'q').put(74, 12, '*')
v.put(81, 10, 'o').put(87, 10, 'o').put(84, 12, '*')
v.ground(90, 99, 16)
v.put(91, 15, 'C').put(94, 15, 'e').put(97, 15, 'M').put(98, 15, '?').put(93, 11, 'r')
v.fill(100, 0, 119, 3).fill(100, 4, 100, 12).fill(118, 4, 119, 15)
v.ground(100, 119, 16)
v.col(100, 13, 'XXX').col(117, 13, 'XXX')
v.put(110, 9, 'B')
v.plat(103, 105, 12).plat(109, 111, 12).plat(115, 116, 12)
v.put(104, 11, 'b').put(110, 11, 'b').put(116, 11, 'b')
v.put(104, 15, 'Q').put(110, 15, 'Q').put(116, 15, 'Q')
v.put(107, 14, 'H')
level(dict(id='i4', name='Serre Sospese', theme='green', music='island', piece=3, boss='plant', seed=41,
    signs=['Le Serre Sospese nutrivano Mar-Ossa. Ora una pianta di ferro si beve tutta l\'acqua.',
           'Una cassa può tenere premuta una piastra al posto tuo.',
           'Con la chiave del vapore puoi aprire la valvola e svegliare lo sfiato.',
           'La Pianta di Ferro spunta accanto ai serbatoi. Rovesciale addosso l\'acqua gelata!']), v)

# ======================================================================
# i5 — Fonderia dell'Ordine: droni, metallo fuso e tre canali. Boss: il Maglio dell'Ordine.
# ======================================================================
v = Lv(130)
v.ground(0, 16, 20)
v.put(3, 19, '@').put(6, 19, '?').put(9, 19, 'M').put(14, 13, 'r')
v.ground(17, 30, 23).fill(17, 22, 30, 22, '~')
v.plat(19, 21, 18).plat(24, 26, 16).plat(28, 30, 18).put(25, 15, '*')
v.ground(31, 46, 20)
v.put(34, 19, '1').put(38, 19, 'c').put(42, 19, '*')
v.fill(46, 6, 46, 15).col(46, 16, 'DDDD')
v.ground(47, 60, 20)
v.put(48, 19, 'C').put(50, 19, 'V').plat(52, 56, 11).put(53, 10, 'j').put(54, 10, '8').put(56, 10, 'M').put(58, 8, 'r')
v.fill(60, 6, 60, 15).col(60, 16, 'FFFF')
v.ground(61, 74, 20)
v.put(63, 19, 'x').put(67, 19, '?').put(70, 19, '6').put(71, 19, '#').put(65, 13, 'r')
v.fill(74, 6, 74, 15).col(74, 16, 'GGGG')
v.ground(75, 78, 20).ground(79, 88, 23).fill(79, 22, 88, 22, '~')
v.put(81, 14, 'o').put(87, 14, 'o').put(84, 16, '*')
v.ground(89, 99, 20)
v.put(90, 19, 'C').put(92, 19, 'M').put(95, 19, 'q').plat(95, 98, 16).put(97, 15, 'e').put(96, 15, 'j').put(98, 19, '?')
v.fill(100, 0, 129, 3).fill(100, 4, 100, 16).fill(128, 4, 129, 19)
v.ground(100, 129, 20)
v.col(100, 17, 'XXX').col(127, 17, 'XXX')
v.put(114, 10, 'B')
v.plat(105, 107, 17).plat(113, 115, 17).plat(121, 123, 17)
v.put(106, 16, 'b').put(114, 16, 'b').put(122, 16, 'b')
v.put(106, 19, 'Q').put(114, 19, 'Q').put(122, 19, 'Q')
v.put(110, 18, 'H')
level(dict(id='i5', name='Fonderia dell\'Ordine', theme='forge', music='island', piece=4, boss='hammer', order=True, seed=53,
    signs=['La Fonderia dell\'Ordine del Vapore. I droni sparano getti di vapore: saltaci sopra per spegnerli.',
           'Leva, valvola e piastra: tre porte, tre colori.',
           'Il Maglio dell\'Ordine pesta il pavimento. Apri i tubi del vapore quando ci passa sopra!']), v)

# ======================================================================
# i6 — Occhio della Tempesta: anelli nel vento e il Motore della Tempesta.
# ======================================================================
v = Lv(130, 28)
v.ground(0, 14, 22)
v.put(3, 21, '@').put(6, 21, '?').put(10, 21, 'M')
v.put(18, 16, 'o').put(24, 16, 'o').put(30, 16, 'o').put(36, 16, 'o').put(21, 18, '*').put(27, 18, '*').put(33, 18, '*')
v.ground(41, 52, 20)
v.put(42, 19, 'C').put(45, 19, 'c').put(48, 14, 'r').put(51, 19, '*')
v.ground(53, 70, 20)
v.put(56, 19, 'V').plat(57, 62, 11).put(58, 10, 'j').put(60, 10, 'M').put(61, 10, '7')
v.plat(64, 68, 9).put(66, 8, 'e').put(67, 8, '*')
v.fill(70, 6, 70, 15).col(70, 16, 'DDDD')
v.ground(71, 95, 20)
v.put(72, 19, 'C').fill(78, 19, 80, 19, '~').fill(86, 19, 88, 19, '~').put(83, 13, 'r').put(90, 19, 'q').put(84, 19, '*').put(93, 19, 'M').put(94, 19, '?')
v.fill(96, 0, 129, 3).fill(96, 4, 96, 16).fill(128, 4, 129, 19)
v.ground(96, 129, 20)
v.col(96, 17, 'XXX').col(127, 17, 'XXX')
v.put(112, 8, 'B')
v.put(102, 19, 'Q').put(112, 19, 'Q').put(122, 19, 'Q')
v.put(104, 19, 'b').put(114, 19, 'b').put(124, 19, 'b')
v.put(108, 18, 'H')
level(dict(id='i6', name='Occhio della Tempesta', theme='storm', music='storm', storm=True, piece=5, boss='engine', seed=67,
    signs=['L\'Occhio della Tempesta: qui nacque il Motore che spezzò il cuore della balena. Aggrappati agli anelli!',
           'Il Motore della Tempesta si nutre di fulmini. Alza i parafulmini quando ci passa sopra!']), v)

# ======================================================================
# s1 — Relitti (isola segreta, visibile solo con la tempesta)
# ======================================================================
v = Lv(72, 24)
v.ground(0, 12, 18)
v.put(3, 17, '@').put(6, 17, '?').put(9, 17, 'M')
v.ground(13, 40, 20).plat(14, 15, 17)
v.plat(16, 26, 15).plat(28, 38, 12)
v.put(18, 14, '*').put(22, 14, '*').put(25, 14, 'q').put(30, 11, '*').put(34, 11, '*').put(37, 11, 'q')
v.put(20, 19, 'c').put(34, 19, 'c').put(27, 19, '*')
v.put(42, 8, 'o').put(48, 8, 'o')
v.ground(52, 71, 18)
v.put(53, 17, 'C').plat(55, 57, 15).plat(58, 62, 12).put(60, 11, 'R').put(61, 11, '*').put(66, 17, 'M').put(70, 17, 'j')
level(dict(id='s1', name='Relitti', theme='wreck', music='island', secret=True, seed=71,
    signs=['Qui riposano le navi del cielo che la tempesta ha inghiottito. Forse una di loro portava una mappa…']), v)

# ======================================================================
# s2 — Atollo di Cristallo (isola segreta, visibile solo con la tempesta)
# ======================================================================
v = Lv(72, 24)
v.ground(0, 10, 18)
v.put(3, 17, '@').put(6, 17, '?').put(8, 17, 'M')
v.ground(14, 16, 16).ground(19, 21, 14).ground(24, 26, 12)
v.put(15, 15, '*').put(20, 13, '*').put(25, 11, '*')
v.ground(27, 40, 22).fill(27, 21, 40, 21, '~')
v.put(30, 9, 'o').put(36, 9, 'o').put(33, 11, '*')
v.ground(41, 52, 14)
v.put(42, 13, 'C').put(45, 13, 'M').put(48, 13, 'c').put(52, 13, 'V')
v.plat(53, 57, 7).put(55, 6, 'R').put(56, 6, '*')
v.ground(53, 71, 18)
v.put(60, 17, 'j').put(64, 17, 'q').put(67, 17, '*').put(70, 17, '*')
level(dict(id='s2', name='Atollo di Cristallo', theme='crystal', music='island', secret=True, seed=83,
    signs=['L\'Atollo di Cristallo appare solo quando la tempesta squarcia le nuvole. Sbrigati a esplorarlo!']), v)

# ----------------------------------------------------------------------
out = os.path.join(os.path.dirname(__file__), '..', 'web', 'src', '06_levels.js')
with open(out, 'w', encoding='utf-8', newline='\n') as f:
    f.write('// Solenmar — livelli delle isole (generato da tools/levels.py, non modificare a mano). © Roberto Di Flumeri\n')
    f.write("'use strict';\n(window.SM.DATA = window.SM.DATA || {}).levels = ")
    f.write(json.dumps(LEVELS, ensure_ascii=False, indent=0).replace('\n', ''))
    f.write(';\n')
print('livelli:', ', '.join(l['id'] for l in LEVELS))

# PayRecap — © Roberto Di Flumeri
# Cedolini fittizi in formati diversi (caselle, tabelle girate, lettere distanziate, modulo prestampato, foto storta).
# Uso: python genera_modelli.py [cartella dei PDF]; aggiorna anche le posizioni usate dagli unit test.
import sys, os, io
from reportlab.lib.pagesizes import A4
from reportlab.pdfgen import canvas
from PIL import Image
import pymupdf
QUI = os.path.dirname(os.path.abspath(__file__)); OUT = sys.argv[1] if len(sys.argv) > 1 else QUI
RIS = os.path.join(QUI, '..', 'app', 'src', 'test', 'resources'); W, H = A4

class F:  # foglio: y dall'alto
    def __init__(s, solo=None): s.b = io.BytesIO(); s.c = canvas.Canvas(s.b, pagesize=A4); s.solo = solo
    def et(s, x, y, t, d=5.5, f='Helvetica'):
        if s.solo != 'valori': s.c.setFont(f, d); s.c.drawString(x, H - y, t)
    def va(s, x, y, t, d=9, dx=True, f='Helvetica-Bold'):
        if s.solo != 'etichette': s.c.setFont(f, d); (s.c.drawRightString if dx else s.c.drawString)(x, H - y, t)
    def box(s, x, y, w, h):
        if s.solo != 'valori': s.c.setLineWidth(.4); s.c.rect(x, H - y - h, w, h)
    def casella(s, x, y, w, t, v='', dx=True, h=24): s.box(x, y, w, h); s.et(x + 2, y + 7, t); v and s.va(x + w - 3 if dx else x + 4, y + 20, v, dx=dx)
    def fine(s): s.c.showPage(); s.c.save(); return s.b.getvalue()

def caselle(solo=None):
    f = F(solo)
    f.casella(30, 30, 240, 'CODICE DITTA   0042', 'Officine Aurora S.r.l.', False); f.casella(270, 30, 140, 'POS. INAIL', '12345678/90', False); f.casella(410, 30, 155, 'MESE DI RETRIBUZIONE', 'MAGGIO 2026')
    f.casella(30, 54, 60, 'COD.DIP.', '118'); f.casella(90, 54, 200, 'COGNOME E NOME', 'BIANCHI ANNA', False); f.casella(290, 54, 275, 'CODICE FISCALE', 'BNCNNA80A41H501X', False)
    f.casella(30, 78, 90, 'ASSUNZIONE', '1/03/2015'); f.casella(120, 78, 80, 'SCADENZA CONTR.'); f.casella(200, 78, 190, 'CONTRATTO DI LAVORO', 'METALMECCANICI ARTIGIANI', False); f.casella(390, 78, 110, 'DESCRIZIONE QUALIFICA', 'Impiegata', False); f.casella(500, 78, 65, 'LIVELLO', '4', False)
    for i, (n, v) in enumerate([('FERIE', ('12,00', '66,67', '40,00', '38,67')), ('PERMESSI RIDUZIONE ORARIO', ('4,00', '23,33', '16,00', '11,33')), ('PERMESSI EX FESTIVITA\'', ('', '13,33', '8,00', '5,33'))]):
        x = 30 + i * 178; f.box(x, 106, 178, 10); f.et(x + 50, 113, n + '   (ORE)')
        for k, t in enumerate(('RES. ANNI PREC.', 'MATURATI', 'GODUTI', 'RESIDUI TOTALI')): f.casella(x + k * 44.5, 116, 44.5, t, v[k])
    y = 160
    for x, t in ((34, 'VOCE'), (70, 'DESCRIZIONE'), (300, 'Quantita\''), (360, 'Base'), (420, 'TRATTENUTE'), (505, 'COMPETENZE')): f.et(x, y, t, 7)
    for c, d, q, b, t, k in (('1', 'Retribuzione ordinaria', '173,000', '10,82000', '', '1.871,86'), ('45', 'Straordinario 25%', '6,000', '13,52500', '', '81,15'), ('200', 'Ferie godute', '8,000', '', '', ''), ('640', 'Trattenuta mensa', '12,000', '1,50000', '18,00', '')):
        y += 13; f.va(60, y, c, f='Helvetica'); f.va(70, y, d, dx=False, f='Helvetica'); f.va(340, y, q, f='Helvetica'); b and f.va(405, y, b, f='Helvetica'); t and f.va(470, y, t, f='Helvetica'); k and f.va(560, y, k, f='Helvetica')
    f.casella(30, 560, 130, 'IMPONIBILE CONTRIBUTIVO', '1.953,01'); f.casella(160, 560, 130, 'RETRIBUZIONE UTILE TFR', '1.871,86'); f.casella(290, 560, 275, 'TOTALE SPETTANTE', '1.953,01')
    for x, w, t in ((30, 200, 'DESCRIZIONE CONTRIBUTO'), (230, 60, 'ALIQ.'), (290, 80, 'IMPONIBILE'), (370, 90, 'IMPORTO'), (460, 105, 'TOTALE CONTRIBUTI')): f.casella(x, 584, w, t, h=50)
    f.va(34, 604, 'INPS', dx=False); f.va(287, 604, '9,190'); f.va(367, 604, '1.953,00'); f.va(457, 604, '179,48'); f.va(34, 618, 'CONTRIBUTO ENTE BILATERALE', dx=False); f.va(457, 618, '2,00'); f.va(562, 630, '181,48')
    f.casella(30, 634, 130, 'IMPONIBILE FISCALE', '1.771,53'); f.casella(160, 634, 100, 'IRPEF LORDA', '407,45'); f.casella(260, 634, 110, 'DETR. LAV.DIPENDENTE', '178,20'); f.casella(370, 634, 195, 'DETR. CONIUGE'); f.casella(30, 658, 130, 'IRPEF NETTA', '229,25'); f.casella(160, 658, 100, 'ADDIZ. REGIONALE', '27,40'); f.casella(260, 658, 110, 'ADDIZ. COMUNALE', '9,10')
    f.et(20, 690, 'PROGRESSIVI ANNO', 5); f.casella(30, 692, 130, 'IMPONIBILE FISCALE', '8.901,10'); f.casella(160, 692, 100, 'IRPEF NETTA', '1.140,02'); f.casella(260, 692, 110, 'NETTO', '7.200,55')
    f.casella(190, 740, 80, 'TOTALE COMPETENZE', '1.953,01'); f.casella(270, 740, 80, 'TOTALE TRATTENUTE', '465,23'); f.casella(350, 740, 60, 'ARR. PRECEDENTE', '0,12'); f.casella(410, 740, 60, 'ARR. ATTUALE', '0,34'); f.casella(470, 740, 95, 'NETTO IN BUSTA', '1.488,00')
    return f.fine()

def girata():
    f = F(); n = 'Helvetica'
    f.va(40, 40, 'Cooperativa Il Melograno', 11, False); f.et(40, 60, 'Azienda: Cooperativa Il Melograno', 8); f.et(360, 60, 'Periodo dal 01/04/2026 al 30/04/2026', 8)
    f.et(40, 80, 'CCNL: Cooperative Sociali', 8); f.et(360, 80, 'Liv. C1   Rapporto: T.Indet.', 8)
    y = 120
    for d, v in (('Retribuzione lorda', '1.520,40'), ('Contributo IVS 9,19%', '139,72-'), ('IRPEF', '121,18-'), ('Addizionale regionale 2025', '18,30-'), ('Addizionale comunale saldo 2025', '6,20-'), ('Acconto add. comunale 2026', '3,00-')): f.et(40, y, d, 9); f.va(540, y, v, f=n); y += 15
    f.et(300, 260, 'Ferie', 8); f.et(380, 260, 'Permessi', 8); f.et(460, 260, 'Banca ore', 8)
    for i, (t, a, b, c) in enumerate((('Residuo A.P.', '3,00', '10,00', ''), ('Maturato', '8,67', '12,00', '4,00'), ('Goduto', '2,00', '6,00', '1,00'), ('Residuo', '9,67', '16,00', '3,00'))):
        f.et(200, 274 + i * 13, t, 8); f.va(320, 274 + i * 13, a, 8, f=n); f.va(410, 274 + i * 13, b, 8, f=n); c and f.va(495, 274 + i * 13, c, 8, f=n)
    f.et(40, 400, 'T O T A L E  C O M P E T E N Z E', 8); f.va(260, 400, '1.520,40'); f.et(40, 416, 'Tot. ritenute', 8); f.va(260, 416, '288,40'); f.et(320, 416, 'N E T T O   A   P A G A R E', 8); f.va(560, 416, '1.232,00', 11)
    return f.fine()

def pubblico():
    f = F(); n = 'Courier'
    f.et(40, 40, 'COMUNE DI VALCHIARA', 11, n); f.et(40, 58, 'Rata: Marzo 2026', 9, n); f.et(300, 58, 'Contratto: tempo indeterminato', 9, n); f.et(40, 74, 'Inquadramento  D3', 9, n)
    f.et(40, 100, 'DATI RIEPILOGATIVI DELLA RETRIBUZIONE', 9, n); y = 118
    for d, v in (('Totale lordo', '2.310,55'), ('Ritenute previdenziali', '251,90'), ('Ritenute fiscali', '342,77'), ('Altre ritenute', '12,00'), ('Totale ritenute', '640,07'), ('Totale netto', '1.670,48')): f.et(60, y, d, 9, n); f.va(420, y, v, f=n); y += 14
    f.et(40, 230, 'ADD.REG. rata 3/11', 9, n); f.va(420, 230, '24,40', f=n); f.et(40, 244, 'ADD.COM. rata 3/11', 9, n); f.va(420, 244, '9,00', f=n); f.et(40, 258, 'IMPONIBILE IRPEF', 9, n); f.va(420, 258, '2.058,65', f=n)
    return f.fine()

def giotto():
    """Modulo a caselle con etichette molto abbreviate, valori in Courier e scritte verticali sul bordo (tredicesima)."""
    f = F(); k = 595 / 610; E = lambda x, y, t: f.et((x - 17) * k, (y - 13) * k, t, 5.6); V = lambda x, y, t, dx=True, d=7.4, n='Courier': f.va((x - 17) * k, (y - 13) * k, t, d, dx, n)
    def righe(ys, xs):
        for y in ys: f.c.line((45 - 17) * k, H - (y - 13) * k, (607 - 17) * k, H - (y - 13) * k)
    f.c.setLineWidth(.4); righe((90, 116, 141, 154, 166, 304, 317, 355, 368, 556, 568, 582, 594, 619, 632, 657, 670, 695, 707, 720, 732), ())
    f.c.setFillGray(.93)
    for y in range(382, 545, 26): f.c.rect((46 - 17) * k, H - (y + 13 - 13) * k, 560 * k, 13 * k, stroke=0, fill=1)
    f.c.setFillGray(0)
    V(147, 51, 'ROSSIMP', False, 7, 'Courier-Bold'); V(202, 51, 'ROSSI IMPIANTI  SRL', False, 8.5, 'Courier-Bold'); V(202, 64, 'VIA DELLE PROVE, 60', False); V(202, 76, '80035 NOLA', False)
    E(509, 89, 'AUT. NUMERAZIONE'); V(509, 101, 'UNITARIA:', False); V(605, 113, '23720'); V(509, 126, 'DEL:', False); V(605, 126, '16/01/2009'); V(509, 139, 'NR:', False); V(605, 139, '122717')
    for x, t in ((153, 'POS.INPS'), (213, 'POS. INAIL'), (258, 'V.TINAIL'), (302, 'CODICE FISCALE'), (417, 'CONTRATTO')): E(x, 102, t)
    V(147, 113, '1234567890', False); V(204, 113, '1234567890', False); V(257, 113, '3 722', False); V(286, 113, '01234567890', False); V(373, 113, 'METALMECCANICA - P.M.I.', False)
    for x, t in ((161, 'CODICE'), (211, 'MATRICOLA'), (266, 'DATA ASS.'), (325, 'DATA CESS.'), (374, 'N.E DATA PR.SCATTO'), (443, 'LIVELLO'), (485, '% PT')): E(x, 126, t)
    V(198, 138, '9'); V(253, 138, '9'); V(257, 138, '10/02/2026', False); V(436, 138, '01/03/2028'); V(441, 138, '1', False)
    for x, t in ((77, 'QUALIFICA'), (152, 'T.C.'), (193, 'MANSIONE'), (285, 'FUNZIONE'), (521, 'DATA E ORA DI STAMPA')): E(x, 151, t)
    V(47, 163, 'OPERAIO T. PIENO', False); V(605, 163, '21/12/2026 12:37')
    E(110, 176, 'LUOGO DI NASCITA'); E(241, 176, 'DATA NASCITA'); E(294, 176, 'NAZ'); V(47, 189, 'NAPOLI (NA)', False); V(290, 189, '17/01/1980'); V(323, 189, '9', False); V(570, 189, 'ROSSIMP')
    E(63, 201, 'CODICE FISCALE'); V(47, 213, 'VRDMRA80A17F839X', False); V(338, 213, 'VERDI MARIO', False, 8, 'Courier-Bold'); V(338, 238, 'VICO DI PROVA, 61', False); V(338, 266, '80013 CASALNUOVO DI NAPOLI (NA)', False); V(338, 283, 'CODICE CNEL: C018', False)
    for x, t in ((92, 'AA PREC'), (133, 'MATUR.'), (166, 'GODUTE'), (202, 'RESIDUE'), (238, 'SPETTANTI'), (276, 'TEORICHE')): E(x, 226, t)
    for y, t, v in ((239, 'FERIE', ('16,70', '13,60', '3,10', '18,33', '4,73')), (251, 'PERMESSI', ('86,70', '11,00', '75,70', '95,33', '84,33')), (264, 'ROL', ())):
        E(56, y, t)
        for x, n in zip((161, 197, 235, 272, 310), v): V(x, y, n)
    for x, t in ((48, 'GG RETR.'), (93, 'GG LAV.'), (131, 'HH RETR.'), (177, 'HH LAV.'), (222, 'SETT.')): E(x, 276, t)
    for x, t in ((47, 'ANF'), (64, 'GG'), (127, 'TAB'), (172, 'N.'), (217, 'REDDITO')): E(x, 302, t)
    g = lambda x, y, t: V(x, y, t, False, 7)
    for x, t in ((58, 'PAGA BASE'), (122, 'CONTINGENZA'), (188, "SCATTI D'ANZI"), (283, 'EDR'), (328, 'PREMIO PRODUZ'), (397, 'SUPERMINIMO A'), (469, 'TERZO ELEMENT'), (545, 'INTEGRATIVO')): g(x, 314, t)
    V(113, 327, '1.639,96'); V(466, 327, '5,16')
    for x, t in ((57, "INDENNITA'"), (122, 'SUPERMINIMO'), (187, 'SUPERMINIMO X'), (264, 'AD PERSONAM'), (333, 'ASSORBIBILE'), (409, "INDENNITA'"), (489, 'PREMIO')): g(x, 340, t)
    E(560, 340, 'TOTALE'); V(605, 352, '1.645,12')
    for x, t in ((49, 'CODICE'), (162, 'DESCRIZIONE'), (301, "QUANTITA'"), (357, 'VALORE BASE'), (418, 'VAL. FIGURATIVO'), (487, 'COMPETENZE'), (555, 'TRATTENUTE')): E(x, 365, t)
    for y, c, d, q, b, fi, co, tr in ((377, 'C3801', 'TREDICESIMA', '11,000', '137,09333', '', '1.508,03', ''), (390, 'C7222', 'IMPORTO RINNOVI DETASSABILI', '1,000', '60,82445', '60,82+', '', ''), (403, 'C7223', 'IMPORTO RINNOVI DETASSATI', '1,000', '60,82000', '60,82+', '', ''), (415, 'C7224', 'IMPOSTA SOSTITUTIVA RINNOVI DE', '1,000', '3,04100', '', '', '3,04')):
        V(47, y, c, False); V(82, y, d, False)
        for x, v in ((337, q), (405, b), (472, fi), (538, co), (605, tr)): v and V(x, y, v)
    V(82, 541, '-----------------NOTE-----------------', False); V(82, 553, 'Imponibile utilizzato per il calcolo delle detrazioni: 16.763,71', False)
    for x, t in ((67, 'ENTE'), (119, 'IMP. IVS'), (174, 'CTR IVS'), (225, 'IMP. ALTRI'), (278, 'CTR ALTRI'), (324, 'IMP.AGG.IVS'), (372, 'CTR AGG IVS'), (432, 'IMP. INAIL'), (549, 'TOT.CTR PREVID.')): E(x, 565, t)
    V(46, 579, 'M', False, 6); V(54, 579, 'INPS', False); V(160, 579, '1.508,00'); V(209, 579, '138,59'); V(472, 579, '1.508,00'); V(605, 579, '138,59'); V(46, 591, 'A', False, 6); V(160, 591, '17.447,00'); V(209, 591, '1.603,42'); V(472, 591, '17.447,00'); E(549, 603, 'TOT.CONTRIBUTI')
    for x, t in ((62, 'IMP. FISCALE'), (118, 'ON. DEDUC.'), (173, 'IRPEF LORDA'), (223, 'TOT. DETRAZ.'), (277, 'IRPEF NETTA'), (328, 'IMP.FISC.ARR.TS'), (396, 'IRPEF ARR.TS'), (453, '% TS'), (485, 'RESTITUZ.IRPEF'), (554, 'TOT. RIT. FISC.')): E(x, 629, t)
    V(46, 642, 'M', False, 6); V(113, 642, '1.308,62'); V(218, 642, '300,98'); V(323, 642, '300,98'); V(605, 642, '300,98')
    V(46, 654, 'A', False, 6); V(113, 654, '15.376,37'); V(218, 654, '3.536,56'); V(264, 654, '1.737,00'); V(323, 654, '1.799,56'); E(488, 654, 'ARROT.M.ATT.'); E(549, 654, 'ARROT.M.P.REC.')
    for x, t in ((56, 'GG'), (76, 'DETR.LAV'), (112, 'NUCL.NUM'), (156, 'CONIUGE'), (197, 'N.   %   FIGLI'), (263, 'N.  %  FIGLI <3 AA'), (335, 'N.% FIGLI CON DISAB.'), (411, 'N. ALTRI FAM')): E(x, 667, t)
    V(538, 667, '0,78'); V(605, 667, '0,20'); E(481, 680, 'TOT. COMPETENZE'); E(549, 680, 'TOT.TRATTENUTE'); V(46, 692, 'A', False, 6); V(54, 692, '294', False); V(107, 692, '1737,00'); V(538, 692, '1.508,81', n='Courier-Bold'); V(605, 692, '442,81', n='Courier-Bold')
    for x, t in ((74, 'HH/GG'), (118, 'IMPONIBILE'), (172, 'ACCANTONAM.'), (230, 'CTR L.297'), (268, 'TFR FONDI PREV.'), (331, 'ACCANT. NETTO'), (410, 'ONERI DETR.')): E(x, 705, t)
    E(508, 705, 'RETRIBUZIONE NETTA'); V(168, 717, '1.508,03'); V(222, 717, '111,71'); V(266, 717, '7,54'); V(388, 717, '104,17'); V(478, 724, '€', False, 11, 'Helvetica-Bold'); V(570, 722, '1.066,00', n='Courier-Bold', d=11); E(50, 717, 'TFR')
    for x, t in ((66, 'IMP.TASS.SEP.'), (174, 'ALIQ. IRPEF'), (248, 'IRPEF TASS.SEP.')): E(x, 730, t)
    V(509, 740, 'PERIODO PAGA', False); V(479, 754, 'TREDICESIMA 2026', False, 10, 'Courier-Bold'); E(50, 740, 'COORD.'); E(48, 753, 'BANCARIE'); V(92, 753, '-', False); E(321, 748, 'FIRMA'); V(605, 772, 'TOTALI', d=5)
    for x, t, n in ((40, 'Mod.G01/U011 - Elaborato con PROVA - Software Italia S.r.l. - Aut.INAIL N. 328 del 16.01.2009. - Riproduzione vietata', 'Helvetica'), (40, '1581987-ALGDI1PAVUD5046CQ1NNYaz0xc1ole', 'Courier-Bold')):
        f.c.saveState(); f.c.translate((x - 17) * k, H - ((850 if n == 'Helvetica' else 535) - 13) * k); f.c.rotate(90); f.c.setFont(n, 5.5); f.c.drawString(0, 0, t); f.c.restoreState()
    return f.fine()

def moderna():
    """Libro unico con intestazione a caselle, voci al centro e riquadri di riepilogo in fondo."""
    f = F(); k = 595 / 536; E = lambda x, y, t, d=5.2, n='Helvetica': f.et((x - 70) * k, (y - 22) * k, t, d, n); V = lambda x, y, t, dx=True, d=7: f.va((x - 70) * k, (y - 22) * k, t, d, dx, 'Helvetica')
    E(90, 102, 'LIBRO UNICO DEL LAVORO', 6, 'Helvetica-Bold'); E(239, 102, 'Sede INAIL'); E(314, 102, 'Autorizzazione N.'); E(406, 102, 'del'); E(477, 102, 'Num. Progressivo:')
    E(90, 115, 'AURORA TECHNOLOGY SERVICES S.R.L', 8, 'Helvetica-Bold'); V(90, 124, 'Via delle Prove', False); V(229, 124, '10', False); V(90, 133, '20154', False); V(124, 133, 'MILANO', False)
    for x, t, xv, v in ((337, 'Qualifica', 331, 'Impiegato'), (395, 'Livello', 398, 'B2'), (429, '% Part-Time', 0, '')): E(x, 109, t); v and V(xv, 117, v, False)
    for x, t, xv, v in ((317, 'Data Ass. Conv.', 319, '11/07/2023'), (371, 'Data Assunzione', 376, '11/07/2023'), (428, 'Data Cessazione', 0, '')): E(x, 126, t); v and V(xv, 133, v, False)
    for x, t, xv, v in ((321, 'Data Nascita', 319, '03/01/1980'), (385, 'Codice Fiscale', 368, 'VRDMRA80A03F839X'), (490, 'Comune Residenza Fiscale', 499, 'VOLLA    NA')): E(x, 139, t); V(xv, 146, v, False)
    for x, t, xv, v in ((129, 'Matricola Inps', 111, '1234567890 03'), (224, 'Codice Fiscale', 223, '01234567890'), (346, 'Cod./Posizione INAIL', 352, '12345678/99'), (500, 'Contratto', 452, 'Metalmeccanici industria')): E(x, 157, t); V(xv, 163, v, False)
    V(543, 163, 'Cnel: C011', False); E(99, 171, 'Tipo Contratto'); V(163, 170, 'Tempo indeterminato', False); E(247, 170, 'Scadenza T.D.')
    for x, t, v in ((441, 'GG INPS', '26,00'), (477, 'GG Detr.', '31,00'), (513, 'GG Anf.', '26,00'), (551, 'Settim.', '')): E(x, 179, t); v and V(x + 20, 186, v)
    for y, t, v in ((183, 'Minimo retr.', '2.542,98'), (190, 'Scatti', '36,41'), (196, 'Superm. ass.', '402,85')): V(90, y, t, False); V(303, y, v)
    for y, t, v in ((206, 'Codice:', '15124'), (214, 'SAP Nr.:', '13690000'), (223, 'Nominativo:', 'VERDI MARIO'), (231, 'Sede:', 'Napoli')): E(330, y, t); V(361, y, v, False)
    E(419, 262, 'Periodo Competenza'); V(176, 276, 'TOTALE', False, 9); V(303, 276, '2.982,24', d=9); V(377, 276, 'Luglio    2026', False, 8)
    V(90, 291, 'Variabili 06/2026', False, 6.5); V(123, 300, 'Massimale Contributivo Legge 335/1995 : S', False, 6.5)
    def testa(y, *v):
        for x, t in v: E(x, y, t, 5, 'Helvetica-Bold')
    testa(309, (123, 'VOCI RETRIBUTIVE'), (282, 'ORE/GIORNI'), (323, 'IMPORTO UNITARIO'), (403, 'IMPORTI FIGURATI'), (488, 'TRATTENUTE'), (545, 'COMPETENZE'))
    def voce(y, c, d, *v):
        V(90, y, c, False); V(123, y, d, False)
        for x, t in zip((315, 376, 451, 517, 579), v): t and V(x, y, t)
    voce(318, 'AA245', 'Retribuzione', '26,00', '114,70154', '', '', '2.982,24'); voce(327, 'FEHGN', 'Ferie godute*', '8,00'); voce(336, 'FRIBMP', 'Contatore Fr.Benefit MP*', '', '', '235,00'); voce(345, 'S02500', 'Maggiorazione 25%', '4,40', '4,30960', '', '', '18,96'); voce(354, 'S03000', 'Maggiorazione 30%', '2,00', '5,17151', '', '', '10,34'); voce(362, 'S12500', 'Straordinario 125%', '19,60', '21,54798', '', '', '422,34'); voce(371, 'TN0171', 'Buono Pasto Esente*', '20,00', '8,00000', '160,00'); voce(380, 'W1100', 'Vers.TFR a F.Tesor. corr.', '', '100,00000', '203,74')
    testa(388, (123, 'TRATTENUTE PREVIDENZIALI'), (347, 'IMPONIBILI'), (424, 'ALIQUOTE'), (488, 'TRATTENUTE'), (545, 'COMPETENZE'))
    voce(397, '005', 'INPS-FPLD/IVS', '', '3.434,00', '9,190', '315,58'); V(247, 397, 'c/DIP', False); voce(406, '035', 'INPS-Cig straord.', '', '3.434,00', '0,300', '10,30'); V(247, 406, 'c/DIP', False); testa(414, (350, 'CTB. DED.'), (415, 'CTB.NON DED.')); voce(423, 'R90017', 'F.do Sostit.Sanitario - PROVA', '', '22,86')
    testa(432, (123, 'ADDIZIONALI'), (300, 'ANNO'), (335, 'IMPON/RATA'), (420, 'FIGURATIVE'), (488, 'TRATTENUTE'), (545, 'COMPETENZE'))
    voce(441, '001', 'Addizionale regionale', '2025', '94,74', '378,95', '94,74'); V(123, 450, 'CAMPANIA', False); voce(459, '002', 'Addizionale comunale', '2025', '21,98', '87,94', '21,98'); voce(468, '002', 'Addizionale comunale', '2026', '10,78', '43,13', '10,78'); V(123, 477, 'VOLLA', False)
    V(123, 494, 'Ferie anno 2024: stima al 30 giugno 2026 dell\'eccedenza liquidabile nel cedolino di settembre 2026 :   0,00', False, 6.2)
    E(139, 557, 'Descrizione Imponibile Fiscale'); V(92, 563, 'Emolumenti correnti', False); E(310, 557, 'Imponibili'); V(361, 563, '3.108,00'); E(394, 557, 'Lordo'); V(451, 563, '792,31'); E(465, 557, 'Totale Trattenute'); E(527, 557, 'Totale Competenze'); V(517, 585, '1.122,74'); V(580, 585, '3.433,88')
    E(94, 602, 'IBAN'); V(120, 600, 'IT00X0000000000000000000000', False, 6.5); V(281, 600, 'Data valuta: 27-07-2026', False, 6.5); V(490, 607, 'NETTO', False, 9); V(547, 631, '2.311,14', d=9)
    def fila(y, dy, *v):
        for x, t, xv, n in v: E(x, y, t); n and V(xv, y + dy, n)
    fila(617, 10, (93, 'Acc.TFR 31/12 AP', 148, '5.689,06'), (155, 'TFR F. C. 31/12AP', 0, ''), (221, 'Accant. TFR AC', 270, '1.322,04'), (277, 'TFR F. Compl. AC', 0, ''), (338, 'Anticipazioni AC', 0, ''), (399, 'TFR a Tesoreria AC', 451, '1.322,04'))
    fila(645, 8, (99, 'Imposta Lorda', 148, '792,31'), (156, 'Detr. Lav. Dip.', 202, '93,91'), (214, 'Detr. Coniuge', 0, ''), (270, 'Detr. Figli', 0, ''), (312, 'Detr. Altri Fam.', 0, ''), (371, 'Ulteriori Detr.', 423, '29,04'), (468, 'Totale Detrazioni', 517, '122,95'), (531, 'Imposta Netta', 580, '669,36'))
    fila(666, 7, (99, 'Retr. Utile TFR', 148, '2.982,24'), (152, 'Ctr Az. F di Compl.', 0, ''), (206, 'TFR F. di Compl.', 0, ''), (263, 'Imponibile Fiscale Annuo', 326, '18.616,14'), (343, 'Imposta Lorda', 390, '4.510,03'), (393, 'Detrazioni Effettive', 451, '1.258,95'), (468, 'Imposta Dovuta', 0, ''), (531, 'Imposta Pagata', 580, '3.251,08'))
    fila(683, 7, (93, 'Imp. INPS Progr.', 148, '19.447,00'), (154, 'Ctr. INPS Progr.', 202, '1.845,51'), (210, 'Ctr. Dip INPS', 255, '325,88'), (259, 'Cong. Credito', 0, ''), (303, 'Cong. Debito', 0, ''), (345, 'Detr. Lavoro Dipend.', 399, '830,28'), (409, 'D. Coniuge', 0, ''), (463, 'D. Figli', 0, ''), (500, 'D. Altri Fam.', 0, ''), (543, 'Detraz. Altre', 0, ''))
    for x, t in ((192, 'Maturate'), (255, 'Godute'), (325, 'Residue AP'), (393, 'Residue AP2'), (476, 'Saldo'), (529, 'Arrot. Precedente')): E(x, 704, t)
    for y, t, v in ((711, 'FERIE', ('93,80', '56,00', '', '-13,00', '24,80')), (720, 'R.O.L.', ('60,67', '8,00', '104,00', '107,00', '263,67')), (729, 'B.ORE', ('14,40', '8,00', '', '', '6,40'))):
        V(98, y, t, False)
        for x, n in zip((219, 275, 361, 421, 497), v): n and V(x, y, n)
    E(533, 731, 'Arrot. Attuale')
    return f.fine()

def salva(nome, dati):
    open(os.path.join(OUT, nome + '.pdf'), 'wb').write(dati); w = pymupdf.open(stream=dati)[0].get_text('words')
    if w and nome != 'modello_prestampato': os.makedirs(RIS, exist_ok=True); open(os.path.join(RIS, nome + '.tsv'), 'w', encoding='utf-8', newline='\n').write('\n'.join('\t'.join([q[4]] + ['%.1f' % v for v in q[:4]]) for q in w))
def foto(d, dpi=200): p = pymupdf.open(stream=d)[0].get_pixmap(dpi=dpi); return Image.frombytes('RGB', (p.width, p.height), p.samples)

salva('modello_caselle', caselle()); salva('modello_girato', girata()); salva('modello_pubblico', pubblico()); salva('modello_giotto', giotto()); salva('modello_moderno', moderna())
# modulo prestampato: le etichette sono un'immagine, nel PDF c'è solo il testo dei valori
b = io.BytesIO(); foto(caselle('etichette')).save(b, 'PNG'); d = pymupdf.open(stream=caselle('valori')); d[0].insert_image(d[0].rect, stream=b.getvalue(), overlay=False); salva('modello_prestampato', d.tobytes(deflate=True))
# foto storta con sfondo, e foto girata di 90 gradi
im = foto(caselle(), 170); s = Image.new('RGB', (im.width + 260, im.height + 260), (96, 84, 72)); s.paste(im, (130, 130)); s.rotate(3.2, fillcolor=(96, 84, 72), resample=Image.BICUBIC).point(lambda v: int(v * .82 + 12)).save(os.path.join(OUT, 'foto_storta.jpg'), quality=72)
foto(girata(), 150).rotate(90, expand=True).save(os.path.join(OUT, 'foto_girata.jpg'), quality=75)
print('ok')

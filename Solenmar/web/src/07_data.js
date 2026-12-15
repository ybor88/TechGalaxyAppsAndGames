// Solenmar — storia, personaggi, dialoghi, scelte e finali. © Roberto Di Flumeri
'use strict';
(() => {
  const SM = window.SM;
  const D = (SM.DATA = SM.DATA || {});

  D.WHO = {
    tock: { name: 'Tock', sprite: 'tock_idle' },
    odra: { name: 'Odra, la timoniera', sprite: 'odra' },
    fumo: { name: 'Fumo, il cartografo', sprite: 'fumo' },
    brunella: { name: 'Brunella, l\'inventrice', sprite: 'brunella' },
    zaffo: { name: 'Zaffo, il mercante', sprite: 'zaffo' },
    lio: { name: 'Lio, il giardiniere', sprite: 'lio' },
    vesper: { name: 'Vesper dell\'Ordine', sprite: 'vesper' },
    sign: { name: 'Cartello', sprite: null },
    page: { name: 'Pagina ritrovata', sprite: 'page' },
    '': { name: '', sprite: null },
  };

  D.characters = [
    { id: 'tock', bio: 'Apprendista cartografo e meccanico. Il suo inchiostro di nuvola rende vere le rotte che disegna.' },
    { id: 'odra', bio: 'Timoniera di Solenmar da trent\'anni. Parla poco, ascolta il respiro della balena.' },
    { id: 'fumo', bio: 'Il vecchio maestro di Tock. Tossisce vapore e ricorda ogni nuvola che abbia mai disegnato.' },
    { id: 'brunella', bio: 'Inventrice dell\'Officina. Ha costruito l\'aliante di Tock con un ombrello e una caldaia.' },
    { id: 'zaffo', bio: 'Mercante di tutto e del contrario di tutto. Sa leggere le mappe rare, a modo suo.' },
    { id: 'lio', bio: 'Il più giovane giardiniere della Serra. Colleziona semi di nuvola e nomi di stelle.' },
    { id: 'vesper', bio: 'Emissaria dell\'Ordine del Vapore. Nessuno sa se sia venuta a chiedere perdono o a prendere qualcosa.' },
  ];

  D.intro = [
    { who: '', text: 'Sopra il mare di nuvole nuota Solenmar, la balena d\'ottone. Sul suo dorso vive una città intera: Mar-Ossa.' },
    { who: '', text: 'Una notte il Motore della Tempesta, costruito dall\'Ordine del Vapore, scagliò un fulmine. Colpì la balena al cuore.' },
    { who: '', text: 'Il Cuore di Solenmar si spezzò in sei frammenti, sparsi su sei isole lontane. Da allora le luci della città si spengono, una dopo l\'altra.' },
    { who: 'odra', text: 'Tock, svegliati. La balena rallenta: senza cuore non saprà più dove andare.' },
    { who: 'fumo', text: 'Solenmar nuota solo lungo le rotte disegnate con l\'inchiostro di nuvola. Se mappi un\'isola, quella rotta diventa vera.' },
    { who: 'odra', text: 'Prendi l\'aliante al Ponte di volo, a sinistra. Raggiungi le isole, disegnane la mappa e riporta i frammenti del cuore.' },
    { who: 'tock', text: 'Una mappa alla volta. Ce la faremo.' },
  ];

  // ---------- isole e rotte ----------
  D.NODES = {
    home: { name: 'Mar-Ossa', x: 46, y: 160 },
    i1: { name: 'Rocca delle Campane', x: 108, y: 108, fl: { len: 4200, movers: 0.2, theme: 'bells' } },
    i2: { name: 'Bosco dei Mantici', x: 176, y: 152, fl: { len: 5000, movers: 0.35, theme: 'grove' } },
    s1: { name: 'Relitti', x: 196, y: 58, secret: true, fl: { len: 5200, movers: 0.4, theme: 'wreck', storm: true } },
    i3: { name: 'Faro Spento', x: 250, y: 100, fl: { len: 5600, movers: 0.4, theme: 'light' } },
    i4: { name: 'Serre Sospese', x: 318, y: 152, fl: { len: 6000, movers: 0.45, drones: 0.2, theme: 'green' } },
    s2: { name: 'Atollo di Cristallo', x: 330, y: 52, secret: true, fl: { len: 5600, movers: 0.45, theme: 'crystal', storm: true } },
    i5: { name: 'Fonderia dell\'Ordine', x: 384, y: 104, fl: { len: 6600, movers: 0.55, drones: 0.7, theme: 'forge' } },
    i6: { name: 'Occhio della Tempesta', x: 420, y: 40, fl: { len: 7200, movers: 0.6, drones: 0.4, theme: 'storm', storm: true, wind: -30 } },
  };
  D.EDGES = [['home', 'i1'], ['i1', 'i2'], ['i2', 'i3'], ['i3', 'i4'], ['i4', 'i5'], ['i5', 'i6'], ['i2', 's1'], ['i4', 's2']];
  D.neighbors = id => D.EDGES.filter(e => e.includes(id)).map(e => (e[0] === id ? e[1] : e[0]));
  D.level = id => D.levels.find(l => l.id === id);
  D.WEATHER = ['Sereno', 'Vento', 'Sereno', 'Tempesta'];
  D.isStorm = sv => sv.weather === 3;
  /** Isole raggiungibili in volo dalla posizione attuale della balena. */
  D.flights = sv => {
    const w = sv.whale, list = D.neighbors(w).filter(n => n !== 'home');
    if (w !== 'home') list.unshift(w);
    return list.filter(n => !D.NODES[n].secret || D.isStorm(sv) || sv.maps[n]);
  };
  /** Dove può andare la balena: casa e isole con la mappa completata. */
  D.whaleTargets = sv => ['home', ...Object.keys(D.NODES).filter(n => n !== 'home' && sv.maps[n] && sv.maps[n].done)];

  // ---------- attrezzi e boss ----------
  D.toolText = {
    grapple: [{ who: 'tock', text: 'Un rampino d\'ottone! Con questo posso agganciarmi agli anelli e superare i burroni.' }, { who: '', text: 'Hai ottenuto il RAMPINO. Premi E vicino a un anello per agganciarti, poi Spazio per lanciarti.' }],
    lantern: [{ who: 'tock', text: 'Una lanterna a vapore. Le ombre non mi faranno più paura.' }, { who: '', text: 'Hai ottenuto la LANTERNA. Illumina il buio e scaccia le ombre che ti si avvicinano.' }],
    key: [{ who: 'tock', text: 'La chiave del vapore! Apre le valvole di tutta l\'Ordine… e di tutta Mar-Ossa.' }, { who: '', text: 'Hai ottenuto la CHIAVE DEL VAPORE. Premi E accanto a una valvola per girarla.' }],
  };
  D.bossHint = {
    spider: 'Tira la fune della campana quando il ragno ci scende sotto.',
    swarm: 'Apri la finestra del soffitto quando lo sciame ci passa sotto.',
    guardian: 'Apri il vapore quando il guardiano cammina sullo sfiato.',
    plant: 'Rovescia il serbatoio quando la pianta spunta accanto.',
    hammer: 'Apri il tubo del vapore quando il maglio ci passa sopra.',
    engine: 'Alza il parafulmine quando il motore ci passa sopra.',
  };

  // ---------- frammenti del cuore ----------
  D.pieceScene = [
    [{ who: 'tock', text: 'Il primo frammento! È caldo, batte ancora piano.' }, { who: 'odra', text: 'L\'ho sentito anch\'io dal timone: la balena ha respirato più a fondo. L\'Officina di Brunella si è riaccesa!' }],
    [{ who: 'tock', text: 'Secondo frammento. Il bosco adesso respira con la luce.' }, { who: 'odra', text: 'Il Mercato ha riaperto le serrande. Zaffo ti cercava già: dice di aver «qualcosa di raro» per te.' }],
    [{ who: 'tock', text: 'Il faro si è riacceso! E il terzo frammento è mio.' }, { who: 'fumo', text: 'L\'Osservatorio è di nuovo vivo. Da lassù si possono attendere le tempeste… e le isole che solo le tempeste mostrano.' }],
    [{ who: 'tock', text: 'L\'acqua torna a scorrere nelle serre. Quarto frammento!' }, { who: 'lio', text: 'La Serra di Mar-Ossa è accesa! Se trovi semi di nuvola, portameli: ne faccio un giardino.' }],
    [{ who: 'tock', text: 'Il maglio si è fermato. Quinto frammento: ne manca solo uno.' }, { who: 'fumo', text: 'L\'Archivio è aperto. Lì custodiamo le rotte più veloci: mettiti alla prova, se ti va.' }],
    [{ who: 'tock', text: 'Il Motore della Tempesta tace. Ho l\'ultimo frammento!' }, { who: 'odra', text: 'Torna subito. Alla Camera del Cuore, all\'estrema destra della città: è ora di ridare il cuore a Solenmar.' }],
  ];

  // ---------- le scelte di Vesper: aiutare o opporsi all'Ordine del Vapore ----------
  D.CHOICES = {
    c1: {
      after: 3,
      lines: [{ who: 'vesper', text: 'Sono Vesper, dell\'Ordine del Vapore. So cosa pensate di noi, e in parte avete ragione.' }, { who: 'vesper', text: 'Le tue mappe sono le migliori del cielo, Tock. Dammene una copia: le navi dell\'Ordine potranno pattugliare le rotte e nessuno si perderà più.' }],
      q: 'Consegni le tue mappe all\'Ordine?',
      help: { label: 'Consegna le mappe', lines: [{ who: 'vesper', text: 'Grazie. Non lo dimenticherò: i droni dell\'Ordine saranno… più gentili con te.' }] },
      oppose: { label: 'Tieni le mappe per Mar-Ossa', lines: [{ who: 'vesper', text: 'Capisco. Le rotte sono vostre. Ma il cielo è grande, e l\'Ordine ha pazienza.' }] },
    },
    c2: {
      after: 4,
      lines: [{ who: 'vesper', text: 'L\'acqua delle serre è tornata. L\'Ordine ne ha bisogno per le caldaie: una pompa, solo una, collegata alla Serra.' }, { who: 'lio', text: 'Ma è l\'acqua dei miei semi!' }],
      q: 'Lasci che l\'Ordine colleghi la sua pompa alla Serra?',
      help: { label: 'Permetti la pompa', lines: [{ who: 'vesper', text: 'Le caldaie dell\'Ordine ripartiranno. Lio avrà acqua a sufficienza, te lo prometto.' }, { who: 'lio', text: '…Speriamo.' }] },
      oppose: { label: 'L\'acqua resta alla Serra', lines: [{ who: 'lio', text: 'Grazie, Tock! I semi ti ringraziano. Anche se non parlano.' }, { who: 'vesper', text: 'L\'Ordine troverà altra acqua. O altri modi.' }] },
    },
    c3: {
      after: 5,
      lines: [{ who: 'vesper', text: 'Ascoltami bene. Il Motore della Tempesta non doveva colpire la balena. Doveva domare le tempeste.' }, { who: 'vesper', text: 'Quando lo fermerai, non distruggerlo. Lascia che l\'Ordine lo ripari: niente più tempeste, mai più.' }],
      q: 'Che ne farai del Motore della Tempesta?',
      help: { label: 'Lascialo all\'Ordine', lines: [{ who: 'vesper', text: 'Allora il cielo avrà finalmente un padrone gentile. O almeno spero.' }] },
      oppose: { label: 'Lo smonterai pezzo per pezzo', lines: [{ who: 'vesper', text: 'Forse hai ragione tu. Le tempeste fanno anche crescere le isole nuove…' }] },
    },
  };
  D.pendingChoice = sv => {
    const n = sv.pieces.filter(Boolean).length;
    for (const k of ['c1', 'c2', 'c3']) if (n >= D.CHOICES[k].after && !sv.choices[k]) return k;
    return null;
  };

  D.ENDINGS = {
    ordine: {
      title: 'L\'Arca del Vapore',
      lines: [{ who: '', text: 'Il cuore torna a battere. Solenmar apre gli occhi, e sul suo dorso si accendono le fornaci dell\'Ordine.' }, { who: 'vesper', text: 'Le tempeste sono domate, le rotte sorvegliate. Nessuno si perderà più nel cielo.' }, { who: 'odra', text: 'La balena è viva e la città è sicura. Ma da stanotte non canta più.' }, { who: '', text: 'Tock diventa Cartografo Maggiore dell\'Ordine. Le sue mappe guidano mille navi d\'ottone… e qualche volta, di notte, sogna rotte che nessuno conosce.' }],
    },
    libero: {
      title: 'Il Cielo Libero',
      lines: [{ who: '', text: 'Il cuore torna a battere. Solenmar canta, e il suo canto spazza via le ultime nuvole nere.' }, { who: 'vesper', text: 'L\'Ordine si è sciolto. Credo che resterò qui, se Mar-Ossa mi vuole.' }, { who: 'fumo', text: 'Guarda, Tock: nuove isole all\'orizzonte. Nessuno le ha mai disegnate.' }, { who: '', text: 'La balena punta verso cieli inesplorati. Tock apre un quaderno nuovo. La prima pagina è bianca, e bellissima.' }],
    },
    patto: {
      title: 'Il Patto del Vapore',
      lines: [{ who: '', text: 'Il cuore torna a battere. Solenmar riprende a nuotare, scortata da tre navi d\'ottone dell\'Ordine.' }, { who: 'vesper', text: 'Un patto, allora: le rotte a Mar-Ossa, le caldaie all\'Ordine, il cielo a tutti.' }, { who: 'odra', text: 'Non è perfetto. Ma le cose vive raramente lo sono.' }, { who: '', text: 'Tock disegna la prima mappa condivisa tra la città e l\'Ordine. Fumo dice che è la più difficile che abbia mai visto. E la più bella.' }],
    },
  };
  D.endingFor = sv => { const h = ['c1', 'c2', 'c3'].filter(c => sv.choices[c] === 'help').length; return h === 3 ? 'ordine' : h === 0 ? 'libero' : 'patto'; };

  // ---------- pagine del diario e mappe rare ----------
  D.pages = {
    'i1-0': { title: 'La prima campana', text: 'Le campane della Rocca suonavano per avvisare le navi del cielo. Quando suonavano tutte insieme, la balena rispondeva cantando.' },
    'i2-0': { title: 'I mantici', text: 'Il bosco respira grazie a mantici grandi come case. Nessuno ricorda chi li abbia costruiti: forse la balena stessa, quando era giovane.' },
    'i2-1': { title: 'Appunti di Fumo, 1', text: '«L\'inchiostro di nuvola non mente: ciò che disegni con cura diventa strada. Ciò che disegni di fretta diventa nebbia.»' },
    'i3-0': { title: 'Il guardiano del faro', text: 'Il Guardiano a Molla fu costruito per tenere acceso il faro. Quando la luce si spense, continuò a fare la ronda. Al buio.' },
    'i3-1': { title: 'Appunti di Fumo, 2', text: '«Il cuore di Solenmar è fatto di corallo e ingranaggi. Si dice che batta al ritmo delle rotte che la balena conosce.»' },
    'i4-0': { title: 'Le serre', text: 'Ogni seme di nuvola, se annaffiato con pioggia d\'alta quota, diventa un piccolo cumulo. Lio ne ha già battezzati diciassette.' },
    'i5-0': { title: 'Registro dell\'Ordine', text: '«Progetto Motore della Tempesta: raccogliere l\'energia dei fulmini per le fornaci. Rischio per la fauna del cielo: trascurabile.» Qualcuno ha cerchiato «trascurabile» in rosso.' },
    'i5-1': { title: 'Lettera di Vesper', text: '«Ho chiesto di fermare il collaudo. Mi hanno risposto che una balena non ha voce in capitolo. Si sbagliavano: ha la voce più grande del cielo.»' },
    'i6-0': { title: 'Il primo fulmine', text: 'Il fulmine che spezzò il cuore non era rivolto alla balena. Cercava il metallo più grande del cielo. Solenmar era lì, a proteggere la città.' },
    's1-0': { title: 'Diario di bordo', text: 'Nave «Allodola», ultimo giorno: la tempesta ci spinge verso un\'isola che non esiste sulle carte. Se qualcuno trova questo diario, la mappa è nella stiva.' },
    's2-0': { title: 'Il canto del cristallo', text: 'L\'atollo vibra quando la balena canta. Fumo sostiene che sia nato da una nota rimasta impigliata tra le nuvole.' },
  };
  const pageIds = {};
  D.pageFor = key => {
    if (pageIds[key]) return D.pages[pageIds[key]];
    const [id] = key.split(':'), lv = D.level(id); let n = 0;
    for (let y = 0; y < lv.rows.length; y++) for (let x = 0; x < lv.rows[y].length; x++) if (lv.rows[y][x] === 'j') { pageIds[id + ':' + x + ',' + y] = id + '-' + n; n++; }
    const pid = pageIds[key] || id + '-0';
    return Object.assign({ id: pid }, D.pages[pid] || { title: 'Pagina strappata', text: 'Le parole sono sbiadite.' });
  };
  D.pageList = () => Object.keys(D.pages);
  D.rareLore = {
    i2: { title: 'Carta dei venti alti', text: 'Mostra le correnti calde sopra il bosco. Zaffo giura che valga una fortuna.', cogs: 30 },
    i4: { title: 'Carta delle piogge', text: 'Segna le nuvole che piovono acqua dolce. Lio la vorrebbe appesa in Serra.', cogs: 30 },
    s1: { title: 'Carta dell\'Allodola', text: 'La rotta segreta di una nave scomparsa. Porta a un cielo dove le tempeste dormono.', cogs: 40 },
    s2: { title: 'Carta di cristallo', text: 'Trasparente come il ghiaccio: la si legge solo controluce, e indica dove nascono le isole nuove.', cogs: 40 },
  };

  // ---------- aliante: miglioramenti ----------
  D.UPG = {
    speed: { name: 'Eliche di velocità', desc: 'Più velocità massima in picchiata e in volo.' },
    lift: { name: 'Ali di seta di nuvola', desc: 'Più portanza e quota massima più alta.' },
    wind: { name: 'Stabilizzatori', desc: 'Il vento e le correnti fredde ti spostano meno.' },
  };
  D.upgCost = lv => ({ cogs: [20, 40, 70][lv], springs: [1, 1, 2][lv] });

  // ---------- prove a tempo (classifica condivisa su AIForge) ----------
  D.TRIALS = {
    r1: { name: 'Brezza di Mar-Ossa', desc: 'Percorso facile tra le campane, ideale per imparare le correnti.' },
    r2: { name: 'Gola dei Mantici', desc: 'Vento contrario, creature e correnti fredde.' },
    r3: { name: 'Occhio di Tempesta', desc: 'Tempesta, droni e vento forte: solo per piloti esperti.' },
  };

  // ---------- dialoghi dei distretti ----------
  const pc = sv => sv.pieces.filter(Boolean).length;
  D.npcHasNews = (sv, id) => {
    if (id === 'timone') return D.whaleTargets(sv).some(n => n !== sv.whale && !sv.seen['moved:' + n]);
    if (id === 'mercato') return sv.rare.some(r => !sv.read[r]);
    if (id === 'serra') return sv.seeds > 0 && !sv.quests.lio;
    if (id === 'officina') return ['speed', 'lift', 'wind'].some(k => sv.upg[k] < 3 && sv.cogs >= D.upgCost(sv.upg[k]).cogs && sv.springs >= D.upgCost(sv.upg[k]).springs);
    return false;
  };
  D.talk = {
    timone: sv => {
      const done = Object.keys(sv.maps).filter(k => sv.maps[k].done).length;
      if (!done) return [{ who: 'odra', text: 'La balena può nuotare solo verso isole già mappate. Completa la mappa di un\'isola e potrò portarla fin lì.' }];
      return [{ who: 'odra', text: 'Dove portiamo Solenmar? Dalla nuova posizione potrai raggiungere in volo le isole vicine.' }];
    },
    carto: sv => [{ who: 'fumo', text: pc(sv) < 6 ? 'Ogni isola mappata è una rotta in più. Ricorda: tutte le pietre di rilievo, e almeno tre quarti dell\'isola esplorata.' : 'Hai disegnato il cielo intero, ragazzo. Sono fiero di te.' }],
    officina: () => [{ who: 'brunella', text: 'Ingranaggi e molle: portameli e l\'aliante volerà più veloce, più in alto e più stabile.' }],
    mercato: sv => [{ who: 'zaffo', text: sv.rare.length ? 'Una mappa rara! Lascia fare a Zaffo: la decifro e ti pago il giusto. Più o meno.' : 'Compro, vendo, scambio. Le mappe rare le pago bene, se ne trovi.' }],
    osserv: sv => [{ who: 'fumo', text: 'Da qui si legge il cielo. ' + (D.isStorm(sv) ? 'C\'è tempesta: le isole segrete sono visibili dalla carta del Ponte di volo!' : 'Se aspetti la tempesta, appariranno isole che col sereno non si vedono.') }],
    serra: sv => [{ who: 'lio', text: sv.quests.lio ? 'Il giardino di nuvole cresce! Grazie ancora, Tock.' : `Ho bisogno di 5 semi di nuvola per il giardino. Ne hai trovati ${sv.seeds}.` }],
    archivio: () => [{ who: 'fumo', text: 'Le prove a tempo: rotte fisse, aliante di serie, solo il tuo talento. Nella versione su AIForge i tempi finiscono in classifica.' }],
  };
})();

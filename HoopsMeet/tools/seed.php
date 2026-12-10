<?php
// HoopsMeet — dati dimostrativi (Napoli): giocatori, campi e partite con orari relativi ad adesso.
// Uso: php tools/seed.php          crea i dati solo se il database è vuoto
//      php tools/seed.php --reset  cancella tutto e ricrea (solo SQLite locale)
// Tutti gli account demo hanno password HoopsDemo2026. © Roberto Di Flumeri
declare(strict_types=1);

require __DIR__ . '/../src/core.php';
date_default_timezone_set((string) config('app.timezone', 'Europe/Rome'));

if (in_array('--reset', $argv, true)) {
    if (is_mysql()) exit("Il reset funziona solo con SQLite: su MySQL svuota le tabelle da phpMyAdmin.\n");
    $f = config('db.sqlite_path');
    foreach ([$f, "$f-wal", "$f-shm"] as $x) if (is_file($x)) unlink($x);
}
if ((int) row('SELECT COUNT(*) AS n FROM hm_users')['n'] > 0) exit("Dati già presenti: niente da fare (usa --reset per ricrearli).\n");

$pass = password_hash('HoopsDemo2026', PASSWORD_DEFAULT);
// [nome, email, livello, ruolo, bio, affidabilità, partite, assenze, lat, lng]
$users = [
    ['Marco', 'marco@hoopsmeet.it', 'avanzato', 'playmaker', 'Organizzo il pickup del Vomero. Profilo dimostrativo.', 98, 41, 0, 40.842, 14.231],
    ['Giulia', 'giulia@hoopsmeet.it', 'intermedio', 'guardia', 'Tiro da tre e tanta voglia di giocare. Profilo dimostrativo.', 100, 17, 0, 40.828, 14.195],
    ['Luca', 'luca@hoopsmeet.it', 'intermedio', 'ala', 'Disponibile la sera dopo le 19. Profilo dimostrativo.', 85, 22, 1, 40.836, 14.238],
    ['Sara', 'sara@hoopsmeet.it', 'principiante', 'qualsiasi', 'Ho ricominciato da poco, cerco partite tranquille. Profilo dimostrativo.', 100, 4, 0, 40.851, 14.228],
    ['Davide', 'davide@hoopsmeet.it', 'avanzato', 'centro', 'Ex serie C, gioco sotto canestro. Profilo dimostrativo.', 70, 30, 2, 40.824, 14.190],
    ['Fatima', 'fatima@hoopsmeet.it', 'intermedio', 'ala', 'Profilo dimostrativo.', 100, 9, 0, 40.845, 14.250],
    ['Antonio', 'antonio@hoopsmeet.it', 'intermedio', 'guardia', 'Profilo dimostrativo.', 94, 26, 0, 40.830, 14.200],
    ['Chiara', 'chiara@hoopsmeet.it', 'avanzato', 'playmaker', 'Profilo dimostrativo.', 100, 35, 0, 40.839, 14.226],
    ['Pietro', 'pietro@hoopsmeet.it', 'principiante', 'centro', 'Profilo dimostrativo.', 55, 6, 3, 40.826, 14.196],
    ['Elena', 'elena@hoopsmeet.it', 'intermedio', 'qualsiasi', 'Profilo dimostrativo.', 100, 12, 0, 40.848, 14.234],
    ['Ciro', 'ciro@hoopsmeet.it', 'avanzato', 'guardia', 'Profilo dimostrativo.', 92, 50, 1, 40.833, 14.243],
    ['Nadia', 'nadia@hoopsmeet.it', 'intermedio', 'ala', 'Profilo dimostrativo.', 100, 14, 0, 40.822, 14.188],
];
$ids = [];
foreach ($users as $i => [$n, $e, $lv, $ro, $bio, $rel, $gp, $ns, $la, $ln]) {
    q('INSERT INTO hm_users (name, email, password_hash, level, role, bio, reliability, games_played, no_shows, last_lat, last_lng, created_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)', [$n, $e, $pass, $lv, $ro, $bio, $rel, $gp, $ns, $la, $ln, now(-86400 * (60 - $i))]);
    $ids[$n] = (int) db()->lastInsertId();
}

// [nome, indirizzo, lat, lng, al chiuso, a pagamento, canestri, chi lo ha aggiunto, quanti lo hanno confermato]
$courts = [
    ['Campetto Villa Floridiana', 'Vomero, ingresso da via Cimarosa', 40.8397, 14.2297, 0, 0, 2, 'Marco', 3],
    ['Parco San Paolo', 'Fuorigrotta', 40.8270, 14.1925, 0, 0, 4, 'Giulia', 4],
    ['Piazzale Tecchio', 'Fuorigrotta, lato Mostra', 40.8238, 14.1960, 0, 0, 2, 'Davide', 2],
    ['Playground Lungomare', 'Mergellina', 40.8303, 14.2265, 0, 0, 2, 'Luca', 1],
    ['Parco Mascagna', 'Arenella', 40.8512, 14.2283, 0, 0, 2, 'Sara', 2],
    ['Palestra comunale Chiaia', 'Chiaia (dimostrativo)', 40.8355, 14.2412, 1, 1, 2, 'Ciro', 0],
];
$cid = [];
foreach ($courts as [$n, $a, $la, $ln, $in, $pa, $ho, $by, $conf]) {
    q('INSERT INTO hm_courts (name, address, lat, lng, indoor, paid, hoops, created_by, confirmations, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)',
        [$n, $a, $la, $ln, $in, $pa, $ho, $ids[$by], $conf, now(-86400 * 30)]);
    $cid[$n] = (int) db()->lastInsertId();
    $others = array_values(array_filter(array_keys($ids), fn ($u) => $u !== $by));
    foreach (array_slice($others, 0, $conf) as $u) {
        q('INSERT INTO hm_court_confirmations (court_id, user_id, created_at) VALUES (?, ?, ?)', [$cid[$n], $ids[$u], now(-86400 * 20)]);
    }
}

/** Ora locale ("oggi 18:00", "+3 days 17:30", "+40 minutes") convertita in UTC per il database. */
function at(string $when): int
{
    return (int) strtotime($when);
}

function event(array $e, array $cid, array $ids): int
{
    [$court, $org, $title, $kind, $format, $slots, $level, $start, $dur, $players, $waiting, $live, $notes] = $e + [12 => ''];
    q('INSERT INTO hm_events (court_id, organizer_id, title, kind, format, slots, level, notes, starts_at, ends_at, live, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)', [
        $cid[$court], $ids[$org], $title, $kind, $format, $slots, $level, $notes,
        gmdate('Y-m-d H:i:s', $start), gmdate('Y-m-d H:i:s', $start + $dur * 60), $live, now(-86400 * 2),
    ]);
    $id = (int) db()->lastInsertId();
    $t = 0;
    foreach (array_merge([$org], $players) as $p) q("INSERT INTO hm_participants (event_id, user_id, status, created_at) VALUES (?, ?, 'going', ?)", [$id, $ids[$p], now(-86400 * 2 + $t++ * 60)]);
    foreach ($waiting as $p) q("INSERT INTO hm_participants (event_id, user_id, status, created_at) VALUES (?, ?, 'waiting', ?)", [$id, $ids[$p], now(-86400 + $t++ * 60)]);
    return $id;
}

$todayEvening = at('today 18:00') > time() + 1800 ? at('today 18:00') : at('tomorrow 18:00');
$sunday = at('next sunday 17:30');
$monday = at('next monday 19:00');
$events = [
    ['Campetto Villa Floridiana', 'Marco', 'Pickup al Vomero', 'partita', '5vs5', 10, 'tutti', $todayEvening, 120, ['Luca', 'Chiara', 'Elena', 'Fatima', 'Sara', 'Ciro', 'Antonio'], [], 0, 'Squadre fatte al momento, si gioca ai 21. Porta una maglia chiara e una scura.'],
    ['Parco San Paolo', 'Giulia', '3vs3 San Paolo', 'partita', '3vs3', 6, 'intermedio', $sunday, 90, ['Antonio', 'Nadia', 'Davide'], [], 0, ''],
    ['Piazzale Tecchio', 'Davide', 'Basket serale', 'partita', '5vs5', 10, 'intermedio', $monday, 120, ['Ciro', 'Chiara', 'Marco', 'Luca', 'Antonio', 'Nadia', 'Giulia', 'Fatima', 'Elena'], ['Pietro', 'Sara'], 0, 'Ritmo alto, si gioca a tutto campo.'],
    ['Playground Lungomare', 'Ciro', 'Partitella al tramonto', 'partita', '3vs3', 6, 'tutti', time() - 20 * 60, 100, ['Elena', 'Fatima'], [], 1, 'Siamo in 3, servono altri 3 giocatori!'],
    ['Parco Mascagna', 'Sara', 'Basket per principianti', 'partita', '3vs3', 8, 'principiante', at('+2 days 10:30'), 90, ['Pietro'], [], 0, 'Partita tranquilla, va bene anche chi non gioca da anni.'],
    ['Parco San Paolo', 'Marco', 'Torneo 3vs3 di Natale', 'torneo', '3vs3', 24, 'intermedio', at('+9 days 15:00'), 240, ['Giulia', 'Luca', 'Davide', 'Ciro', 'Chiara', 'Antonio', 'Nadia', 'Fatima', 'Elena', 'Sara', 'Pietro'], [], 0, 'Squadre da 3 + 1 riserva. Iscrizioni libere, premi simbolici.'],
    ['Palestra comunale Chiaia', 'Ciro', 'Calcetto? No, basket al coperto', 'partita', '5vs5', 10, 'intermedio', at('+4 days 20:30'), 90, ['Luca', 'Elena', 'Antonio', 'Marco'], [], 0, 'Campo al chiuso a pagamento: circa 5 € a testa.'],
];
foreach ($events as $e) event($e, $cid, $ids);

// Partita di ieri organizzata da Marco: presenze ancora da confermare (si vede nel suo profilo).
event(['Campetto Villa Floridiana', 'Marco', 'Pickup di ieri sera', 'partita', '3vs3', 6, 'tutti', at('yesterday 19:00'), 90, ['Luca', 'Pietro', 'Chiara', 'Giulia', 'Ciro'], [], 0], $cid, $ids);

// Qualche notifica già ricevuta da Marco.
foreach ([
    ['join', 'Nuovo giocatore', 'Antonio partecipa a "Pickup al Vomero" (8/10).', '#/evento/1'],
    ['court', 'Campo verificato', '"Campetto Villa Floridiana" è stato confermato dalla community.', '#/campo/1'],
] as [$k, $t, $b, $l]) {
    q('INSERT INTO hm_notifications (user_id, kind, title, body, link, created_at) VALUES (?, ?, ?, ?, ?, ?)', [$ids['Marco'], $k, $t, $b, $l, now(-3600)]);
}

echo 'Dati dimostrativi creati: ' . count($users) . ' giocatori, ' . count($courts) . ' campi, ' . (count($events) + 1) . " eventi.\n";
echo "Accesso: marco@hoopsmeet.it / HoopsDemo2026 (e gli altri nomi @hoopsmeet.it)\n";

<?php
// HoopsMeet — API JSON usate dalla web app. © Roberto Di Flumeri
declare(strict_types=1);

const LEVELS = ['principiante', 'intermedio', 'avanzato'];
const ROLES = ['qualsiasi', 'playmaker', 'guardia', 'ala', 'centro'];
const FORMATS = ['3vs3', '5vs5'];
const RADII = [1, 5, 10, 25];
const LIVE_RADIUS_KM = 5;
const NO_SHOW_PENALTY = 15;
const SHOW_BONUS = 2;

function api(string $method, string $path): never
{
    if ($method !== 'GET') check_csrf();
    $routes = [
        ['GET', '#^/me$#', 'api_me'],
        ['PUT', '#^/me$#', 'api_me_update'],
        ['POST', '#^/me/position$#', 'api_me_position'],
        ['POST', '#^/auth/register$#', 'api_register'],
        ['POST', '#^/auth/login$#', 'api_login'],
        ['POST', '#^/auth/logout$#', 'api_logout'],
        ['GET', '#^/courts$#', 'api_courts'],
        ['POST', '#^/courts$#', 'api_court_create'],
        ['GET', '#^/courts/(\d+)$#', 'api_court'],
        ['POST', '#^/courts/(\d+)/confirm$#', 'api_court_confirm'],
        ['GET', '#^/events$#', 'api_events'],
        ['POST', '#^/events$#', 'api_event_create'],
        ['GET', '#^/events/(\d+)$#', 'api_event'],
        ['POST', '#^/events/(\d+)/join$#', 'api_event_join'],
        ['POST', '#^/events/(\d+)/leave$#', 'api_event_leave'],
        ['POST', '#^/events/(\d+)/cancel$#', 'api_event_cancel'],
        ['POST', '#^/events/(\d+)/live$#', 'api_event_live'],
        ['POST', '#^/events/(\d+)/attendance$#', 'api_event_attendance'],
        ['GET', '#^/users/(\d+)$#', 'api_user'],
        ['GET', '#^/notifications$#', 'api_notifications'],
        ['POST', '#^/notifications/read$#', 'api_notifications_read'],
        ['GET', '#^/push/key$#', 'api_push_key'],
        ['POST', '#^/push/subscribe$#', 'api_push_subscribe'],
    ];
    foreach ($routes as [$m, $re, $fn]) {
        if ($m === $method && preg_match($re, $path, $mm)) {
            json_out($fn(...array_map('intval', array_slice($mm, 1))));
        }
    }
    fail(404, 'Indirizzo non trovato');
}

// ---------- Formattazione ----------

function user_public(array $u): array
{
    return [
        'id' => (int) $u['id'], 'name' => $u['name'], 'level' => $u['level'], 'role' => $u['role'],
        'bio' => $u['bio'], 'pref_format' => $u['pref_format'], 'reliability' => (int) $u['reliability'],
        'games_played' => (int) $u['games_played'], 'no_shows' => (int) $u['no_shows'],
    ];
}

function court_out(array $c, ?float $lat = null, ?float $lng = null): array
{
    return [
        'id' => (int) $c['id'], 'name' => $c['name'], 'address' => $c['address'],
        'lat' => (float) $c['lat'], 'lng' => (float) $c['lng'],
        'indoor' => (bool) $c['indoor'], 'paid' => (bool) $c['paid'], 'hoops' => (int) $c['hoops'],
        'photo' => $c['photo'] ? 'uploads/courts/' . $c['photo'] : null,
        'confirmations' => (int) $c['confirmations'], 'verified' => (int) $c['confirmations'] >= 2,
        'created_by' => (int) $c['created_by'],
        'distance_km' => $lat !== null ? round(distance_km($lat, $lng, (float) $c['lat'], (float) $c['lng']), 2) : null,
    ];
}

/** Verde se ci sono posti, giallo dall'80% in su, rosso se pieno. */
function fill_state(int $going, int $slots): string
{
    if ($going >= $slots) return 'full';
    return $going / max(1, $slots) >= 0.8 ? 'almost' : 'open';
}

function event_out(array $e, ?array $me = null, ?float $lat = null, ?float $lng = null): array
{
    $going = (int) $e['going'];
    $start = ts($e['starts_at']);
    $end = ts($e['ends_at']);
    $phase = time() < $start ? 'upcoming' : (time() <= $end ? 'running' : 'ended');
    return [
        'id' => (int) $e['id'], 'title' => $e['title'], 'kind' => $e['kind'], 'format' => $e['format'],
        'slots' => (int) $e['slots'], 'going' => $going, 'waiting' => (int) $e['waiting'],
        'state' => fill_state($going, (int) $e['slots']), 'level' => $e['level'], 'notes' => $e['notes'],
        'starts_at' => iso($e['starts_at']), 'ends_at' => iso($e['ends_at']), 'phase' => $phase,
        'live' => (bool) $e['live'] && $phase !== 'ended', 'cancelled' => (bool) $e['cancelled'],
        'series' => $e['series_id'] !== null,
        'organizer' => ['id' => (int) $e['organizer_id'], 'name' => $e['organizer_name']],
        'court' => ['id' => (int) $e['court_id'], 'name' => $e['court_name'], 'lat' => (float) $e['lat'], 'lng' => (float) $e['lng'],
            'verified' => (int) $e['confirmations'] >= 2, 'indoor' => (bool) $e['indoor'], 'paid' => (bool) $e['paid']],
        'distance_km' => $lat !== null ? round(distance_km($lat, $lng, (float) $e['lat'], (float) $e['lng']), 2) : null,
        'my_status' => $e['my_status'] ?? null,
        'is_organizer' => $me && (int) $me['id'] === (int) $e['organizer_id'],
    ];
}

const EVENT_SELECT = "SELECT e.*, c.name AS court_name, c.lat, c.lng, c.confirmations, c.indoor, c.paid, u.name AS organizer_name,
    (SELECT COUNT(*) FROM hm_participants p WHERE p.event_id = e.id AND p.status = 'going') AS going,
    (SELECT COUNT(*) FROM hm_participants p WHERE p.event_id = e.id AND p.status = 'waiting') AS waiting,
    (SELECT p.status FROM hm_participants p WHERE p.event_id = e.id AND p.user_id = :me) AS my_status
    FROM hm_events e JOIN hm_courts c ON c.id = e.court_id JOIN hm_users u ON u.id = e.organizer_id";

function load_event(int $id): array
{
    $me = current_user();
    $st = db()->prepare(EVENT_SELECT . ' WHERE e.id = :id');
    $st->execute(['me' => $me['id'] ?? 0, 'id' => $id]);
    return $st->fetch() ?: fail(404, 'Evento non trovato');
}

function origin(): array
{
    $lat = $_GET['lat'] ?? null;
    $lng = $_GET['lng'] ?? null;
    if (is_numeric($lat) && is_numeric($lng) && abs((float) $lat) <= 90 && abs((float) $lng) <= 180) return [(float) $lat, (float) $lng];
    return [(float) config('app.default_lat'), (float) config('app.default_lng')];
}

// ---------- Account ----------

function api_me(): array
{
    $u = current_user();
    return [
        'user' => $u ? user_public($u) + ['email' => $u['email'], 'notify_live' => (bool) $u['notify_live']] : null,
        'csrf' => $_SESSION['csrf'],
        'unread' => $u ? (int) row('SELECT COUNT(*) AS n FROM hm_notifications WHERE user_id = ? AND read_at IS NULL', [$u['id']])['n'] : 0,
        'default_center' => [(float) config('app.default_lat'), (float) config('app.default_lng')],
        'aiforge_url' => config('aiforge_url'),
    ];
}

function api_register(): array
{
    rate_limit('reg:' . client_ip(), 5, 3600);
    $name = str_in('name', 40, true);
    $email = mb_strtolower(str_in('email', 190, true));
    $pass = (string) (input()['password'] ?? '');
    if (!filter_var($email, FILTER_VALIDATE_EMAIL)) fail(422, 'Email non valida');
    if (strlen($pass) < 8) fail(422, 'La password deve avere almeno 8 caratteri');
    if (row('SELECT id FROM hm_users WHERE email = ?', [$email])) fail(409, 'Esiste già un account con questa email');
    q('INSERT INTO hm_users (name, email, password_hash, level, role, created_at) VALUES (?, ?, ?, ?, ?, ?)', [
        $name, $email, password_hash($pass, PASSWORD_DEFAULT),
        enum_in('level', LEVELS, 'intermedio'), enum_in('role', ROLES, 'qualsiasi'), now(),
    ]);
    session_regenerate_id(true);
    $_SESSION['uid'] = (int) db()->lastInsertId();
    return ['ok' => true];
}

function api_login(): array
{
    $email = mb_strtolower(str_in('email', 190, true));
    // Per account (contro chi prova password) e, più largo, per IP: sulle reti mobili e a scuola molti condividono lo stesso IP.
    rate_limit('login:' . hash('sha256', $email), 10, 900);
    rate_limit('login-ip:' . client_ip(), 60, 900);
    $u = row('SELECT * FROM hm_users WHERE email = ?', [$email]);
    if (!$u || !password_verify((string) (input()['password'] ?? ''), $u['password_hash'])) fail(401, 'Email o password non corretti');
    session_regenerate_id(true);
    $_SESSION['uid'] = (int) $u['id'];
    return ['ok' => true];
}

function api_logout(): array
{
    $_SESSION = [];
    session_regenerate_id(true);
    $_SESSION['csrf'] = bin2hex(random_bytes(16));
    return ['ok' => true];
}

function api_me_update(): array
{
    $u = require_user();
    q('UPDATE hm_users SET name = ?, level = ?, role = ?, bio = ?, pref_format = ?, notify_live = ? WHERE id = ?', [
        str_in('name', 40, true), enum_in('level', LEVELS, $u['level']), enum_in('role', ROLES, $u['role']),
        str_in('bio', 280), enum_in('pref_format', ['tutti', '3vs3', '5vs5'], $u['pref_format']),
        !empty(input()['notify_live']) ? 1 : 0, $u['id'],
    ]);
    return ['ok' => true];
}

/** Ultima posizione nota: serve solo per avvisare chi è vicino quando una partita cerca giocatori. */
function api_me_position(): array
{
    $u = require_user();
    // Arrotondata a ~100 m: non salviamo la posizione esatta.
    q('UPDATE hm_users SET last_lat = ?, last_lng = ? WHERE id = ?', [round(coord_in('lat', -90, 90), 3), round(coord_in('lng', -180, 180), 3), $u['id']]);
    return ['ok' => true];
}

function api_user(int $id): array
{
    $u = row('SELECT * FROM hm_users WHERE id = ?', [$id]) ?? fail(404, 'Giocatore non trovato');
    $recent = rows("SELECT e.id, e.title, e.starts_at, c.name AS court FROM hm_participants p JOIN hm_events e ON e.id = p.event_id
        JOIN hm_courts c ON c.id = e.court_id WHERE p.user_id = ? AND p.attended = 1 ORDER BY e.starts_at DESC LIMIT 5", [$id]);
    return ['user' => user_public($u), 'recent' => array_map(fn ($r) => ['id' => (int) $r['id'], 'title' => $r['title'], 'court' => $r['court'], 'starts_at' => iso($r['starts_at'])], $recent)];
}

// ---------- Campi ----------

function api_courts(): array
{
    [$lat, $lng] = origin();
    $km = in_array((int) ($_GET['radius'] ?? 10), RADII, true) ? (int) $_GET['radius'] : 10;
    [$a, $b, $c, $d] = bbox($lat, $lng, $km);
    $list = [];
    foreach (rows('SELECT * FROM hm_courts WHERE lat BETWEEN ? AND ? AND lng BETWEEN ? AND ?', [$a, $b, $c, $d]) as $r) {
        $o = court_out($r, $lat, $lng);
        if ($o['distance_km'] <= $km) $list[] = $o;
    }
    usort($list, fn ($x, $y) => $x['distance_km'] <=> $y['distance_km']);
    $me = current_user();
    if ($me && $list) {
        $mine = array_column(rows('SELECT court_id FROM hm_court_confirmations WHERE user_id = ?', [$me['id']]), 'court_id');
        foreach ($list as &$o) $o['confirmed_by_me'] = in_array($o['id'], array_map('intval', $mine), true);
    }
    return ['courts' => $list];
}

function api_court(int $id): array
{
    $c = row('SELECT * FROM hm_courts WHERE id = ?', [$id]) ?? fail(404, 'Campo non trovato');
    $me = current_user();
    $st = db()->prepare(EVENT_SELECT . ' WHERE e.court_id = :id AND e.ends_at >= :now AND e.cancelled = 0 ORDER BY e.starts_at LIMIT 20');
    $st->execute(['me' => $me['id'] ?? 0, 'id' => $id, 'now' => now()]);
    $out = court_out($c);
    $out['creator'] = row('SELECT name FROM hm_users WHERE id = ?', [$c['created_by']])['name'] ?? '';
    $out['confirmed_by_me'] = $me ? (bool) row('SELECT 1 AS x FROM hm_court_confirmations WHERE court_id = ? AND user_id = ?', [$id, $me['id']]) : false;
    return ['court' => $out, 'events' => array_map(fn ($e) => event_out($e, $me), $st->fetchAll())];
}

function api_court_create(): array
{
    $u = require_user();
    rate_limit('court:' . $u['id'], 5, 86400);
    $lat = coord_in('lat', -90, 90);
    $lng = coord_in('lng', -180, 180);
    // Stesso campo già registrato entro 60 m: niente doppioni, si rimanda a quello esistente.
    [$a, $b, $c, $d] = bbox($lat, $lng, 0.06);
    foreach (rows('SELECT id, name, lat, lng FROM hm_courts WHERE lat BETWEEN ? AND ? AND lng BETWEEN ? AND ?', [$a, $b, $c, $d]) as $near) {
        if (distance_km($lat, $lng, (float) $near['lat'], (float) $near['lng']) <= 0.06) {
            json_out(['error' => "In questo punto c'è già il campo \"{$near['name']}\": confermalo invece di crearne uno nuovo.", 'existing_id' => (int) $near['id']], 409);
        }
    }
    $photo = save_photo($_FILES['photo'] ?? null);
    q('INSERT INTO hm_courts (name, address, lat, lng, indoor, paid, hoops, photo, created_by, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)', [
        str_in('name', 80, true), str_in('address', 160), $lat, $lng,
        !empty(input()['indoor']) && input()['indoor'] !== '0' ? 1 : 0, !empty(input()['paid']) && input()['paid'] !== '0' ? 1 : 0,
        int_in('hoops', 1, 12, 2), $photo, $u['id'], now(),
    ]);
    return ['id' => (int) db()->lastInsertId()];
}

/** Foto ricodificata in JPEG (max 1280 px): via i dati EXIF e la posizione GPS, rifiutato tutto ciò che non è un'immagine. */
function save_photo(?array $f): ?string
{
    if (!$f || ($f['error'] ?? UPLOAD_ERR_NO_FILE) === UPLOAD_ERR_NO_FILE) return null;
    if ($f['error'] !== UPLOAD_ERR_OK) fail(422, 'Caricamento della foto non riuscito (massimo ' . ini_get('upload_max_filesize') . ')');
    if ($f['size'] > 8 * 1024 * 1024) fail(422, 'Foto troppo grande (massimo 8 MB)');
    $info = @getimagesize($f['tmp_name']);
    if (!$info || !in_array($info[2], [IMAGETYPE_JPEG, IMAGETYPE_PNG, IMAGETYPE_WEBP], true)) fail(422, 'La foto deve essere JPG, PNG o WebP');
    $src = match ($info[2]) {
        IMAGETYPE_JPEG => @imagecreatefromjpeg($f['tmp_name']),
        IMAGETYPE_PNG => @imagecreatefrompng($f['tmp_name']),
        IMAGETYPE_WEBP => @imagecreatefromwebp($f['tmp_name']),
    };
    if (!$src) fail(422, 'Foto non leggibile');
    [$w, $h] = [imagesx($src), imagesy($src)];
    $scale = min(1, 1280 / max($w, $h));
    $dst = imagecreatetruecolor(max(1, (int) ($w * $scale)), max(1, (int) ($h * $scale)));
    imagecopyresampled($dst, $src, 0, 0, 0, 0, imagesx($dst), imagesy($dst), $w, $h);
    $name = bin2hex(random_bytes(12)) . '.jpg';
    $dir = HM_ROOT . '/uploads/courts';
    if (!is_dir($dir)) mkdir($dir, 0775, true);
    imagejpeg($dst, "$dir/$name", 82);
    return $name;
}

function api_court_confirm(int $id): array
{
    $u = require_user();
    $c = row('SELECT * FROM hm_courts WHERE id = ?', [$id]) ?? fail(404, 'Campo non trovato');
    if ((int) $c['created_by'] === (int) $u['id']) fail(422, 'Il campo lo hai aggiunto tu: deve confermarlo qualcun altro');
    if (row('SELECT 1 AS x FROM hm_court_confirmations WHERE court_id = ? AND user_id = ?', [$id, $u['id']])) return ['ok' => true];
    q('INSERT INTO hm_court_confirmations (court_id, user_id, created_at) VALUES (?, ?, ?)', [$id, $u['id'], now()]);
    q('UPDATE hm_courts SET confirmations = (SELECT COUNT(*) FROM hm_court_confirmations WHERE court_id = ?) WHERE id = ?', [$id, $id]);
    $n = (int) row('SELECT confirmations FROM hm_courts WHERE id = ?', [$id])['confirmations'];
    if ($n === 2) notify((int) $c['created_by'], 'court', 'Campo verificato', "\"{$c['name']}\" è stato confermato dalla community.", '#/campo/' . $id);
    return ['ok' => true, 'confirmations' => $n];
}

// ---------- Eventi ----------

function api_events(): array
{
    $me = current_user();
    [$lat, $lng] = origin();
    $params = ['me' => $me['id'] ?? 0, 'now' => now()];
    if (($_GET['mine'] ?? '') === '1') {
        $me ?? fail(401, 'Accedi per continuare');
        // Le mie partite: prossime e quelle finite da poco (per confermare le presenze).
        $st = db()->prepare(EVENT_SELECT . " WHERE (e.organizer_id = :me1 OR EXISTS (SELECT 1 FROM hm_participants p WHERE p.event_id = e.id AND p.user_id = :me2))
            AND e.ends_at >= :since ORDER BY e.starts_at LIMIT 50");
        $st->execute(['me' => $me['id'], 'me1' => $me['id'], 'me2' => $me['id'], 'since' => now(-7 * 86400)]);
        return ['events' => array_map(fn ($e) => event_out($e, $me, $lat, $lng), $st->fetchAll())];
    }
    $km = in_array((int) ($_GET['radius'] ?? 5), RADII, true) ? (int) $_GET['radius'] : 5;
    [$a, $b, $c, $d] = bbox($lat, $lng, $km);
    $st = db()->prepare(EVENT_SELECT . ' WHERE e.ends_at >= :now AND e.cancelled = 0 AND c.lat BETWEEN :a AND :b AND c.lng BETWEEN :c AND :d
        ORDER BY e.starts_at LIMIT 300');
    $st->execute($params + ['a' => $a, 'b' => $b, 'c' => $c, 'd' => $d]);
    $format = $_GET['format'] ?? '';
    $out = [];
    foreach ($st->fetchAll() as $e) {
        $o = event_out($e, $me, $lat, $lng);
        if ($o['distance_km'] > $km || ($format && $o['format'] !== $format)) continue;
        if (($_GET['free'] ?? '') === '1' && $o['state'] === 'full') continue;
        $out[] = $o;
    }
    return ['events' => array_slice($out, 0, 100)];
}

function api_event(int $id): array
{
    $me = current_user();
    $e = event_out(load_event($id), $me);
    $people = rows("SELECT p.status, p.attended, p.created_at, u.id, u.name, u.level, u.role, u.reliability FROM hm_participants p
        JOIN hm_users u ON u.id = p.user_id WHERE p.event_id = ? ORDER BY p.created_at, u.id", [$id]);
    $map = fn ($p) => ['id' => (int) $p['id'], 'name' => $p['name'], 'level' => $p['level'], 'role' => $p['role'],
        'reliability' => (int) $p['reliability'], 'attended' => $p['attended'] === null ? null : (bool) $p['attended']];
    $e['players'] = array_values(array_map($map, array_filter($people, fn ($p) => $p['status'] === 'going')));
    $e['waitlist'] = array_values(array_map($map, array_filter($people, fn ($p) => $p['status'] === 'waiting')));
    if ($me && $e['my_status'] === 'waiting') {
        $pos = 1;
        foreach ($e['waitlist'] as $w) { if ($w['id'] === (int) $me['id']) break; $pos++; }
        $e['my_wait_position'] = $pos;
    }
    $e['attendance_open'] = $e['is_organizer'] && $e['phase'] === 'ended' && !$e['cancelled'] && ts(load_event($id)['ends_at']) > time() - 7 * 86400;
    return ['event' => $e];
}

function api_event_create(): array
{
    $u = require_user();
    rate_limit('event:' . $u['id'], 20, 86400);
    $court = row('SELECT * FROM hm_courts WHERE id = ?', [int_in('court_id', 1, PHP_INT_MAX)]) ?? fail(422, 'Scegli un campo');
    $startRaw = (string) (input()['starts_at'] ?? '');
    $start = strtotime($startRaw);
    if (!$start || !preg_match('/(Z|[+-]\d\d:?\d\d)$/', $startRaw)) fail(422, 'Data e ora non valide');
    if ($start < time() - 300) fail(422, "L'evento deve essere nel futuro");
    if ($start > time() + 120 * 86400) fail(422, 'Puoi programmare al massimo 4 mesi avanti');
    $duration = int_in('duration_min', 30, 360, 90);
    $format = enum_in('format', FORMATS, '3vs3');
    $slots = int_in('slots', 2, 40, $format === '3vs3' ? 6 : 10);
    $repeat = int_in('repeat_weeks', 0, 8, 0);
    $kind = enum_in('kind', ['partita', 'torneo'], 'partita');
    $title = str_in('title', 80) ?: ($kind === 'torneo' ? 'Torneo ' : '') . "$format al {$court['name']}";
    $level = enum_in('level', array_merge(['tutti'], LEVELS), 'tutti');
    $notes = str_in('notes', 500);

    return tx(function () use ($u, $court, $start, $duration, $format, $slots, $repeat, $kind, $title, $level, $notes) {
        $series = null;
        $first = 0;
        for ($i = 0; $i <= $repeat; $i++) {
            $s = $start + $i * 7 * 86400;
            q('INSERT INTO hm_events (court_id, organizer_id, title, kind, format, slots, level, notes, starts_at, ends_at, series_id, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)', [
                $court['id'], $u['id'], $title, $kind, $format, $slots, $level, $notes,
                gmdate('Y-m-d H:i:s', $s), gmdate('Y-m-d H:i:s', $s + $duration * 60), $series, now(),
            ]);
            $id = (int) db()->lastInsertId();
            if ($i === 0) {
                $first = $id;
                if ($repeat > 0) { $series = $id; q('UPDATE hm_events SET series_id = ? WHERE id = ?', [$id, $id]); }
            }
            // L'organizzatore occupa il primo posto.
            q("INSERT INTO hm_participants (event_id, user_id, status, created_at) VALUES (?, ?, 'going', ?)", [$id, $u['id'], now()]);
        }
        return ['id' => $first];
    });
}

function api_event_join(int $id): array
{
    $u = require_user();
    rate_limit('join:' . $u['id'], 60, 3600);
    $status = tx(function () use ($id, $u) {
        if (is_mysql()) q('SELECT id FROM hm_events WHERE id = ? FOR UPDATE', [$id]);
        $e = row('SELECT * FROM hm_events WHERE id = ?', [$id]) ?? fail(404, 'Evento non trovato');
        if ($e['cancelled']) fail(422, 'Evento annullato');
        if (ts($e['ends_at']) < time()) fail(422, 'Evento già concluso');
        if ($e['level'] !== 'tutti' && array_search($u['level'], LEVELS, true) < array_search($e['level'], LEVELS, true)) {
            fail(422, "Questo evento richiede livello {$e['level']}: puoi cambiarlo dal tuo profilo se lo hai raggiunto");
        }
        $mine = row('SELECT status FROM hm_participants WHERE event_id = ? AND user_id = ?', [$id, $u['id']]);
        if ($mine) return $mine['status'];
        $going = (int) row("SELECT COUNT(*) AS n FROM hm_participants WHERE event_id = ? AND status = 'going'", [$id])['n'];
        $status = $going < (int) $e['slots'] ? 'going' : 'waiting';
        q('INSERT INTO hm_participants (event_id, user_id, status, created_at) VALUES (?, ?, ?, ?)', [$id, $u['id'], $status, now()]);
        return $status;
    });
    $e = load_event($id);
    if ($status === 'going' && (int) $e['organizer_id'] !== (int) $u['id']) {
        notify((int) $e['organizer_id'], 'join', 'Nuovo giocatore', "{$u['name']} partecipa a \"{$e['title']}\" ({$e['going']}/{$e['slots']}).", '#/evento/' . $id);
    }
    return ['status' => $status];
}

function api_event_leave(int $id): array
{
    $u = require_user();
    $promoted = tx(function () use ($id, $u) {
        if (is_mysql()) q('SELECT id FROM hm_events WHERE id = ? FOR UPDATE', [$id]);
        $e = row('SELECT * FROM hm_events WHERE id = ?', [$id]) ?? fail(404, 'Evento non trovato');
        if ((int) $e['organizer_id'] === (int) $u['id'] && !$e['cancelled']) fail(422, "Sei l'organizzatore: se non puoi più giocare, annulla l'evento");
        if (ts($e['starts_at']) < time()) fail(422, "L'evento è già iniziato");
        $mine = row('SELECT status FROM hm_participants WHERE event_id = ? AND user_id = ?', [$id, $u['id']]);
        if (!$mine) return null;
        q('DELETE FROM hm_participants WHERE event_id = ? AND user_id = ?', [$id, $u['id']]);
        if ($mine['status'] !== 'going') return null;
        // Si è liberato un posto: passa dentro il primo della lista d'attesa.
        $next = row("SELECT user_id FROM hm_participants WHERE event_id = ? AND status = 'waiting' ORDER BY created_at, user_id LIMIT 1", [$id]);
        if (!$next) return null;
        q("UPDATE hm_participants SET status = 'going' WHERE event_id = ? AND user_id = ?", [$id, $next['user_id']]);
        return (int) $next['user_id'];
    });
    if ($promoted) {
        $e = load_event($id);
        notify($promoted, 'promoted', 'Sei dentro!', "Si è liberato un posto: ora giochi a \"{$e['title']}\".", '#/evento/' . $id);
    }
    return ['ok' => true];
}

function api_event_cancel(int $id): array
{
    $u = require_user();
    $e = load_event($id);
    if ((int) $e['organizer_id'] !== (int) $u['id']) fail(403, "Solo l'organizzatore può annullare l'evento");
    if ($e['cancelled']) return ['ok' => true];
    if (ts($e['starts_at']) < time()) fail(422, "L'evento è già iniziato");
    q('UPDATE hm_events SET cancelled = 1, live = 0 WHERE id = ?', [$id]);
    foreach (rows('SELECT user_id FROM hm_participants WHERE event_id = ? AND user_id <> ?', [$id, $u['id']]) as $p) {
        notify((int) $p['user_id'], 'cancelled', 'Evento annullato', "\"{$e['title']}\" è stato annullato dall'organizzatore.", '#/evento/' . $id);
    }
    return ['ok' => true];
}

/** "Cerchiamo giocatori adesso": si attiva da 30 minuti prima dell'inizio fino alla fine e avvisa chi è entro 5 km. */
function api_event_live(int $id): array
{
    $u = require_user();
    $e = load_event($id);
    if ((int) $e['organizer_id'] !== (int) $u['id']) fail(403, "Solo l'organizzatore può cercare giocatori");
    $on = !empty(input()['on']);
    if (!$on) {
        q('UPDATE hm_events SET live = 0 WHERE id = ?', [$id]);
        return ['ok' => true, 'notified' => 0];
    }
    if ($e['cancelled'] || time() < ts($e['starts_at']) - 1800 || time() > ts($e['ends_at'])) {
        fail(422, 'Puoi cercare giocatori da 30 minuti prima dell\'inizio fino alla fine della partita');
    }
    if ($e['live']) return ['ok' => true, 'notified' => 0];
    rate_limit('live:' . $id, 3, 86400);
    q('UPDATE hm_events SET live = 1 WHERE id = ?', [$id]);
    [$a, $b, $c, $d] = bbox((float) $e['lat'], (float) $e['lng'], LIVE_RADIUS_KM);
    $near = rows('SELECT id, last_lat, last_lng FROM hm_users WHERE notify_live = 1 AND last_lat BETWEEN ? AND ? AND last_lng BETWEEN ? AND ?
        AND id NOT IN (SELECT user_id FROM hm_participants WHERE event_id = ?) LIMIT 500', [$a, $b, $c, $d, $id]);
    $free = max(0, (int) $e['slots'] - (int) $e['going']);
    $n = 0;
    foreach ($near as $p) {
        $km = distance_km((float) $e['lat'], (float) $e['lng'], (float) $p['last_lat'], (float) $p['last_lng']);
        if ($km > LIVE_RADIUS_KM) continue;
        notify((int) $p['id'], 'live', '🏀 Cercano giocatori adesso', "{$e['court_name']} (" . number_format($km, 1, ',', '') . " km): {$e['format']}, " .
            ($free ? "$free " . ($free === 1 ? 'posto libero' : 'posti liberi') : 'si fanno i cambi') . '.', '#/evento/' . $id);
        $n++;
    }
    return ['ok' => true, 'notified' => $n];
}

/** Presenze a fine partita: chi c'era guadagna affidabilità, chi ha prenotato e non si è presentato la perde. */
function api_event_attendance(int $id): array
{
    $u = require_user();
    $e = load_event($id);
    if ((int) $e['organizer_id'] !== (int) $u['id']) fail(403, "Solo l'organizzatore conferma le presenze");
    if ($e['cancelled'] || ts($e['ends_at']) > time()) fail(422, 'Le presenze si confermano a partita finita');
    if (ts($e['ends_at']) < time() - 7 * 86400) fail(422, 'Le presenze si confermano entro 7 giorni');
    $marks = input()['players'] ?? [];
    if (!is_array($marks)) fail(422, 'Dati non validi');
    $done = 0;
    tx(function () use ($marks, $id, $e, &$done) {
        foreach ($marks as $uid => $present) {
            $p = row("SELECT attended FROM hm_participants WHERE event_id = ? AND user_id = ? AND status = 'going'", [$id, (int) $uid]);
            if (!$p || $p['attended'] !== null) continue; // già confermato: non si cambia due volte
            $present = (bool) $present;
            q('UPDATE hm_participants SET attended = ? WHERE event_id = ? AND user_id = ?', [$present ? 1 : 0, $id, (int) $uid]);
            if ($present) {
                q('UPDATE hm_users SET games_played = games_played + 1, reliability = CASE WHEN reliability + ? > 100 THEN 100 ELSE reliability + ? END WHERE id = ?', [SHOW_BONUS, SHOW_BONUS, (int) $uid]);
            } else {
                q('UPDATE hm_users SET no_shows = no_shows + 1, reliability = CASE WHEN reliability - ? < 0 THEN 0 ELSE reliability - ? END WHERE id = ?', [NO_SHOW_PENALTY, NO_SHOW_PENALTY, (int) $uid]);
            }
            $done++;
        }
    });
    foreach ($marks as $uid => $present) {
        if (!$present && (int) $uid !== (int) $e['organizer_id']) {
            notify((int) $uid, 'noshow', 'Assenza registrata', "Non risulti presente a \"{$e['title']}\": -" . NO_SHOW_PENALTY . ' punti affidabilità. Se non puoi venire, ritirati prima: il posto passa a chi aspetta.', '#/evento/' . $id);
        }
    }
    return ['ok' => true, 'updated' => $done];
}

// ---------- Notifiche ----------

function api_notifications(): array
{
    $u = require_user();
    make_reminders((int) $u['id']);
    $list = rows('SELECT * FROM hm_notifications WHERE user_id = ? ORDER BY id DESC LIMIT ' . (($_GET['latest'] ?? '') === '1' ? 1 : 50), [$u['id']]);
    return [
        'notifications' => array_map(fn ($n) => ['id' => (int) $n['id'], 'kind' => $n['kind'], 'title' => $n['title'], 'body' => $n['body'],
            'link' => $n['link'], 'read' => $n['read_at'] !== null, 'created_at' => iso($n['created_at'])], $list),
        'unread' => (int) row('SELECT COUNT(*) AS n FROM hm_notifications WHERE user_id = ? AND read_at IS NULL', [$u['id']])['n'],
    ];
}

function api_notifications_read(): array
{
    $u = require_user();
    q('UPDATE hm_notifications SET read_at = ? WHERE user_id = ? AND read_at IS NULL', [now(), $u['id']]);
    return ['ok' => true];
}

function api_push_key(): array
{
    return ['key' => vapid_keys()['public'] ?? null];
}

function api_push_subscribe(): array
{
    $u = require_user();
    $endpoint = (string) (input()['endpoint'] ?? '');
    if (!preg_match('#^https://[^\s]{10,480}$#', $endpoint)) fail(422, 'Iscrizione non valida');
    q('DELETE FROM hm_push_subscriptions WHERE endpoint = ?', [$endpoint]);
    q('INSERT INTO hm_push_subscriptions (user_id, endpoint, created_at) VALUES (?, ?, ?)', [$u['id'], $endpoint, now()]);
    return ['ok' => true];
}

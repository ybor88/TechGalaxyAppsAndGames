<?php
// HoopsMeet — notifiche nell'app e push del browser (Web Push con chiavi VAPID, senza librerie). © Roberto Di Flumeri
//
// Il push parte senza contenuto: il service worker, quando lo riceve, chiede al server l'ultima notifica
// dell'utente e la mostra. Così non serve cifrare il messaggio e bastano le funzioni di OpenSSL di PHP.
declare(strict_types=1);

function notify(int $userId, string $kind, string $title, string $body, string $link = ''): void
{
    q('INSERT INTO hm_notifications (user_id, kind, title, body, link, created_at) VALUES (?, ?, ?, ?, ?, ?)',
        [$userId, $kind, mb_substr($title, 0, 120), mb_substr($body, 0, 300), $link, now()]);
    push_user($userId);
}

function b64url(string $bin): string
{
    return rtrim(strtr(base64_encode($bin), '+/', '-_'), '=');
}

/** Chiavi VAPID: create una volta sola con OpenSSL e salvate in data/vapid.json (cartella non pubblica). */
function vapid_keys(): ?array
{
    static $keys = null;
    if ($keys !== null) return $keys ?: null;
    $file = HM_ROOT . '/data/vapid.json';
    if (is_file($file)) {
        $keys = json_decode((string) file_get_contents($file), true) ?: [];
        return $keys ?: null;
    }
    // Il file openssl.cnf del progetto serve su Windows, dove PHP spesso non trova quello di sistema.
    $opt = ['curve_name' => 'prime256v1', 'private_key_type' => OPENSSL_KEYTYPE_EC, 'config' => __DIR__ . '/openssl.cnf'];
    $res = @openssl_pkey_new($opt);
    if (!$res) {
        $keys = [];
        return null;
    }
    openssl_pkey_export($res, $pem, null, $opt);
    $d = openssl_pkey_get_details($res);
    $pub = "\x04" . str_pad($d['ec']['x'], 32, "\0", STR_PAD_LEFT) . str_pad($d['ec']['y'], 32, "\0", STR_PAD_LEFT);
    $keys = ['private_pem' => $pem, 'public' => b64url($pub)];
    if (!is_dir(dirname($file))) mkdir(dirname($file), 0775, true);
    file_put_contents($file, json_encode($keys));
    return $keys;
}

/** Firma ES256 di OpenSSL (DER) convertita nel formato r||s da 64 byte richiesto dai JWT. */
function der_to_raw(string $der): string
{
    $pos = 2;
    if (ord($der[1]) & 0x80) $pos += ord($der[1]) & 0x7f;
    $parts = [];
    for ($i = 0; $i < 2; $i++) {
        $len = ord($der[$pos + 1]);
        $int = substr($der, $pos + 2, $len);
        $parts[] = str_pad(ltrim($int, "\0"), 32, "\0", STR_PAD_LEFT);
        $pos += 2 + $len;
    }
    return $parts[0] . $parts[1];
}

function vapid_header(string $endpoint, array $keys): string
{
    $u = parse_url($endpoint);
    $aud = $u['scheme'] . '://' . $u['host'] . (isset($u['port']) ? ':' . $u['port'] : '');
    $head = b64url(json_encode(['typ' => 'JWT', 'alg' => 'ES256']));
    $claims = b64url(json_encode(['aud' => $aud, 'exp' => time() + 12 * 3600, 'sub' => config('push.subject')]));
    openssl_sign("$head.$claims", $sig, $keys['private_pem'], OPENSSL_ALGO_SHA256);
    return 'vapid t=' . "$head.$claims." . b64url(der_to_raw($sig)) . ', k=' . $keys['public'];
}

function push_user(int $userId): void
{
    if (!function_exists('curl_init')) return;
    $subs = rows('SELECT id, endpoint FROM hm_push_subscriptions WHERE user_id = ?', [$userId]);
    if (!$subs || !($keys = vapid_keys())) return;
    foreach ($subs as $s) {
        if (!preg_match('#^https://#', $s['endpoint'])) continue;
        $ch = curl_init($s['endpoint']);
        curl_setopt_array($ch, [
            CURLOPT_POST => true,
            CURLOPT_POSTFIELDS => '',
            CURLOPT_HTTPHEADER => ['TTL: 3600', 'Urgency: high', 'Content-Length: 0', 'Authorization: ' . vapid_header($s['endpoint'], $keys)],
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_TIMEOUT => 4,
            CURLOPT_CONNECTTIMEOUT => 3,
        ]);
        curl_exec($ch);
        $code = (int) curl_getinfo($ch, CURLINFO_RESPONSE_CODE);
        curl_close($ch);
        if ($code === 404 || $code === 410) {
            q('DELETE FROM hm_push_subscriptions WHERE id = ?', [$s['id']]); // iscrizione scaduta o revocata dall'utente
        }
    }
}

/** Promemoria: 2 ore prima di ogni evento a cui l'utente partecipa (creati quando l'app chiede le notifiche). */
function make_reminders(int $userId): void
{
    $due = rows("SELECT e.id, e.title, e.starts_at, c.name AS court FROM hm_participants p
        JOIN hm_events e ON e.id = p.event_id JOIN hm_courts c ON c.id = e.court_id
        WHERE p.user_id = ? AND p.status = 'going' AND p.reminded = 0 AND e.cancelled = 0
          AND e.starts_at > ? AND e.starts_at <= ?", [$userId, now(), now(2 * 3600)]);
    foreach ($due as $e) {
        q('UPDATE hm_participants SET reminded = 1 WHERE event_id = ? AND user_id = ?', [$e['id'], $userId]);
        $mins = max(1, (int) round((ts($e['starts_at']) - time()) / 60));
        $when = $mins >= 60 ? 'tra ' . intdiv($mins, 60) . ' h' . ($mins % 60 ? ' ' . ($mins % 60) . ' min' : '') : "tra $mins minuti";
        notify($userId, 'reminder', "Si gioca $when", "{$e['title']} a {$e['court']}", '#/evento/' . $e['id']);
    }
}

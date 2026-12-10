<?php
// HoopsMeet — funzioni di base: configurazione, database, sessione, risposte JSON. © Roberto Di Flumeri
declare(strict_types=1);

const HM_ROOT = __DIR__ . '/..';

function config(string $key, mixed $default = null): mixed
{
    static $cfg = null;
    if ($cfg === null) {
        // HOOPSMEET_CONFIG: file di configurazione alternativo (es. per provare MySQL in locale).
        $file = getenv('HOOPSMEET_CONFIG') ?: HM_ROOT . '/config/config.php';
        $cfg = is_file($file) ? require $file : require HM_ROOT . '/config/config.example.php';
    }
    $v = $cfg;
    foreach (explode('.', $key) as $part) {
        if (!is_array($v) || !array_key_exists($part, $v)) return $default;
        $v = $v[$part];
    }
    return $v;
}

function db(): PDO
{
    static $pdo = null;
    if ($pdo) return $pdo;
    $opts = [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION, PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC, PDO::ATTR_EMULATE_PREPARES => false];
    if (config('db.driver') === 'mysql') {
        $pdo = new PDO('mysql:host=' . config('db.host') . ';dbname=' . config('db.name') . ';charset=utf8mb4', config('db.user'), config('db.pass'), $opts);
        $pdo->exec("SET time_zone = '+00:00'");
    } else {
        $path = config('db.sqlite_path');
        $new = !is_file($path);
        if (!is_dir(dirname($path))) mkdir(dirname($path), 0775, true);
        $pdo = new PDO('sqlite:' . $path, null, null, $opts);
        $pdo->exec('PRAGMA foreign_keys = ON; PRAGMA journal_mode = WAL; PRAGMA busy_timeout = 5000;');
        if ($new) $pdo->exec((string) file_get_contents(HM_ROOT . '/database/schema.sqlite.sql'));
    }
    return $pdo;
}

function is_mysql(): bool
{
    return config('db.driver') === 'mysql';
}

function q(string $sql, array $params = []): PDOStatement
{
    $st = db()->prepare($sql);
    $st->execute($params);
    return $st;
}

function row(string $sql, array $params = []): ?array
{
    $r = q($sql, $params)->fetch();
    return $r ?: null;
}

function rows(string $sql, array $params = []): array
{
    return q($sql, $params)->fetchAll();
}

/** Transazione con blocco in scrittura: evita che due persone prendano l'ultimo posto insieme. */
function tx(callable $fn): mixed
{
    $pdo = db();
    if (is_mysql()) {
        $pdo->beginTransaction();
    } else {
        $pdo->exec('BEGIN IMMEDIATE');
    }
    try {
        $res = $fn();
        is_mysql() ? $pdo->commit() : $pdo->exec('COMMIT');
        return $res;
    } catch (Throwable $e) {
        is_mysql() ? $pdo->rollBack() : $pdo->exec('ROLLBACK');
        throw $e;
    }
}

/** Date salvate in UTC ('Y-m-d H:i:s'), mostrate nel fuso del sito dal browser. */
function now(int $offsetSec = 0): string
{
    return gmdate('Y-m-d H:i:s', time() + $offsetSec);
}

function ts(string $utc): int
{
    return (int) strtotime($utc . ' UTC');
}

function iso(?string $utc): ?string
{
    return $utc ? gmdate('Y-m-d\TH:i:s\Z', ts($utc)) : null;
}

// ---------- HTTP ----------

class HttpError extends Exception
{
    public function __construct(public int $status, string $message)
    {
        parent::__construct($message);
    }
}

function fail(int $status, string $message): never
{
    throw new HttpError($status, $message);
}

function json_out(mixed $data, int $status = 200): never
{
    http_response_code($status);
    header('Content-Type: application/json; charset=utf-8');
    header('Cache-Control: no-store');
    echo json_encode($data, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
    exit;
}

function input(): array
{
    static $data = null;
    if ($data !== null) return $data;
    $ct = $_SERVER['CONTENT_TYPE'] ?? '';
    if (str_starts_with($ct, 'application/json')) {
        $data = json_decode((string) file_get_contents('php://input'), true) ?: [];
    } else {
        $data = $_POST;
    }
    return $data;
}

function str_in(string $key, int $max, bool $required = false): string
{
    $v = trim((string) (input()[$key] ?? ''));
    $v = preg_replace('/\s+/u', ' ', $v) ?? '';
    if ($required && $v === '') fail(422, "Campo obbligatorio: $key");
    if (mb_strlen($v) > $max) fail(422, "Testo troppo lungo: $key (massimo $max caratteri)");
    return $v;
}

function int_in(string $key, int $min, int $max, ?int $default = null): int
{
    $raw = input()[$key] ?? $default;
    if ($raw === null || $raw === '' || !is_numeric($raw)) fail(422, "Valore non valido: $key");
    $v = (int) $raw;
    if ($v < $min || $v > $max) fail(422, "Valore fuori intervallo: $key ($min-$max)");
    return $v;
}

function enum_in(string $key, array $allowed, string $default): string
{
    $v = (string) (input()[$key] ?? $default);
    if (!in_array($v, $allowed, true)) fail(422, "Valore non valido: $key");
    return $v;
}

function coord_in(string $key, float $min, float $max): float
{
    $raw = input()[$key] ?? null;
    if (!is_numeric($raw)) fail(422, "Posizione non valida");
    $v = (float) $raw;
    if ($v < $min || $v > $max) fail(422, "Posizione non valida");
    return $v;
}

// ---------- Sessione e accesso ----------

function start_session(): void
{
    if (session_status() === PHP_SESSION_ACTIVE) return;
    $https = (($_SERVER['HTTPS'] ?? '') !== '' && $_SERVER['HTTPS'] !== 'off') || (($_SERVER['HTTP_X_FORWARDED_PROTO'] ?? '') === 'https');
    session_name('hoopsmeet');
    session_set_cookie_params(['lifetime' => 86400 * 60, 'path' => '/', 'httponly' => true, 'secure' => $https, 'samesite' => 'Lax']);
    ini_set('session.gc_maxlifetime', (string) (86400 * 60));
    session_start();
    if (empty($_SESSION['csrf'])) $_SESSION['csrf'] = bin2hex(random_bytes(16));
}

function current_user(): ?array
{
    static $user = false;
    if ($user !== false) return $user;
    $id = (int) ($_SESSION['uid'] ?? 0);
    $user = $id ? row('SELECT * FROM hm_users WHERE id = ?', [$id]) : null;
    return $user;
}

function require_user(): array
{
    return current_user() ?? fail(401, 'Accedi per continuare');
}

function check_csrf(): void
{
    $sent = $_SERVER['HTTP_X_CSRF_TOKEN'] ?? '';
    if (!is_string($sent) || !hash_equals((string) ($_SESSION['csrf'] ?? ''), $sent)) {
        fail(403, 'Sessione scaduta: ricarica la pagina'); // 403 e non 419: Apache trasforma i codici non standard in 500
    }
}

/** Al massimo $max azioni ogni $windowSec per chiave (IP o utente), salvate nel database. */
function rate_limit(string $key, int $max, int $windowSec): void
{
    q('DELETE FROM hm_rate_limits WHERE created_at < ?', [now(-86400)]);
    $n = (int) row('SELECT COUNT(*) AS n FROM hm_rate_limits WHERE k = ? AND created_at >= ?', [$key, now(-$windowSec)])['n'];
    if ($n >= $max) fail(429, 'Troppi tentativi: riprova tra qualche minuto');
    q('INSERT INTO hm_rate_limits (k, created_at) VALUES (?, ?)', [$key, now()]);
}

function client_ip(): string
{
    return (string) ($_SERVER['REMOTE_ADDR'] ?? '0.0.0.0');
}

// ---------- Geografia ----------

function distance_km(float $lat1, float $lng1, float $lat2, float $lng2): float
{
    $r = 6371.0;
    $dLat = deg2rad($lat2 - $lat1);
    $dLng = deg2rad($lng2 - $lng1);
    $a = sin($dLat / 2) ** 2 + cos(deg2rad($lat1)) * cos(deg2rad($lat2)) * sin($dLng / 2) ** 2;
    return 2 * $r * asin(min(1, sqrt($a)));
}

/** Riquadro lat/lng che contiene il cerchio: filtro veloce in SQL, poi distanza esatta in PHP. */
function bbox(float $lat, float $lng, float $km): array
{
    $dLat = $km / 111.0;
    $dLng = $km / (111.0 * max(0.01, cos(deg2rad($lat))));
    return [$lat - $dLat, $lat + $dLat, $lng - $dLng, $lng + $dLng];
}

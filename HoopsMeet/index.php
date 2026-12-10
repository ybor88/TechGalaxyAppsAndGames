<?php
// HoopsMeet — Trova, organizza e gioca a basket nella tua zona. Un progetto AIForge.
// © Roberto Di Flumeri
declare(strict_types=1);

require __DIR__ . '/src/core.php';
require __DIR__ . '/src/notify.php';
require __DIR__ . '/src/api.php';

date_default_timezone_set((string) config('app.timezone', 'Europe/Rome'));
ini_set('display_errors', config('app.debug') ? '1' : '0');

// Funziona sia nella root di un dominio sia in una sottocartella (es. /hoopsmeet).
// Con il server di sviluppo (php -S) SCRIPT_NAME è il file richiesto, non index.php: lì la base è sempre la root.
$base = PHP_SAPI === 'cli-server' ? '' : rtrim(str_replace('\\', '/', dirname($_SERVER['SCRIPT_NAME'] ?? '/')), '/');
$uri = rawurldecode(parse_url($_SERVER['REQUEST_URI'] ?? '/', PHP_URL_PATH) ?: '/');
$path = '/' . ltrim(substr($uri, strlen($base)), '/');

// Server di sviluppo (php -S): file statici serviti direttamente, cartelle riservate bloccate.
if (PHP_SAPI === 'cli-server') {
    if (preg_match('#^/(src|config|database|data|tools)(/|$)|\.(md|sql|bat)$#i', $path)) {
        http_response_code(404);
        exit;
    }
    if ($path !== '/' && is_file(__DIR__ . $path)) return false;
}

header('X-Content-Type-Options: nosniff');
header('Referrer-Policy: strict-origin-when-cross-origin');
header('X-Frame-Options: DENY');
header('Permissions-Policy: geolocation=(self), camera=(), microphone=()');

if ($path === '/api' || str_starts_with($path, '/api/')) {
    try {
        start_session();
        api($_SERVER['REQUEST_METHOD'] ?? 'GET', substr($path, 4) ?: '/');
    } catch (HttpError $e) {
        json_out(['error' => $e->getMessage()], $e->status);
    } catch (Throwable $e) {
        error_log('HoopsMeet: ' . $e);
        json_out(['error' => config('app.debug') ? $e->getMessage() : 'Errore del server, riprova'], 500);
    }
}

if ($path !== '/' && $path !== '/index.php') {
    http_response_code(404);
    header('Content-Type: text/plain; charset=utf-8');
    echo 'Pagina non trovata';
    exit;
}

header("Content-Security-Policy: default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data: blob: https://*.tile.openstreetmap.org; connect-src 'self'; manifest-src 'self'; worker-src 'self'; frame-ancestors 'none'; base-uri 'self'; form-action 'self'");
header('Cache-Control: no-cache');
$v = fn (string $f) => $f . '?v=' . (is_file(__DIR__ . '/' . $f) ? filemtime(__DIR__ . '/' . $f) : 1);
$b = htmlspecialchars($base . '/', ENT_QUOTES);
?>
<!DOCTYPE html>
<html lang="it">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<base href="<?= $b ?>">
<title>HoopsMeet — Trova, organizza e gioca a basket nella tua zona</title>
<meta name="description" content="Trova partite di basket vicino a te, crea eventi 3vs3 e 5vs5, scopri i campetti della tua città e prenota il tuo posto. Gratis, da browser.">
<meta name="author" content="Roberto Di Flumeri">
<meta name="theme-color" content="#0b1230">
<meta property="og:title" content="HoopsMeet — Trova, organizza e gioca a basket nella tua zona">
<meta property="og:description" content="Partite di basket vicino a te, campetti sulla mappa, posti prenotabili. Un progetto AIForge.">
<meta property="og:image" content="assets/icons/og.png">
<link rel="manifest" href="manifest.webmanifest">
<link rel="icon" href="assets/icons/logo.svg" type="image/svg+xml">
<link rel="apple-touch-icon" href="assets/icons/icon-192.png">
<link rel="stylesheet" href="<?= $v('assets/vendor/leaflet/leaflet.css') ?>">
<link rel="stylesheet" href="<?= $v('assets/app.css') ?>">
<script src="<?= $v('assets/vendor/leaflet/leaflet.js') ?>" defer></script>
<script src="<?= $v('assets/app.js') ?>" defer></script>
</head>
<body>
<header class="topbar">
  <a class="brand" href="#/eventi" aria-label="HoopsMeet, vai agli eventi"><img src="assets/icons/logo.svg" alt="" width="34" height="34"><span>Hoops<b>Meet</b></span></a>
  <div class="top-actions">
    <a class="icon-btn" href="#/notifiche" id="bell" aria-label="Notifiche"><svg viewBox="0 0 24 24"><path d="M12 22a2.5 2.5 0 0 0 2.4-2h-4.8A2.5 2.5 0 0 0 12 22Zm7-6V11a7 7 0 0 0-5-6.7V3.5a2 2 0 0 0-4 0v.8A7 7 0 0 0 5 11v5l-2 2v1h18v-1l-2-2Z"/></svg><span class="badge" id="unread" hidden></span></a>
    <a class="icon-btn" href="#/profilo" id="me-btn" aria-label="Profilo"><svg viewBox="0 0 24 24"><path d="M12 12a5 5 0 1 0-5-5 5 5 0 0 0 5 5Zm0 2c-4.4 0-8 2.2-8 5v2h16v-2c0-2.8-3.6-5-8-5Z"/></svg></a>
  </div>
</header>

<nav class="tabs" aria-label="Sezioni">
  <a href="#/eventi" data-tab="eventi"><svg viewBox="0 0 24 24"><path d="M7 2v2H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2h-2V2h-2v2H9V2Zm-2 8h14v10H5Z"/></svg>Eventi</a>
  <a href="#/campi" data-tab="campi"><svg viewBox="0 0 24 24"><path d="M12 2a7 7 0 0 0-7 7c0 5.2 7 13 7 13s7-7.8 7-13a7 7 0 0 0-7-7Zm0 9.5A2.5 2.5 0 1 1 14.5 9 2.5 2.5 0 0 1 12 11.5Z"/></svg>Campi</a>
  <a href="#/mappa" data-tab="mappa"><svg viewBox="0 0 24 24"><path d="m15 5-6-2-6 2v16l6-2 6 2 6-2V3Zm0 13.9-6-2V5.1l6 2Z"/></svg>Mappa</a>
</nav>

<main id="view" tabindex="-1"><div class="loading">Caricamento…</div></main>

<footer class="foot">
  <span>Un progetto esclusivo su <a href="https://www.aiforge-community.it" target="_blank" rel="noopener">AIForge</a></span>
  <span>© Roberto Di Flumeri</span>
</footer>
<div id="toast" role="status" aria-live="polite"></div>
<noscript><p class="noscript">HoopsMeet ha bisogno di JavaScript attivo.</p></noscript>
</body>
</html>

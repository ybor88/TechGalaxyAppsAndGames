<?php
// HoopsMeet — configurazione. © Roberto Di Flumeri
// Copia questo file in config.php e modificalo. In locale va bene così (SQLite, nessuna installazione).
return [
    'app' => [
        'name' => 'HoopsMeet',
        // Indirizzo pubblico, senza barra finale (es. https://hoopsmeet.aiforge-community.it). Vuoto = ricavato dalla richiesta.
        'base_url' => '',
        'debug' => true,
        'timezone' => 'Europe/Rome',
        // Centro mappa quando il GPS non è disponibile (Napoli).
        'default_lat' => 40.8518,
        'default_lng' => 14.2681,
    ],
    'db' => [
        // 'sqlite' in locale; su Aruba 'mysql' con i dati del pannello.
        'driver' => 'sqlite',
        'sqlite_path' => __DIR__ . '/../data/hoopsmeet.sqlite',
        'host' => 'localhost',
        'name' => 'hoopsmeet',
        'user' => 'root',
        'pass' => '',
    ],
    'push' => [
        // Notifiche push (chiavi VAPID): generate in automatico in data/vapid.json al primo avvio.
        'subject' => 'mailto:noreply@aiforge-community.it',
    ],
    'aiforge_url' => 'https://www.aiforge-community.it',
];

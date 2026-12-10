@echo off
setlocal
title HoopsMeet - Avvio
REM HoopsMeet - avvio in locale: server PHP sulla porta 8300 con database SQLite e dati dimostrativi
REM (c) Roberto Di Flumeri

echo.
echo  ======================================================
echo     HoopsMeet  -  Trova, organizza e gioca a basket
echo  ======================================================
echo.

set "ROOT=%~dp0"
set "PORTA=8300"
cd /d "%ROOT%"

where php >nul 2>&1
if errorlevel 1 (
    if exist "C:\php83\php.exe" set "PATH=C:\php83;%PATH%"
)
where php >nul 2>&1
if errorlevel 1 (
    echo [ERRORE] PHP non trovato. Installa PHP 8.1 o successivo e aggiungilo al PATH.
    pause & exit /b 1
)

REM SQLite: attivo solo per questo avvio, senza toccare php.ini
set "PHPX=php -d extension=pdo_sqlite -d upload_max_filesize=8M -d post_max_size=10M"

echo [1/3] Chiusura di eventuali avvii precedenti (solo porta %PORTA%)...
for /f "tokens=2,5" %%a in ('netstat -ano 2^>nul ^| findstr /c:"LISTENING"') do (
    echo %%a| findstr /e /c:":%PORTA%" >nul && taskkill /f /pid %%b >nul 2>&1
)

if not exist "config\config.php" copy "config\config.example.php" "config\config.php" >nul

echo [2/3] Dati dimostrativi (creati solo la prima volta)...
%PHPX% tools\seed.php 2>nul
echo.

echo [3/3] Avvio del server...
start "HoopsMeet - Server (porta %PORTA%)" /min cmd /k "cd /d "%ROOT%" && %PHPX% -S 127.0.0.1:%PORTA% index.php"
ping -n 3 127.0.0.1 >nul
if not defined HOOPSMEET_NO_BROWSER start "" "http://localhost:%PORTA%"

echo.
echo  ======================================================
echo    HoopsMeet in esecuzione:  http://localhost:%PORTA%
echo.
echo    Organizzatore:  marco@hoopsmeet.it   /  HoopsDemo2026
echo    Giocatrice:     giulia@hoopsmeet.it  /  HoopsDemo2026
echo    Altri account:  luca@, sara@, davide@, ciro@... @hoopsmeet.it
echo.
echo    Ricreare i dati da zero:  php -d extension=pdo_sqlite tools\seed.php --reset
echo  ======================================================
echo.
echo  Per fermare l'app chiudi la finestra "HoopsMeet - Server".
echo.
pause

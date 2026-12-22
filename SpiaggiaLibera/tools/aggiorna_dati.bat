@echo off
rem Spiaggia Libera - aggiorna le spiagge da OpenStreetMap (nuovi stabilimenti, correzioni, servizi). (c) Roberto Di Flumeri
rem 1) scarica l'estratto Italia di Geofabrik (circa 2,3 GB, in una cartella temporanea)
rem 2) rigenera AIForge\pwa\SpiaggiaLibera\data  3) aumenta la versione della PWA (sw.js)
rem 4) copia data\ e sw.js in AIForge_upload: poi caricali via FTP. L'APK legge da solo i dati nuovi dal sito.
rem Serve Python 3 (la prima volta installa pyosmium in tools\.venv). Spazio libero: circa 8 GB durante il lavoro.
setlocal EnableExtensions
set "TOOLS=%~dp0"
set "ROOT=%TOOLS%..\.."
set "PWA=%ROOT%\AIForge\pwa\SpiaggiaLibera"
set "UPLOAD=%ROOT%\AIForge_upload\pwa\SpiaggiaLibera"
set "WORK=%TEMP%\spiaggia_libera_osm"
for /f %%D in ('powershell -NoProfile -Command "(Get-Date).ToString('yyMMdd')"') do set "TODAY=%%D"
set "PBF=%WORK%\italy-%TODAY%.osm.pbf"

if not exist "%WORK%" mkdir "%WORK%"
if not exist "%TOOLS%.venv\Scripts\python.exe" (
  echo [INFO] Preparo Python con pyosmium...
  python -m venv "%TOOLS%.venv" || goto :fail
  "%TOOLS%.venv\Scripts\python.exe" -m pip install -q osmium || goto :fail
)

echo [INFO] Scarico l'estratto Italia di OpenStreetMap (Geofabrik)...
curl -L -C - --retry 5 -A "SpiaggiaLibera-data-build/1.0" -o "%PBF%" https://download.geofabrik.de/europe/italy-latest.osm.pbf || goto :fail

echo [INFO] Rigenero le spiagge...
"%TOOLS%.venv\Scripts\python.exe" -u "%TOOLS%build_data.py" "%PBF%" "%PWA%\data" || goto :fail

echo [INFO] Aumento la versione della web app...
powershell -NoProfile -Command "$f='%PWA%\sw.js'; $s=[IO.File]::ReadAllText($f); $s=[regex]::Replace($s,'spiaggia-v(\d+)',{ param($m) 'spiaggia-v' + ([int]$m.Groups[1].Value + 1) }, 1); [IO.File]::WriteAllText($f,$s)" || goto :fail

echo [INFO] Copio in AIForge_upload...
if exist "%UPLOAD%\data" rmdir /s /q "%UPLOAD%\data"
xcopy /e /i /q /y "%PWA%\data" "%UPLOAD%\data" >nul || goto :fail
copy /y "%PWA%\sw.js" "%UPLOAD%\sw.js" >nul

del /q "%WORK%\*.pbf" "%WORK%\nodes.idx" 2>nul
echo [OK] Fatto. Carica via FTP la cartella pwa\SpiaggiaLibera\data e pwa\SpiaggiaLibera\sw.js da AIForge_upload.
exit /b 0

:fail
echo [ERRORE] Aggiornamento non riuscito: controlla i messaggi sopra (i dati sul sito non sono cambiati).
exit /b 1

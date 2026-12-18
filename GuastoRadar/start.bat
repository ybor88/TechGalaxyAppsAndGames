@echo off
rem GuastoRadar - build + emulatore + avvio app. (c) Roberto Di Flumeri
rem In debug le ricerche vanno al portale AIForge sul PC: lo script avvia anche il server PHP (porta 8099).
setlocal EnableExtensions EnableDelayedExpansion

set "PROJECT_DIR=%~dp0"
set "PROJECT_DIR=%PROJECT_DIR:~0,-1%"
cd /d "%PROJECT_DIR%"
rem Gradle/Android vogliono un JDK 17-21: usa quello di Android Studio se c'è (Java 26 di sistema fa fallire la build).
if exist "C:\Program Files\Android\Android Studio\jbr\bin\java.exe" set "JAVA_HOME=C:\Program Files\Android\Android Studio\jbr"
set "APP_ID=com.guastoradar.app"
set "MAIN_ACTIVITY=com.guastoradar.app.MainActivity"
set "GRADLEW=%PROJECT_DIR%\gradlew.bat"
set "APK_PATH=%PROJECT_DIR%\app\build\outputs\apk\debug\app-debug.apk"
set "DRY_RUN=0"
set "AVD_NAME="

:parseArgs
if "%~1"=="" goto argsDone
if /I "%~1"=="--dry-run" (
  set "DRY_RUN=1"
) else (
  set "AVD_NAME=%~1"
)
shift
goto parseArgs

:argsDone
echo [start.bat] Build + Emulator + Run app

if not exist "%GRADLEW%" (
  echo [ERROR] gradlew.bat non trovato in "%PROJECT_DIR%".
  exit /b 1
)

set "SDK_DIR="
if exist "%PROJECT_DIR%\local.properties" (
  for /f "usebackq tokens=1,* delims==" %%A in ("%PROJECT_DIR%\local.properties") do (
    if /I "%%A"=="sdk.dir" set "SDK_DIR=%%B"
  )
)

if defined SDK_DIR (
  set "SDK_DIR=%SDK_DIR:\\=\%"
  set "SDK_DIR=%SDK_DIR:\:=:%"
)

if not defined SDK_DIR if defined ANDROID_SDK_ROOT set "SDK_DIR=%ANDROID_SDK_ROOT%"
if not defined SDK_DIR if defined ANDROID_HOME set "SDK_DIR=%ANDROID_HOME%"

if not defined SDK_DIR (
  echo [ERROR] SDK Android non trovato. Configura sdk.dir in local.properties oppure ANDROID_SDK_ROOT.
  exit /b 1
)

set "ADB_EXE=%SDK_DIR%\platform-tools\adb.exe"
set "EMULATOR_EXE=%SDK_DIR%\emulator\emulator.exe"

if not exist "%ADB_EXE%" (
  echo [ERROR] adb.exe non trovato in "%ADB_EXE%".
  exit /b 1
)

if not exist "%EMULATOR_EXE%" (
  echo [ERROR] emulator.exe non trovato in "%EMULATOR_EXE%".
  exit /b 1
)

for /f "skip=1 tokens=1,2" %%D in ('"%ADB_EXE%" devices') do (
  if "%%E"=="device" (
    echo %%D | findstr /B "emulator-" >nul
    if not errorlevel 1 if not defined DEVICE_SERIAL set "DEVICE_SERIAL=%%D"
  )
)

if not defined DEVICE_SERIAL (
  if not defined AVD_NAME (
    for /f "delims=" %%A in ('"%EMULATOR_EXE%" -list-avds') do (
      if not defined AVD_NAME set "AVD_NAME=%%A"
    )
  )

  if not defined AVD_NAME (
    echo [ERROR] Nessun AVD disponibile. Creane uno in Android Studio Device Manager.
    exit /b 1
  )

  echo [INFO] Avvio emulator: !AVD_NAME!
  if "%DRY_RUN%"=="1" (
    echo [DRY-RUN] "%EMULATOR_EXE%" -avd "!AVD_NAME!"
    set "DEVICE_SERIAL=emulator-5554"
  ) else (
    start "" "%EMULATOR_EXE%" -avd "!AVD_NAME!"
    if errorlevel 1 (
      echo [ERROR] Impossibile avviare l'emulatore.
      exit /b 1
    )

    set "EMU_PROCESS_OK="
    for /l %%I in (1,1,15) do (
      tasklist /FI "IMAGENAME eq emulator.exe" | find /I "emulator.exe" >nul
      if not errorlevel 1 (
        set "EMU_PROCESS_OK=1"
      )
      if not defined EMU_PROCESS_OK timeout /t 1 /nobreak >nul
    )

    if not defined EMU_PROCESS_OK (
      echo [ERROR] Processo emulator.exe non avviato. Verifica AVD e virtualizzazione ^(WHPX/Hyper-V^).
      exit /b 1
    )

    echo [INFO] Attendo che l'emulatore sia online...
    "%ADB_EXE%" wait-for-device >nul

    call :wait_for_boot "%ADB_EXE%"
    if errorlevel 1 (
      exit /b 1
    )

    for /f "skip=1 tokens=1,2" %%D in ('"%ADB_EXE%" devices') do (
      if "%%E"=="device" (
        echo %%D | findstr /B "emulator-" >nul
        if not errorlevel 1 if not defined DEVICE_SERIAL set "DEVICE_SERIAL=%%D"
      )
    )
  )
)

if not defined DEVICE_SERIAL set "DEVICE_SERIAL=emulator-5554"
echo [INFO] Device target: %DEVICE_SERIAL%

echo [INFO] Build + install debug...
if "%DRY_RUN%"=="1" (
  echo [DRY-RUN] "%GRADLEW%" installDebug
  echo [DRY-RUN] copy "%APK_PATH%" "%PROJECT_DIR%\GuastoRadar.apk"
) else (
  call "%GRADLEW%" assembleDebug
  if errorlevel 1 (
    echo [ERROR] Build fallita.
    exit /b 1
  )

  if not exist "%APK_PATH%" (
    echo [ERROR] APK debug non trovato in "%APK_PATH%".
    exit /b 1
  )

  echo [INFO] Aggiorno GuastoRadar.apk nella root del progetto...
  copy /Y "%APK_PATH%" "%PROJECT_DIR%\GuastoRadar.apk" >nul
  echo [OK] APK aggiornato: %PROJECT_DIR%\GuastoRadar.apk

  echo [INFO] Installo APK sul device...
  "%ADB_EXE%" -s "%DEVICE_SERIAL%" install -r "%APK_PATH%"
  if errorlevel 1 (
    echo [ERROR] Install APK fallita.
    exit /b 1
  )
)

echo [INFO] Server AIForge locale per le ricerche (debug)...
if "%DRY_RUN%"=="1" (
  echo [DRY-RUN] php -S 0.0.0.0:8099 index.php in "%PROJECT_DIR%\..\AIForge"
) else (
  call :start_server
  rem Posizione di prova nell'emulatore: Napoli. Per cambiarla: adb emu geo fix LON LAT
  "%ADB_EXE%" -s "%DEVICE_SERIAL%" emu geo fix 14.26812 40.85184 >nul 2>nul
)

echo [INFO] Lancio app...
if "%DRY_RUN%"=="1" (
  echo [DRY-RUN] "%ADB_EXE%" -s "%DEVICE_SERIAL%" shell monkey -p "%APP_ID%" -c android.intent.category.LAUNCHER 1
  echo [DRY-RUN] "%ADB_EXE%" -s "%DEVICE_SERIAL%" shell am start -n "%APP_ID%/%MAIN_ACTIVITY%"
) else (
  "%ADB_EXE%" -s "%DEVICE_SERIAL%" shell monkey -p "%APP_ID%" -c android.intent.category.LAUNCHER 1 >nul 2>nul
  if errorlevel 1 (
    "%ADB_EXE%" -s "%DEVICE_SERIAL%" shell am start -n "%APP_ID%/%MAIN_ACTIVITY%"
    if errorlevel 1 (
      echo [ERROR] Non riesco a lanciare l'app %APP_ID%.
      exit /b 1
    )
  )
)

echo [OK] Completato.
exit /b 0

:start_server
set "AIFORGE=%PROJECT_DIR%\..\AIForge"
if not exist "%AIFORGE%\index.php" (
  echo [AVVISO] Portale AIForge non trovato: le ricerche in debug non funzioneranno.
  exit /b 0
)
netstat -ano | findstr /R /C:":8099 .*LISTENING" >nul
if not errorlevel 1 (
  echo [INFO] Server AIForge gia' attivo sulla porta 8099.
  exit /b 0
)
set "PHP=php"
where php >nul 2>nul || set "PHP=C:\php83\php.exe"
set "CA=C:\Program Files\Git\mingw64\etc\ssl\certs\ca-bundle.crt"
if exist "%CA%" (
  start "GuastoRadar server" /D "%AIFORGE%" "%PHP%" -d "curl.cainfo=%CA%" -S 0.0.0.0:8099 index.php
) else (
  start "GuastoRadar server" /D "%AIFORGE%" "%PHP%" -S 0.0.0.0:8099 index.php
)
echo [OK] Server AIForge avviato (finestra "GuastoRadar server").
exit /b 0

:wait_for_boot
set "BOOT_VALUE="
for /l %%I in (1,1,120) do (
  for /f "delims=" %%B in ('"%~1" shell getprop sys.boot_completed 2^>nul') do set "BOOT_VALUE=%%B"
  if "!BOOT_VALUE!"=="1" exit /b 0
  timeout /t 2 /nobreak >nul
)
echo [ERROR] Timeout avvio emulator (sys.boot_completed != 1).
exit /b 1

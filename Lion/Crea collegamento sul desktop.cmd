@echo off
powershell -NoProfile -ExecutionPolicy Bypass -Command "$s=(New-Object -ComObject WScript.Shell).CreateShortcut([Environment]::GetFolderPath('Desktop')+'\LION.lnk');$s.TargetPath='%~dp0Avvia LION.cmd';$s.WorkingDirectory='%~dp0';$s.IconLocation='%~dp0ide\lion.ico';$s.WindowStyle=7;$s.Save()"
echo Collegamento creato sul desktop.
pause

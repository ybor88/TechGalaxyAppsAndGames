@echo off
chcp 65001 >nul
title LION
cd /d "%~dp0"
echo.
echo   LION - Code like a king
echo   Lascia aperta questa finestra: si chiude da sola quando chiudi l'IDE.
echo.
call "%~dp0lion.cmd" ide %*
if errorlevel 1 pause

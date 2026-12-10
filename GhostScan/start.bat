@echo off
rem GhostScan - See the unseen. Control your network. (c) Roberto Di Flumeri
cd /d "%~dp0"
python -m pip install -q -r requirements.txt
python main.py %*
if errorlevel 1 pause

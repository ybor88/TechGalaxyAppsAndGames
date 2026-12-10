@echo off
rem GhostScan in modalita' demo (rete dimostrativa). (c) Roberto Di Flumeri
cd /d "%~dp0"
python -m pip install -q -r requirements.txt
python main.py --demo
if errorlevel 1 pause

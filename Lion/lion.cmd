@echo off
if exist "%~dp0runtime\node.exe" ("%~dp0runtime\node.exe" --disable-warning=ExperimentalWarning "%~dp0node\lion.js" %*) else (node --disable-warning=ExperimentalWarning "%~dp0node\lion.js" %*)

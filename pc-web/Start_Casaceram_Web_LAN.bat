@echo off
title CASACERAM POS PRO — Serveur Web & Reseau Local (LAN)
cd /d "%~dp0"
echo Lancement de CASACERAM POS PRO (http://localhost:8173)...
start "" "http://localhost:8173"
node server.mjs 8173
pause

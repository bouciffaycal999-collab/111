@echo off
chcp 65001 >nul
title CASACERAM POS PRO — Serveur PC & Reseau Local (LAN)
cd /d "%~dp0"

if not exist "index.html" (
  echo [ERREUR] Fichier index.html introuvable.
  echo Veuillez d'abord EXTRAIRE (decompresser) tout le dossier ZIP avant de lancer ce fichier.
  pause
  exit /b 1
)

where node >nul 2>nul
if %ERRORLEVEL%==0 (
  echo Demarrage de CASACERAM POS PRO via Node.js...
  node server.mjs 8173 --open
  if not %ERRORLEVEL%==0 (
    echo.
    echo [INFO] Bascule automatique sur le serveur Windows PowerShell...
    powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0server.ps1" -StartPort 8173
  )
) else (
  echo Node.js non detecte — demarrage direct via serveur Windows PowerShell (aucune installation requise)...
  powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0server.ps1" -StartPort 8173
)
pause

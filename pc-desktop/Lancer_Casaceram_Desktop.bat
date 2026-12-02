@echo off
chcp 65001 >nul
title CASACERAM POS PRO — Logiciel Desktop Windows
cd /d "%~dp0"

where node >nul 2>nul
if not %ERRORLEVEL%==0 (
  echo [INFO] Node.js n'est pas installe sur ce PC.
  echo Lancement automatique de la version PC sans installation (pc-web)...
  if exist "..\pc-web\Start_Casaceram_Web_LAN.bat" (
    call "..\pc-web\Start_Casaceram_Web_LAN.bat"
    exit /b 0
  )
  echo Veuillez installer Node.js 20 LTS depuis https://nodejs.org ou utiliser Casaceram-PC-Setup.exe.
  pause
  exit /b 1
)

if not exist "node_modules\electron" (
  echo Premiere installation des composants du logiciel Windows...
  call npm install --no-audit --no-fund
  if not %ERRORLEVEL%==0 (
    echo [ERREUR] Echec de l'installation des dependances. Verifiez votre connexion Internet.
    pause
    exit /b 1
  )
)

echo Synchronisation des fichiers et demarrage de CASACERAM POS PRO...
call npm start
if not %ERRORLEVEL%==0 (
  echo [ERREUR] Le logiciel s'est ferme avec une erreur.
  pause
)

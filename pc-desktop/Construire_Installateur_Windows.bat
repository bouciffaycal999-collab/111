@echo off
chcp 65001 >nul
title CASACERAM POS PRO — Creation Installateur Windows (.exe)
cd /d "%~dp0"

where node >nul 2>nul
if not %ERRORLEVEL%==0 (
  echo [ERREUR] Node.js 20+ est requis pour compiler l'installateur Windows (.exe).
  echo Telechargez Node.js LTS sur https://nodejs.org puis relancez ce script.
  pause
  exit /b 1
)

if not exist "node_modules\electron-builder" (
  echo Installation des outils de compilation Windows (Electron + Electron Builder)...
  call npm install --no-audit --no-fund
  if not %ERRORLEVEL%==0 (
    echo [ERREUR] Echec de npm install.
    pause
    exit /b 1
  )
)

echo.
echo Verification de l'interface + compilation de Casaceram-PC-Setup.exe et Casaceram-PC-Portable.exe...
call npm run build:win
if not %ERRORLEVEL%==0 (
  echo.
  echo [ERREUR] La compilation a echoue. Verifiez les messages ci-dessus.
  pause
  exit /b 1
)

echo.
echo ============================================================
echo   SUCCES ! Vos logiciels Windows sont prets dans : dist\
echo   - dist\Casaceram-PC-Setup.exe     (Installateur complet)
echo   - dist\Casaceram-PC-Portable.exe  (Version portable 1 clic)
echo ============================================================
start "" "%~dp0dist"
pause

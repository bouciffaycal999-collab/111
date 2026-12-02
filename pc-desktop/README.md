# CASACERAM POS Pro — Logiciel Windows (.exe)

Application bureautique complète pour Windows 10 / 11 (installateur `Casaceram-PC-Setup.exe` et version portable `Casaceram-PC-Portable.exe`).

## Dossiers créés automatiquement après installation

Toutes vos données sont stockées en sécurité dans **`Documents\Casaceram\`** (ou automatiquement dans `%APPDATA%\casaceram-pos-desktop\Casaceram\` si OneDrive/Windows Defender protège le dossier Documents) :

- `data\casaceram-db.json` : Base de données complète (articles, stock, factures, clients, fournisseurs, caisse, paramètres) avec écriture atomique anti-coupure de courant.
- `backups\` : Sauvegardes automatiques quotidiennes (30 derniers jours) + sauvegardes manuelles.
- `Factures\` : Toutes vos factures PDF générées et classées automatiquement.
- `config\invoice-template.json` : Votre modèle de facture personnalisé créé dans le Studio Visuel (Paramètres).
- `logs\casaceram-desktop.log` : Journal technique en cas de diagnostic.

## Utilisation depuis les fichiers sources (Windows)

- **Lancer directement le logiciel** : double-cliquez sur **`Lancer_Casaceram_Desktop.bat`**
- **Créer les fichiers `.exe` (Installateur + Portable)** : double-cliquez sur **`Construire_Installateur_Windows.bat`**
- **Sans installer Node.js** : ouvrez le dossier `..\pc-web` et double-cliquez sur **`Start_Casaceram_Web_LAN.bat`**

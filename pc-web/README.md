# CASACERAM POS Pro — Version PC (Web / Réseau Local LAN)

Version complète du logiciel **CASACERAM POS Pro** pour ordinateur (Windows 10/11, macOS, Linux), synchronisable en direct avec l'application Android via **Hotspot Téléphone / Wi-Fi Local (IP + Code à 4 chiffres)** — 100 % hors ligne, sans abonnement ni cloud obligatoire.

## Lancement en 1 clic sur Windows (aucune installation requise)

1. **Extrayez** tout le dossier ZIP sur votre PC.
2. Ouvrez le dossier `pc-web` et double-cliquez sur **`Start_Casaceram_Web_LAN.bat`**.
   - Si Node.js est installé, le serveur rapide LAN démarre et ouvre automatiquement votre navigateur.
   - Si Node.js n'est pas installé, le script utilise automatiquement **Windows PowerShell** sans rien avoir à installer.
   - Vos données sont enregistrées automatiquement dans `pc-web/data/casaceram-web-db.json` et vos factures archivées dans `pc-web/data/archives/`.
3. Gardez la fenêtre du serveur ouverte pendant que vous utilisez le logiciel.

## Lancement sur macOS / Linux

```bash
chmod +x start_pc.sh
./start_pc.sh
```

## Logiciel Windows autonome (.exe)

Pour installer **Casaceram POS Pro** comme un vrai logiciel Windows avec icône sur le Bureau, menu Fichier/Édition, génération PDF directe et sauvegardes automatiques dans `Documents\Casaceram`, utilisez le dossier **`pc-desktop`** (ou téléchargez `Casaceram-PC-Setup.exe` / `Casaceram-PC-Portable.exe` depuis GitHub Releases).

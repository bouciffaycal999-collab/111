param(
  [int]$StartPort = 8173
)

$ErrorActionPreference = "Stop"
$rootDir = [System.IO.Path]::GetFullPath($PSScriptRoot)
$dataDir = Join-Path $rootDir "data"
$dbFile = Join-Path $dataDir "casaceram-web-db.json"
$archivesDir = Join-Path $dataDir "archives"

if (-not (Test-Path (Join-Path $rootDir "index.html"))) {
  Write-Host "[ERREUR] Fichier index.html introuvable dans $rootDir" -ForegroundColor Red
  Write-Host "Veuillez d'abord EXTRAIRE (Decompresser) le fichier ZIP avant de lancer Start_Casaceram_Web_LAN.bat." -ForegroundColor Yellow
  exit 1
}

$mimeTypes = @{
  ".html" = "text/html; charset=utf-8"
  ".htm"  = "text/html; charset=utf-8"
  ".css"  = "text/css; charset=utf-8"
  ".js"   = "application/javascript; charset=utf-8"
  ".mjs"  = "application/javascript; charset=utf-8"
  ".json" = "application/json; charset=utf-8"
  ".svg"  = "image/svg+xml"
  ".png"  = "image/png"
  ".jpg"  = "image/jpeg"
  ".jpeg" = "image/jpeg"
  ".webp" = "image/webp"
  ".gif"  = "image/gif"
  ".ico"  = "image/x-icon"
  ".woff" = "font/woff"
  ".woff2"= "font/woff2"
  ".ttf"  = "font/ttf"
}

function Send-JsonResponse($response, [int]$statusCode, [string]$jsonText) {
  $bytes = [System.Text.Encoding]::UTF8.GetBytes($jsonText)
  $response.StatusCode = $statusCode
  $response.ContentType = "application/json; charset=utf-8"
  $response.Headers["Cache-Control"] = "no-store"
  $response.ContentLength64 = $bytes.Length
  $response.OutputStream.Write($bytes, 0, $bytes.Length)
  $response.OutputStream.Close()
}

$listener = $null
$port = $StartPort

for ($p = $StartPort; $p -le ($StartPort + 15); $p++) {
  $candidate = New-Object System.Net.HttpListener
  $candidate.Prefixes.Add("http://localhost:$p/")
  try {
    $candidate.Start()
    $listener = $candidate
    $port = $p
    break
  } catch {
    try { $candidate.Close() } catch {}
  }
}

if ($null -eq $listener) {
  Write-Host "[ERREUR] Impossible de demarrer le serveur local sur les ports $StartPort..$($StartPort + 15)." -ForegroundColor Red
  exit 2
}

$url = "http://localhost:$port/"
Write-Host ""
Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "  CASACERAM POS PRO pret sur : $url" -ForegroundColor Green
Write-Host "  Base locale : $dbFile" -ForegroundColor Gray
Write-Host "  Ne fermez pas cette fenetre tant que vous utilisez CASACERAM POS." -ForegroundColor Yellow
Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host ""

$browserCandidates = @(
  "$env:ProgramFiles\Google\Chrome\Application\chrome.exe",
  "${env:ProgramFiles(x86)}\Google\Chrome\Application\chrome.exe",
  "$env:LocalAppData\Google\Chrome\Application\chrome.exe",
  "${env:ProgramFiles(x86)}\Microsoft\Edge\Application\msedge.exe",
  "$env:ProgramFiles\Microsoft\Edge\Application\msedge.exe",
  "$env:ProgramFiles\Mozilla Firefox\firefox.exe",
  "${env:ProgramFiles(x86)}\Mozilla Firefox\firefox.exe"
)

$launched = $false
foreach ($exe in $browserCandidates) {
  if ($exe -and (Test-Path $exe)) {
    try {
      Start-Process -FilePath $exe -ArgumentList $url | Out-Null
      $launched = $true
      break
    } catch {}
  }
}

if (-not $launched) {
  Start-Process $url | Out-Null
}

try {
  while ($listener.IsListening) {
    $context = $listener.GetContext()
    $request = $context.Request
    $response = $context.Response

    try {
      $rawPath = [System.Uri]::UnescapeDataString($request.Url.AbsolutePath)
      $method = $request.HttpMethod.ToUpperInvariant()

      # API: LAN info
      if ($rawPath -eq "/api/lan-info" -and $method -eq "GET") {
        $infoObj = @{
          ok = $true
          port = $port
          lanUrls = @("http://localhost:$port")
          dbPath = $dbFile
        }
        Send-JsonResponse $response 200 ($infoObj | ConvertTo-Json -Compress)
        continue
      }

      # API: Local persistent DB
      if ($rawPath -eq "/api/local-db") {
        if ($method -eq "GET") {
          if (Test-Path $dbFile -PathType Leaf) {
            $rawDb = [System.IO.File]::ReadAllText($dbFile, [System.Text.Encoding]::UTF8)
            Send-JsonResponse $response 200 "{`"ok`":true,`"data`":$rawDb}"
          } else {
            Send-JsonResponse $response 200 "{`"ok`":true,`"data`":null}"
          }
          continue
        }
        if ($method -eq "POST") {
          $reader = New-Object System.IO.StreamReader($request.InputStream, [System.Text.Encoding]::UTF8)
          $body = $reader.ReadToEnd()
          $reader.Close()
          if (-not (Test-Path $dataDir)) {
            New-Item -ItemType Directory -Path $dataDir -Force | Out-Null
          }
          $tmpFile = "$dbFile.tmp"
          [System.IO.File]::WriteAllText($tmpFile, $body, [System.Text.Encoding]::UTF8)
          Move-Item -Path $tmpFile -Destination $dbFile -Force
          $stamp = (Get-Date).ToUniversalTime().ToString("o")
          Send-JsonResponse $response 200 "{`"ok`":true,`"savedAt`":`"$stamp`"}"
          continue
        }
      }

      # API: Archive daily invoice HTML
      if ($rawPath -eq "/api/archive-invoice" -and $method -eq "POST") {
        $reader = New-Object System.IO.StreamReader($request.InputStream, [System.Text.Encoding]::UTF8)
        $body = $reader.ReadToEnd()
        $reader.Close()
        $parsed = $body | ConvertFrom-Json
        $day = ([string]$parsed.day) -replace "[^0-9-]", ""
        if (-not $day) { $day = (Get-Date).ToString("yyyy-MM-dd") }
        $safeName = ([string]$parsed.fileName) -replace "[^a-zA-Z0-9_.-]", "_"
        if (-not $safeName) { $safeName = "Facture.html" }
        $dayDir = Join-Path $archivesDir $day
        if (-not (Test-Path $dayDir)) { New-Item -ItemType Directory -Path $dayDir -Force | Out-Null }
        $dest = Join-Path $dayDir $safeName
        [System.IO.File]::WriteAllText($dest, [string]$parsed.html, [System.Text.Encoding]::UTF8)
        Send-JsonResponse $response 200 (@{ ok = $true; relativePath = "$day/$safeName" } | ConvertTo-Json -Compress)
        continue
      }

      # API: List archives
      if ($rawPath -eq "/api/archives" -and $method -eq "GET") {
        $items = @()
        if (Test-Path $archivesDir) {
          Get-ChildItem -Path $archivesDir -Directory | Sort-Object Name -Descending | ForEach-Object {
            $dName = $_.Name
            Get-ChildItem -Path $_.FullName -File | ForEach-Object {
              $items += @{
                day = $dName
                fileName = $_.Name
                relativePath = "$dName/$($_.Name)"
                sizeBytes = $_.Length
                mtimeMs = [int64]($_.LastWriteTimeUtc - [datetime]"1970-01-01").TotalMilliseconds
              }
            }
          }
        }
        Send-JsonResponse $response 200 (@{ ok = $true; files = $items } | ConvertTo-Json -Depth 4 -Compress)
        continue
      }

      if ([string]::IsNullOrWhiteSpace($rawPath) -or $rawPath -eq "/") {
        $rawPath = "/index.html"
      }

      $relPath = $rawPath.TrimStart("/") -replace "/", [System.IO.Path]::DirectorySeparatorChar
      if ($relPath -like "data*" -or $relPath -eq "server.mjs" -or $relPath -eq "server.ps1") {
        $response.StatusCode = 403
        $response.Close()
        continue
      }

      $fullPath = [System.IO.Path]::GetFullPath((Join-Path $rootDir $relPath))

      if (-not $fullPath.StartsWith($rootDir, [System.StringComparison]::OrdinalIgnoreCase)) {
        $response.StatusCode = 403
        $response.Close()
        continue
      }

      if ((Test-Path $fullPath) -and (Get-Item $fullPath).PSIsContainer) {
        $fullPath = Join-Path $fullPath "index.html"
      }

      if (-not (Test-Path $fullPath -PathType Leaf)) {
        $response.StatusCode = 404
        $errBytes = [System.Text.Encoding]::UTF8.GetBytes("Not Found")
        $response.ContentType = "text/plain; charset=utf-8"
        $response.ContentLength64 = $errBytes.Length
        $response.OutputStream.Write($errBytes, 0, $errBytes.Length)
        $response.Close()
        continue
      }

      $ext = [System.IO.Path]::GetExtension($fullPath).ToLowerInvariant()
      $contentType = $mimeTypes[$ext]
      if (-not $contentType) {
        $contentType = "application/octet-stream"
      }

      $bytes = [System.IO.File]::ReadAllBytes($fullPath)
      $response.StatusCode = 200
      $response.ContentType = $contentType
      $response.Headers["Cache-Control"] = "no-store"
      $response.ContentLength64 = $bytes.Length
      $response.OutputStream.Write($bytes, 0, $bytes.Length)
      $response.OutputStream.Close()
    } catch {
      try {
        $response.StatusCode = 500
        $response.Close()
      } catch {}
    }
  }
} finally {
  if ($listener) {
    $listener.Stop()
    $listener.Close()
  }
}

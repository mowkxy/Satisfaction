param(
    [string]$DeviceSerial = "",
    [string]$SourceFolder = "C:\Users\klein\Downloads\Satisfaction\K",
    [string]$ApkPath = "$PSScriptRoot\Satisfaction.apk",
    [switch]$SkipApkInstall
)

$ErrorActionPreference = "Stop"
$adb = "C:\Users\klein\AppData\Local\Android\Sdk\platform-tools\adb.exe"
$packageName = "com.example.satisfaction"
$remoteVault = "/sdcard/Android/data/$packageName/files/vault"

if (-not (Test-Path $adb)) {
    Write-Error "No se encontró adb.exe en: $adb"
    exit 1
}

# Detectar dispositivo conectado (prioriza teléfono físico o emulator-5554)
if ([string]::IsNullOrWhiteSpace($DeviceSerial)) {
    $devicesRaw = & $adb devices | Select-Object -Skip 1 | Where-Object { $_ -match "\s+device$" }
    if (-not $devicesRaw) {
        Write-Host "No hay ningún dispositivo Android ni emulador conectado." -ForegroundColor Red
        Write-Host "Conecta tu teléfono por USB (con Depuración USB activada) o inicia emulator-5554 y vuelve a ejecutar este script." -ForegroundColor Yellow
        exit 1
    }
    $firstLine = ($devicesRaw | Select-Object -First 1).ToString().Trim()
    $DeviceSerial = ($firstLine -split "\s+")[0]
}

Write-Host "=== SATISFACTION · INSTALADOR Y SINCRONIZADOR DE BÓVEDA ===" -ForegroundColor Magenta
Write-Host "Dispositivo objetivo: $DeviceSerial" -ForegroundColor Cyan

# 1. Instalar APK
if (-not $SkipApkInstall) {
    if (-not (Test-Path $ApkPath)) {
        $fallbackApk = "$PSScriptRoot\app\build\outputs\apk\debug\app-debug.apk"
        if (Test-Path $fallbackApk) {
            $ApkPath = $fallbackApk
        } else {
            Write-Error "No se encontró el APK en $ApkPath"
            exit 1
        }
    }
    Write-Host "[1/3] Instalando Satisfaction.apk..." -ForegroundColor White
    & $adb -s $DeviceSerial install -r "$ApkPath"
    if ($LASTEXITCODE -ne 0) {
        Write-Error "Error instalando el APK."
        exit 1
    }
}

# 2. Preparar bóveda privada + escudo .nomedia
Write-Host "[2/3] Preparando bóveda interna protegida (.nomedia)..." -ForegroundColor White
& $adb -s $DeviceSerial shell "mkdir -p '$remoteVault' && touch '$remoteVault/.nomedia'"

# 3. Sincronizar archivos desde K sin imprimir nombres ni inspeccionar contenido
if (-not (Test-Path $SourceFolder)) {
    Write-Error "No se encontró la carpeta de origen: $SourceFolder"
    exit 1
}

$allowedExt = @(".mp4", ".mov", ".mkv", ".webm", ".m4v", ".3gp", ".jpg", ".jpeg", ".png", ".webp", ".gif", ".heic")
$allFiles = Get-ChildItem -Path $SourceFolder -File -Recurse | Where-Object {
    $allowedExt -contains $_.Extension.ToLower()
}
$total = $allFiles.Count
Write-Host "[3/3] Sincronizando $total archivos hacia la bóveda interna de la app..." -ForegroundColor White

# Obtener lista de archivos ya presentes en el dispositivo para evitar re-subir
$existingSet = New-Object 'System.Collections.Generic.HashSet[string]'
$remoteList = & $adb -s $DeviceSerial shell "find '$remoteVault' -type f 2>/dev/null"
foreach ($line in $remoteList) {
    $clean = $line.ToString().Trim()
    if ($clean.Length -gt 0) {
        [void]$existingSet.Add($clean)
    }
}

$sourceRootNormalized = (Resolve-Path $SourceFolder).Path.TrimEnd('\')
$pushed = 0
$skipped = 0
$index = 0

foreach ($file in $allFiles) {
    $index++
    $relPath = $file.FullName.Substring($sourceRootNormalized.Length).TrimStart('\').Replace('\', '/')
    $remoteFile = "$remoteVault/$relPath"

    if ($existingSet.Contains($remoteFile)) {
        $skipped++
    } else {
        $remoteDir = Split-Path -Path $remoteFile -Parent
        if ($remoteDir) {
            $remoteDirUnix = $remoteDir.Replace('\', '/')
            if ($remoteDirUnix -ne $remoteVault) {
                & $adb -s $DeviceSerial shell "mkdir -p '$remoteDirUnix'" | Out-Null
            }
        }
        & $adb -s $DeviceSerial push "$($file.FullName)" "$remoteFile" | Out-Null
        $pushed++
    }

    if (($index % 20 -eq 0) -or ($index -eq $total)) {
        $pct = [math]::Round(($index / [math]::Max(1, $total)) * 100)
        Write-Progress -Activity "Sincronizando bóveda Satisfaction" -Status "$index / $total ($pct%) · Copiados: $pushed · Omitidos: $skipped" -PercentComplete $pct
    }
}

Write-Progress -Activity "Sincronizando bóveda Satisfaction" -Completed
Write-Host "Sincronización completa: $pushed copiados, $skipped ya existentes ($total totales)." -ForegroundColor Green
Write-Host "Iniciando Satisfaction en $DeviceSerial..." -ForegroundColor Cyan
& $adb -s $DeviceSerial shell am start -n "$packageName/.MainActivity" | Out-Null
Write-Host "¡Listo! Abre Satisfaction en tu dispositivo." -ForegroundColor Green

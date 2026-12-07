# Comprueba una APK antes de instalarla encima de la anterior (D-019):
#  1. que está firmada con la clave propia (la de keystore.properties);
#  2. que su versionCode es mayor que el de la app instalada (si hay un dispositivo conectado por adb).
# Si las dos cosas se cumplen, se instala encima sin perder partidas ni ajustes.
#
# Uso (PowerShell, desde la carpeta del proyecto):
#   powershell -ExecutionPolicy Bypass -File tools\comprobar_apk.ps1            # la última APK de debug
#   powershell -ExecutionPolicy Bypass -File tools\comprobar_apk.ps1 -Apk ruta\a\BigWhoop-0.0.27.apk
#   ... -Instalar   instala con adb si todo está bien (adb install -r: conserva los datos)
param(
    [string]$Apk,
    [switch]$Instalar
)
$ErrorActionPreference = 'Continue'
$proyecto = Split-Path $PSScriptRoot -Parent
$sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
$adb = Join-Path $sdk 'platform-tools\adb.exe'
$buildTools = Get-ChildItem (Join-Path $sdk 'build-tools') | Sort-Object Name | Select-Object -Last 1
$apksigner = Join-Path $buildTools.FullName 'apksigner.bat'
$aapt = Join-Path $buildTools.FullName 'aapt.exe'
$keytool = 'C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe'
if (-not $env:JAVA_HOME) { $env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr' }

if (-not $Apk) {
    $Apk = Get-ChildItem (Join-Path $proyecto 'build-out\apk\debug\BigWhoop-*.apk') -ErrorAction SilentlyContinue |
        Sort-Object LastWriteTime | Select-Object -Last 1 | ForEach-Object FullName
}
if (-not $Apk -or -not (Test-Path $Apk)) { Write-Host 'No encuentro la APK. Compílala en Android Studio o pásala con -Apk.' -ForegroundColor Red; exit 1 }
Write-Host "APK: $Apk"

# --- Clave propia -------------------------------------------------------------------------------
$props = @{}
Get-Content (Join-Path $proyecto 'keystore.properties') -Encoding UTF8 | Where-Object { $_ -match '^\s*([^#=]+?)\s*=\s*(.*)$' } |
    ForEach-Object { $props[$Matches[1]] = $Matches[2].Trim() }
$lista = & $keytool '-J-Duser.language=en' -list -v -keystore $props.storeFile -storepass $props.storePassword -alias $props.keyAlias 2>&1 | ForEach-Object { "$_" }
$lineaHuella = $lista | Select-String 'SHA256:\s*(.+)$' | Select-Object -First 1
if (-not $lineaHuella) {
    Write-Host 'No se puede abrir la clave con los datos de keystore.properties.' -ForegroundColor Red
    Write-Host 'Lo más normal: la contraseña de storePassword/keyPassword no es la de la clave. keytool dice:'
    $lista | Select-String 'error' | ForEach-Object { "  $_" }
    exit 1
}
$huellaClave = $lineaHuella.Matches[0].Groups[1].Value.Replace(':', '').Trim().ToLower()

# --- Firma de la APK ----------------------------------------------------------------------------
$certs = & $apksigner verify --print-certs $Apk 2>$null
if ($LASTEXITCODE -ne 0) { Write-Host 'La APK no está bien firmada:' -ForegroundColor Red; $certs; exit 1 }
$huellaApk = ($certs | Select-String 'SHA-256 digest:\s*([0-9a-f]+)').Matches[0].Groups[1].Value.ToLower()
$firmaBien = $huellaApk -eq $huellaClave
if ($firmaBien) { Write-Host 'Firma: la clave propia de Big Whoop  OK' -ForegroundColor Green }
else { Write-Host "Firma: NO es la clave propia (APK $huellaApk, clave $huellaClave). No se podría instalar encima." -ForegroundColor Red }

# --- Versión ------------------------------------------------------------------------------------
$badging = & $aapt dump badging $Apk 2>$null | Select-Object -First 1
$paquete = [regex]::Match($badging, "name='([^']+)'").Groups[1].Value
$codigo = [int][regex]::Match($badging, "versionCode='(\d+)'").Groups[1].Value
$nombre = [regex]::Match($badging, "versionName='([^']+)'").Groups[1].Value
Write-Host "Paquete $paquete, versión $nombre (versionCode $codigo)"

$versionBien = $true
$dispositivo = (& $adb devices 2>$null | Select-String "\tdevice$" | Select-Object -First 1)
if ($dispositivo) {
    $instalada = & $adb shell dumpsys package $paquete 2>$null | Select-String 'versionCode=(\d+)' | Select-Object -First 1
    if ($instalada) {
        $codigoInstalado = [int]$instalada.Matches[0].Groups[1].Value
        $versionBien = $codigo -gt $codigoInstalado
        if ($versionBien) { Write-Host "Instalada: versionCode $codigoInstalado. La nueva es mayor  OK" -ForegroundColor Green }
        else { Write-Host "Instalada: versionCode $codigoInstalado. La nueva NO es mayor: sube versionApp y versionCode en app/build.gradle.kts." -ForegroundColor Red }
    } else {
        Write-Host 'Big Whoop no está instalada en el dispositivo conectado: se instalará de cero.'
    }
} else {
    Write-Host 'No hay dispositivo conectado por adb: no compruebo la versión instalada.'
}

if (-not ($firmaBien -and $versionBien)) { exit 1 }
if ($Instalar) {
    if (-not $dispositivo) { Write-Host 'Para instalar hace falta el dispositivo conectado.' -ForegroundColor Red; exit 1 }
    # -r: reemplaza la app conservando sus datos (partidas, ajustes, historial)
    & $adb install -r $Apk
}

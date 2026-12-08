<#
.SYNOPSIS
  Verifica la integridad de una APK de AURORA MUSIC antes de publicarla.

.DESCRIPTION
  Calcula el SHA-256 del archivo, muestra tamaño y nombre, y opcionalmente lo
  compara con el hash facilitado por quien compiló.
  No modifica ningún archivo.

.EXAMPLE
  .\verify-apk.ps1 -ApkPath ".\aurora-music-0.1.0-beta.1.apk"

.EXAMPLE
  .\verify-apk.ps1 -ApkPath ".\app.apk" -ExpectedHash "abc123..."
#>
param(
    [Parameter(Mandatory = $true)]
    [string]$ApkPath,

    [string]$ExpectedHash = ""
)

$ErrorActionPreference = "Stop"

if (-not (Test-Path -LiteralPath $ApkPath)) {
    Write-Error "No se encuentra el archivo: $ApkPath"
    exit 1
}

$file = Get-Item -LiteralPath $ApkPath
$hash  = (Get-FileHash -LiteralPath $file.FullName -Algorithm SHA256).Hash.ToLower()

Write-Host "----------- VERIFICACIÓN DE APK — AURORA MUSIC -----------"
Write-Host ("Nombre      : {0}" -f $file.Name)
Write-Host ("Ruta        : {0}" -f $file.FullName)
Write-Host ("Tamaño      : {0:N2} MB" -f ($file.Length / 1MB))
Write-Host ("SHA-256     : {0}" -f $hash)
Write-Host "---------------------------------------------------------"

# Reglas de nomenclatura: aurora-music-<X.Y.Z-beta.N>.apk
if ($file.Name -notmatch '^aurora-music-\d+\.\d+\.\d+-beta\.\d+\.apk$') {
    Write-Warning ("El nombre no sigue la convención 'aurora-music-<versión>-beta.<n>.apk'. " +
                   "Revisa docs/07_VERSIONING_POLICY.md.")
} else {
    Write-Host "Nombre      : correcto (convención de versiones)"
}

if ($ExpectedHash -ne "") {
    if ($hash -eq $ExpectedHash.Trim().ToLower()) {
        Write-Host "Verificación: COINCIDE con el hash esperado ✔" -ForegroundColor Green
        exit 0
    } else {
        Write-Host "Verificación: NO COINCIDE ✘" -ForegroundColor Red
        Write-Host "  Calculado: $hash"
        Write-Host "  Esperado : $($ExpectedHash.ToLower())"
        exit 2
    }
}

Write-Host "Verificación: compara este hash con el facilitado por quien compiló."
Write-Host "Guarda el SHA-256 en CHANGELOG.md y en las notas del release."

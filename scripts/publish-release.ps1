<#
.SYNOPSIS
  Publica una beta de AURORA MUSIC en GitHub Releases (guiado y con confirmación).

.DESCRIPTION
  PRECONDICIONES (todas obligatorias):
    - APK real compilada y verificada con scripts\verify-apk.ps1
    - Etiqueta Git creada (vX.Y.Z-beta.N)
    - Notas de versión completadas (templates\RELEASE_NOTES_TEMPLATE.md)

  El script CALCULA el SHA-256 y lo pega en las notas, comprueba el nombre del
  archivo, y pide confirmación explícita antes de publicar.
  NO publica nada si no se pasa -Confirmar.

.EXAMPLE
  .\publish-release.ps1 `
      -ApkPath ".\aurora-music-0.1.0-beta.1.apk" `
      -Tag "v0.1.0-beta.1" `
      -Title "AURORA MUSIC 0.1.0-beta.1 (compilación 1)" `
      -NotesFile ".\RELEASE_NOTES_FILLED.md" `
      -Confirmar
#>
param(
    [Parameter(Mandatory = $true)][string]$ApkPath,
    [Parameter(Mandatory = $true)][string]$Tag,
    [Parameter(Mandatory = $true)][string]$Title,
    [Parameter(Mandatory = $true)][string]$NotesFile,
    [switch]$Confirmar
)

$ErrorActionPreference = "Stop"

function Fail($msg) { Write-Host ("ERROR: " + $msg) -ForegroundColor Red; exit 1 }

# --- Comprobaciones previas ---
if (-not (Get-Command gh -ErrorAction SilentlyContinue)) { Fail "GitHub CLI (gh) no está instalado." }
if (-not (Test-Path -LiteralPath $ApkPath))    { Fail "No existe el APK: $ApkPath" }
if (-not (Test-Path -LiteralPath $NotesFile))  { Fail "No existen las notas: $NotesFile" }
if ($Tag -notmatch '^v\d+\.\d+\.\d+-beta\.\d+$') { Fail "La etiqueta no sigue la convención v<X.Y.Z-beta.N>." }

$apk = Get-Item -LiteralPath $ApkPath
if ($apk.Name -notmatch '^aurora-music-\d+\.\d+\.\d+-beta\.\d+\.apk$') {
    Fail "El APK no sigue la convención aurora-music-<versión>.apk (docs/07_VERSIONING_POLICY.md)."
}

$hash = (Get-FileHash -LiteralPath $apk.FullName -Algorithm SHA256).Hash.ToLower()
$size = [math]::Round($apk.Length / 1MB, 2)

Write-Host "--------- RESUMEN DE PUBLICACIÓN ---------"
Write-Host ("APK      : {0} ({1} MB)" -f $apk.Name, $size)
Write-Host ("Etiqueta : {0}" -f $Tag)
Write-Host ("Título   : {0}" -f $Title)
Write-Host ("Notas    : {0}" -f $NotesFile)
Write-Host ("SHA-256  : {0}" -f $hash)
Write-Host "------------------------------------------"

if ((Get-Content -LiteralPath $NotesFile -Raw) -notmatch [regex]::Escape($hash)) {
    Write-Warning "Las notas no contienen el SHA-256 del APK. Se añadirá automáticamente al final."
    Add-Content -LiteralPath $NotesFile -Value ("`n`n**SHA-256 del APK:** ``{0}``" -f $hash)
}

if (-not $Confirmar) {
    Write-Host ""
    Write-Host "Modo simulación: NO se ha publicado nada." -ForegroundColor Yellow
    Write-Host "Vuelve a ejecutar añadiendo -Confirmar para publicar realmente."
    exit 0
}

$answer = Read-Host ("¿Publicar el release {0}? (escribe SI para confirmar)" -f $Tag)
if ($answer -ne "SI") {
    Write-Host "Publicación cancelada." -ForegroundColor Yellow
    exit 0
}

gh release create $Tag $apk.FullName `
    --prerelease `
    --title $Title `
    --notes-file $NotesFile

if ($LASTEXITCODE -ne 0) { Fail "gh reportó un error al publicar el release." }

Write-Host "Release publicado." -ForegroundColor Green
Write-Host "Siguientes pasos:"
Write-Host "  1. Añadir la entrada en CHANGELOG.md"
Write-Host "  2. Registrar la versión en website\js\releases.js"
Write-Host "  3. Commit + push para actualizar la web"
Write-Host "  4. Avisar a los testers (templates\BETA_ANNOUNCEMENT_TEMPLATE.md)"

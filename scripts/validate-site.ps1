<#
.SYNOPSIS
  Validación local del sitio web de AURORA MUSIC (GitHub Pages).

.DESCRIPTION
  Comprueba:
    1. Existencia de archivos clave.
    2. Enlaces relativos referenciados en el HTML (rutas locales existentes).
    3. Que no haya recursos apuntando a rutas absolutas de disco.
    4. Que el marcador TU_USUARIO esté reemplazado (aviso, no error).

.EXAMPLE
  .\validate-site.ps1
#>
param(
    [string]$SiteRoot = (Join-Path (Split-Path -Parent $PSScriptRoot) "website")
)

$ErrorActionPreference = "Stop"
$errors = New-Object System.Collections.Generic.List[string]
$warnings = New-Object System.Collections.Generic.List[string]

if (-not (Test-Path -LiteralPath $SiteRoot)) {
    Write-Error "No se encuentra la carpeta del sitio: $SiteRoot"
    exit 1
}

# 1. Archivos clave
$required = @(
    "index.html", ".nojekyll", "css\style.css", "js\main.js", "js\config.js", "js\releases.js",
    "pages\downloads.html", "pages\changelog.html", "pages\beta.html",
    "pages\gallery.html", "pages\support.html", "assets\logo.svg"
)
foreach ($r in $required) {
    if (-not (Test-Path -LiteralPath (Join-Path $SiteRoot $r))) {
        $errors.Add("Falta el archivo: website\$r")
    }
}

# 2. Enlaces relativos y referencias
$html = Get-ChildItem -LiteralPath $SiteRoot -Recurse -Include *.html -File
foreach ($file in $html) {
    $content = Get-Content -LiteralPath $file.FullName -Raw
    $dir = Split-Path -Parent $file.FullName

    if ($content -match 'file:///' -or $content -match 'C:\\Users\\') {
        $errors.Add("Ruta local expuesta en " + $file.Name)
    }

    $matches = [regex]::Matches($content, '(?:href|src)\s*=\s*"([^"#]+)"')
    foreach ($m in $matches) {
        $link = $m.Groups[1].Value
        if ($link -match '^(https?:)?//' -or $link -match '^(mailto|data|tel):') { continue }
        $target = Join-Path $dir ($link -replace '/', '\')
        if (-not (Test-Path -LiteralPath $target)) {
            $errors.Add("Enlace roto en $($file.Name): $link")
        }
    }
}

# 3. Configuración pendiente
$cfgPath = Join-Path $SiteRoot "js\config.js"
if (Test-Path -LiteralPath $cfgPath) {
    if ((Get-Content -LiteralPath $cfgPath -Raw) -match 'TU_USUARIO') {
        $warnings.Add("website\js\config.js contiene TU_USUARIO: reemplazar antes de publicar.")
    }
}

# 4. Releases: comprobar que no hay datos inventados mal formados
$relPath = Join-Path $SiteRoot "js\releases.js"
if (Test-Path -LiteralPath $relPath) {
    $rel = Get-Content -LiteralPath $relPath -Raw
    $sha = [regex]::Matches($rel, 'sha256:\s*"([^"]*)"')
    foreach ($s in $sha) {
        $v = $s.Groups[1].Value
        if ($v -ne "" -and $v -notmatch '^[a-f0-9]{64}$') {
            $errors.Add("SHA-256 con formato incorrecto en releases.js: $v")
        }
    }
}

Write-Host "---------------------------------------------------------"
$warnings | ForEach-Object { Write-Host ("AVISO: " + $_) -ForegroundColor Yellow }
if ($errors.Count -eq 0) {
    Write-Host "Sitio válido: estructura, enlaces y configuración correctas." -ForegroundColor Green
    exit 0
}
Write-Host ("Errores: {0}" -f $errors.Count) -ForegroundColor Red
$errors | ForEach-Object { Write-Host (" - " + $_) -ForegroundColor Red }
exit 1

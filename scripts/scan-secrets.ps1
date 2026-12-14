<#
.SYNOPSIS
  Busca credenciales, claves y binarios prohibidos antes de publicar en GitHub.

.DESCRIPTION
  Recorre el árbol de archivos (excluyendo .git) y señala:
    - APK / AAB / claves de firma (*.apk, *.aab, *.jks, *.keystore, *.p12...)
    - Bloques de clave privada
    - Tokens típicos (GitHub, AWS, Google)
    - Rutas locales en el sitio web
  No modifica nada. Código de salida 0 = limpio, 1 = hallazgos.

.EXAMPLE
  .\scan-secrets.ps1
  .\scan-secrets.ps1 -Root "..\mi-repo"
#>
param(
    [string]$Root = (Split-Path -Parent $PSScriptRoot)
)

$ErrorActionPreference = "Stop"
$findings = New-Object System.Collections.Generic.List[string]

Write-Host "Escaneando: $Root"

# 1) Archivos prohibidos
$forbidden = Get-ChildItem -LiteralPath $Root -Recurse -File -Force -ErrorAction SilentlyContinue |
    Where-Object { $_.FullName -notmatch '\\\.git\\' } |
    Where-Object { $_.Name -match '\.(apk|aab|jks|keystore|p12|pfx|pepk|mpk|bks)$' }

foreach ($f in $forbidden) {
    $findings.Add("BINARIO/CLAVE: " + $f.FullName.Replace($Root, ''))
}

# 2) Patrones de texto
$patterns = @(
    @{ Name = "Clave privada";        Rx = 'BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY' },
    @{ Name = "Token GitHub (ghp_)";   Rx = 'ghp_[A-Za-z0-9]{20,}' },
    @{ Name = "Token GitHub (fine)";   Rx = 'github_pat_[A-Za-z0-9_]{20,}' },
    @{ Name = "AWS access key";       Rx = 'AKIA[0-9A-Z]{16}' },
    @{ Name = "Google API key";       Rx = 'AIza[0-9A-Za-z_\-]{35}' },
    @{ Name = "Contraseña literal";   Rx = '(?i)(password|passwd|pwd)\s*[:=]\s*["''][^"'']{6,}' },
    @{ Name = "Ruta local Windows";    Rx = 'C:\\\\Users\\\\' }
)

$textFiles = Get-ChildItem -LiteralPath $Root -Recurse -File -Force -ErrorAction SilentlyContinue |
    Where-Object { $_.FullName -notmatch '\\\.git\\' } |
    Where-Object { $_.Extension -match '\.(md|txt|js|ts|html|css|yml|yaml|json|ps1|sh|xml|properties|gradle|env)$' -or $_.Name -eq '.env' }

foreach ($f in $textFiles) {
    $content = Get-Content -LiteralPath $f.FullName -Raw -ErrorAction SilentlyContinue
    if (-not $content) { continue }
    foreach ($p in $patterns) {
        if ($content -match $p.Rx) {
            $findings.Add(("{0}: {1} -> {2}" -f $p.Name, $f.FullName.Replace($Root, ''), $p.Rx))
        }
    }
}

Write-Host "---------------------------------------------------------"
if ($findings.Count -eq 0) {
    Write-Host "Sin hallazgos. El árbol parece limpio." -ForegroundColor Green
    exit 0
}

Write-Host ("Hallazgos: {0}" -f $findings.Count) -ForegroundColor Red
$findings | Sort-Object -Unique | ForEach-Object { Write-Host (" - " + $_) -ForegroundColor Yellow }
Write-Host ""
Write-Host "Revisa cada hallazgo antes de hacer push. Ver docs/08_SECURITY_GUIDE.md."
exit 1

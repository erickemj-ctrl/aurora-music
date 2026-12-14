<#
.SYNOPSIS
  Validación de la infraestructura completa antes de subirla a GitHub.

.DESCRIPTION
  Ejecuta en orden:
    1. Comprobación de estructura de archivos.
    2. scripts\scan-secrets.ps1   (credenciales y binarios prohibidos)
    3. scripts\validate-site.ps1  (sitio web)
  Código de salida 0 = listo para publicar.

.EXAMPLE
  .\validate-repo.ps1
#>
param()

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$failed = $false

Write-Host "=== 1. ESTRUCTURA ===" -ForegroundColor Cyan
$required = @(
    "README.md", "LICENSE", "CONTRIBUTING.md", "CHANGELOG.md", "SECURITY.md", ".gitignore",
    "docs\01_SERVICE_EVALUATION.md", "docs\02_GITHUB_SETUP_GUIDE.md", "docs\03_GITHUB_PAGES_GUIDE.md",
    "docs\04_BETA_RELEASE_GUIDE.md", "docs\05_TESTER_ONBOARDING_GUIDE.md", "docs\06_BUG_REPORTING_GUIDE.md",
    "docs\07_VERSIONING_POLICY.md", "docs\08_SECURITY_GUIDE.md", "docs\09_WEBSITE_CONTENT.md",
    "docs\10_PROJECT_INFRASTRUCTURE_REPORT.md",
    "website\index.html", "website\.nojekyll",
    ".github\ISSUE_TEMPLATE\bug_report.yml",
    ".github\ISSUE_TEMPLATE\feature_request.yml",
    ".github\ISSUE_TEMPLATE\general_feedback.yml",
    ".github\workflows\pages.yml", ".github\workflows\validate.yml",
    "templates\RELEASE_NOTES_TEMPLATE.md", "scripts\verify-apk.ps1"
)
foreach ($r in $required) {
    if (Test-Path -LiteralPath (Join-Path $root $r)) { Write-Host ("  OK   {0}" -f $r) }
    else { Write-Host ("  FALTA {0}" -f $r) -ForegroundColor Red; $failed = $true }
}

Write-Host ""
Write-Host "=== 2. SECRETOS Y BINARIOS ===" -ForegroundColor Cyan
& (Join-Path $root "scripts\scan-secrets.ps1") -Root $root
if ($LASTEXITCODE -ne 0) { $failed = $true }

Write-Host ""
Write-Host "=== 3. SITIO WEB ===" -ForegroundColor Cyan
& (Join-Path $root "scripts\validate-site.ps1")
if ($LASTEXITCODE -ne 0) { $failed = $true }

Write-Host ""
if ($failed) {
    Write-Host "RESULTADO: hay puntos pendientes (ver arriba)." -ForegroundColor Red
    exit 1
}
Write-Host "RESULTADO: infraestructura lista para revisión y publicación." -ForegroundColor Green

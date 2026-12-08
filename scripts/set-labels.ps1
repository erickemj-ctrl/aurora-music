<#
.SYNOPSIS
  Crea/actualiza las etiquetas (labels) del repositorio con GitHub CLI.

.DESCRIPTION
  Requiere GitHub CLI (https://cli.github.com) autenticado con:
      gh auth login
  Se ejecuta ANTES de hacer público el repositorio, o en un repositorio existente.
  No borra etiquetas existentes: solo crea o actualiza las de esta lista.

.EXAMPLE
  gh auth login
  .\set-labels.ps1 -Repo "erickemj-ctrl/aurora-music"
#>
param(
    [Parameter(Mandatory = $true)]
    [string]$Repo
)

$ErrorActionPreference = "Stop"

if (-not (Get-Command gh -ErrorAction SilentlyContinue)) {
    Write-Error "No se encontró GitHub CLI (gh). Instálalo desde https://cli.github.com y ejecuta 'gh auth login'."
    exit 1
}

$labels = @(
    @{ name = "bug";            color = "d73a4a"; desc = "Error confirmado" },
    @{ name = "enhancement";    color = "a2eeef"; desc = "Sugerencia de mejora" },
    @{ name = "feedback";       color = "0e8a16"; desc = "Opinión general de testers" },
    @{ name = "ui-ux";          color = "5319e7"; desc = "Diseño, interfaz y usabilidad" },
    @{ name = "performance";    color = "f9d0c4"; desc = "Rendimiento, batería o memoria" },
    @{ name = "compatibility";  color = "bfd4f2"; desc = "Compatibilidad con dispositivos/Android" },
    @{ name = "beta";           color = "1d76db"; desc = "Relacionado con el programa beta" },
    @{ name = "critical";       color = "b60205"; desc = "Bloquea el uso: prioridad máxima" },
    @{ name = "needs-triage";   color = "fbca04"; desc = "Pendiente de revisión" },
    @{ name = "confirmed";      color = "0e8a16"; desc = "Bug reproducido por el equipo" },
    @{ name = "in-progress";    color = "1d76db"; desc = "Trabajo en curso" },
    @{ name = "fixed-in-next-beta"; color = "5319e7"; desc = "Resuelto, disponible en la próxima beta" },
    @{ name = "duplicate";      color = "cfd3d7"; desc = "Duplicado de otro Issue" },
    @{ name = "invalid";        color = "e4e669"; desc = "No reproducible o fuera de alcance" }
)

foreach ($l in $labels) {
    Write-Host ("Etiqueta: {0}" -f $l.name)
    gh label create $l.name `
        --repo $Repo `
        --color $l.color `
        --description $l.desc `
        --force 2>&1 | Out-Null
}

Write-Host ""
Write-Host "Etiquetas creadas/actualizadas en $Repo." -ForegroundColor Green
Write-Host "Comprobación:"
gh label list --repo $Repo

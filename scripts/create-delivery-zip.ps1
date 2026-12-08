<#
.SYNOPSIS
  Genera el paquete de entrega AURORA_MUSIC_GITHUB_INFRASTRUCTURE.zip y su SHA-256.

.DESCRIPTION
  Comprime la carpeta de infraestructura (excluyendo .git, temporal y el propio ZIP)
  y escribe junto al ZIP un archivo con el hash SHA-256.

.EXAMPLE
  .\create-delivery-zip.ps1
#>
param(
    [string]$Source = (Split-Path -Parent $PSScriptRoot),
    [string]$Destination = ""
)

$ErrorActionPreference = "Stop"

$name = "AURORA_MUSIC_GITHUB_INFRASTRUCTURE"
if ($Destination -eq "") {
    $Destination = Join-Path (Split-Path -Parent $Source) "$name.zip"
}

$staging = Join-Path $env:TEMP ("aurora_staging_" + [guid]::NewGuid().ToString("N"))
New-Item -ItemType Directory -Path $staging | Out-Null

try {
    Copy-Item -Path (Join-Path $Source "*") -Destination $staging -Recurse -Force `
        -Exclude @("*.zip")
    Get-ChildItem -LiteralPath $staging -Directory -Force -Filter ".git" |
        Remove-Item -Recurse -Force -ErrorAction SilentlyContinue

    if (Test-Path -LiteralPath $Destination) { Remove-Item -LiteralPath $Destination -Force }
    Compress-Archive -Path (Join-Path $staging "*") -DestinationPath $Destination -CompressionLevel Optimal

    $hash = (Get-FileHash -LiteralPath $Destination -Algorithm SHA256).Hash.ToLower()
    $sumFile = [IO.Path]::ChangeExtension($Destination, ".sha256.txt")
    Set-Content -LiteralPath $sumFile -Value ("{0}  {1}" -f $hash, (Split-Path -Leaf $Destination)) -Encoding ascii

    Write-Host "ZIP    : $Destination"
    Write-Host "SHA-256: $hash"
    Write-Host "Hash escrito en: $sumFile"
}
finally {
    Remove-Item -LiteralPath $staging -Recurse -Force -ErrorAction SilentlyContinue
}

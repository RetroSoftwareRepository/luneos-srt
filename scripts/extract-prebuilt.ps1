# Extracts the Open Surface RT 6.4 kernel/modules archive into ./prebuilt
# Usage:
#   powershell -ExecutionPolicy Bypass -File scripts/extract-prebuilt.ps1 -ZipPath "C:\Users\alex_\Downloads\surface-rt-6.4-kernel-inc-modules.zip"

param(
    [Parameter(Mandatory = $true)]
    [string]$ZipPath,

    [string]$Destination = (Join-Path $PSScriptRoot "..\prebuilt")
)

$ErrorActionPreference = "Stop"

if (!(Test-Path $ZipPath)) {
    throw "Zip not found: $ZipPath"
}

New-Item -ItemType Directory -Force -Path $Destination | Out-Null
Expand-Archive -Path $ZipPath -DestinationPath $Destination -Force

Write-Host "Extracted to: $Destination"
Get-ChildItem $Destination | Select-Object Name, Length | Format-Table -AutoSize

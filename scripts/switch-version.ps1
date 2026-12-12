param(
    [Parameter(Mandatory = $true)]
    [ValidateSet("1.16.5", "1.19.2", "1.20.1", "1.21.1")]
    [string]$Version
)

$root = Split-Path -Parent $PSScriptRoot
$src = Join-Path $root "versions\$Version.properties"
$dst = Join-Path $root "gradle.properties"

if (-not (Test-Path $src)) {
    Write-Error "Missing preset file: $src"
    exit 1
}

Copy-Item -Force $src $dst
Write-Host "Switched gradle.properties to Minecraft $Version. See PORTING_VERSIONS.md for the small McVersionBridge/Mixin adjustments for $Version."

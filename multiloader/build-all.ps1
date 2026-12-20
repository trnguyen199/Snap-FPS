$ErrorActionPreference = 'Stop'
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$rootOutDir = Join-Path (Split-Path -Parent $scriptDir) "2.1.0"
$relDir = Join-Path $scriptDir "releases"
New-Item -ItemType Directory -Force $rootOutDir | Out-Null
New-Item -ItemType Directory -Force $relDir | Out-Null

$targets = Get-Content (Join-Path $scriptDir "targets.json") -Raw | ConvertFrom-Json
$total = 0
$passed = 0
$failed = @()

Push-Location $scriptDir
try {
    foreach ($t in $targets) {
        foreach ($loader in $t.loaders) {
            $total++
            $label = $t.label
            $expectedJar = "snapfps-$loader-$label-2.1.0.jar"
            $outPath = Join-Path $rootOutDir $expectedJar
            if ((Test-Path $outPath) -and ((Get-Item $outPath).Length -gt 10000)) {
                $passed++
                Write-Host "[$total] SKIP (already built): $expectedJar" -ForegroundColor DarkGray
                continue
            }
            Write-Host "[$total] Building $expectedJar (era=$($t.era), java=$($t.java))..."

            $argsList = @(
                ":${loader}:build",
                "--no-daemon",
                "-Pmod_version=2.1.0",
                "-Pmc_target=$($t.id)",
                "-Pactive_loader=$loader",
                "-Pminecraft_version=$($t.mc)",
                "-Pera=$($t.era)",
                "-Pjava_version=$($t.java)",
                "-Prelease_label=$label"
            )
            if ($t.fabricRange) { $argsList += "-Pfabric_mc_range=$($t.fabricRange)" }
            if ($t.fapi)        { $argsList += "-Pfabric_api_version=$($t.fapi)" }
            if ($t.forge)       { $argsList += "-Pforge_version=$($t.forge)" }
            if ($t.mcRange)     { $argsList += "-Pforge_mc_range=$($t.mcRange)"; $argsList += "-Pneo_mc_range=$($t.mcRange)" }
            if ($t.forgeRange)  { $argsList += "-Pforge_version_range=$($t.forgeRange)" }
            if ($t.forgeLoaderRange) { $argsList += "-Pforge_loader_range=$($t.forgeLoaderRange)" }
            if ($t.neo)         { $argsList += "-Pneoforge_version=$($t.neo)" }
            if ($t.neoRange)    { $argsList += "-Pneo_version_range=$($t.neoRange)" }
            if ($t.neoLoaderRange) { $argsList += "-Pneo_loader_range=$($t.neoLoaderRange)" }
            if ($t.java -eq 25) {
                $jdk25 = Join-Path $env:USERPROFILE ".gradle\jdks\eclipse_adoptium-25-amd64-windows.2"
                if (Test-Path $jdk25) {
                    $argsList += "-Dorg.gradle.java.home=$jdk25"
                }
            }

            & .\gradlew.bat @argsList | Out-Null
            if ($LASTEXITCODE -ne 0) {
                Write-Host "  FAILED: $expectedJar" -ForegroundColor Red
                $failed += $expectedJar
                continue
            }

            $libsDir = Join-Path $scriptDir "$loader\build\libs"
            $built = Get-ChildItem $libsDir -Filter "*.jar" |
                Where-Object { $_.Name -notlike "*-sources.jar" -and $_.Name -notlike "*-dev.jar" -and $_.Name -like "*2.1.0*" } |
                Sort-Object LastWriteTime -Descending |
                Select-Object -First 1

            if ($null -eq $built) {
                Write-Host "  FAILED (no jar found): $expectedJar" -ForegroundColor Red
                $failed += $expectedJar
                continue
            }

            Copy-Item $built.FullName (Join-Path $rootOutDir $expectedJar) -Force
            Copy-Item $built.FullName (Join-Path $relDir $expectedJar) -Force
            $passed++
            Write-Host "  OK: $expectedJar ($($built.Length) bytes)" -ForegroundColor Green
        }
    }
} finally {
    Pop-Location
}

Write-Host ""
Write-Host "=== BUILD SUMMARY: $passed / $total jars exported to $rootOutDir ==="
if ($failed.Count -gt 0) {
    Write-Host "FAILED TARGETS: $($failed -join ', ')" -ForegroundColor Red
    exit 1
}

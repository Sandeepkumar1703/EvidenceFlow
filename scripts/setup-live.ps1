[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$BackendJar,

    [Parameter(Mandatory = $true)]
    [string]$MavenHome,

    [Parameter(Mandatory = $true)]
    [string]$MavenRepository,

    [string]$JavaExe,

    [string]$GitExe
)

$ErrorActionPreference = "Stop"

$root = Split-Path $PSScriptRoot -Parent

$runtime = Join-Path $root "private\runtime-74f1382"

$expected = "b27540bff8aa8be40510a3e4eb64ef18c2b1b750666e98a293ed459549f9e3c3"

if ($env:OS -ne "Windows_NT") {
    throw "This setup supports Windows only."
}

if (!$JavaExe) {
    $JavaExe = (Get-Command java.exe -CommandType Application).Source
}

if (!$GitExe) {
    $GitExe = (Get-Command git.exe -CommandType Application).Source
}

$JavaExe = (Resolve-Path -LiteralPath $JavaExe).Path
$GitExe = (Resolve-Path -LiteralPath $GitExe).Path
$BackendJar = (Resolve-Path -LiteralPath $BackendJar).Path
$MavenHome = (Resolve-Path -LiteralPath $MavenHome).Path
$MavenRepository = (Resolve-Path -LiteralPath $MavenRepository).Path

Write-Host "===== VERIFY PREREQUISITES ====="

foreach ($file in @(
    $JavaExe,
    $GitExe,
    $BackendJar,
    "$MavenHome\bin\mvn.cmd",
    "$MavenHome\bin\m2.conf",
    "$MavenHome\lib\maven-core-3.10.3.jar"
)) {
    if (!(Test-Path -LiteralPath $file -PathType Leaf)) {
        throw "Missing prerequisite: $file"
    }
}

if (!(Test-Path $MavenRepository -PathType Container)) {
    throw "Maven repository missing."
}

$actual = (Get-FileHash -LiteralPath $BackendJar -Algorithm SHA256).Hash.ToLowerInvariant()

if ($actual -ne $expected) {
    throw "Backend SHA-256 mismatch."
}

Write-Host "Backend integrity: PASS"

$previousPreference = $ErrorActionPreference

try {
    $ErrorActionPreference = "Continue"
    $javaVersion = (& $JavaExe -version 2>&1 | Out-String)
    $javaExit = $LASTEXITCODE
}
finally {
    $ErrorActionPreference = $previousPreference
}

if ($javaExit -ne 0 -or $javaVersion -notmatch 'version "21[."]') {
    throw "Java 21 is required."
}

& $GitExe --version

if ($LASTEXITCODE -ne 0) {
    throw "Git validation failed."
}

$nodeVersion = node --version

if ($LASTEXITCODE -ne 0 -or $nodeVersion -notmatch '^v24\.') {
    throw "Node.js 24 is required for the supported setup."
}

Write-Host "Node: $nodeVersion"

if (Test-Path $runtime) {
    throw "Runtime directory already exists. Use a fresh checkout."
}

Write-Host "===== PREPARE PRIVATE RUNTIME ====="

$private = Join-Path $root "private"

New-Item -ItemType Directory -Path $private -Force | Out-Null

$staging = Join-Path $private (
    "runtime-setup-" + [guid]::NewGuid().ToString("N")
)

New-Item -ItemType Directory -Path $staging | Out-Null

Copy-Item -LiteralPath $BackendJar -Destination "$staging\ef.jar"

$cache = Join-Path $staging "cache\repository"

New-Item -ItemType Directory -Path $cache -Force | Out-Null

robocopy $MavenRepository $cache /E /R:1 /W:1 /XJ /XF "*.lastUpdated" "*.lock" /NFL /NDL /NJH /NJS /NP

if ($LASTEXITCODE -ge 8) {
    throw "Maven cache copy failed. Staging preserved: $staging"
}

foreach ($relative in @(
    "com\fasterxml\jackson\jackson-bom\2.21.10\jackson-bom-2.21.10.pom",
    "org\apache\maven\plugins\maven-clean-plugin\3.4.1\maven-clean-plugin-3.4.1.jar",
    "org\junit\jupiter\junit-jupiter\5.13.4\junit-jupiter-5.13.4.jar"
)) {
    if (!(Test-Path (Join-Path $cache $relative))) {
        throw "Required cache artifact missing: $relative"
    }
}

$settings = [ordered]@{
    schemaVersion = 1
    java = $JavaExe
    git = $GitExe
    mavenHome = $MavenHome
}

$utf8 = [System.Text.UTF8Encoding]::new($false)

[System.IO.File]::WriteAllText(
    "$staging\toolchain.json",
    ($settings | ConvertTo-Json),
    $utf8
)

if ((Get-FileHash "$staging\ef.jar").Hash.ToLowerInvariant() -ne $expected) {
    throw "Copied executable integrity failed."
}

Move-Item -LiteralPath $staging -Destination $runtime

Push-Location $root

try {
    node --input-type=module -e "import {jar,pin,hash} from './live/config.mjs'; if(hash(jar)!==pin) process.exit(1); console.log('Runtime integrity: PASS')"

    if ($LASTEXITCODE -ne 0) {
        throw "Runtime configuration validation failed."
    }
}
finally {
    Pop-Location
}

Write-Host "===== SETUP COMPLETE ====="
Write-Host "Runtime: $runtime"
Write-Host "Restore npm dependencies before starting."
Write-Host "Start: .\live.cmd"
Write-Host "Stop:  .\live-stop.cmd"
Write-Host "No service was started by this script."
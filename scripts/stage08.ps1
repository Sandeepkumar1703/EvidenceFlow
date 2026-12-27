[CmdletBinding()]
param(
  [ValidateSet('verify','package','links','pack','all')][string]$Task = 'all',
  [string]$PackDirectory = 'target/evidence-pack-draft'
)
$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest
$root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$tools = Join-Path $root '.evidenceflow/tools'
$jdk = Join-Path $tools 'jdk-21.0.13.1+2'
$maven = Join-Path $tools 'apache-maven-3.10.3'
$cache = Join-Path $tools 'cache'
if (!(Test-Path (Join-Path $jdk 'bin/javac.exe')) -or !(Test-Path (Join-Path $maven 'bin/mvn.cmd'))) { throw 'Approved local Java 21/Maven 3.10.3 toolchain is unavailable; run scripts/use-toolchain.cmd setup and retry.' }
$env:JAVA_HOME=$jdk; $env:EF_MAVEN_HOME=$maven; $env:MAVEN_USER_HOME=$cache
$env:MAVEN_OPTS="-Xmx512m -Dmaven.repo.local=$cache/repository"
$env:Path="$jdk/bin;$maven/bin;$PSScriptRoot;$env:Path"
Push-Location $root
try {
  function Invoke-Checked([string]$File,[string[]]$CliArgs) {
    & $File @CliArgs
    if ($LASTEXITCODE -ne 0) { throw "Command failed ($LASTEXITCODE): $File $($CliArgs -join ' ')" }
  }
  function Test-Links {
    $bad = @()
    Get-ChildItem -Recurse -File -Filter '*.md' | Where-Object { $_.FullName -notlike '*\target\*' } | ForEach-Object {
      $doc = $_
      foreach ($m in [regex]::Matches((Get-Content -LiteralPath $doc.FullName -Raw),'\[[^\]]+\]\(([^)]+)\)')) {
        $u=$m.Groups[1].Value
        if ($u -match '^(https?://|mailto:|#)') { continue }
        $rel=($u -split '#')[0]
        if ($rel -and !(Test-Path -LiteralPath (Join-Path $doc.DirectoryName $rel))) { $bad += "$($doc.FullName): $u" }
      }
    }
    if ($bad.Count) { $bad | Write-Error; throw 'Broken local documentation links' }
  }
  function Test-ReleaseBlockers {
    $report = Join-Path $root 'docs/07-ship/README.md'
    foreach ($term in @('N4','N6/T19','N7','unresolved','pending')) {
      if (!(Select-String -LiteralPath $report -Pattern $term -Quiet)) { throw "Release blocker disclosure missing: $term" }
    }
    # This is a disclosure check only. It never grants release readiness.
  }
  if ($Task -in @('verify','all')) {
    Invoke-Checked '.\mvnw.cmd' @('-o','-B','verify')
    Test-Links
    Test-ReleaseBlockers
  }
  if ($Task -in @('package','all')) {
    Invoke-Checked '.\mvnw.cmd' @('-o','-B','package')
    $src=Join-Path $root 'target/ef.jar'
    if (!(Test-Path $src)) { throw 'Expected target/ef.jar was not built' }
    $dir=Join-Path $root 'target/release-candidate'
    New-Item -ItemType Directory -Force -Path $dir | Out-Null
    $dst=Join-Path $dir 'ef-0.1.0.jar'
    Copy-Item -LiteralPath $src -Destination $dst -Force
    $h=(Get-FileHash -LiteralPath $dst -Algorithm SHA256).Hash
    Set-Content -LiteralPath "$dst.sha256" -Value "$h  ef-0.1.0.jar" -Encoding ascii
    if ((Get-FileHash -LiteralPath $src -Algorithm SHA256).Hash -ne $h) { throw 'Packaged artifact hash mismatch' }
    Write-Output "PACKAGE_SHA256=$h"
  }
  if ($Task -eq 'links') { Test-Links }
  if ($Task -eq 'pack') {
    $out=[IO.Path]::GetFullPath((Join-Path $root $PackDirectory))
    $targetRoot=[IO.Path]::GetFullPath((Join-Path $root 'target'))
    if (!$out.StartsWith($targetRoot + [IO.Path]::DirectorySeparatorChar,[StringComparison]::OrdinalIgnoreCase)) { throw 'Pack output must be under the ignored target directory' }
    if (Test-Path -LiteralPath $out) { throw "Pack output already exists; inspect or move it before retrying: $out" }
    New-Item -ItemType Directory -Path $out | Out-Null
    $allow=@('README.md','AGENTS.md','pom.xml','mvnw','mvnw.cmd','.mvn','scripts','src','docs/01-understand','docs/02-plan','docs/03-build','docs/04-test','docs/05-review','docs/06-document','docs/07-ship','docs/08-automate','codex-evidence')
    foreach ($item in $allow) { if (Test-Path $item) { Copy-Item -LiteralPath $item -Destination $out -Recurse -Force } }
    Get-ChildItem $out -Recurse -File | Where-Object { $_.Extension -in @('.jsonl','.ndjson','.log','.db','.sqlite','.jar','.zip','.7z') -or $_.FullName -match '\\(private|raw|transcripts|artifacts)\\' } | Remove-Item -Force
    $bad=Get-ChildItem $out -Recurse -File | Select-String -Pattern '(?i)(password\s*=\s*["''][^"'']{8,}["'']|api[_-]?key\s*[:=]\s*["''][^"'']{8,}["'']|C:\\Users\\|BEGIN (RSA|OPENSSH) PRIVATE KEY)' -ErrorAction SilentlyContinue
    if ($bad) { throw 'Sensitive-content screening failed; draft retained for inspection' }
    $bytes=(Get-ChildItem $out -Recurse -File | Measure-Object Length -Sum).Sum
    if ($bytes -gt 10MB) { throw "Evidence draft exceeds 10 MB: $bytes bytes" }
    $manifest=Get-ChildItem $out -Recurse -File | Get-FileHash -Algorithm SHA256 | ForEach-Object { "$($_.Hash)  $($_.Path.Substring($out.Length+1))" }
    Set-Content -LiteralPath (Join-Path $out 'SHA256SUMS.txt') -Value $manifest -Encoding ascii
    $zip=Join-Path $root 'target/evidence-pack-draft.zip'
    if (Test-Path $zip) { throw "Evidence Pack archive already exists: $zip" }
    Compress-Archive -Path (Join-Path $out '*') -DestinationPath $zip
    $zipBytes=(Get-Item $zip).Length
    if ($zipBytes -gt 10MB) { throw "Evidence Pack archive exceeds 10 MB: $zipBytes bytes" }
    $zipHash=(Get-FileHash $zip -Algorithm SHA256).Hash
    Write-Output "DRAFT_UNCOMPRESSED_BYTES=$bytes"
    Write-Output "DRAFT_ZIP_BYTES=$zipBytes"
    Write-Output "DRAFT_ZIP_SHA256=$zipHash"
  }
} finally { Pop-Location }

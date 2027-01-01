[CmdletBinding()]
param(
  [ValidateSet('verify','package','links','pack','all')][string]$Task = 'all',
  [string]$PackDirectory = 'target/final-draft'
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
$env:MAVEN_OPTS='-Xmx512m "-Dmaven.repo.local='+$cache+'/repository"'
$env:Path="$jdk/bin;$maven/bin;$PSScriptRoot;$env:Path"
Push-Location $root
try {
  function Invoke-Checked([string]$File,[string[]]$CliArgs) {
    & $File @CliArgs
    if ($LASTEXITCODE -ne 0) { throw "Command failed ($LASTEXITCODE): $File $($CliArgs -join ' ')" }
  }
  function Test-Links {
    $bad = @()
    git ls-files -- '*.md' | ForEach-Object { Get-Item -LiteralPath $_ } | ForEach-Object {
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
  if (!(Test-Path -LiteralPath target)) { New-Item -ItemType Directory target | Out-Null }
  if ((Get-Item -Force target).Attributes -band [IO.FileAttributes]::ReparsePoint) { throw 'Unsafe output root' }
  if ($Task -in @('verify','package','all')) {
    $goal=if ($Task -eq 'package') {'package'} else {'verify'}
    Invoke-Checked "$maven/bin/mvn.cmd" @('-o','-B',$goal)
    & "$PSScriptRoot/check-notices.ps1" -Jar target/verigate.jar -Repository "$cache/repository"
    Test-ReleaseBlockers
    Write-Output 'Release withheld. N6/T19 unresolved, N7 pending.'
  }
  if ($Task -in @('links','verify','all')) { Test-Links }
  if ($Task -in @('package','all')) {
    $hash=(Get-FileHash target/verigate.jar).Hash
    $dir="target/candidate-$hash"
    if (!(Test-Path -LiteralPath $dir)) {
      $null=New-Item -ItemType Directory -Path $dir
      [IO.File]::Copy("$root/target/verigate.jar","$root/$dir/verigate-0.1.0.jar")
      Set-Content -LiteralPath "$dir/verigate-0.1.0.jar.sha256" -Value "$hash  verigate-0.1.0.jar" -Encoding ascii
    }
    if ((Get-Item -Force $dir).Attributes -band [IO.FileAttributes]::ReparsePoint) {throw 'Redirected candidate'}
    if ((Get-FileHash "$dir/verigate-0.1.0.jar").Hash -ne $hash -or
        (Get-Content -Raw "$dir/verigate-0.1.0.jar.sha256").Trim() -cne "$hash  verigate-0.1.0.jar") { throw 'Candidate mismatch' }
    "PACKAGE_SHA256=$hash"
  }
  if ($Task -eq 'pack') {
    if ($PackDirectory -cnotmatch '^target/[a-zA-Z0-9_-]+$') {throw 'Invalid draft destination'}
    Invoke-Checked "$jdk/bin/java.exe" @('-Xmx256m','scripts/Draft.java',$PackDirectory)
  }
} finally { Pop-Location }

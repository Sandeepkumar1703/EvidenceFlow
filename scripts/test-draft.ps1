$ErrorActionPreference='Stop'
$root=(Resolve-Path "$PSScriptRoot/..").Path
$jdk="$root/.evidenceflow/tools/jdk-21.0.13.1+2/bin"
$env:Path="$jdk;$env:Path"
Push-Location $root
try {
if((Get-Item -Force target).Attributes -band [IO.FileAttributes]::ReparsePoint){throw 'Redirected target'}
java -Xmx256m scripts/Draft.java test
if($LASTEXITCODE){throw 'Archive tests failed'}
$test="$root/target/pack-fixture-$([guid]::NewGuid().ToString("N"))"
$null=New-Item -ItemType Directory $test
Set-Location $test
git init -q
$null=New-Item -ItemType Directory scripts,target,private
$null=New-Item -ItemType Directory target/existing
Set-Content private/key.txt 'PRIVATE_SENTINEL'
git config user.name Fixture
git config user.email fixture@example.invalid
$allowed=foreach($i in 1..8){
 $dir="codex-evidence/0$i-stage"
 $null=New-Item -ItemType Directory -Force $dir
 $path="$dir/2026-12-27-01.md"
 Set-Content $path "safe $i" -Encoding ascii
 git add -- $path
 "$(git rev-parse ":$path")  $path"
}
$draft="$root/scripts/Draft.java"
$null=New-Item -ItemType Directory bin
javac -d bin $draft
if($LASTEXITCODE){throw 'compiler'}
function Confirm-Draft([string]$name,[string[]]$list,[int]$expected){
 $list|Set-Content scripts/pack.allow -Encoding ascii
 git add scripts/pack.allow
 git commit --allow-empty -qm $name
 if($LASTEXITCODE){throw 'commit'}
 $ErrorActionPreference="Continue"
 $result=java -cp bin Draft "target/$name" 2> "$name.err"
 $code=$LASTEXITCODE
 $ErrorActionPreference="Stop"
 "$name=$code"
 if($expected -eq 1 -and !(Select-String -Path "$name.err" -SimpleMatch "java.io.IOException" -Quiet)){throw "Unexpected failure $name"}
 if($code -ne $expected -or ($expected -ne 0 -and (Test-Path "target/$name/EvidenceFlow-DRAFT.zip"))){throw $name}
}
Confirm-Draft good $allowed 0
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip=[IO.Compression.ZipFile]::OpenRead("$test/target/good/EvidenceFlow-DRAFT.zip")
if($zip.Entries.Count -ne 10 -or ($zip.Entries.FullName -match 'key|private')){throw 'private'}
$zip.Dispose()
Confirm-Draft existing $allowed 1
Confirm-Draft missing $allowed[0..6] 1
Confirm-Draft duplicate ($allowed+$allowed[0]) 1
Confirm-Draft changed ($allowed+("0"*40+"  README.md")) 1
Set-Content README.md 'password=synthetic'
git add README.md
$id=git rev-parse ':README.md'
Confirm-Draft sensitive ($allowed+"$id  README.md") 1
git update-index --add --cacheinfo "120000,$id,README.md"
Confirm-Draft link ($allowed+"$id  README.md") 1
Confirm-Draft private ($allowed+"$id  docs/key.md") 1
Confirm-Draft traversal ($allowed+"$id  ../README.md") 1
} finally {Pop-Location}

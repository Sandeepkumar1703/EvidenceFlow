# Run from the canonical repository root in Windows PowerShell 5.1+.
[CmdletBinding()]
param(
    [ValidateSet('DryRun','LocalOnly','Publish','Demo','Production','RollbackDemo','RollbackProduction')]
    [string]$Mode='DryRun',
    [ValidatePattern('^[0-9]+\.[0-9]+\.[0-9]+$')][string]$Version='0.1.2',
    [ValidatePattern('^sha256:[0-9a-f]{64}$')][string]$ApproveImageId,
    [ValidatePattern('^sha256:[0-9a-f]{64}$')][string]$ApproveDigest,
    [switch]$PrivacyApproved,
    [switch]$FreshRegistryLogin,
    [switch]$FreePlanConfirmed
)
$ErrorActionPreference='Stop'
$registry='ghcr.io/sandeepkumar1703/verigate'
$base='https://api.render.com/v1/services'
$trivy='aquasec/trivy@sha256:6c905f47039ccead7e05e9c452b9a880e02d5a410d7eb6b70fa71fd9f7f54a36'
function Assert-Native([string]$Label) {
    if($LASTEXITCODE -ne 0){throw "$Label failed ($LASTEXITCODE)"}
}
function Get-Candidate {
    $branch=git branch --show-current
    Assert-Native 'Branch'
    $head=git rev-parse --verify HEAD
    Assert-Native 'Revision'
    $changes=git status --porcelain --untracked-files=normal
    Assert-Native 'Status'
    if($branch -cne 'develop' -or $changes -or $head -cnotmatch '^[a-f0-9]{40}$'){throw 'Require clean develop checkout'}
    return $head
}
function Get-ImageId([string]$Reference){
    $id=docker image inspect $Reference --format '{{.Id}}'
    Assert-Native 'Image identity'
    if($id -cnotmatch '^sha256:[0-9a-f]{64}$'){throw 'Invalid image identity'}
    return $id
}
function Confirm-RemoteImage([string]$Reference,[string]$Digest){
    $raw=docker buildx imagetools inspect $Reference --format '{{json .Manifest}}'
    Assert-Native 'Remote inspection'
    if(($raw|ConvertFrom-Json).digest -cne $Digest){throw 'Registry digest mismatch'}
}
function Get-RemoteManifestDigest([string]$Reference){
    $raw=docker buildx imagetools inspect $Reference --format '{{json .Manifest}}'
    Assert-Native 'Remote manifest inspection'
    $digest=($raw|ConvertFrom-Json).digest
    if($digest -cnotmatch '^sha256:[0-9a-f]{64}$'){throw 'Invalid registry manifest digest'}
    return $digest
}
function Write-Receipt {
    $receipt | ConvertTo-Json -Depth 6 | Set-Content -LiteralPath $record -Encoding UTF8
    $receipt | Select-Object version,revision,digest,stage,demo,production
}
function Invoke-Render([string]$Path,[string]$Body){
    if(!$env:RENDER_API_KEY){throw 'Render credentials unavailable'}
    $params=@{Uri="$base/$Path";Headers=@{Authorization="Bearer $env:RENDER_API_KEY"};MaximumRedirection=0;TimeoutSec=30}
    if($Body){$params.Method='Post';$params.Body=$Body;$params.ContentType='application/json'}
    try{Invoke-RestMethod @params}catch{throw 'Render operation failed. Check service permissions and deployment history before retrying.'}
}
function Get-VerifiedService([string]$Environment){
    $id=if($Environment -eq 'demo'){'srv-dcr7sl6gekts7393tosg'}else{$env:VERIGATE_PRODUCTION_ID}
    if($id -cnotmatch '^srv-[a-z0-9]+$'){throw 'Existing service ID required'}
    $service=Invoke-Render $id
    $details=$service.serviceDetails
    if($service.id -cne $id -or $service.type -ne 'web_service' -or $service.autoDeploy -ne 'no' -or
        $details.url -cne $urls[$Environment] -or $details.plan -ne 'free' -or
        $details.region -ne 'singapore' -or $details.healthCheckPath -ne '/ready' -or
        $details.runtime -ne 'image' -or !$FreePlanConfirmed){throw 'Service identity, image runtime, free plan or manual deployment unconfirmed'}
    $setting=Invoke-Render "$id/env-vars/APP_ENV"
    if($setting.value -cne $Environment){throw 'APP_ENV mismatch'}
    return $id
}
function Get-LiveDigest([string]$ServiceId){
    $deploys=Invoke-Render "$ServiceId/deploys?limit=1"
    $live=@($deploys)[0].deploy
    if($live.status -ne 'live' -or $live.image.ref -notmatch '^sha256:[0-9a-f]{64}$' -or
        $live.image.imagePath -notmatch '^ghcr\.io/sandeepkumar1703/verigate(?:@|:|$)'){throw 'Cannot establish live image provenance'}
    return $live.image.ref
}
function Test-Live([string]$Environment,[string]$Digest,[string]$ServiceId,[string]$Profile){
    if((Get-LiveDigest $ServiceId) -cne $Digest){throw 'Live deployment identity mismatch'}
    node --use-system-ca scripts/verify-service.mjs $Environment $urls[$Environment] $Profile
    Assert-Native 'Live checks'
    if((Get-LiveDigest $ServiceId) -cne $Digest){throw 'Live source changed during testing'}
}
if((Resolve-Path .).Path -ne (Split-Path $PSScriptRoot -Parent)){throw 'Run from repository root'}
$sha=Get-Candidate
$tag="$Version-$($sha.Substring(0,12))"
$local="verigate:$tag"
$remote="$registry"+":$tag"
$dir=Join-Path $PWD "target/verigate-$tag"
$record=Join-Path $dir 'release.json'
$archive=Join-Path $dir 'image.tar'
$urls=@{demo='https://evidenceflow-9onp.onrender.com';production='https://verigate-production.onrender.com'}
if($Mode -eq 'DryRun'){
    [pscustomobject]@{Revision=$sha;Tag=$remote;Platform='linux/amd64';Plan='Local checks, private upload, demo, production. Each remote stage requires separate approval.'}
    return
}
if($Mode -eq 'LocalOnly'){
    if(Test-Path $dir){throw 'Retain the existing run and select a unique version'}
    $existing=docker image ls -q $local
    Assert-Native 'Image tag lookup'
    if($existing){throw 'Local tag already in use'}
    New-Item -ItemType Directory -Path $dir | Out-Null
    cmd.exe /d /c 'call scripts\use-toolchain.cmd && mvn -o -B -ntp verify'
    Assert-Native 'Maven'
    & "$PSScriptRoot/check-suite.ps1"
    foreach($f in Get-ChildItem demo -File | Where-Object {$_.Extension -in '.js','.mjs'}){
        node --check $f.FullName
        Assert-Native 'JavaScript'
    }
    npm.cmd run check
    Assert-Native 'TypeScript'
    & node_modules/.bin/tsc.cmd -p live --noEmit
    Assert-Native 'Worker types'
    npm.cmd run build
    Assert-Native 'Frontend build'
    npm.cmd test
    Assert-Native 'Frontend browser'
    if((Get-Candidate) -cne $sha){throw 'Source drift'}
    docker buildx build --platform linux/amd64 --provenance=mode=min --load --label "org.opencontainers.image.revision=$sha" --tag $local .
    Assert-Native 'Docker build'
    $imageId=Get-ImageId $local
    & "$PSScriptRoot/test-image.ps1" -Image $imageId
    docker image save --output $archive $imageId
    Assert-Native 'Export'
    node scripts/image-audit.mjs $archive $imageId $sha
    Assert-Native 'OCI inspection'
    docker run --rm --mount "type=bind,source=$archive,target=/image.tar,readonly" $trivy image --timeout 25m --input /image.tar --exit-code 1 --severity HIGH,CRITICAL --scanners vuln,secret --format json --output /dev/null
    Assert-Native 'Image vulnerability and secret scan'
    $sources=Join-Path $dir 'sources.tar'
    git archive -o $sources HEAD -- src demo frontend live pom.xml package.json package-lock.json Dockerfile .dockerignore .github scripts
    Assert-Native 'Isolated source export'
    docker run --rm --mount "type=bind,source=$sources,target=/source.tar,readonly" --entrypoint sh $trivy -ec 'mkdir /src && tar xf /source.tar -C /src && trivy fs --timeout 25m --exit-code 1 --severity HIGH,CRITICAL --include-dev-deps --scanners vuln,secret --format json --output /dev/null /src'
    Assert-Native 'Source vulnerability and secret scan'
    if((Get-Candidate) -cne $sha -or (Get-ImageId $local) -cne $imageId){throw 'Candidate changed'}
    $receipt=[pscustomobject]@{version=$Version;revision=$sha;imageId=$imageId;manifestDigest=$null;stage='LocalVerified';tag=$remote;demo=$null;production=$null;rollbackDemo=$null;rollbackProduction=$null;urls=$urls}
    Write-Receipt
    return
}
if(!$PrivacyApproved -or !(Test-Path $record)){throw 'Require privacy clearance and a local receipt'}
$receipt=Get-Content $record -Raw|ConvertFrom-Json
if($receipt.revision -cne $sha -or $receipt.tag -cne $remote -or $receipt.imageId -cnotmatch '^sha256:[0-9a-f]{64}$'){throw 'Receipt mismatch'}
$imageId=$receipt.imageId
$rollback=$Mode.StartsWith('Rollback')
if($Mode -eq 'Publish'){
    if(!$ApproveImageId -or $ApproveImageId -cne $imageId){throw 'Local image ID approval mismatch'}
}elseif($rollback){
    if(!$ApproveDigest){throw 'Exact registry manifest digest approval required'}
}elseif(!$ApproveDigest){throw 'Exact registry manifest digest approval required'}
if($Mode -eq 'Publish'){
    if(!$FreshRegistryLogin -or !$env:VERIGATE_PACKAGE_TOKEN -or $receipt.stage -ne 'LocalVerified'){throw 'Fresh package access and local approval required'}
    $headers=@{Authorization="Bearer $env:VERIGATE_PACKAGE_TOKEN";Accept='application/vnd.github+json'}
    try{$package=Invoke-RestMethod 'https://api.github.com/user/packages/container/verigate' -Headers $headers -MaximumRedirection 0}
    catch{throw 'Cannot verify private package ownership'}
    if($package.visibility -ne 'private' -or $package.owner.login -ne 'Sandeepkumar1703' -or $package.name -ne 'verigate'){throw 'Wrong package or visibility'}
    $versionsUrl='https://api.github.com/user/packages/container/verigate/versions?per_page=100'
    for($page=1;$page -le 100;$page++){
        try{$versions=Invoke-RestMethod "$versionsUrl&page=$page" -Headers $headers -MaximumRedirection 0}
        catch{throw 'Cannot check tag inventory'}
        if($versions.metadata.container.tags -contains $tag){throw 'Tag already exists'}
        if(@($versions).Count -lt 100){break}
        if($page -eq 100){throw 'Incomplete tag inventory'}
    }
    $existing=docker image ls -q $remote
    Assert-Native 'Registry tag preflight'
    if($existing){throw 'Local registry tag already exists'}
    docker tag $imageId $remote
    Assert-Native 'Assign unique tag'
    if((Get-ImageId $remote) -cne $imageId){throw 'Tag drift'}
    docker push $remote
    Assert-Native 'Registry push'
    $manifestDigest=Get-RemoteManifestDigest $remote
    Confirm-RemoteImage $remote $manifestDigest
    $receipt.manifestDigest=$manifestDigest
    $receipt.stage='Published'
    Write-Receipt
    return
}
$environment=if($Mode.EndsWith('Demo')){'demo'}else{'production'}
$previous='rollback'+$environment
$profile='candidate'
if($rollback){
    if($ApproveDigest -cne $receipt.$previous){throw 'Rollback manifest digest differs from recorded pre-deploy digest'}
    $manifestDigest=$ApproveDigest
    $profile='baseline'
}elseif($environment -eq 'production'){
    $manifestDigest=$ApproveDigest
    if($receipt.demo -cne $manifestDigest -or $receipt.stage -ne 'DemoVerified'){throw 'Matching demo manifest required'}
    Test-Live demo $manifestDigest (Get-VerifiedService demo) candidate
}else{
    $manifestDigest=$ApproveDigest
    if($receipt.stage -ne 'Published' -or $receipt.manifestDigest -cne $manifestDigest){throw 'Verified registry publication manifest required'}
}
$pinned="$registry@$manifestDigest"
Confirm-RemoteImage $pinned $manifestDigest
$id=Get-VerifiedService $environment
$current=Get-LiveDigest $id
if(!$rollback -and $current -ne $manifestDigest){
    if($receipt.$previous -and $receipt.$previous -ne $current){throw 'Unexpected previous manifest digest'}
    $receipt.$previous=$current
    Write-Receipt
}
if($current -ne $manifestDigest){
    $deploy=Invoke-Render "$id/deploys" (@{imageUrl=$pinned}|ConvertTo-Json -Compress)
    if($deploy.id -notmatch '^dep-[a-z0-9]+$'){throw 'Unconfirmed deploy request'}
    for($i=0;$i -lt 90;$i++){
        Start-Sleep -Seconds 10
        $state=Invoke-Render "$id/deploys/$($deploy.id)"
        if($state.status -eq 'live'){break}
        if($state.status -match 'fail|cancel|deactivated'){throw 'Deployment failed. Inspect previous live state before rollback.'}
    }
    if($state.status -ne 'live'){throw 'Deployment not confirmed'}
}
Test-Live $environment $manifestDigest $id $profile
$receipt.$environment=$manifestDigest
$receipt.stage=$Mode+'Verified'
Write-Receipt

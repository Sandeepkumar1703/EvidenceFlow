# Execute on an existing, content-addressed Linux image only.
param([Parameter(Mandatory)][ValidatePattern('^sha256:[0-9a-f]{64}$')][string]$Image)
$ErrorActionPreference='Stop'
function Assert-Exit([string]$Stage) {
    if ($LASTEXITCODE -ne 0) { throw "$Stage failed ($LASTEXITCODE)" }
}
$limits=@('--memory=512000000','--memory-swap=512000000','--cpus=.1','--pids-limit=96',
    '--tmpfs','/tmp:rw,noexec,nosuid,nodev,size=12m','--cap-drop','ALL','--security-opt','no-new-privileges')
foreach($mode in 'demo','production') {
    # The verifier validates both Origin and Host against its actual listening port.
    $port=if($mode -eq 'demo'){18636}else{18637}
    $id=docker run --rm -d @limits -e "APP_ENV=$mode" -e "PORT=$port" -p "127.0.0.1:${port}:$port" $Image
    Assert-Exit 'Container launch'
    if ($id -notmatch '^[a-f0-9]{64}$') {throw 'Unknown container'}
    try {
        $binding=docker port $id "$port/tcp"
        Assert-Exit 'Port lookup'
        if ($binding -notmatch '^127\.0\.0\.1:(\d+)$') {throw 'Non-loopback binding'}
        $port=$Matches[1]
        $ready=$false
        for ($i=0;$i -lt 45;$i++) {
            try {
                $ready=(Invoke-RestMethod "http://$binding/ready" -TimeoutSec 3).status -eq 'ready'
                if($ready){break}
            }catch{Start-Sleep -Seconds 1}
        }
        if(!$ready){throw 'Readiness failure'}
        node scripts/verify-service.mjs $mode "http://$binding"
        Assert-Exit "$mode smoke"
        if($mode -eq 'demo'){
            node demo/check.mjs $port
            Assert-Exit 'Nine scenarios'
            node demo/browser-test.mjs $port
            Assert-Exit 'Demo browser'
        }
        node demo/project-test.mjs $port
        Assert-Exit "$mode project browser"
        $runtime=docker inspect --format '{{.Image}} {{.State.Running}} {{.State.OOMKilled}} {{.HostConfig.Memory}} {{.HostConfig.NanoCpus}} {{.Config.User}}' $id
        Assert-Exit 'Runtime identity'
        if ($runtime -cne "$Image true false 512000000 100000000 10001:0"){throw 'Runtime or resource mismatch'}
        "$mode verified $runtime"
    }finally {
        docker stop $id | Out-Null
        Assert-Exit 'Container cleanup'
    }
}
docker run --rm --network none --cap-drop ALL -v "$($PWD.Path)/demo/limits.mjs:/app/demo/limits.mjs:ro" $Image node demo/limits.mjs fixtures verigate.jar
Assert-Exit 'Timeout and rate-limit recovery'

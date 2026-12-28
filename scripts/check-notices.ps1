param([Parameter(Mandatory)][string]$Jar,[Parameter(Mandatory)][string]$Repository)
$ErrorActionPreference='Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem
function Get-ResourceDigest($archive,[string]$path){
    $entries=@($archive.Entries | Where-Object FullName -CEQ $path)
    if($entries.Count -ne 1){throw "Missing or duplicate $path"}
    $stream=$entries[0].Open()
    try { (Get-FileHash -InputStream $stream).Hash } finally { $stream.Dispose() }
}
$bundle=[IO.Compression.ZipFile]::OpenRead((Resolve-Path $Jar).Path)
try {
    foreach($path in 'LICENSE','NOTICE','third-party/runtime.sha256'){
        if((Get-ResourceDigest $bundle "META-INF/$path") -ne (Get-FileHash $path).Hash){throw "Changed $path"}
    }
    $upstream='META-INF/third-party/json-schema-validator-1.5.9/NOTICE'
    if((Get-ResourceDigest $bundle $upstream) -ne 'E07548EC1594EE4BF91DA37DB97E6D331AA05948EC9A7BA2257A065A08E84038'){throw 'NetworkNT NOTICE mismatch'}
    if($bundle.GetEntry('THIRD-PARTY.txt')){throw 'Unexpected global ITU attribution'}
    $count=0
    $modules=@{}
    foreach($line in Get-Content third-party/runtime.sha256){
        $hash,$path=$line -split '  ',2
        if($path -notmatch '^[\w./-]+\.jar$' -or $path.Contains('..')){throw 'Unsafe artifact path'}
        $file=Get-Item -LiteralPath (Join-Path $Repository $path)
        if((Get-FileHash $file.FullName).Hash -ne $hash){throw 'Unverified runtime dependency'}
        $artifact=$file.Directory.Parent.Name
        if($modules.ContainsKey($artifact)){throw 'Duplicate artifact'}
        $version=$file.Directory.Name
        $group=$path.Split('/')[0..($path.Split('/').Count-4)] -join '.'
        $properties="META-INF/maven/$group/$artifact/pom.properties"
        $null=Get-ResourceDigest $bundle $properties
        $reader=[IO.StreamReader]::new($bundle.GetEntry($properties).Open())
        try {
            if(($reader.ReadToEnd() -split "\r?\n") -cnotcontains "version=$version"){throw 'Unexpected module version'}
        } finally { $reader.Dispose() }
        $modules[$artifact]=$true
        $dep=[IO.Compression.ZipFile]::OpenRead($file.FullName)
        try {
            foreach($entry in $dep.Entries){
                if($artifact -eq 'itu' -and $entry.FullName -ceq 'THIRD-PARTY.txt'){
                    $copy=Get-ResourceDigest $bundle "META-INF/third-party/$($file.BaseName)/THIRD-PARTY.txt"
                    if($copy -ne (Get-ResourceDigest $dep $entry.FullName)){throw 'Changed ITU attribution'}
                    $count++
                }
                if($entry.FullName -match '^META-INF/[^/]*(LICENSE|NOTICE|COPYING)[^/]*$'){
                    $actual=Get-ResourceDigest $bundle "META-INF/third-party/$($file.BaseName)/$($entry.Name)"
                    if($actual -ne (Get-ResourceDigest $dep $entry.FullName)){throw "Changed attribution for $artifact"}
                    $count++
                }
            }
        } finally { $dep.Dispose() }
    }
    if($modules.Count -ne 9 -or $count -ne 14 -or @($bundle.Entries | Where-Object FullName -Match '^META-INF/third-party/[^/]+/[^/]+$').Count -ne ($count+1)){throw 'Unexpected runtime inventory'}
    "Verified 9 pinned artifacts, $count original JAR texts, NetworkNT release NOTICE and project notices"
} finally { $bundle.Dispose() }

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
    $count=0
    $modules=@{}
    foreach($line in Get-Content third-party/runtime.sha256){
        $hash,$path=$line -split '  ',2
        if($path -notmatch '^[\w./-]+\.jar$' -or $path.Contains('..')){throw 'Unsafe artifact path'}
        $file=Get-Item -LiteralPath (Join-Path $Repository $path)
        if((Get-FileHash $file.FullName).Hash -ne $hash){throw 'Unverified runtime dependency'}
        $artifact=$file.Directory.Parent.Name
        if($modules.ContainsKey($artifact)){throw 'Duplicate artifact'}
        $modules[$artifact]=$true
        $dep=[IO.Compression.ZipFile]::OpenRead($file.FullName)
        try {
            foreach($entry in $dep.Entries){
                if($entry.FullName -match '^META-INF/[^/]*(LICENSE|NOTICE|COPYING)[^/]*$'){
                    $actual=Get-ResourceDigest $bundle "META-INF/third-party/$($file.BaseName)/$($entry.Name)"
                    if($actual -ne (Get-ResourceDigest $dep $entry.FullName)){throw "Changed attribution for $artifact"}
                    $count++
                }
            }
        } finally { $dep.Dispose() }
    }
    if($modules.Count -ne 9 -or $count -ne 13 -or @($bundle.Entries | Where-Object FullName -Match '^META-INF/third-party/[^/]+/[^/]+$').Count -ne $count){throw 'Unexpected runtime inventory'}
    "Verified 9 pinned artifacts, $count original attribution files and project notices"
} finally { $bundle.Dispose() }

# Local/CI regression check only. This does not replace a native gate.
$ErrorActionPreference = 'Stop'
$expected = (Get-Content -Raw ef-suite.json | ConvertFrom-Json).suite
if ($expected.optional.Count -or $expected.optionalPolicy -cne 'none') { throw 'Unexpected policy' }
$observed = foreach ($file in Get-ChildItem target/surefire-reports/TEST-*.xml) {
    $settings = New-Object System.Xml.XmlReaderSettings
    $settings.DtdProcessing = 'Prohibit'
    $settings.XmlResolver = $null
    $settings.MaxCharactersInDocument = 1048576
    $reader = [System.Xml.XmlReader]::Create($file.FullName, $settings)
    try {
        $xml = New-Object System.Xml.XmlDocument
        $xml.XmlResolver = $null
        $xml.Load($reader)
    } finally { $reader.Dispose() }
    $suite = $xml.testsuite
    if ($suite.skipped -cne '0' -or $suite.errors -cne '0' -or $suite.failures -cne '0' -or
        [int]$suite.tests -ne @($suite.testcase).Count) { throw 'Unexpected report counters' }
    foreach ($case in $suite.testcase) {
        if ($case.SelectSingleNode('error|failure|skipped')) { throw 'Non-passing case' }
        "$($case.classname)#$($case.name)"
    }
}
if (!$observed -or $observed.Count -ne $expected.required.Count -or
    (Compare-Object $expected.required $observed -CaseSensitive)) { throw 'Unexpected suite identities' }
"Matched $($observed.Count) declared test identities with no skips, failures or errors."

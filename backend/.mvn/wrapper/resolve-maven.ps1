$ErrorActionPreference = "Stop"

$baseDir = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$propsFile = Join-Path $PSScriptRoot "maven-wrapper.properties"
if (-not (Test-Path -LiteralPath $propsFile)) {
    throw "Cannot find $propsFile"
}

$distributionUrl = $null
foreach ($line in Get-Content -LiteralPath $propsFile) {
    if ($line -match "^\s*distributionUrl\s*=\s*(.+)$") {
        $distributionUrl = ($Matches[1].Trim() -replace "\\:", ":")
    }
}
if (-not $distributionUrl) {
    throw "distributionUrl not configured in $propsFile"
}

$m2Home = if ($env:MAVEN_USER_HOME) { $env:MAVEN_USER_HOME } else { Join-Path $HOME ".m2" }
$zipName = [System.IO.Path]::GetFileName($distributionUrl)
$distBaseName = $zipName -replace "-bin\.zip$", ""
$wrapperDir = Join-Path $m2Home "wrapper\dists\$distBaseName"
$mvnCmd = Join-Path $wrapperDir "$distBaseName\bin\mvn.cmd"

if (-not (Test-Path -LiteralPath $mvnCmd)) {
    New-Item -ItemType Directory -Force -Path $wrapperDir | Out-Null
    $zipPath = Join-Path $wrapperDir $zipName
    [Console]::Error.WriteLine("Downloading Apache Maven from $distributionUrl ...")
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
    Invoke-WebRequest -Uri $distributionUrl -OutFile $zipPath -UseBasicParsing
    Expand-Archive -LiteralPath $zipPath -DestinationPath $wrapperDir -Force
    Remove-Item -LiteralPath $zipPath -Force
}

[Console]::Out.WriteLine($mvnCmd)

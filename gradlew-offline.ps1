# Builds the plugin with the local Gradle distribution.
#
# The standard wrapper keeps the public Gradle URL. This helper is only for
# environments where that public URL cannot be reached. It resolves the
# workspace root from this script and uses the local distribution only when the
# expected archive exists. The generated wrapper configuration is temporary
# and lives under the workspace cache directory.
$ErrorActionPreference = 'Stop'

$pluginRoot = $PSScriptRoot
$workspaceRoot = Split-Path -Parent $pluginRoot
$gradleVersion = '9.9.1'
$distributionZip = Join-Path $workspaceRoot "reference_resources\gradle-$gradleVersion-bin.zip"

if (-not (Test-Path -LiteralPath $distributionZip -PathType Leaf)) {
    Write-Error "Local Gradle distribution not found: $distributionZip. The public wrapper URL was not changed."
    exit 1
}

$wrapperHome = Join-Path $workspaceRoot 'caches\offline-wrapper'
$wrapperDirectory = Join-Path $wrapperHome 'gradle\wrapper'
New-Item -ItemType Directory -Force -Path $wrapperDirectory | Out-Null

$sourceWrapperJar = Join-Path $pluginRoot 'gradle\wrapper\gradle-wrapper.jar'
if (-not (Test-Path -LiteralPath $sourceWrapperJar -PathType Leaf)) {
    Write-Error "Gradle wrapper JAR not found: $sourceWrapperJar"
    exit 1
}

$wrapperJar = Join-Path $wrapperDirectory 'gradle-wrapper.jar'
Copy-Item -LiteralPath $sourceWrapperJar -Destination $wrapperJar -Force

$distributionUri = ([System.Uri]$distributionZip).AbsoluteUri
$wrapperProperties = @"
distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=$distributionUri
networkTimeout=10000
validateDistributionUrl=false
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
"@
Set-Content -LiteralPath (Join-Path $wrapperDirectory 'gradle-wrapper.properties') `
    -Value $wrapperProperties -Encoding utf8

$env:GRADLE_USER_HOME = Join-Path $workspaceRoot 'caches\gradle-user-home'
New-Item -ItemType Directory -Force -Path $env:GRADLE_USER_HOME | Out-Null

if ($env:JAVA_HOME) {
    $java = Join-Path $env:JAVA_HOME 'bin\java.exe'
} else {
    $javaCommand = Get-Command java.exe -ErrorAction SilentlyContinue
    $java = if ($javaCommand) { $javaCommand.Source } else { $null }
}

if (-not $java -or -not (Test-Path -LiteralPath $java -PathType Leaf)) {
    Write-Error 'Java 25 was not found. Set JAVA_HOME to a JDK 25 installation.'
    exit 1
}

& $java -jar $wrapperJar @args
exit $LASTEXITCODE

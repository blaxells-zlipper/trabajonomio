$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$gradleVersion = "8.13"
$gradleDir = Join-Path $root ".gradle-local\gradle-$gradleVersion"
$gradleBat = Join-Path $gradleDir "bin\gradle.bat"

if (-not (Test-Path $gradleBat)) {
    $zip = Join-Path $root ".gradle-local\gradle-$gradleVersion-bin.zip"
    New-Item -ItemType Directory -Force -Path (Split-Path $zip) | Out-Null
    if ((Test-Path $zip) -and ((Get-Item $zip).Length -lt 100MB)) {
        Remove-Item $zip -Force
    }
    if (-not (Test-Path $zip)) {
        Invoke-WebRequest "https://services.gradle.org/distributions/gradle-$gradleVersion-bin.zip" -OutFile $zip
    }
    Remove-Item $gradleDir -Recurse -Force -ErrorAction SilentlyContinue
    Expand-Archive -LiteralPath $zip -DestinationPath (Join-Path $root ".gradle-local") -Force
}

& $gradleBat -p $root assembleDebug

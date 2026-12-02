$ErrorActionPreference = "Stop"

$repoRoot = Split-Path -Parent $PSScriptRoot
$androidDir = Join-Path $repoRoot "BizPilotAndroid"
$downloadsDir = Join-Path $repoRoot "frontend\public\downloads"

$gradleBat = Get-ChildItem -Path "$env:USERPROFILE\.gradle\wrapper\dists" -Filter "gradle.bat" -Recurse -ErrorAction SilentlyContinue |
    Select-Object -First 1 -ExpandProperty FullName

if (-not $gradleBat) {
    throw "Gradle distribution not found under $env:USERPROFILE\.gradle\wrapper\dists. Open BizPilotAndroid in Android Studio first."
}

if (-not $env:JAVA_HOME) {
    $studioJbr = "C:\Program Files\Android\Android Studio\jbr"
    if (Test-Path $studioJbr) {
        $env:JAVA_HOME = $studioJbr
    }
}

Push-Location $androidDir
try {
    & $gradleBat assembleRelease --no-daemon
    if ($LASTEXITCODE -ne 0) {
        throw "Gradle assembleRelease failed"
    }
} finally {
    Pop-Location
}

$apkSource = Join-Path $androidDir "app\build\outputs\apk\release\app-release.apk"
if (-not (Test-Path $apkSource)) {
    throw "Release APK not found at $apkSource"
}

New-Item -ItemType Directory -Force -Path $downloadsDir | Out-Null
$apkDest = Join-Path $downloadsDir "Inventra-v1.0.0.apk"
Copy-Item -Path $apkSource -Destination $apkDest -Force

$hash = (Get-FileHash -Path $apkDest -Algorithm SHA256).Hash
$sizeMb = [Math]::Round((Get-Item $apkDest).Length / 1MB, 2)

Write-Host "APK ready for download:"
Write-Host "  Release APK: $apkSource"
Write-Host "  Web Public:  $apkDest ($sizeMb MB)"
Write-Host "  SHA-256:     $hash"

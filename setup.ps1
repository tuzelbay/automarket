$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
if (-not $env:JAVA_HOME) {
    $jbr = 'C:\Program Files\Android\Android Studio\jbr'
    if (Test-Path $jbr) { $env:JAVA_HOME = $jbr }
}
if ($env:JAVA_HOME) { $env:Path = "$env:JAVA_HOME\bin;$env:Path" }
if (-not (Get-Command java -ErrorAction SilentlyContinue)) { throw 'Install JDK 17+ or Android Studio JBR, set JAVA_HOME.' }
if (Test-Path '.\gradlew.bat') { Write-Host 'Gradle wrapper already exists.'; exit 0 }
$version = '8.11.1'
$dir = Join-Path $env:LOCALAPPDATA 'AutoMarketGradle'
New-Item -ItemType Directory -Force $dir | Out-Null
$zip = Join-Path $dir "gradle-$version-bin.zip"
$url = "https://services.gradle.org/distributions/gradle-$version-bin.zip"
if (-not (Test-Path $zip)) { Invoke-WebRequest $url -OutFile $zip }
$response = Invoke-WebRequest -Uri "$url.sha256" -UseBasicParsing
$content = $response.Content
if ($content -is [byte[]]) {
    $content = [System.Text.Encoding]::UTF8.GetString($content)
}
$expected = $content.Trim().Split(' ')[0]
if ((Get-FileHash $zip -Algorithm SHA256).Hash.ToLower() -ne $expected.ToLower()) { Remove-Item $zip; throw 'Gradle SHA256 mismatch; rerun setup.' }
$gradle = Join-Path $dir "gradle-$version\bin\gradle.bat"
if (-not (Test-Path $gradle)) { Expand-Archive $zip -DestinationPath $dir -Force }
# Generate wrapper in a temporary empty project, without resolving Android plugins.
$tempProject = Join-Path $dir 'wrapper-bootstrap'
New-Item -ItemType Directory -Force $tempProject | Out-Null
Set-Content (Join-Path $tempProject 'settings.gradle') "rootProject.name='wrapper-bootstrap'"
& $gradle -p $tempProject wrapper --gradle-version $version --distribution-type bin --gradle-distribution-sha256-sum $expected
if ($LASTEXITCODE -ne 0) { throw 'Gradle wrapper generation failed' }
Copy-Item "$tempProject\gradlew*" . -Force
Copy-Item "$tempProject\gradle" . -Recurse -Force
Write-Host 'Ready. Open this folder in Android Studio.'

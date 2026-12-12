# Builds PlayerLedger.apk from ..\index.html.
# Needs the tools in C:\Users\PROLIVE\android-build (Java 21, Gradle, Android SDK with platform 34).
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
$tools = 'C:\Users\PROLIVE\android-build'
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$assets = Join-Path $here 'app\src\main\assets'

$env:JAVA_HOME = "$tools\jdk"
$env:ANDROID_HOME = "$tools\sdk"
$env:Path = "$tools\jdk\bin;$tools\gradle\bin;" + $env:Path

# 1. Copy the app page into the APK, with fonts stored locally so it works offline.
New-Item -ItemType Directory -Force "$assets\fonts" | Out-Null
$fontsCss = "$assets\fonts\fonts.css"
if (-not (Test-Path $fontsCss)) {
  $ua = 'Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0 Safari/537.36'
  $css = (Invoke-WebRequest -UseBasicParsing -UserAgent $ua 'https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&family=Spectral:wght@500;600&display=swap').Content
  $n = 0
  $css = [regex]::Replace($css, 'url\((https://fonts\.gstatic\.com/[^)]+)\)', {
    param($m)
    $script:n++
    $name = "f$($script:n).woff2"
    Invoke-WebRequest -UseBasicParsing $m.Groups[1].Value -OutFile "$assets\fonts\$name"
    "url($name)"
  })
  Set-Content -Path $fontsCss -Value $css -Encoding utf8
}
$html = Get-Content -Raw -Encoding utf8 (Join-Path $here '..\index.html')
$html = $html -replace '<link href="https://fonts\.googleapis\.com/css2[^>]*>', '<link href="fonts/fonts.css" rel="stylesheet">'
$html = $html -replace '<link rel="preconnect"[^>]*>\r?\n?', ''
$html = $html -replace '<link rel="manifest"[^>]*>\r?\n?', ''
# Card scanning needs Claude online, so the button is hidden in the app.
$html = $html -replace '</style>', "#scanb{display:none}`n</style>"
$html = $html.Replace('Pick a saved profession, scan a card, or type the numbers from your card.', 'Pick a saved profession, or type the numbers from your card.')
$html = $html.Replace('Pick a saved profession, scan your card, or type it in.', 'Pick a saved profession or type in your card.')
[System.IO.File]::WriteAllText("$assets\index.html", $html, (New-Object System.Text.UTF8Encoding $false))

# 2. Build.
Set-Content -Path (Join-Path $here 'local.properties') -Value ("sdk.dir=" + ($env:ANDROID_HOME -replace '\\','\\' -replace ':','\:')) -Encoding ascii
Push-Location $here
try { & gradle --no-daemon -q assembleDebug; if ($LASTEXITCODE) { throw "Gradle build failed ($LASTEXITCODE)" } }
finally { Pop-Location }

$apk = Join-Path $here 'app\build\outputs\apk\debug\app-debug.apk'
Copy-Item $apk (Join-Path $here '..\PlayerLedger.apk') -Force
"Built: " + (Resolve-Path (Join-Path $here '..\PlayerLedger.apk')) + " (" + [math]::Round((Get-Item $apk).Length/1MB,1) + " MB)"

param([string]$Version = "1.1.0")

$ErrorActionPreference = "Stop"
$ProgressPreference = "SilentlyContinue"

$root = Split-Path $PSScriptRoot -Parent
$cache = Join-Path $PSScriptRoot "cache"
$build = Join-Path $PSScriptRoot "build"
$classes = Join-Path $build "classes"
$staging = Join-Path $build "staging"
$image = Join-Path $build "image"

function Invoke-Tool {
    param([string]$Tool, [string[]]$Arguments)
    & $Tool @Arguments
    if ($LASTEXITCODE -ne 0) { throw "$Tool failed with exit code $LASTEXITCODE" }
}

if ($env:JAVA_HOME) {
    $jdkBin = Join-Path $env:JAVA_HOME "bin"
} else {
    $found = Get-Command jpackage -ErrorAction SilentlyContinue
    if (-not $found) { throw "JDK 21 or newer was not found. Set JAVA_HOME to your JDK folder." }
    $jdkBin = Split-Path $found.Source -Parent
}

$libraries = @(
    "org/openjfx/javafx-base/21.0.2/javafx-base-21.0.2-win.jar",
    "org/openjfx/javafx-graphics/21.0.2/javafx-graphics-21.0.2-win.jar",
    "org/openjfx/javafx-controls/21.0.2/javafx-controls-21.0.2-win.jar",
    "org/openjfx/javafx-fxml/21.0.2/javafx-fxml-21.0.2-win.jar",
    "org/apache/pdfbox/pdfbox/3.0.8/pdfbox-3.0.8.jar",
    "org/apache/pdfbox/pdfbox-io/3.0.8/pdfbox-io-3.0.8.jar",
    "org/apache/pdfbox/fontbox/3.0.8/fontbox-3.0.8.jar",
    "commons-logging/commons-logging/1.3.5/commons-logging-1.3.5.jar"
)

if (Test-Path $build) { Remove-Item $build -Recurse -Force }
New-Item -ItemType Directory -Force $cache, $classes, $staging | Out-Null

foreach ($library in $libraries) {
    $target = Join-Path $cache (Split-Path $library -Leaf)
    if (-not (Test-Path $target)) {
        Write-Host "Downloading $(Split-Path $library -Leaf)"
        Invoke-Tool "curl.exe" @("-fsSL", "--retry", "3", "-o", "$target.part", "https://repo1.maven.org/maven2/$library")
        Move-Item "$target.part" $target -Force
    }
    Copy-Item $target $staging
}

Write-Host "Compiling"
$sources = @(Get-ChildItem (Join-Path $root "src\main\java") -Recurse -Filter *.java | ForEach-Object { $_.FullName })
Invoke-Tool (Join-Path $jdkBin "javac.exe") (@("--release", "21", "-encoding", "UTF-8", "-cp", "$staging\*", "-d", $classes) + $sources)
Copy-Item (Join-Path $root "src\main\resources\*") $classes -Recurse -Force
Invoke-Tool (Join-Path $jdkBin "jar.exe") @("--create", "--file", (Join-Path $staging "ExamScheduler.jar"), "-C", $classes, ".")

Write-Host "Packaging application and Java runtime"
Invoke-Tool (Join-Path $jdkBin "jpackage.exe") @(
    "--type", "app-image",
    "--name", "ExamScheduler",
    "--app-version", $Version,
    "--vendor", "Exam Scheduler",
    "--icon", (Join-Path $PSScriptRoot "assets\app.ico"),
    "--input", $staging,
    "--main-jar", "ExamScheduler.jar",
    "--main-class", "com.examscheduler.Main",
    "--dest", $image,
    "--add-modules", "java.base,java.desktop,java.logging,java.scripting,java.xml,jdk.charsets,jdk.unsupported"
)

$compiler = @(
    "$env:LOCALAPPDATA\Programs\Inno Setup 6\ISCC.exe",
    "${env:ProgramFiles(x86)}\Inno Setup 6\ISCC.exe",
    "$env:ProgramFiles\Inno Setup 6\ISCC.exe",
    "$env:LOCALAPPDATA\Programs\Inno Setup 7\ISCC.exe",
    "$env:ProgramFiles\Inno Setup 7\ISCC.exe"
) | Where-Object { Test-Path $_ } | Select-Object -First 1

if (-not $compiler) {
    Write-Host "Portable application is ready in $image\ExamScheduler"
    throw "Inno Setup was not found. Install it with: winget install JRSoftware.InnoSetup"
}

Write-Host "Building setup file"
Invoke-Tool $compiler @("/Qp", "/DAppVersion=$Version", (Join-Path $PSScriptRoot "ExamScheduler.iss"))
Write-Host "Setup file is ready in $(Join-Path $PSScriptRoot 'output')"

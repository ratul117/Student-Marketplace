$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $projectRoot

$jdkCandidates = @(
    $env:JAVA_HOME,
    (Join-Path $env:USERPROFILE '.jdks\ms-17.0.20.1'),
    (Join-Path $env:USERPROFILE '.jdks\ms-21.0.12.1')
) | Where-Object { $_ -and (Test-Path (Join-Path $_ 'bin\jpackage.exe')) }

if (-not $jdkCandidates) {
    throw 'A full JDK 17 or newer is required. Set JAVA_HOME to a JDK that contains bin\jpackage.exe.'
}

$jdkHome = $jdkCandidates[0]
$env:JAVA_HOME = $jdkHome
$env:Path = (Join-Path $jdkHome 'bin') + ';' + $env:Path
$env:MAVEN_USER_HOME = Join-Path $env:USERPROFILE '.m2'
$env:MAVEN_OPTS = (($env:MAVEN_OPTS + ' -Duser.home="' + $env:USERPROFILE + '"').Trim())

$packageInput = Join-Path $projectRoot 'target\package-input'
$classesDirectory = Join-Path $projectRoot 'target\classes'
$mavenRepository = Join-Path $projectRoot '.maven-cache\repository'
$distDirectory = Join-Path $projectRoot 'dist'
$appImage = Join-Path $distDirectory 'StudentMarketplace'
$zipPath = Join-Path $distDirectory 'StudentMarketplace-Windows-x64.zip'
$appJarName = 'StudentMarketplace1-1.0-SNAPSHOT.jar'

if (Test-Path -LiteralPath $packageInput) {
    $resolvedPackageInput = (Resolve-Path -LiteralPath $packageInput).Path
    if (-not $resolvedPackageInput.StartsWith((Join-Path $projectRoot 'target'), [StringComparison]::OrdinalIgnoreCase)) {
        throw "Refusing to clear package input outside target: $resolvedPackageInput"
    }
    Remove-Item -LiteralPath $resolvedPackageInput -Recurse -Force
}
New-Item -ItemType Directory -Force -Path $packageInput | Out-Null

Write-Host "Building with JDK at $jdkHome"
& .\mvnw.cmd "-Dmaven.repo.local=$mavenRepository" org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy-dependencies '-DincludeScope=runtime' '-DoutputDirectory=target/package-input'
if ($LASTEXITCODE -ne 0) { throw 'Maven could not collect the runtime dependencies.' }

if (Test-Path -LiteralPath $classesDirectory) {
    $resolvedClasses = (Resolve-Path -LiteralPath $classesDirectory).Path
    if (-not $resolvedClasses.StartsWith((Join-Path $projectRoot 'target'), [StringComparison]::OrdinalIgnoreCase)) {
        throw "Refusing to clear build output outside target: $resolvedClasses"
    }
    Remove-Item -LiteralPath $resolvedClasses -Recurse -Force
}

# The JDK compiler emits all class files, then this sandbox can deny javac's final
# ZipFS canonical-path cleanup. Accept that one cleanup-only failure after checking
# the compiler reported no Java source errors and emitted every app entry class.
$compileOutput = & .\mvnw.cmd "-Dmaven.repo.local=$mavenRepository" -DskipTests compile 2>&1
$compileExitCode = $LASTEXITCODE
$compileText = $compileOutput -join "`n"
$compileOutput | ForEach-Object { Write-Host $_ }
$entryClasses = @('Launcher.class', 'HelloApplication.class', 'HelloController.class', 'DatabaseHandler.class', 'RegisterController.class', 'ProductCell.class', 'DashboardController.class')
$missingClasses = $entryClasses | Where-Object { -not (Test-Path (Join-Path $classesDirectory "com\marketplace1\$_")) }
if ($compileExitCode -ne 0) {
    if ($compileText -notmatch 'Fatal Error: Cannot close compiler resources' -or
        $compileText -match '(?m)^\[ERROR\] .+\.java:\[\d+,\d+\]' -or $missingClasses) {
        throw 'Java compilation failed. See the Maven diagnostics above.'
    }
    Write-Warning 'Java sources compiled; the sandbox reported an access-denied error only while javac was closing a dependency archive.'
}
if ($missingClasses) { throw "Compiler output is missing: $($missingClasses -join ', ')" }

& (Join-Path $jdkHome 'bin\jar.exe') --create --file (Join-Path $packageInput $appJarName) --main-class com.marketplace1.Launcher -C $classesDirectory .
if ($LASTEXITCODE -ne 0) { throw 'Could not create the application JAR.' }

New-Item -ItemType Directory -Force -Path $distDirectory | Out-Null
if (Test-Path $appImage) { Remove-Item -LiteralPath $appImage -Recurse -Force }
if (Test-Path $zipPath) { Remove-Item -LiteralPath $zipPath -Force }

& (Join-Path $jdkHome 'bin\jpackage.exe') `
    --type app-image `
    --name StudentMarketplace `
    --app-version 1.0.0 `
    --description 'Student Marketplace desktop application' `
    --input $packageInput `
    --main-jar $appJarName `
    --main-class com.marketplace1.Launcher `
    --java-options '-Dstudentmarketplace.installed=true' `
    --dest $distDirectory
if ($LASTEXITCODE -ne 0) { throw 'jpackage failed to create the Windows application image.' }

Compress-Archive -LiteralPath $appImage -DestinationPath $zipPath -CompressionLevel Optimal
Write-Host ''
Write-Host "Windows app image: $appImage\StudentMarketplace.exe"
Write-Host "Portable package:   $zipPath"
Write-Host 'The app stores its database and product photos under %LOCALAPPDATA%\StudentMarketplace.'

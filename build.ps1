# ==============================================================================
# Java Card 3.0.4 Build Script for JCOP
# ==============================================================================

# 1. Project Configuration
$pkgName     = "com.koleq.hellocard"
$appletClass = "com.koleq.hellocard.HelloApplet"
$version     = "1.0"

# AIDs (Hex bytes separated by colons)
# Package AID (9 bytes) -> [F0] + [koleq in hex] + [zeros]
$pkgAID    = "0xF0:0x6B:0x6F:0x6C:0x65:0x71:0x00:0x00:0x00"

# Applet AID (10 bytes) -> Package AID + [:01]
$appletAID = "0xF0:0x6B:0x6F:0x6C:0x65:0x71:0x00:0x00:0x00:0x01"

# 2. Setup Paths
$projectRoot = $PSScriptRoot
$srcDir      = Join-Path $projectRoot "src"
$binDir      = Join-Path $projectRoot "bin"
$outDir      = Join-Path $projectRoot "out"
$jcApiJar    = Join-Path $env:JC_HOME "lib\api_classic-3.0.4.jar"

# 3. Clean previous build folders
if (Test-Path $binDir) { Remove-Item $binDir -Recurse -Force }
if (Test-Path $outDir) { Remove-Item $outDir -Recurse -Force }
New-Item -ItemType Directory -Path $binDir | Out-Null
New-Item -ItemType Directory -Path $outDir | Out-Null

Write-Host "`n[1/2] Compiling Java code..." -ForegroundColor Cyan

# Find all .java files inside src\
$javaFiles = Get-ChildItem -Path $srcDir -Filter "*.java" -Recurse | Select-Object -ExpandProperty FullName

# Run Compiler
javac -target 1.7 -source 1.7 -d $binDir -classpath $jcApiJar $javaFiles

if ($LASTEXITCODE -ne 0) {
	Write-Error "Compilation failed!"
	return
}

Write-Host "[2/2] Converting bytecode to CAP file for JCOP 3.0.4..." -ForegroundColor Cyan

# Run Converter
converter `
	-target 3.0.4 `
	-classdir $binDir `
	-exportpath $jcApiJar `
	-out CAP EXP JCA `
	-d $outDir `
	-applet $appletAID $appletClass `
	$pkgName $pkgAID $version

if ($LASTEXITCODE -eq 0) {
	Write-Host "`nBUILD SUCCESSFUL!" -ForegroundColor Green
	$capPath = Join-Path $outDir ($pkgName -replace '\.', '\')
	$capPath = Join-Path $capPath "javacard\hellocard.cap"
	Write-Host "CAP file created at: $capPath`n" -ForegroundColor Yellow
} else {
	Write-Error "CAP conversion failed!"
}

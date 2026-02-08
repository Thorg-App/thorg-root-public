# clean_hard.ps1 - Aggressive cleanup for Jenkins Windows builds
#
# Cleans:
# - $env:TEMP\asgard_test
# - .tmp and .out directories under THORG_ROOT, THORG_KOTLIN_MP_ROOT, THORG_VSCODE_ROOT
# - Typical Jenkins build artifacts (build, node_modules, .gradle cache)
#
# Validates: At least 60% disk space free after cleaning

param(
    [string]$ThorgRoot = $env:THORG_ROOT,
    [string]$ThorgKotlinMpRoot = $env:THORG_KOTLIN_MP_ROOT,
    [string]$ThorgVscodeRoot = $env:THORG_VSCODE_ROOT,
    [int]$MinFreeSpacePercent = 60
)

$ErrorActionPreference = "Stop"

function Write-Step {
    param([string]$Message)
    Write-Host "`n=== $Message ===" -ForegroundColor Cyan
}

function Remove-DirectoryIfExists {
    param([string]$Path)
    if (Test-Path $Path) {
        Write-Host "  Removing: [$Path]"
        Remove-Item -Path $Path -Recurse -Force -ErrorAction SilentlyContinue
    }
}

function Remove-PatternUnderRoot {
    param(
        [string]$Root,
        [string]$Pattern
    )
    if (-not (Test-Path $Root)) {
        Write-Host "  Root does not exist: [$Root]"
        return
    }

    $items = Get-ChildItem -Path $Root -Filter $Pattern -Recurse -Directory -ErrorAction SilentlyContinue
    foreach ($item in $items) {
        Write-Host "  Removing: [$($item.FullName)]"
        Remove-Item -Path $item.FullName -Recurse -Force -ErrorAction SilentlyContinue
    }
}

function Get-DiskFreeSpacePercent {
    param([string]$Path)
    $drive = (Get-Item $Path).PSDrive.Name
    $driveInfo = Get-PSDrive -Name $drive
    $freePercent = [math]::Round(($driveInfo.Free / ($driveInfo.Used + $driveInfo.Free)) * 100, 2)
    return $freePercent
}

# --- Main ---

Write-Step "Starting clean_hard"

# Validate required paths
if (-not $ThorgRoot) {
    throw "THORG_ROOT is not set"
}

# Set defaults if not provided
if (-not $ThorgKotlinMpRoot) {
    $ThorgKotlinMpRoot = Join-Path $ThorgRoot "source/libraries/kotlin-mp"
}
if (-not $ThorgVscodeRoot) {
    $ThorgVscodeRoot = Join-Path $ThorgRoot "source/app/thorg-vscode"
}

Write-Host "THORG_ROOT=[$ThorgRoot]"
Write-Host "THORG_KOTLIN_MP_ROOT=[$ThorgKotlinMpRoot]"
Write-Host "THORG_VSCODE_ROOT=[$ThorgVscodeRoot]"

# 1. Clean asgard_test temp directory
Write-Step "Cleaning asgard_test temp directory"
$asgardTestPath = Join-Path $env:TEMP "asgard_test"
Remove-DirectoryIfExists -Path $asgardTestPath

# 2. Clean .tmp and .out directories under all roots
Write-Step "Cleaning .tmp and .out directories"
$roots = @($ThorgRoot, $ThorgKotlinMpRoot, $ThorgVscodeRoot)
foreach ($root in $roots) {
    if ($root) {
        Write-Host "Scanning root: [$root]"
        Remove-PatternUnderRoot -Root $root -Pattern ".tmp"
        Remove-PatternUnderRoot -Root $root -Pattern ".out"
    }
}

# 3. Clean typical Jenkins/build artifacts
Write-Step "Cleaning build artifacts"

# Gradle build directories under kotlin-mp
if (Test-Path $ThorgKotlinMpRoot) {
    Remove-PatternUnderRoot -Root $ThorgKotlinMpRoot -Pattern "build"

    # Clean .gradle cache in kotlin-mp root
    $gradleCache = Join-Path $ThorgKotlinMpRoot ".gradle"
    Remove-DirectoryIfExists -Path $gradleCache
}

# Node modules and build output under vscode extension
if (Test-Path $ThorgVscodeRoot) {
    $nodeModules = Join-Path $ThorgVscodeRoot "node_modules"
    Remove-DirectoryIfExists -Path $nodeModules

    $distDir = Join-Path $ThorgVscodeRoot "dist"
    Remove-DirectoryIfExists -Path $distDir

    $outDir = Join-Path $ThorgVscodeRoot "out"
    Remove-DirectoryIfExists -Path $outDir
}

# 4. Validate disk space
Write-Step "Validating disk space"
$freePercent = Get-DiskFreeSpacePercent -Path $ThorgRoot
Write-Host "Free disk space: [$freePercent%]"

if ($freePercent -lt $MinFreeSpacePercent) {
    throw "Insufficient disk space after cleaning. Free=[$freePercent%], Required=[$MinFreeSpacePercent%]"
}

Write-Step "clean_hard completed successfully"
Write-Host "Disk space check passed: [$freePercent%] free (minimum: [$MinFreeSpacePercent%])"

# Explicit exit code for Jenkins wrapper compatibility
exit 0

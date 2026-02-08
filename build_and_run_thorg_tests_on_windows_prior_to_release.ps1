#!/usr/bin/env pwsh

<#
.SYNOPSIS
    Runs all Thorg tests on Windows prior to release.

.DESCRIPTION
    This is a root-level convenience script that delegates to the main implementation at:
    source/tools/windows-build-scripts/build_and_run_thorg_tests_on_windows_prior_to_release.ps1

    The orchestration script runs comprehensive testing for Windows pre-release validation:

    1. Build Box Setup: Ensures all dependencies are installed (Chocolatey, Git, Java 21, Node.js)
       - Idempotent: runs quickly if dependencies already installed

    2. Kotlin-MP: Unit, integration, and load tests
       - Excludes: percentile load tests and endurance tests (too time-consuming)

    3. VSCode Extension: All tests (unit, integration, load)

    IMPORTANT: This script must be run on Windows with Administrator privileges.

.EXAMPLE
    ./build_and_run_thorg_tests_on_windows_prior_to_release.ps1
#>

$ErrorActionPreference = "Stop"

# Quick platform check for helpful error message
$isWindows = ($env:OS -eq "Windows_NT") -or $IsWindows
if (-not $isWindows) {
    Write-Host "ERROR: This script must be run on Windows." -ForegroundColor Red
    exit 1
}

# Derive THORG_ROOT from script location
$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path

# Verify we're in a valid thorg root directory
$markerFile = Join-Path $ScriptDir "thorg_root_marker"
if (-not (Test-Path $markerFile)) {
    Write-Host "ERROR: Not a valid thorg root directory." -ForegroundColor Red
    Write-Host "Expected marker file not found: [$markerFile]" -ForegroundColor Red
    Write-Host "Please run this script from the thorg repository root." -ForegroundColor Yellow
    exit 1
}

# Delegate to the main implementation
$mainScript = Join-Path $ScriptDir "source/tools/windows-build-scripts/build_and_run_thorg_tests_on_windows_prior_to_release.ps1"

if (-not (Test-Path $mainScript)) {
    Write-Host "ERROR: Main script not found: [$mainScript]" -ForegroundColor Red
    exit 1
}

& $mainScript -ThorgRoot $ScriptDir
exit $LASTEXITCODE

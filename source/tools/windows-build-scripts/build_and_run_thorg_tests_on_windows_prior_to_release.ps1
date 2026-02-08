#!/usr/bin/env pwsh

<#
.SYNOPSIS
    Runs all Thorg tests on Windows prior to release.

.DESCRIPTION
    This orchestration script runs comprehensive testing for Windows pre-release validation:

    1. Build Box Setup: Ensures all dependencies are installed (Chocolatey, Git, Java 21, Node.js)
       - Idempotent: runs quickly if dependencies already installed

    2. Kotlin-MP: Unit, integration, and load tests
       - Excludes: percentile load tests and endurance tests (too time-consuming)

    3. VSCode Extension: All tests (unit, integration, load)

    IMPORTANT: This script must be run on Windows with Administrator privileges.

.PARAMETER ThorgRoot
    Optional. The THORG_ROOT directory. If not provided, derives from script location.

.EXAMPLE
    ./build_and_run_thorg_tests_on_windows_prior_to_release.ps1

.EXAMPLE
    ./build_and_run_thorg_tests_on_windows_prior_to_release.ps1 -ThorgRoot "C:\dev\thorg"
#>

param(
    [Parameter(Mandatory = $false)]
    [string]$ThorgRoot = $null
)

$ErrorActionPreference = "Stop"

# Load shared utilities
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$implDir = Join-Path $scriptDir "impl"
. (Join-Path $implDir "_shared_utilities.ps1")

# Validate Windows platform
Assert-WindowsPlatform

# Set THORG_ROOT
if (-not $ThorgRoot) {
    $ThorgRoot = Set-ThorgRootEnvVar -ScriptPath $MyInvocation.MyCommand.Path
}
else {
    $env:THORG_ROOT = $ThorgRoot
}

Write-Banner "THORG WINDOWS PRE-RELEASE TEST SUITE"

Write-Host "THORG_ROOT: [$env:THORG_ROOT]" -ForegroundColor Gray
Write-Host ""
Write-Host "This script will run:" -ForegroundColor Yellow
Write-Host "  0. Build box setup (ensure dependencies installed)" -ForegroundColor Yellow
Write-Host "  1. Kotlin-MP: clean build with unit, integ, load tests" -ForegroundColor Yellow
Write-Host "     (excluding percentile and endurance tests)" -ForegroundColor Gray
Write-Host "  2. VSCode Extension: clean build with all tests" -ForegroundColor Yellow
Write-Host ""

# Track overall timing
$overallStartTime = Get-Date

# Track results
$setupResult = "NOT_RUN"
$setupDuration = [TimeSpan]::Zero
$kotlinMpResult = "NOT_RUN"
$kotlinMpDuration = [TimeSpan]::Zero
$vscodeResult = "NOT_RUN"
$vscodeDuration = [TimeSpan]::Zero

# ============================================================
# STEP 0: Build Box Setup
# ============================================================
$buildBoxScript = Join-Path $implDir "run_build_box_setup.ps1"
$stepResult = Invoke-BuildStep -StepName "Build Box Setup" -ScriptPath $buildBoxScript -Arguments @{ ThorgRoot = $ThorgRoot }
$setupResult = $stepResult.Result
$setupDuration = $stepResult.Duration

if ($setupResult -ne "PASSED") {
    # Impl script already showed error details
    exit 1
}

# ============================================================
# STEP 1: Kotlin-MP
# ============================================================
$kotlinMpScript = Join-Path $implDir "run_kotlin_mp_tests.ps1"
$stepResult = Invoke-BuildStep -StepName "Kotlin-MP" -ScriptPath $kotlinMpScript -Arguments @{ ThorgRoot = $ThorgRoot }
$kotlinMpResult = $stepResult.Result
$kotlinMpDuration = $stepResult.Duration

if ($kotlinMpResult -ne "PASSED") {
    # Impl script already showed error details
    exit 1
}

# ============================================================
# STEP 2: VSCode Extension
# ============================================================
$vscodeScript = Join-Path $implDir "run_vscode_extension_tests.ps1"
$stepResult = Invoke-BuildStep -StepName "VSCode Extension" -ScriptPath $vscodeScript -Arguments @{ ThorgRoot = $ThorgRoot }
$vscodeResult = $stepResult.Result
$vscodeDuration = $stepResult.Duration

# ============================================================
# Calculate overall duration
# ============================================================
$overallDuration = (Get-Date) - $overallStartTime

# ============================================================
# STEP 3: Commit Release Build Log (only if all tests passed)
# ============================================================
$allTestsPassed = ($setupResult -eq "PASSED") -and ($kotlinMpResult -eq "PASSED") -and ($vscodeResult -eq "PASSED")

if ($allTestsPassed) {
    $commitLogScript = Join-Path $implDir "commit_release_build_log.ps1"
    & $commitLogScript `
        -ThorgRoot $ThorgRoot `
        -SetupResult $setupResult `
        -SetupDuration $setupDuration `
        -KotlinMpResult $kotlinMpResult `
        -KotlinMpDuration $kotlinMpDuration `
        -VscodeResult $vscodeResult `
        -VscodeDuration $vscodeDuration `
        -OverallDuration $overallDuration

    # Note: We intentionally don't check $LASTEXITCODE here.
    # If the commit stage fails, it's logged but doesn't affect the release
    # since all tests already passed.
}

# ============================================================
# SUMMARY
# ============================================================
$summaryScript = Join-Path $implDir "write_test_summary.ps1"
& $summaryScript `
    -SetupResult $setupResult `
    -SetupDuration $setupDuration `
    -KotlinMpResult $kotlinMpResult `
    -KotlinMpDuration $kotlinMpDuration `
    -VscodeResult $vscodeResult `
    -VscodeDuration $vscodeDuration `
    -OverallDuration $overallDuration

exit $LASTEXITCODE

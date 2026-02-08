#!/usr/bin/env pwsh

<#
.SYNOPSIS
    Writes the test results summary for Windows pre-release testing.

.DESCRIPTION
    Displays a formatted summary of all test results including:
    - Build box setup result
    - Kotlin-MP test results
    - VSCode Extension test results
    - Total duration
    - Final verdict (pass/fail)

.PARAMETER SetupResult
    Result of build box setup ("PASSED" or "FAILED").

.PARAMETER SetupDuration
    Duration of build box setup as TimeSpan.

.PARAMETER KotlinMpResult
    Result of Kotlin-MP tests ("PASSED" or "FAILED").

.PARAMETER KotlinMpDuration
    Duration of Kotlin-MP tests as TimeSpan.

.PARAMETER VscodeResult
    Result of VSCode Extension tests ("PASSED" or "FAILED").

.PARAMETER VscodeDuration
    Duration of VSCode Extension tests as TimeSpan.

.PARAMETER OverallDuration
    Total duration of all tests as TimeSpan.

.OUTPUTS
    Exit code 0 if all passed, 1 if any failed.
#>

param(
    [Parameter(Mandatory = $true)]
    [string]$SetupResult,

    [Parameter(Mandatory = $true)]
    [TimeSpan]$SetupDuration,

    [Parameter(Mandatory = $true)]
    [string]$KotlinMpResult,

    [Parameter(Mandatory = $true)]
    [TimeSpan]$KotlinMpDuration,

    [Parameter(Mandatory = $true)]
    [string]$VscodeResult,

    [Parameter(Mandatory = $true)]
    [TimeSpan]$VscodeDuration,

    [Parameter(Mandatory = $true)]
    [TimeSpan]$OverallDuration
)

# Load shared utilities
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
. (Join-Path $scriptDir "_shared_utilities.ps1")

# ============================================================
# SUMMARY
# ============================================================
Write-Banner "TEST RESULTS SUMMARY"

Write-Host "Component               Result      Duration" -ForegroundColor White
Write-Host "----------------------  ----------  ----------" -ForegroundColor Gray

Write-ResultLine -ComponentName "Build Box Setup" -Result $SetupResult -Duration $SetupDuration
Write-ResultLine -ComponentName "Kotlin-MP" -Result $KotlinMpResult -Duration $KotlinMpDuration
Write-ResultLine -ComponentName "VSCode Extension" -Result $VscodeResult -Duration $VscodeDuration

Write-Host "----------------------  ----------  ----------" -ForegroundColor Gray
Write-Host ("Total                               {0}" -f $OverallDuration.ToString('hh\:mm\:ss')) -ForegroundColor White
Write-Host ""

# Final verdict
$allPassed = ($SetupResult -eq "PASSED") -and ($KotlinMpResult -eq "PASSED") -and ($VscodeResult -eq "PASSED")

if ($allPassed) {
    Write-Banner "ALL WINDOWS PRE-RELEASE TESTING PASSED" -Color Green
    Write-Host "Tests completed:" -ForegroundColor Green
    Write-Host "  - Build box setup: dependencies verified" -ForegroundColor Green
    Write-Host "  - Kotlin-MP: unit, integ, load tests" -ForegroundColor Green
    Write-Host "    (excluding percentile and endurance)" -ForegroundColor Gray
    Write-Host "  - VSCode: all tests (unit, integ, load)" -ForegroundColor Green
    Write-Host ""
    Write-Banner "SAFE TO RELEASE FROM WINDOWS PERSPECTIVE" -Color Green
    exit 0
}
else {
    Write-Banner "WINDOWS PRE-RELEASE TESTING FAILED" -Color Red
    Write-Host "Failed components:" -ForegroundColor Red
    if ($SetupResult -ne "PASSED") {
        Write-Host "  - Build Box Setup" -ForegroundColor Red
    }
    if ($KotlinMpResult -ne "PASSED") {
        Write-Host "  - Kotlin-MP" -ForegroundColor Red
    }
    if ($VscodeResult -ne "PASSED") {
        Write-Host "  - VSCode Extension" -ForegroundColor Red
    }
    Write-Host ""
    Write-Host "Please fix the failures before releasing." -ForegroundColor Red
    exit 1
}

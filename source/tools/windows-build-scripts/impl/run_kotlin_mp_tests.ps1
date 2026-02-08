#!/usr/bin/env pwsh

<#
.SYNOPSIS
    Runs Kotlin-MP tests for Windows pre-release validation.

.DESCRIPTION
    Executes clean build with unit, integration, and load tests for Kotlin-MP.
    Excludes percentile and endurance tests (too time-consuming for pre-release).

.PARAMETER ThorgRoot
    The THORG_ROOT directory. If not provided, derives from script location.

.OUTPUTS
    Exit code 0 on success, 1 on failure.
#>

param(
    [Parameter(Mandatory = $false)]
    [string]$ThorgRoot = $null
)

$ErrorActionPreference = "Stop"

# Load shared utilities and initialize
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
. (Join-Path $scriptDir "_shared_utilities.ps1")

$ThorgRoot = Initialize-ThorgScript -CallerScriptPath $MyInvocation.MyCommand.Path -ThorgRoot $ThorgRoot

Write-SectionHeader "STEP 1: Kotlin-MP"
Write-Host "Running: clean build with unit, integ, load tests" -ForegroundColor Gray
Write-Host "(excluding percentile and endurance tests)" -ForegroundColor Gray

$kotlinMpDir = Join-Path $ThorgRoot "source/libraries/kotlin-mp"
$kotlinMpScript = Join-Path $kotlinMpDir "clean_build_test_for_windows_release.ps1"

$stepResult = Invoke-BuildStep -StepName "Kotlin-MP" -ScriptPath $kotlinMpScript -WorkingDirectory $kotlinMpDir

if ($stepResult.Result -ne "PASSED") {
    Write-Host ""
    Write-Banner "KOTLIN-MP FAILED" -Color Red
    Write-Host "Please fix the Kotlin-MP failures before continuing." -ForegroundColor Red
    exit 1
}

Write-Host "Kotlin-MP tests completed successfully." -ForegroundColor Green
Write-Host "Duration: $($stepResult.Duration.ToString('hh\:mm\:ss'))" -ForegroundColor Gray
exit 0

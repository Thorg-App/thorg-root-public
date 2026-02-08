#!/usr/bin/env pwsh

<#
.SYNOPSIS
    Runs VSCode Extension tests for Windows pre-release validation.

.DESCRIPTION
    Executes clean build with all tests (unit, integration, load) for the VSCode Extension.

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

Write-SectionHeader "STEP 2: VSCode Extension"
Write-Host "Running: clean build with all tests (unit, integ, load)" -ForegroundColor Gray

$vscodeDir = Join-Path $ThorgRoot "source/app/thorg-vscode"
$vscodeScript = Join-Path $vscodeDir "clean_build_test_for_windows_release.ps1"

$stepResult = Invoke-BuildStep -StepName "VSCode Extension" -ScriptPath $vscodeScript -WorkingDirectory $vscodeDir

if ($stepResult.Result -ne "PASSED") {
    Write-Host ""
    Write-Banner "VSCODE EXTENSION FAILED" -Color Red
    Write-Host "Please fix the VSCode Extension failures before continuing." -ForegroundColor Red
    exit 1
}

Write-Host "VSCode Extension tests completed successfully." -ForegroundColor Green
Write-Host "Duration: $($stepResult.Duration.ToString('hh\:mm\:ss'))" -ForegroundColor Gray
exit 0

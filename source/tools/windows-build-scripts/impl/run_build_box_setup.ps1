#!/usr/bin/env pwsh

<#
.SYNOPSIS
    Runs build box setup to ensure all dependencies are installed.

.DESCRIPTION
    Ensures all Windows build dependencies are installed:
    - Chocolatey
    - Git
    - Java 21
    - Node.js

    This step is idempotent - runs quickly if dependencies are already installed.

    IMPORTANT: May require Administrator privileges for initial setup.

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

Write-SectionHeader "STEP 0: Build Box Setup"

$setupScript = Join-Path $ThorgRoot "source/tools/windows_build_box/setup_box/setup_windows_build_box.ps1"

$stepResult = Invoke-BuildStep -StepName "Build Box Setup" -ScriptPath $setupScript

if ($stepResult.Result -ne "PASSED") {
    Write-Host ""
    Write-Banner "BUILD BOX SETUP FAILED" -Color Red
    Write-Host "Please fix the setup issues before running tests." -ForegroundColor Red
    Write-Host "You may need to run this script as Administrator." -ForegroundColor Yellow
    exit 1
}

Write-Host "Build box setup completed successfully." -ForegroundColor Green
Write-Host "Duration: $($stepResult.Duration.ToString('hh\:mm\:ss'))" -ForegroundColor Gray
exit 0

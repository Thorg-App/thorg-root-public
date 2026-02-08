#!/usr/bin/env pwsh

<#
.SYNOPSIS
    Shared utilities for Windows build scripts.

.DESCRIPTION
    Contains common functions used across Windows build and test scripts:
    - Console output formatting
    - THORG_ROOT validation and setup
    - Step execution with timing
    - Result tracking
#>

# ============================================================
# Console Output Formatting
# ============================================================

function Write-SectionHeader {
    param(
        [Parameter(Mandatory = $true)]
        [string]$Title
    )
    Write-Host ""
    Write-Host "------------------------------------------------------------" -ForegroundColor Cyan
    Write-Host $Title -ForegroundColor Cyan
    Write-Host "------------------------------------------------------------" -ForegroundColor Cyan
}

function Write-Banner {
    param(
        [Parameter(Mandatory = $true)]
        [string]$Title,
        [Parameter(Mandatory = $false)]
        [ConsoleColor]$Color = [ConsoleColor]::Cyan
    )
    Write-Host ""
    Write-Host "============================================================" -ForegroundColor $Color
    Write-Host "    $Title" -ForegroundColor $Color
    Write-Host "============================================================" -ForegroundColor $Color
    Write-Host ""
}

function Write-ResultLine {
    param(
        [Parameter(Mandatory = $true)]
        [string]$ComponentName,
        [Parameter(Mandatory = $true)]
        [string]$Result,
        [Parameter(Mandatory = $true)]
        [TimeSpan]$Duration
    )
    $color = if ($Result -eq "PASSED") { "Green" } else { "Red" }
    Write-Host ("{0,-22}  {1,-10}  {2}" -f $ComponentName, $Result, $Duration.ToString('hh\:mm\:ss')) -ForegroundColor $color
}

# ============================================================
# Windows Platform Validation
# ============================================================

function Assert-WindowsPlatform {
    <#
    .SYNOPSIS
        Validates that the script is running on Windows.
    .OUTPUTS
        Exits with code 1 if not on Windows.
    #>
    $isWindows = ($env:OS -eq "Windows_NT") -or $IsWindows
    if (-not $isWindows) {
        Write-Host "ERROR: This script must be run on Windows." -ForegroundColor Red
        Write-Host "Detected OS is not Windows." -ForegroundColor Red
        exit 1
    }
}

# ============================================================
# THORG_ROOT Management
# ============================================================

function Get-ThorgRootFromScriptPath {
    <#
    .SYNOPSIS
        Derives THORG_ROOT from the script location.
    .DESCRIPTION
        Walks up the directory tree from the given script path to find the thorg root.
        The thorg root is identified by the presence of 'thorg_root_marker' file.
    .PARAMETER ScriptPath
        Path to the script file (typically $MyInvocation.MyCommand.Path from caller).
    .OUTPUTS
        Returns the THORG_ROOT path or exits with error if not found.
    #>
    param(
        [Parameter(Mandatory = $true)]
        [string]$ScriptPath
    )

    $dir = Split-Path -Parent $ScriptPath

    # Walk up directory tree looking for thorg_root_marker
    while ($dir -and $dir -ne [System.IO.Path]::GetPathRoot($dir)) {
        $markerFile = Join-Path $dir "thorg_root_marker"
        if (Test-Path $markerFile) {
            return $dir
        }
        $dir = Split-Path -Parent $dir
    }

    Write-Host "ERROR: Could not find thorg root directory." -ForegroundColor Red
    Write-Host "No 'thorg_root_marker' file found in parent directories of [$ScriptPath]" -ForegroundColor Red
    exit 1
}

function Set-ThorgRootEnvVar {
    <#
    .SYNOPSIS
        Sets THORG_ROOT environment variable from script path.
    .PARAMETER ScriptPath
        Path to the script file.
    .OUTPUTS
        Sets $env:THORG_ROOT and returns the value.
    #>
    param(
        [Parameter(Mandatory = $true)]
        [string]$ScriptPath
    )

    $thorgRoot = Get-ThorgRootFromScriptPath -ScriptPath $ScriptPath
    $env:THORG_ROOT = $thorgRoot
    return $thorgRoot
}

function Initialize-ThorgScript {
    <#
    .SYNOPSIS
        Initializes a Thorg script: validates platform and sets THORG_ROOT.
    .DESCRIPTION
        Consolidates common initialization logic for all impl scripts:
        - Validates Windows platform (unless skipped)
        - Sets THORG_ROOT from parameter or derives from script path
    .PARAMETER CallerScriptPath
        Path to the calling script (use $MyInvocation.MyCommand.Path).
    .PARAMETER ThorgRoot
        Optional. If provided, uses this as THORG_ROOT instead of deriving it.
    .PARAMETER SkipWindowsCheck
        Optional. If set, skips Windows platform validation.
    .OUTPUTS
        Returns the THORG_ROOT path.
    #>
    param(
        [Parameter(Mandatory = $true)]
        [string]$CallerScriptPath,

        [Parameter(Mandatory = $false)]
        [string]$ThorgRoot = $null,

        [Parameter(Mandatory = $false)]
        [switch]$SkipWindowsCheck
    )

    if (-not $SkipWindowsCheck) {
        Assert-WindowsPlatform
    }

    if (-not $ThorgRoot) {
        return Set-ThorgRootEnvVar -ScriptPath $CallerScriptPath
    }
    else {
        $env:THORG_ROOT = $ThorgRoot
        return $ThorgRoot
    }
}

# ============================================================
# Step Execution
# ============================================================

function Invoke-BuildStep {
    <#
    .SYNOPSIS
        Executes a build step script with timing and error handling.
    .PARAMETER StepName
        Display name for the step.
    .PARAMETER ScriptPath
        Path to the script to execute.
    .PARAMETER WorkingDirectory
        Optional working directory. If not specified, script's directory is used.
    .PARAMETER Arguments
        Optional hashtable of named arguments to pass to the script.
        Uses hashtable splatting for proper named parameter passing.
    .OUTPUTS
        Returns a hashtable with Result (PASSED/FAILED) and Duration.
    #>
    param(
        [Parameter(Mandatory = $true)]
        [string]$StepName,
        [Parameter(Mandatory = $true)]
        [string]$ScriptPath,
        [Parameter(Mandatory = $false)]
        [string]$WorkingDirectory = $null,
        [Parameter(Mandatory = $false)]
        [hashtable]$Arguments = @{}
    )

    $result = @{
        Result   = "NOT_RUN"
        Duration = [TimeSpan]::Zero
    }

    $startTime = Get-Date

    try {
        if (-not (Test-Path $ScriptPath)) {
            Write-Host "Script not found: [$ScriptPath]" -ForegroundColor Red
            $result.Result = "FAILED"
        }
        else {
            if ($WorkingDirectory) {
                Push-Location $WorkingDirectory
            }

            try {
                # Use hashtable splatting for proper named parameter passing
                & $ScriptPath @Arguments

                if ($LASTEXITCODE -eq 0) {
                    $result.Result = "PASSED"
                }
                else {
                    $result.Result = "FAILED"
                }
            }
            finally {
                if ($WorkingDirectory) {
                    Pop-Location
                }
            }
        }
    }
    catch {
        Write-Host "$StepName error: $_" -ForegroundColor Red
        $result.Result = "FAILED"
    }

    $result.Duration = (Get-Date) - $startTime
    return $result
}

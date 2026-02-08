#!/usr/bin/env pwsh

<#
.SYNOPSIS
    Runs sanity check for thorg-vscode development environment (cross-platform).

.DESCRIPTION
    This script validates that the development environment is properly configured:
    - Server JAR is present
    - Kotlin JS libs are present
    - DevCli JAR is present
    - Basic server client functionality works (shallow check tests)

    Run this after pulling changes or before full test runs to catch issues early.

.EXAMPLE
    ./sanity_check.ps1
#>

$ErrorActionPreference = "Stop"

Write-Host "Running sanity check..." -ForegroundColor Cyan

& node gradle.js sanityCheck @args
if ($LASTEXITCODE -ne 0) {
    throw "Sanity check failed with exit code $LASTEXITCODE"
}

exit 0

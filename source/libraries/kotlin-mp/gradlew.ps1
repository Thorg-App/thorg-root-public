#!/usr/bin/env pwsh

<#
.SYNOPSIS
    Cross-platform gradle wrapper script.

.DESCRIPTION
    Detects the operating system and runs the appropriate gradlew script:
    - Windows: gradlew.bat
    - Unix-like (Linux, macOS): ./gradlew

    All command-line arguments are passed through to gradle.

.EXAMPLE
    ./gradle.ps1 build
    ./gradle.ps1 verify --info
#>

$onWindows = $IsWindows -or ($env:OS -eq 'Windows_NT')
$gradleCommand = if ($onWindows) { '.\gradlew.bat' } else { './gradlew' }

# Change to the script's directory
Push-Location $PSScriptRoot

try {
    if ($args.Count -gt 0) {
        & $gradleCommand @args
    } else {
        & $gradleCommand
    }

    # Propagate gradle's exit code
    exit $LASTEXITCODE
} finally {
    Pop-Location
}
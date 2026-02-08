#!/usr/bin/env pwsh

<#
.SYNOPSIS
    Runs clean build and all tests for Windows pre-release validation.

.DESCRIPTION
    This script performs a full clean build and runs all Kotlin-MP tests including:
    - Unit tests
    - Integration tests
    - Load integration tests

    EXCLUDES:
    - Percentile load tests (too time-consuming for pre-release)
    - Endurance tests (too time-consuming for pre-release)

    Designed to be called from the root orchestration script:
    build_and_run_thorg_tests_on_windows_prior_to_release.ps1

.EXAMPLE
    ./clean_build_test_for_windows_release.ps1
#>

$ErrorActionPreference = "Stop"

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "Kotlin-MP - Windows Pre-Release Build" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Configure test environment variables
Write-Host "Configuring test environment..." -ForegroundColor Yellow
$env:ASGARD_RUN_INTEG_TESTS = "true"
$env:ASGARD_RUN_LOAD_INTEG_TESTS = "true"
$env:ASGARD_RUN_PERCENTILE_LOAD_INTEG_TESTS = "false"
$env:ASGARD_RUN_ENDURANCE_TESTS = "false"

# Set THORG_KOTLIN_MP_ROOT to current directory (kotlin-mp location)
$env:THORG_KOTLIN_MP_ROOT = Get-Location

# Enable git long paths support (Windows has 260 char path limit by default)
Write-Host "  Enabling git long paths support..." -ForegroundColor Gray
git config --global core.longpaths true

# Set Chrome path for JS browser tests (Karma)
# If CHROMIUM_BIN is already set and valid, respect it (allows Jenkins/manual override)
if ($env:CHROMIUM_BIN -and (Test-Path $env:CHROMIUM_BIN)) {
    Write-Host "  Using existing CHROMIUM_BIN=[$($env:CHROMIUM_BIN)]" -ForegroundColor Gray
    $env:CHROME_BIN = $env:CHROMIUM_BIN
} else {
    # Check multiple common Chrome installation paths (in order of preference)
    $chromePaths = @(
        "C:\Program Files\Google\Chrome\Application\chrome.exe",         # Standard 64-bit
        "C:\Program Files (x86)\Google\Chrome\Application\chrome.exe",   # 32-bit on 64-bit Windows
        "$env:LOCALAPPDATA\Google\Chrome\Application\chrome.exe"         # User-level install
    )

    $foundChromePath = $null
    foreach ($candidatePath in $chromePaths) {
        if (Test-Path $candidatePath) {
            $foundChromePath = $candidatePath
            break
        }
    }

    if ($foundChromePath) {
        $env:CHROMIUM_BIN = $foundChromePath
        $env:CHROME_BIN = $foundChromePath
        Write-Host "  CHROMIUM_BIN=[$($env:CHROMIUM_BIN)]" -ForegroundColor Gray
    } else {
        Write-Host ""
        Write-Host "========================================" -ForegroundColor Red
        Write-Host "ERROR: Chrome not found" -ForegroundColor Red
        Write-Host "========================================" -ForegroundColor Red
        Write-Host ""
        Write-Host "Chrome is required for Karma browser tests (jsTest)." -ForegroundColor Red
        Write-Host "Checked the following paths:" -ForegroundColor Red
        foreach ($candidatePath in $chromePaths) {
            Write-Host "  - [$candidatePath]" -ForegroundColor Red
        }
        Write-Host ""
        Write-Host "Please install Google Chrome and try again." -ForegroundColor Red
        Write-Host ""
        exit 1
    }
}

Write-Host "  THORG_KOTLIN_MP_ROOT=[$($env:THORG_KOTLIN_MP_ROOT)]" -ForegroundColor Gray
Write-Host "  ASGARD_RUN_INTEG_TESTS=[$($env:ASGARD_RUN_INTEG_TESTS)]" -ForegroundColor Gray
Write-Host "  ASGARD_RUN_LOAD_INTEG_TESTS=[$($env:ASGARD_RUN_LOAD_INTEG_TESTS)]" -ForegroundColor Gray
Write-Host "  ASGARD_RUN_PERCENTILE_LOAD_INTEG_TESTS=[$($env:ASGARD_RUN_PERCENTILE_LOAD_INTEG_TESTS)] (excluded)" -ForegroundColor Gray
Write-Host "  ASGARD_RUN_ENDURANCE_TESTS=[$($env:ASGARD_RUN_ENDURANCE_TESTS)] (excluded)" -ForegroundColor Gray
Write-Host ""

# Track timing
$startTime = Get-Date

# Split clean and build into separate Gradle invocations to work around Kover + Gradle 8.12 bug
# See: https://github.com/Kotlin/kotlinx-kover/issues/721
Write-Host "[1/2] Running: ./gradlew.ps1 clean --no-daemon" -ForegroundColor Yellow
& ./gradlew.ps1 clean --no-daemon
if ($LASTEXITCODE -ne 0) {
    Write-Host ""
    Write-Host "========================================" -ForegroundColor Red
    Write-Host "KOTLIN-MP CLEAN FAILED" -ForegroundColor Red
    Write-Host "Exit code: $LASTEXITCODE" -ForegroundColor Red
    Write-Host "========================================" -ForegroundColor Red
    exit $LASTEXITCODE
}

Write-Host "[2/2] Running: ./gradlew.ps1 build --parallel --no-daemon" -ForegroundColor Yellow
& ./gradlew.ps1 build --parallel --no-daemon
if ($LASTEXITCODE -ne 0) {
    Write-Host ""
    Write-Host "========================================" -ForegroundColor Red
    Write-Host "KOTLIN-MP BUILD FAILED" -ForegroundColor Red
    Write-Host "Exit code: $LASTEXITCODE" -ForegroundColor Red
    Write-Host "========================================" -ForegroundColor Red
    exit $LASTEXITCODE
}

$endTime = Get-Date
$duration = $endTime - $startTime

Write-Host ""
Write-Host "========================================" -ForegroundColor Green
Write-Host "KOTLIN-MP BUILD SUCCEEDED" -ForegroundColor Green
Write-Host "Duration: $($duration.ToString('hh\:mm\:ss'))" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green

exit 0

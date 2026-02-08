#!/usr/bin/env pwsh

<#
.SYNOPSIS
    Runs clean build and all tests for VSCode extension Windows pre-release validation.

.DESCRIPTION
    This script performs a full clean build and runs all VSCode extension tests including:
    - Unit tests
    - Integration tests
    - Load tests

    Uses the node gradle.js pattern matching build.ps1 for consistency.

    Designed to be called from the root orchestration script:
    build_and_run_thorg_tests_on_windows_prior_to_release.ps1

.EXAMPLE
    ./clean_build_test_for_windows_release.ps1
#>

$ErrorActionPreference = "Stop"

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "VSCode Extension - Windows Pre-Release Build" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Track timing
$startTime = Get-Date

# Step 1: Clean all
Write-Host "[1/6] Running: node gradle.js cleanAll" -ForegroundColor Yellow
& node gradle.js cleanAll
if ($LASTEXITCODE -ne 0) {
    throw "cleanAll failed with exit code $LASTEXITCODE"
}
Write-Host "[1/6] cleanAll completed." -ForegroundColor Green
Write-Host ""

# Step 2: Copy Kotlin artifacts
Write-Host "[2/6] Running: node gradle.js copyKotlinArtifacts" -ForegroundColor Yellow
& node gradle.js copyKotlinArtifacts
if ($LASTEXITCODE -ne 0) {
    throw "copyKotlinArtifacts failed with exit code $LASTEXITCODE"
}
Write-Host "[2/6] copyKotlinArtifacts completed." -ForegroundColor Green
Write-Host ""

# Step 3: npm install
Write-Host "[3/6] Running: npm install" -ForegroundColor Yellow
& npm install
if ($LASTEXITCODE -ne 0) {
    throw "npm install failed with exit code $LASTEXITCODE"
}
Write-Host "[3/6] npm install completed." -ForegroundColor Green
Write-Host ""

# Step 4: npm run compile
Write-Host "[4/6] Running: npm run compile" -ForegroundColor Yellow
& npm run compile
if ($LASTEXITCODE -ne 0) {
    throw "npm run compile failed with exit code $LASTEXITCODE"
}
Write-Host "[4/6] npm run compile completed." -ForegroundColor Green
Write-Host ""

# Step 5: npm run testAll
Write-Host "[5/6] Running: npm run testAll" -ForegroundColor Yellow
& npm run testAll
if ($LASTEXITCODE -ne 0) {
    throw "npm run testAll failed with exit code $LASTEXITCODE"
}
Write-Host "[5/6] npm run testAll completed." -ForegroundColor Green
Write-Host ""

# Step 6: Stop Gradle daemon to ensure no background processes
Write-Host "[6/6] Stopping Gradle daemon..." -ForegroundColor Yellow
& node gradle.js --stop 2>$null
Write-Host "[6/6] Gradle daemon stopped." -ForegroundColor Green

$endTime = Get-Date
$duration = $endTime - $startTime

Write-Host ""
Write-Host "========================================" -ForegroundColor Green
Write-Host "VSCODE EXTENSION BUILD SUCCEEDED" -ForegroundColor Green
Write-Host "Duration: $($duration.ToString('hh\:mm\:ss'))" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green

exit 0

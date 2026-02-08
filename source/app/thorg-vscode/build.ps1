#!/usr/bin/env pwsh

<#
.SYNOPSIS
    Builds and packages the Thorg VSCode extension (cross-platform).

.DESCRIPTION
    This script performs the full build and packaging of the VSCode extension.
    Works on Windows, Linux, and macOS via PowerShell Core (pwsh).

    WHY THIS SCRIPT EXISTS:
    Running `vsce package` through Gradle's Exec task on Windows causes EBUSY errors
    ("resource busy or locked") because Gradle's JVM holds file handles from the
    build process. Running vsce in a separate PowerShell process after Gradle exits
    avoids this issue.

    See:
    - [vsc-build-failure-EBUSY (on Windows)](thorg://notes/jkxz15inq6ucj7rs1ujjsct)
    - [keep-vsce-outside-gradle (worked)](thorg://notes/seadntzeb5i6pupjw4u8ho4)

    @AnchorPoint("anchor_point.XVsX90T65RD3cLlLdbhL8ADQ.E")
.EXAMPLE
    ./build.ps1
#>

$ErrorActionPreference = "Stop"

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "Thorg VSCode Extension - Build" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Step 1: Run Gradle buildAndTest (builds everything but doesn't package)
Write-Host "[1/4] Running Gradle buildAndTest..." -ForegroundColor Yellow
& node gradle.js buildAndTest
if ($LASTEXITCODE -ne 0) {
    throw "Gradle buildAndTest failed with exit code $LASTEXITCODE"
}
Write-Host "[1/4] Gradle buildAndTest completed successfully." -ForegroundColor Green
Write-Host ""

# Step 2: Remove old .vsix files (using Gradle task)
Write-Host "[2/4] Removing old .vsix files..." -ForegroundColor Yellow
& node gradle.js removeVsixFiles
if ($LASTEXITCODE -ne 0) {
    throw "Gradle removeVsixFiles failed with exit code $LASTEXITCODE"
}
Write-Host "[2/4] Old .vsix files removed." -ForegroundColor Green
Write-Host ""

# Step 3: Run vsce package (outside of Gradle to avoid EBUSY errors)
Write-Host "[3/4] Running vsce package..." -ForegroundColor Yellow
& npx vsce package --allow-missing-repository --allow-star-activation
if ($LASTEXITCODE -ne 0) {
    throw "vsce package failed with exit code $LASTEXITCODE"
}
Write-Host "[3/4] vsce package completed successfully." -ForegroundColor Green
Write-Host ""

# Step 4: Verify .vsix was created (using Gradle task - prints success message)
# Using --no-daemon to ensure Gradle daemon doesn't keep Jenkins stage hanging
Write-Host "[4/4] Verifying .vsix was created..." -ForegroundColor Yellow
& node gradle.js verifyVsixBuilt --no-daemon
$verifyExitCode = $LASTEXITCODE
Write-Host "[4/4] Gradle verifyVsixBuilt finished with exit code: $verifyExitCode" -ForegroundColor Cyan
if ($verifyExitCode -ne 0) {
    throw "Verification failed - no .vsix file was created!"
}

# Stop Gradle daemon to ensure no background processes keep Jenkins hanging
Write-Host "[CLEANUP] Stopping Gradle daemon..." -ForegroundColor Yellow
& node gradle.js --stop 2>$null
Write-Host "[CLEANUP] Gradle daemon stopped." -ForegroundColor Green

Write-Host ""
Write-Host "========================================" -ForegroundColor Green
Write-Host "BUILD COMPLETE - Exiting build.ps1" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green

# Flush output streams before exiting
[Console]::Out.Flush()
[Console]::Error.Flush()

exit 0

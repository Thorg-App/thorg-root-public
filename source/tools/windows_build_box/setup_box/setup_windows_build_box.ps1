#!/usr/bin/env pwsh

<#
.SYNOPSIS
    Sets up a Windows box with build dependencies for Thorg development.

.DESCRIPTION
    This orchestrator script installs all dependencies required to build Thorg on Windows:
    - Chocolatey (package manager)
    - Git for Windows
    - OpenJDK 21 (Adoptium Temurin)
    - Node.js LTS

    NOTE: This script does NOT install Jenkins-specific components like OpenSSH.
    For Jenkins setup, use source/tools/jenkins_windows/setup/box/1-Setup-Box.ps1

    All scripts are idempotent - safe to run multiple times. They check if software
    is already installed before attempting installation, making subsequent runs fast.

.EXAMPLE
    ./setup_windows_build_box.ps1

.NOTES
    Prerequisites:
    - Windows 10 or Windows 11
    - Administrator privileges
    - Internet connection
#>

$ErrorActionPreference = "Stop"

Write-Host "=== Windows Build Box Setup ===" -ForegroundColor Cyan
Write-Host ""

# Check for Administrator privileges
$isAdmin = ([Security.Principal.WindowsPrincipal] [Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)

if (-not $isAdmin) {
    Write-Error "This script requires Administrator privileges. Please run from an elevated PowerShell."
    exit 1
}

Write-Host "Administrator privileges verified."
Write-Host ""

# Get script directory for calling impl scripts
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path

# Install dependencies in order
Write-Host "--- Installing Chocolatey ---" -ForegroundColor Yellow
& "$scriptDir\impl\Install-Chocolatey.ps1"
if ($LASTEXITCODE -ne 0) {
    Write-Error "Chocolatey installation failed."
    exit 1
}
Write-Host ""

Write-Host "--- Installing Git ---" -ForegroundColor Yellow
& "$scriptDir\impl\Install-Git.ps1"
if ($LASTEXITCODE -ne 0) {
    Write-Error "Git installation failed."
    exit 1
}
Write-Host ""

Write-Host "--- Installing Java 21 ---" -ForegroundColor Yellow
& "$scriptDir\impl\Install-Java.ps1"
if ($LASTEXITCODE -ne 0) {
    Write-Error "Java installation failed."
    exit 1
}
Write-Host ""

Write-Host "--- Installing Node.js LTS ---" -ForegroundColor Yellow
& "$scriptDir\impl\Install-NodeJS.ps1"
if ($LASTEXITCODE -ne 0) {
    Write-Error "Node.js installation failed."
    exit 1
}
Write-Host ""

Write-Host "=== Build Box Setup Complete ===" -ForegroundColor Green
Write-Host ""
Write-Host "Installed:" -ForegroundColor Green
Write-Host "  - Chocolatey (package manager)" -ForegroundColor Green
Write-Host "  - Git for Windows" -ForegroundColor Green
Write-Host "  - OpenJDK 21 (Adoptium Temurin)" -ForegroundColor Green
Write-Host "  - Node.js LTS" -ForegroundColor Green
Write-Host ""
Write-Host "Note: You may need to open a new PowerShell window for PATH changes to take effect."

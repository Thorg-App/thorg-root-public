# Orchestrator: Sets up a Windows box for Jenkins (build dependencies + OpenSSH)
#
# This script:
# 1. Calls the shared Windows build box setup (Chocolatey, Git, Java 21, Node.js)
# 2. Installs Jenkins-specific OpenSSH Server
#
# Prerequisites: Administrator privileges

$ErrorActionPreference = "Stop"

Write-Host "=== Windows Box Setup for Jenkins ===" -ForegroundColor Cyan
Write-Host ""

# Check for Administrator privileges
$isAdmin = ([Security.Principal.WindowsPrincipal] [Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)

if (-not $isAdmin) {
    Write-Error "This script requires Administrator privileges. Please run from an elevated PowerShell."
    exit 1
}

Write-Host "Administrator privileges verified."
Write-Host ""

# Get script directory and derive THORG_ROOT
# Path: source/tools/jenkins_windows/setup/box/ -> 5 levels up to repo root
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$THORG_ROOT = (Get-Item "$scriptDir/../../../../..").FullName

Write-Host "THORG_ROOT: [$THORG_ROOT]" -ForegroundColor Gray
Write-Host ""

# Step 1: Run shared build box setup (Chocolatey, Git, Java 21, Node.js)
Write-Host "--- Running Shared Build Box Setup ---" -ForegroundColor Yellow
$sharedSetupScript = Join-Path $THORG_ROOT "source/tools/windows_build_box/setup_box/setup_windows_build_box.ps1"

if (-not (Test-Path $sharedSetupScript)) {
    Write-Error "Shared setup script not found: [$sharedSetupScript]"
    exit 1
}

& $sharedSetupScript
if ($LASTEXITCODE -ne 0) {
    Write-Error "Shared build box setup failed."
    exit 1
}
Write-Host ""

# Step 2: Install Jenkins-specific OpenSSH Server
Write-Host "--- Installing OpenSSH Server (Jenkins-specific) ---" -ForegroundColor Yellow
& "$scriptDir\impl\Install-OpenSSH.ps1"
if ($LASTEXITCODE -ne 0) {
    Write-Error "OpenSSH Server installation failed."
    exit 1
}
Write-Host ""

Write-Host "=== Jenkins Box Setup Complete ===" -ForegroundColor Green
Write-Host ""
Write-Host "Note: You may need to open a new PowerShell window for PATH changes to take effect."

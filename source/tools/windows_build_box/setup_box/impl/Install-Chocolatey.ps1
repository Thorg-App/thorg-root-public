# Install Chocolatey package manager
# Idempotent: checks if already installed

$ErrorActionPreference = "Stop"

# Helper to refresh PATH from registry
# Note: Duplicated in each impl script per 80/20 principle (simple 4-line function)
function Refresh-Path {
    $machinePath = [System.Environment]::GetEnvironmentVariable("Path", "Machine")
    $userPath = [System.Environment]::GetEnvironmentVariable("Path", "User")
    $env:Path = "$machinePath;$userPath"
}

Write-Host "Checking for Chocolatey installation..."

# Check if choco is already available
$chocoInstalled = Get-Command choco -ErrorAction SilentlyContinue

if ($chocoInstalled) {
    Write-Host "Chocolatey is already installed: $($chocoInstalled.Source)"
    exit 0
}

Write-Host "Installing Chocolatey package manager..."

# Install Chocolatey using official installation script
# https://chocolatey.org/install
Set-ExecutionPolicy Bypass -Scope Process -Force
[System.Net.ServicePointManager]::SecurityProtocol = [System.Net.ServicePointManager]::SecurityProtocol -bor 3072
iex ((New-Object System.Net.WebClient).DownloadString('https://community.chocolatey.org/install.ps1'))

if ($LASTEXITCODE -ne 0) {
    Write-Error "Failed to install Chocolatey. Exit code: $LASTEXITCODE"
    exit 1
}

# Refresh PATH to pick up new installation
Refresh-Path

# Verify installation
$chocoInstalled = Get-Command choco -ErrorAction SilentlyContinue
if (-not $chocoInstalled) {
    Write-Warning "Chocolatey installed but not found in PATH. You may need to open a new PowerShell window."
} else {
    Write-Host "Chocolatey verified: $($chocoInstalled.Source)"
}

Write-Host "Chocolatey installation completed successfully."

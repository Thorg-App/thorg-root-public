# Install Git for Windows using Chocolatey
# Idempotent: checks if already installed

$ErrorActionPreference = "Stop"

# Helper to refresh PATH from registry
# Note: Duplicated in each impl script per 80/20 principle (simple 4-line function)
function Refresh-Path {
    $machinePath = [System.Environment]::GetEnvironmentVariable("Path", "Machine")
    $userPath = [System.Environment]::GetEnvironmentVariable("Path", "User")
    $env:Path = "$machinePath;$userPath"
}

Write-Host "Checking for Git installation..."

# Check if git is already available
$gitInstalled = Get-Command git -ErrorAction SilentlyContinue

if ($gitInstalled) {
    Write-Host "Git is already installed: $($gitInstalled.Source)"
    exit 0
}

Write-Host "Installing Git for Windows..."
choco install git -y

if ($LASTEXITCODE -ne 0) {
    Write-Error "Failed to install Git via Chocolatey. Exit code: $LASTEXITCODE"
    exit 1
}

# Refresh PATH to pick up new installation
Refresh-Path

# Verify installation
$gitInstalled = Get-Command git -ErrorAction SilentlyContinue
if (-not $gitInstalled) {
    Write-Warning "Git installed but not found in PATH. You may need to open a new PowerShell window."
} else {
    Write-Host "Git verified: $($gitInstalled.Source)"
}

Write-Host "Git installation completed successfully."

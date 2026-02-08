# Install Node.js LTS using Chocolatey
# Idempotent: checks if already installed

$ErrorActionPreference = "Stop"

# Helper to refresh PATH from registry
# Note: Duplicated in each impl script per 80/20 principle (simple 4-line function)
function Refresh-Path {
    $machinePath = [System.Environment]::GetEnvironmentVariable("Path", "Machine")
    $userPath = [System.Environment]::GetEnvironmentVariable("Path", "User")
    $env:Path = "$machinePath;$userPath"
}

Write-Host "Checking for Node.js installation..."

# Check if node is already available
$nodeInstalled = Get-Command node -ErrorAction SilentlyContinue

if ($nodeInstalled) {
    Write-Host "Node.js is already installed: $($nodeInstalled.Source)"
    exit 0
}

Write-Host "Installing Node.js LTS..."
choco install nodejs-lts -y

if ($LASTEXITCODE -ne 0) {
    Write-Error "Failed to install Node.js via Chocolatey. Exit code: $LASTEXITCODE"
    exit 1
}

# Refresh PATH to pick up new installation
Refresh-Path

# Verify installation
$nodeInstalled = Get-Command node -ErrorAction SilentlyContinue
if (-not $nodeInstalled) {
    Write-Warning "Node.js installed but not found in PATH. You may need to open a new PowerShell window."
} else {
    Write-Host "Node.js verified: $($nodeInstalled.Source)"
}

Write-Host "Node.js installation completed successfully."

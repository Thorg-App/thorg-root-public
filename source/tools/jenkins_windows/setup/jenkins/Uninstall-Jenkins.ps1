# Uninstall Jenkins: stop process and remove Jenkins home directory

$ErrorActionPreference = "Stop"

# Get script directory and source environment variables
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
. "$scriptDir\env.ps1"

Write-Host "=== Uninstalling Jenkins ==="
Write-Host ""

# Stop Jenkins if running
Write-Host "--- Stopping Jenkins ---"
& "$scriptDir\Stop-Jenkins.ps1"
Write-Host ""

# Remove Jenkins home directory
if (Test-Path $JENKINS_HOME) {
    Write-Host "Removing Jenkins home directory: $JENKINS_HOME"
    Remove-Item -Path $JENKINS_HOME -Recurse -Force
    Write-Host "Jenkins home directory removed."
} else {
    Write-Host "Jenkins home directory not found: $JENKINS_HOME"
}

Write-Host ""
Write-Host "=== Jenkins Uninstalled ==="

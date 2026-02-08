# Download Jenkins LTS WAR file
# Idempotent: skips download if file already exists

param(
    [Parameter(Mandatory=$true)]
    [string]$JenkinsHome,

    [Parameter(Mandatory=$true)]
    [string]$JenkinsWar
)

$ErrorActionPreference = "Stop"

Write-Host "Checking Jenkins WAR file..."

# Create Jenkins home directory if it doesn't exist
if (-not (Test-Path $JenkinsHome)) {
    Write-Host "Creating Jenkins home directory: $JenkinsHome"
    New-Item -ItemType Directory -Path $JenkinsHome -Force | Out-Null
}

# Check if WAR file already exists
if (Test-Path $JenkinsWar) {
    Write-Host "Jenkins WAR file already exists: $JenkinsWar"
    exit 0
}

# Download Jenkins LTS WAR
Write-Host "Downloading Jenkins LTS WAR from https://get.jenkins.io/war-stable/latest/jenkins.war"
Write-Host "This may take a few minutes..."

try {
    Invoke-WebRequest -Uri "https://get.jenkins.io/war-stable/latest/jenkins.war" -OutFile $JenkinsWar
    Write-Host "Jenkins WAR downloaded successfully to: $JenkinsWar"
} catch {
    Write-Error "Failed to download Jenkins WAR: $_"
    exit 1
}

# Orchestrator: Install Jenkins (download WAR and create directories)
# Prerequisites: Administrator privileges, Java 21 installed

$ErrorActionPreference = "Stop"

Write-Host "=== Jenkins Installation ==="
Write-Host ""

# Check for Administrator privileges
$isAdmin = ([Security.Principal.WindowsPrincipal] [Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)

if (-not $isAdmin) {
    Write-Error "This script requires Administrator privileges. Please run from an elevated PowerShell."
    exit 1
}

# Verify Java is installed
Write-Host "Verifying Java installation..."
$javaCmd = Get-Command java -ErrorAction SilentlyContinue
if (-not $javaCmd) {
    Write-Error "Java not found in PATH. Please run setup\box\1-Setup-Box.ps1 first, then open a new PowerShell window."
    exit 1
}

$javaVersionOutput = & { $ErrorActionPreference = 'Continue'; java -version 2>&1 } | Out-String
Write-Host "Found: $($javaCmd.Source)"
Write-Host ""

# Get script directory and source environment variables
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
. "$scriptDir\env.ps1"

Write-Host "Jenkins configuration:"
Write-Host "  JENKINS_HOME: $JENKINS_HOME"
Write-Host "  JENKINS_PORT: $JENKINS_PORT"
Write-Host "  JENKINS_WAR: $JENKINS_WAR"
Write-Host ""

# Download Jenkins WAR
Write-Host "--- Downloading Jenkins ---"
& "$scriptDir\impl\Download-Jenkins.ps1" -JenkinsHome $JENKINS_HOME -JenkinsWar $JENKINS_WAR
if ($LASTEXITCODE -ne 0) {
    Write-Error "Jenkins download failed."
    exit 1
}
Write-Host ""

# Generate secure random password for admin user
Write-Host "--- Generating Admin Password ---"
$secretsDir = "$JENKINS_HOME\secrets"
if (-not (Test-Path $secretsDir)) {
    New-Item -ItemType Directory -Path $secretsDir -Force | Out-Null
}

$passwordFile = "$secretsDir\admin-password.txt"
if (-not (Test-Path $passwordFile)) {
    # Generate 32-character random password using cryptographically secure random
    $bytes = New-Object byte[] 24
    [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    $password = [Convert]::ToBase64String($bytes)
    [System.IO.File]::WriteAllText($passwordFile, $password)
    Write-Host "Generated new admin password: $passwordFile"
} else {
    Write-Host "Admin password already exists: $passwordFile"
}
Write-Host ""

# Copy Groovy init scripts for security setup
Write-Host "--- Configuring Jenkins Security ---"
$initGroovyDir = "$JENKINS_HOME\init.groovy.d"
if (-not (Test-Path $initGroovyDir)) {
    New-Item -ItemType Directory -Path $initGroovyDir -Force | Out-Null
}
Copy-Item -Path "$scriptDir\init.groovy.d\*.groovy" -Destination $initGroovyDir -Force
Write-Host "Groovy init scripts copied to: $initGroovyDir"
Write-Host ""

Write-Host "=== Jenkins Installation Complete ==="
Write-Host ""
Write-Host "Next steps:"
Write-Host "  1. Run .\2-Start-Jenkins.ps1 to start Jenkins (runs in background)"
Write-Host "  2. Run .\3-Create-ThorgCI-Job.ps1 to create the job"
Write-Host "  3. Navigate to http://localhost:$JENKINS_PORT to view the job"

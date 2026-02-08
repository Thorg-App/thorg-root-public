# Start Jenkins as a background process
# Prerequisites: Jenkins installed (1-Install-Jenkins.ps1 completed)

$ErrorActionPreference = "Stop"

# Get script directory and source environment variables
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
. "$scriptDir\env.ps1"

Write-Host "=== Starting Jenkins (Background) ==="
Write-Host ""

# Verify Jenkins WAR exists
if (-not (Test-Path $JENKINS_WAR)) {
    Write-Error "Jenkins WAR not found at: $JENKINS_WAR"
    Write-Error "Please run .\1-Install-Jenkins.ps1 first."
    exit 1
}

# Log file path
$logFile = "$JENKINS_HOME\jenkins.log"

Write-Host "Starting Jenkins on port $JENKINS_PORT..."
Write-Host "JENKINS_HOME: $JENKINS_HOME"
Write-Host "Log file: $logFile"
Write-Host ""

# Java system properties:
#   -Djenkins.install.runSetupWizard=false  - Skip setup wizard
#   -Dhudson.security.csrf.GlobalCrumbIssuerConfiguration.DISABLE_CSRF_PROTECTION=true - Disable CSRF for REST API
# Jenkins arguments:
#   --logfile  - Redirect console output to file (allows truly detached process)
$javaArgs = "-Djenkins.install.runSetupWizard=false -Dhudson.security.csrf.GlobalCrumbIssuerConfiguration.DISABLE_CSRF_PROTECTION=true -jar `"$JENKINS_WAR`" --httpPort=$JENKINS_PORT --logfile=`"$logFile`""

Write-Host "Executing: java $javaArgs"
Write-Host ""

# Start Jenkins as truly detached background process
# -WindowStyle Hidden: Creates hidden window process that persists after script/terminal closes
# Note: Cannot combine -WindowStyle with -RedirectStandardOutput, so logging is via Jenkins --logfile
$env:JENKINS_HOME = $JENKINS_HOME
Start-Process -FilePath "java" -ArgumentList $javaArgs -WindowStyle Hidden

Write-Host "Jenkins started in background."
Write-Host "To check if running: Get-Process java"
Write-Host "To view logs: Get-Content $logFile -Tail 50"
Write-Host "To stop: Stop-Process -Name java"
Write-Host ""

# Jenkins is starting in the background
Write-Host "Jenkins is starting... (this may take 1-2 minutes)" -ForegroundColor Yellow
Write-Host ""
Write-Host "To check if Jenkins is running, visit:" -ForegroundColor Cyan
Write-Host "  https://jenkins-windows.thorg.app/blue/organizations/jenkins/thorg-ci-windows/activity" -ForegroundColor Green
Write-Host ""
Write-Host "Or check locally at: http://localhost:$JENKINS_PORT" -ForegroundColor Cyan
Write-Host ""

# Read admin password (generated during installation)
$passwordFile = "$JENKINS_HOME\secrets\admin-password.txt"
if (Test-Path $passwordFile) {
    $password = (Get-Content $passwordFile -Raw).Trim()
    Write-Host "Using password from admin-password.txt" -ForegroundColor Green
} else {
    Write-Error "Password file not found: $passwordFile"
    Write-Error "Please run .\1-Install-Jenkins.ps1 first."
    exit 1
}

# Display authentication credentials
Write-Host ""
Write-Host "=== Authentication Credentials ===" -ForegroundColor Cyan
Write-Host "Username: admin"
Write-Host "Password: $password"
Write-Host ""

# Push password to git repository
Write-Host "=== Pushing Password to Git Repository ===" -ForegroundColor Cyan
& "$scriptDir\impl\Push-WindowsPassword.ps1" -Password $password

Write-Host ""
Write-Host "Password has been stored in git. Unix users can now access via:" -ForegroundColor Green
Write-Host "  jenkins.windows.get_password"
Write-Host "  jenkins.windows.open_in_web_browser"
Write-Host ""

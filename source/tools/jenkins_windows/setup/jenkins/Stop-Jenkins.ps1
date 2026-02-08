# Stop Jenkins by killing the Java process running jenkins.war

$ErrorActionPreference = "Stop"

Write-Host "Stopping Jenkins..."

# Find Java processes running jenkins.war using WMI/CIM
$jenkinsProcesses = Get-CimInstance Win32_Process -Filter "Name='java.exe'" | Where-Object {
    $_.CommandLine -like "*jenkins.war*"
}

if (-not $jenkinsProcesses) {
    Write-Host "No Jenkins process found."
    exit 0
}

foreach ($process in $jenkinsProcesses) {
    Write-Host "Stopping Jenkins process (PID: $($process.ProcessId))..."
    Stop-Process -Id $process.ProcessId -Force
}

Write-Host "Jenkins stopped successfully."

# Install required Jenkins plugins for Pipeline support via REST API
# Requires Jenkins to be running

param(
    [Parameter(Mandatory=$true)]
    [string]$JenkinsUrl,

    [Parameter(Mandatory=$true)]
    [string[]]$RequiredPlugins
)

$ErrorActionPreference = "Stop"

# Source env.ps1 from parent directory
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
. "$scriptDir\..\env.ps1"

# Helper to get Jenkins authentication header
function Get-JenkinsAuthHeader {
    $passwordFile = "$JENKINS_HOME\secrets\admin-password.txt"
    if (-not (Test-Path $passwordFile)) {
        throw "Password file not found: $passwordFile. Run 1-Install-Jenkins.ps1 first."
    }
    $password = (Get-Content $passwordFile -Raw).Trim()
    $pair = "admin:$password"
    $bytes = [System.Text.Encoding]::ASCII.GetBytes($pair)
    $base64 = [Convert]::ToBase64String($bytes)
    return @{ Authorization = "Basic $base64" }
}

Write-Host "Installing required Jenkins plugins..."

$authHeader = Get-JenkinsAuthHeader

# Get CSRF crumb
Write-Host "Fetching CSRF crumb..."
try {
    $crumbResponse = Invoke-RestMethod -Uri "$JenkinsUrl/crumbIssuer/api/json" -Headers $authHeader -Method Get
    $crumbHeader = @{ $crumbResponse.crumbRequestField = $crumbResponse.crumb }
    Write-Host "CSRF crumb obtained."
} catch {
    # CSRF might be disabled, continue without crumb
    Write-Warning "Could not get CSRF crumb (may be disabled): $($_.Exception.Message)"
    $crumbHeader = @{}
}

# Combine auth and crumb headers
$headers = $authHeader.Clone()
foreach ($key in $crumbHeader.Keys) {
    $headers[$key] = $crumbHeader[$key]
}

foreach ($plugin in $RequiredPlugins) {
    Write-Host "Installing plugin: $plugin"

    try {
        $installUrl = "$JenkinsUrl/pluginManager/installNecessaryPlugins"
        $body = "<install plugin='$plugin@latest' />"

        Invoke-RestMethod -Uri $installUrl `
            -Method Post `
            -ContentType "application/xml" `
            -Headers $headers `
            -Body $body

        Write-Host "  Plugin '$plugin' installation initiated."
    } catch {
        Write-Warning "  Failed to install '$plugin': $($_.Exception.Message)"
    }
}

Write-Host ""
Write-Host "Plugin installation initiated. Waiting for plugins to install..."
Write-Host "This may take 1-2 minutes..."

# Wait for plugins to be installed (poll until all required plugins are active)
$maxAttempts = 24  # 2 minutes with 5-second intervals
$attempt = 0

while ($attempt -lt $maxAttempts) {
    Start-Sleep -Seconds 5
    $attempt++

    try {
        $pluginList = Invoke-RestMethod -Uri "$JenkinsUrl/pluginManager/api/json?depth=1" -Headers $authHeader -Method Get

        # Check if all required plugins are active
        $allPluginsActive = $true
        foreach ($pluginName in $RequiredPlugins) {
            $plugin = $pluginList.plugins | Where-Object { $_.shortName -eq $pluginName }
            if (-not ($plugin -and $plugin.active)) {
                $allPluginsActive = $false
                break
            }
        }

        if ($allPluginsActive) {
            Write-Host "All plugins installed and active."
            exit 0
        }
    } catch {
        # Jenkins might be restarting, continue waiting
    }

    Write-Host "  Waiting for plugins... ($attempt/$maxAttempts)"
}

Write-Warning "Plugin installation may not be complete. You may need to restart Jenkins."
Write-Host "Check plugin status at: $JenkinsUrl/pluginManager/installed"

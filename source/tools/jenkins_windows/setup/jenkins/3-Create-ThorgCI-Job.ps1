# Creates the thorg-ci-windows pipeline job via Jenkins REST API.
# Installs required plugins if not present, then creates the job.
# Requires Jenkins to be running (run 2-Start-Jenkins.ps1 first in another terminal).
#
# Usage:
#   .\3-Create-ThorgCI-Job.ps1           # Create job (fails if exists)
#   .\3-Create-ThorgCI-Job.ps1 -Recreate # Delete existing job and recreate

param(
    [switch]$Recreate
)

$ErrorActionPreference = "Stop"

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
. "$scriptDir\env.ps1"

$JENKINS_URL = "http://localhost:$JENKINS_PORT"
$JOB_NAME = "thorg-ci-windows"

# Single source of truth for required Jenkins plugins
# workflow-aggregator includes workflow-job and all pipeline-related plugins
$REQUIRED_PLUGINS = @(
    "workflow-aggregator",  # Installs all pipeline-related plugins (including workflow-job)
    "git",                   # Git SCM support
    "blueocean"              # Blue Ocean UI for pipelines
)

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

# Helper to get CSRF crumb
function Get-JenkinsCrumb {
    try {
        $crumbResponse = Invoke-RestMethod -Uri "$JENKINS_URL/crumbIssuer/api/json" -Headers (Get-JenkinsAuthHeader) -Method Get
        Write-Host "  CSRF crumb obtained: $($crumbResponse.crumbRequestField)" -ForegroundColor Gray
        return @{ $crumbResponse.crumbRequestField = $crumbResponse.crumb }
    } catch {
        Write-Host "  WARNING: Could not get CSRF crumb: $($_.Exception.Message)" -ForegroundColor Yellow
        return @{}
    }
}

# Helper to check if required plugins are installed and active
function Test-RequiredPlugins {
    param(
        [Parameter(Mandatory=$true)]
        [string[]]$RequiredPlugins
    )

    try {
        $pluginList = Invoke-RestMethod -Uri "$JENKINS_URL/pluginManager/api/json?depth=1" -Headers (Get-JenkinsAuthHeader) -Method Get

        # Check each required plugin
        foreach ($pluginName in $RequiredPlugins) {
            $plugin = $pluginList.plugins | Where-Object { $_.shortName -eq $pluginName }
            if (-not ($plugin -and $plugin.active)) {
                return $false
            }
        }

        return $true
    } catch {
        return $false
    }
}

# Job config XML - SCM-based pipeline using Jenkinsfile.windows
$jobConfigXml = @"
<?xml version='1.1' encoding='UTF-8'?>
<flow-definition plugin="workflow-job">
  <description>Thorg CI pipeline for Windows Jenkins</description>
  <keepDependencies>false</keepDependencies>
  <properties/>
  <definition class="org.jenkinsci.plugins.workflow.cps.CpsScmFlowDefinition" plugin="workflow-cps">
    <scm class="hudson.plugins.git.GitSCM" plugin="git">
      <configVersion>2</configVersion>
      <userRemoteConfigs>
        <hudson.plugins.git.UserRemoteConfig>
          <url>git@gitlab.com:thorg/thorg-root.git</url>
        </hudson.plugins.git.UserRemoteConfig>
      </userRemoteConfigs>
      <branches>
        <hudson.plugins.git.BranchSpec>
          <name>*/master</name>
        </hudson.plugins.git.BranchSpec>
      </branches>
      <doGenerateSubmoduleConfigurations>false</doGenerateSubmoduleConfigurations>
      <submoduleCfg class="empty-list"/>
      <extensions/>
    </scm>
    <scriptPath>windows.Jenkinsfile</scriptPath>
    <lightweight>true</lightweight>
  </definition>
  <triggers>
    <hudson.triggers.SCMTrigger>
      <spec>H/5 * * * *</spec>
      <ignorePostCommitHooks>false</ignorePostCommitHooks>
    </hudson.triggers.SCMTrigger>
  </triggers>
  <disabled>false</disabled>
</flow-definition>
"@

Write-Host "=== Creating Jenkins Thorg CI Windows Job ==="
Write-Host ""

# Wait for Jenkins to be running (with retry logic for slow startup)
Write-Host "Waiting for Jenkins to start..."
$maxAttempts = 24  # 2 minutes with 5-second intervals
$attempt = 0
$jenkinsReady = $false

while ($attempt -lt $maxAttempts) {
    try {
        $null = Invoke-WebRequest -Uri "$JENKINS_URL" -Headers (Get-JenkinsAuthHeader) -UseBasicParsing -TimeoutSec 5
        $jenkinsReady = $true
        Write-Host "Jenkins is running at $JENKINS_URL"
        break
    } catch {
        $attempt++
        if ($attempt -ge $maxAttempts) {
            Write-Host "ERROR: Jenkins is not running at $JENKINS_URL after $maxAttempts attempts" -ForegroundColor Red
            Write-Host "Start Jenkins first with: .\2-Start-Jenkins.ps1" -ForegroundColor Yellow
            exit 1
        }
        Write-Host "  Waiting for Jenkins... ($attempt/$maxAttempts)"
        Start-Sleep -Seconds 5
    }
}

if (-not $jenkinsReady) {
    exit 1
}

# Check if required plugins are installed
Write-Host ""
Write-Host "Checking for required plugins: $($REQUIRED_PLUGINS -join ', ')..."
if (-not (Test-RequiredPlugins -RequiredPlugins $REQUIRED_PLUGINS)) {
    Write-Host "Required plugins not found. Installing..."
    & "$scriptDir\impl\Install-Plugins.ps1" -JenkinsUrl $JENKINS_URL -RequiredPlugins $REQUIRED_PLUGINS

    # Verify plugins installed
    if (-not (Test-RequiredPlugins -RequiredPlugins $REQUIRED_PLUGINS)) {
        Write-Host "ERROR: Required plugins failed to install." -ForegroundColor Red
        Write-Host "Try restarting Jenkins and running this script again." -ForegroundColor Yellow
        exit 1
    }
} else {
    Write-Host "Required plugins already installed."
}

# Check if job already exists
Write-Host ""
Write-Host "Checking if job '$JOB_NAME' exists..."
$jobUrl = "$JENKINS_URL/job/$JOB_NAME"
$jobExists = $false
try {
    $null = Invoke-WebRequest -Uri "$jobUrl/api/json" -Headers (Get-JenkinsAuthHeader) -UseBasicParsing -TimeoutSec 5
    $jobExists = $true
} catch {
    # Job does not exist
}

if ($jobExists) {
    if ($Recreate) {
        Write-Host "Job '$JOB_NAME' exists. Deleting for recreation..." -ForegroundColor Yellow

        # Get CSRF crumb for delete
        $crumbHeader = Get-JenkinsCrumb
        $deleteHeaders = Get-JenkinsAuthHeader
        foreach ($key in $crumbHeader.Keys) {
            $deleteHeaders[$key] = $crumbHeader[$key]
        }

        Write-Host "  Delete headers: $($deleteHeaders.Keys -join ', ')" -ForegroundColor Gray

        try {
            Invoke-RestMethod -Uri "$jobUrl/doDelete" -Headers $deleteHeaders -Method Post
            Write-Host "Job deleted."
        } catch {
            Write-Host "ERROR: Failed to delete job." -ForegroundColor Red
            Write-Host "  Status: $($_.Exception.Response.StatusCode)" -ForegroundColor Red
            Write-Host "  Message: $($_.Exception.Message)" -ForegroundColor Red
            exit 1
        }
    } else {
        Write-Host "Job '$JOB_NAME' already exists." -ForegroundColor Yellow
        Write-Host "Use -Recreate flag to delete and recreate."
        Write-Host "View at: $jobUrl"
        exit 0
    }
} else {
    Write-Host "Job does not exist, creating..."
}

# Get CSRF crumb
$crumbHeader = Get-JenkinsCrumb

# Combine auth and crumb headers
$headers = Get-JenkinsAuthHeader
foreach ($key in $crumbHeader.Keys) {
    $headers[$key] = $crumbHeader[$key]
}

# Create the job
Write-Host ""
Write-Host "Creating job '$JOB_NAME'..."
try {
    Invoke-RestMethod -Uri "$JENKINS_URL/createItem?name=$JOB_NAME" `
        -Method Post `
        -ContentType "application/xml" `
        -Headers $headers `
        -Body $jobConfigXml

    Write-Host ""
    Write-Host "SUCCESS: Job '$JOB_NAME' created." -ForegroundColor Green
    Write-Host ""
    Write-Host "View job: $jobUrl"
    Write-Host "Build job: $jobUrl/build"
    Write-Host ""
    Write-Host "To trigger a build:"
    Write-Host "  Browser: $jobUrl/build"
    Write-Host "  PowerShell: Invoke-RestMethod -Uri '$jobUrl/build' -Method Post"
} catch {
    Write-Host "ERROR: Failed to create job." -ForegroundColor Red
    Write-Host $_.Exception.Message
    exit 1
}

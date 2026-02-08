# Implementation Plan: Password Protection for Windows Jenkins

## Overview

This plan details how to enable password protection on Windows Jenkins while following the PARETO principle (simple solution delivering maximum value).

## Current State Analysis

### Mac Jenkins (Reference Implementation)
- Uses CASC (`jenkins-casc.yaml`) for security configuration with hardcoded `admin/admin`
- After startup, `start-jenkins.sh` calls `jenkins.update_password` with `initialAdminPassword`
- Password stored in git repo: `jenkins-password.txt` in `jenkins-access` repository
- Shell functions in `jenkins.sh` provide password management

### Windows Jenkins (Current)
- Uses `disable-security.groovy` which completely disables authentication
- Jenkins home: `C:\Jenkins`
- Endpoint: `https://jenkins-windows.thorg.app/`
- No password management currently

### Git Repository Structure
```
source/tools/jenkins/untracked/jenkins-access/
  - jenkins-password.txt          # Mac password
  - jenkins-public-endpoint.txt   # Mac endpoint
  - windows/                      # Empty directory (already exists!)
  - README.md
```

## Recommended Approach

### Decision: Manual Password Update (Not Automated from Windows)

**Rationale:**
1. **PARETO Principle**: Automating password push from Windows requires:
   - Setting up GitLab SSH key on Windows Jenkins machine
   - PowerShell script to clone, update, and push to git
   - Handling authentication edge cases
   - Maintenance burden for rarely-used functionality

2. **Simpler Alternative**:
   - User reads `initialAdminPassword` from Windows Jenkins console output
   - User runs `jenkins.windows.update_password <password>` from Unix dev machine
   - One-time action during setup (or rarely when Jenkins is reinstalled)

3. **Trade-off**: Minor manual step vs. significant complexity reduction

## Implementation Plan

### 1. Enable Jenkins Security on Windows

**File to Modify**: `/source/tools/jenkins_windows/setup/jenkins/init.groovy.d/disable-security.groovy`

**Action**: Rename to `enable-security-windows.groovy` and replace content

The new Groovy script should:
1. Skip the setup wizard (keep existing behavior)
2. Create an `admin` user with password from `initialAdminPassword`
3. Enable authorization (logged in users can do anything)
4. Keep CSRF protection disabled for REST API (for job creation script)

```groovy
// Enable Jenkins security for Windows
// Uses initialAdminPassword as the admin password
import jenkins.model.*
import hudson.security.*
import jenkins.install.*

def instance = Jenkins.getInstance()

// Skip the setup wizard
instance.setInstallState(InstallState.INITIAL_SETUP_COMPLETED)

// Create admin user using initialAdminPassword
def jenkinsHome = System.getenv("JENKINS_HOME") ?: "C:\\Jenkins"
def initialPasswordFile = new File(jenkinsHome, "secrets/initialAdminPassword")
def password = "admin" // Default fallback

if (initialPasswordFile.exists()) {
    password = initialPasswordFile.text.trim()
    println "Using initialAdminPassword from: ${initialPasswordFile.absolutePath}"
} else {
    println "WARNING: initialAdminPassword not found, using default password"
}

// Set up security realm with admin user
def hudsonRealm = new HudsonPrivateSecurityRealm(false)
hudsonRealm.createAccount("admin", password)
instance.setSecurityRealm(hudsonRealm)

// Allow logged in users to do anything
def strategy = new FullControlOnceLoggedInAuthorizationStrategy()
strategy.setAllowAnonymousRead(false)
instance.setAuthorizationStrategy(strategy)

// Disable CSRF for REST API (already done via Java flag, but ensure it)
instance.setCrumbIssuer(null)

instance.save()

println "Jenkins security enabled. Username: admin, Password: [see initialAdminPassword]"
```

### 2. Update Create Job Script for Authentication

**File**: `/source/tools/jenkins_windows/setup/jenkins/3-Create-ThorgCI-Job.ps1`

**Changes**:
1. Read `initialAdminPassword` from `C:\Jenkins\secrets\initialAdminPassword`
2. Add credential handling to REST API calls
3. Use Basic Authentication header

```powershell
# Add helper function to get credentials
function Get-JenkinsAuthHeader {
    $passwordFile = "$JENKINS_HOME\secrets\initialAdminPassword"
    if (Test-Path $passwordFile) {
        $password = (Get-Content $passwordFile -Raw).Trim()
    } else {
        $password = "admin"  # Fallback
    }
    $pair = "admin:$password"
    $bytes = [System.Text.Encoding]::ASCII.GetBytes($pair)
    $base64 = [Convert]::ToBase64String($bytes)
    return @{ Authorization = "Basic $base64" }
}

# Then use in REST calls:
# Invoke-RestMethod -Headers (Get-JenkinsAuthHeader) ...
```

### 3. Add Windows Password Functions to jenkins.sh

**File**: `/shell/env/modules/jenkins.sh`

**Add the following functions**:

```bash
# Windows Jenkins password file path
_JENKINS_WINDOWS_PASSWORD_FILE="${THORG_ROOT:?}/source/tools/jenkins/untracked/jenkins-access/windows/jenkins-windows-password.txt"

# Function to get Windows Jenkins password
jenkins.windows.get_password() {
  echo.func "${@}"

  local password_file="${_JENKINS_WINDOWS_PASSWORD_FILE:?}"
  local password

  password=$(_jenkins.get_file_content "$password_file" "Windows password") || throw "Failed to get Windows Jenkins password"

  echo "$password"
  echo.green "Windows Jenkins password retrieved successfully" >&2
}
export -f jenkins.windows.get_password

# Function to get Windows Jenkins endpoint
jenkins.windows.get_endpoint() {
  echo.func "${@}"

  local endpoint="https://jenkins-windows.thorg.app/"
  echo.log "endpoint: ${endpoint:?}"
  echo "${endpoint:?}"
  echo.green "Windows Jenkins endpoint retrieved successfully" >&2
}
export -f jenkins.windows.get_endpoint

# Function to update Windows Jenkins password in git repo
jenkins.windows.update_password() {
  echo.func "${@}"

  local password="${1:?Windows Jenkins password is required}"

  _jenkins.ensure_repo_exists || throw "Failed to ensure Jenkins access repository exists"

  local password_file="${_JENKINS_WINDOWS_PASSWORD_FILE:?}"
  _jenkins.update_file "$password_file" "$password"
  _jenkins.push_changes "Update Windows Jenkins password"

  echo.green "Windows Jenkins password has been updated and pushed successfully" >&2
}
export -f jenkins.windows.update_password

# Function to open Windows Jenkins in web browser
jenkins.windows.open_in_web_browser() {
  echo.func "${@}"

  local endpoint
  local password
  endpoint=$(jenkins.windows.get_endpoint)
  password=$(jenkins.windows.get_password)

  if shell.is_command_defined _web_browser; then
    _web_browser "${endpoint:?}"
  else
    th.chrome "${endpoint:?}"
  fi

  echo "--------------------------------------------------------------------------------"
  echo "Opening Windows Jenkins in browser..."
  echo.green "username: admin"
  echo.green "password: ${password:?}"
}
export -f jenkins.windows.open_in_web_browser
```

### 4. Update Start Jenkins Script to Display Password

**File**: `/source/tools/jenkins_windows/setup/jenkins/2-Start-Jenkins.ps1`

**Add at the end** (after Jenkins is started):

```powershell
# Display credentials for user to manually update in git repo
Write-Host ""
Write-Host "=== Authentication Enabled ==="
Write-Host "Username: admin"
$passwordFile = "$JENKINS_HOME\secrets\initialAdminPassword"
if (Test-Path $passwordFile) {
    $password = (Get-Content $passwordFile -Raw).Trim()
    Write-Host "Password: $password"
    Write-Host ""
    Write-Host "To store this password in the shared repository, run on your Unix dev machine:"
    Write-Host "  jenkins.windows.update_password '$password'"
} else {
    Write-Host "Password: (see $JENKINS_HOME\secrets\initialAdminPassword when available)"
}
Write-Host ""
```

### 5. Update Documentation

**File**: `/source/tools/jenkins_windows/setup/jenkins/README.md`

Update to reflect:
1. Security is now enabled (not disabled)
2. Credentials are `admin` / `initialAdminPassword`
3. How to store password using `jenkins.windows.update_password`

## File Changes Summary

| File | Action | Description |
|------|--------|-------------|
| `jenkins_windows/.../init.groovy.d/disable-security.groovy` | **Rename + Replace** | → `enable-security-windows.groovy` |
| `jenkins_windows/.../3-Create-ThorgCI-Job.ps1` | **Modify** | Add authentication to REST API calls |
| `jenkins_windows/.../2-Start-Jenkins.ps1` | **Modify** | Display password and update instructions |
| `jenkins_windows/.../README.md` | **Modify** | Update documentation |
| `shell/env/modules/jenkins.sh` | **Modify** | Add `jenkins.windows.*` functions |

## Workflow After Implementation

### Setup (One-time on Windows)
1. Run `1-Install-Jenkins.ps1` - Downloads Jenkins, copies Groovy scripts
2. Run `2-Start-Jenkins.ps1` - Starts Jenkins with security enabled, displays password
3. Run `3-Create-ThorgCI-Job.ps1` - Creates job (uses authentication)
4. From Unix dev machine: `jenkins.windows.update_password '<password>'`

### Daily Use (From Unix Dev Machine)
- `jenkins.windows.get_password` - Get stored password
- `jenkins.windows.get_endpoint` - Get endpoint URL
- `jenkins.windows.open_in_web_browser` - Open in browser with credentials displayed

## Trade-offs & Decisions

1. **Manual password push over automated**: Avoids complexity of SSH key setup on Windows. Password only needs updating on initial setup.

2. **Use `initialAdminPassword` directly**: Jenkins' built-in secure password. No custom generation.

3. **Keep CSRF disabled for REST API**: Required for job creation script to work.

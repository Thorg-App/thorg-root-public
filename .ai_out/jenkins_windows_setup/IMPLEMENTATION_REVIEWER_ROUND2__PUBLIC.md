# Implementation Review Round 2: Windows Jenkins Setup - Clean Box Deployment

## Summary

These PowerShell scripts set up Jenkins on a clean Windows 10/11 box. The implementation uses winget for dependency installation (Git, Java 21), downloads Jenkins WAR file directly, runs Jenkins as a foreground process, and creates a hello-world pipeline job via REST API.

**Overall Assessment:** The implementation is well-structured and mostly ready for deployment, but there are a few issues that need attention before running on a clean Windows box.

---

## CRITICAL Issues

### 1. Install-Java.ps1: Exit 0 on JAVA_HOME Detection Failure is Incorrect

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/box/impl/Install-Java.ps1`

**Problem (lines 43-48):**
```powershell
$javaCommand = Get-Command java -ErrorAction SilentlyContinue
if (-not $javaCommand) {
    Write-Warning "Could not find java.exe in PATH after installation. You may need to open a new PowerShell window."
    Write-Host "Java 21 installation completed (PATH refresh may be needed)."
    exit 0  # <-- BUG: Should exit 1 or continue to set JAVA_HOME manually
}
```

**Issue:** If `winget install` succeeds but `java.exe` is not found in PATH after `Refresh-Path`, the script exits with code 0 (success). The orchestrator (`1-Setup-Box.ps1`) will continue, but:
1. JAVA_HOME will not be set
2. Jenkins installation will fail later because `java` command won't be found

**Impact:** On a clean Windows box, winget may not immediately update PATH in the current session. This is a timing/environment issue that could cause silent failures.

**Fix:** Either exit with code 1 to indicate partial failure, OR attempt to locate Java via registry/known paths and set JAVA_HOME manually.

---

### 2. 1-Install-Jenkins.ps1: Does Not Verify Java Installation

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/jenkins/1-Install-Jenkins.ps1`

**Problem:** The script claims Java 21 is a prerequisite (line 3: "Prerequisites: Administrator privileges, Java 21 installed") but does not verify Java is available before downloading Jenkins.

**Impact:** The installation will succeed (download Jenkins WAR), but the user won't discover Java is missing until they try to start Jenkins. This wastes time and causes confusion.

**Fix:** Add Java verification at the start:
```powershell
$javaCmd = Get-Command java -ErrorAction SilentlyContinue
if (-not $javaCmd) {
    Write-Error "Java not found in PATH. Please run box\1-Setup-Box.ps1 first, then open a new PowerShell window."
    exit 1
}
```

---

## IMPORTANT Issues

### 1. Install-Plugins.ps1: No Authentication Handling

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/jenkins/impl/Install-Plugins.ps1`

**Problem (lines 34-41):** The plugin installation assumes no authentication is required:
```powershell
Invoke-RestMethod -Uri $installUrl `
    -Method Post `
    -ContentType "application/xml" `
    -Headers $crumbHeader `
    -Body $body
```

**Issue:** With `-Djenkins.install.runSetupWizard=false`, Jenkins still requires authentication by default. The REST API calls will fail with 403 Forbidden unless:
- Security is explicitly disabled, OR
- Credentials are provided

**Impact:** The `3-Create-HelloWorld-Job.ps1` script will fail to install plugins and create the job on a clean setup.

**Fix Options:**
1. **Quick fix:** Add `-Djenkins.model.Jenkins.crumbIssuerProxyCompatibility=true -Djenkins.security.ApiTokenProperty.adminCanGenerateNewTokens=true` and document manual setup
2. **Better fix:** Configure Jenkins to skip initial security setup via `jenkins.install.SetupWizard.adminInitialApiToken` or use a Groovy init script to configure no-auth mode for first setup

---

### 2. 2-Start-Jenkins.ps1: Foreground Process Blocks Script 3

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/jenkins/2-Start-Jenkins.ps1`

**Problem:** The script runs Jenkins in foreground mode (line 39: `& java @javaArgs`), which blocks the PowerShell session.

**Issue:** The README correctly states "in another PowerShell window" for running script 3, but this workflow is error-prone for automation/clean box setup.

**Severity:** This is documented behavior (README is clear), but it's worth noting that automated end-to-end setup would require:
- Running script 2 in background, OR
- Running script 2 as a scheduled task/service, OR
- Manual intervention (two PowerShell windows)

**Recommendation:** Consider documenting a one-liner for background execution:
```powershell
Start-Process powershell -ArgumentList "-NoExit", "-File", ".\2-Start-Jenkins.ps1"
```

---

### 3. 3-Create-HelloWorld-Job.ps1: No Retry Logic for Jenkins Startup Timing

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/jenkins/3-Create-HelloWorld-Job.ps1`

**Problem (lines 66-74):** The script checks if Jenkins is running with a single 5-second timeout:
```powershell
try {
    $null = Invoke-WebRequest -Uri "$JENKINS_URL" -UseBasicParsing -TimeoutSec 5
    Write-Host "Jenkins is running at $JENKINS_URL"
} catch {
    Write-Host "ERROR: Jenkins is not running at $JENKINS_URL" -ForegroundColor Red
    exit 1
}
```

**Issue:** Jenkins startup can take 30-90 seconds on first run (especially on a clean box with slower I/O). If the user runs script 3 too quickly after starting Jenkins, it will fail.

**Fix:** Add retry logic with configurable wait time:
```powershell
$maxAttempts = 12  # 60 seconds with 5-second intervals
$attempt = 0
while ($attempt -lt $maxAttempts) {
    try {
        $null = Invoke-WebRequest -Uri "$JENKINS_URL" -UseBasicParsing -TimeoutSec 5
        Write-Host "Jenkins is running at $JENKINS_URL"
        break
    } catch {
        $attempt++
        if ($attempt -ge $maxAttempts) {
            Write-Host "ERROR: Jenkins is not running at $JENKINS_URL" -ForegroundColor Red
            exit 1
        }
        Write-Host "Waiting for Jenkins to start... ($attempt/$maxAttempts)"
        Start-Sleep -Seconds 5
    }
}
```

---

### 4. winget Availability on Clean Windows Box

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/box/1-Setup-Box.ps1`

**Issue:** The script assumes winget is available (line 20-23):
```powershell
if (-not $wingetInstalled) {
    Write-Error "winget not found. Please install App Installer from Microsoft Store..."
    exit 1
}
```

**Context:**
- Windows 11: winget is pre-installed
- Windows 10 1709+: winget is available via App Installer from Microsoft Store, but NOT pre-installed on LTSC editions
- Windows Server 2019/2022: winget is NOT pre-installed

**Severity:** Documentation correctly mentions this, but for truly "clean box" automation, consider adding winget installation instructions or fallback to direct download.

---

## MINOR Suggestions

### 1. Uninstall-Jenkins.ps1: Should Check for Admin Privileges

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/jenkins/Uninstall-Jenkins.ps1`

The script removes `C:\Jenkins` but doesn't check for admin privileges. Deleting from C:\ typically requires elevation.

### 2. Download-Jenkins.ps1: No Progress Indicator

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/jenkins/impl/Download-Jenkins.ps1`

`Invoke-WebRequest` on large files (~90MB) takes time. Consider using `-ProgressPreference 'Continue'` explicitly or adding a note about expected duration.

### 3. Jenkinsfile.windows is Minimal

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/Jenkinsfile.windows`

The Jenkinsfile only contains a hello-world echo. This is fine for initial testing, but future work should add actual build/test stages for Thorg.

### 4. Documentation: Clarify New PowerShell Window Requirement

The README mentions opening a new PowerShell window for PATH changes, but doesn't explicitly say to run Java setup commands in the NEW window. Users might continue in the same window where PATH is stale.

---

## PowerShell 5.1 Compatibility Check

All scripts use constructs compatible with PowerShell 5.1:
- `$ErrorActionPreference = "Stop"` - Compatible
- `Write-Host`, `Write-Error`, `Write-Warning` - Compatible
- `Invoke-WebRequest`, `Invoke-RestMethod` - Compatible
- `Get-CimInstance Win32_Process` - Compatible (CIM is available in PS 5.1)
- `[Security.Principal.WindowsPrincipal]` - Compatible
- `Start-Sleep` - Compatible
- `Get-Command` - Compatible

**Verdict:** PowerShell 5.1 compatible.

---

## Security Review

| Check | Status | Notes |
|-------|--------|-------|
| No hardcoded credentials | PASS | |
| No secrets in logs | PASS | |
| Input validation | PASS | Parameters validated where used |
| Downloads over HTTPS | PASS | jenkins.io uses HTTPS |
| No shell injection | PASS | No user input passed to shell commands |
| Admin privileges checked | PASS | Checked in orchestrator scripts |
| Jenkins runs without auth | WARN | Default Jenkins security applies, but REST API may fail |

**Note:** The `-Djenkins.install.runSetupWizard=false` flag does NOT disable Jenkins security. Users still need to provide initialAdminPassword. This is good for security but causes the REST API calls to fail without authentication.

---

## Script Flow Analysis

```
1-Setup-Box.ps1
    |-> Install-Git.ps1 (winget install Git.Git)
    |-> Install-Java.ps1 (winget install Temurin, sets JAVA_HOME)

--- NEW POWERSHELL WINDOW (for PATH refresh) ---

1-Install-Jenkins.ps1
    |-> Download-Jenkins.ps1 (downloads jenkins.war)

2-Start-Jenkins.ps1 (runs in foreground, blocks)

--- SECOND POWERSHELL WINDOW ---

3-Create-HelloWorld-Job.ps1
    |-> Install-Plugins.ps1 (if workflow-job not installed)
    |-> Creates hello-world job via REST API
```

**Gap:** No verification that user opened a new PowerShell window between box setup and Jenkins setup.

---

## VERDICT: NOT READY

**Blocking Issues (CRITICAL):**
1. Install-Java.ps1 exits with success code when JAVA_HOME cannot be set
2. No Java verification before Jenkins installation

**Should-Fix Issues (IMPORTANT):**
1. REST API authentication will fail without additional Jenkins configuration
2. No retry logic for Jenkins startup timing
3. Foreground process requires manual workflow

**Recommendation:** Fix the two CRITICAL issues before attempting deployment. The IMPORTANT issues can be worked around with manual steps, but will cause friction on a clean box.

### Priority Fix Order:
1. Fix Install-Java.ps1 exit code (CRITICAL)
2. Add Java verification to 1-Install-Jenkins.ps1 (CRITICAL)
3. Add Jenkins startup retry logic to 3-Create-HelloWorld-Job.ps1 (IMPORTANT)
4. Document/address REST API authentication issue (IMPORTANT)

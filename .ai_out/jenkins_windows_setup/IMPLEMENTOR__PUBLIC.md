# Implementation Notes: Windows Jenkins Setup

## Summary

Successfully implemented all components of the Windows Jenkins setup per the approved plan. All MUST-FIX and IMPORTANT issues from implementation review have been addressed.

## Files Created

### Box Setup Scripts
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/box/impl/Install-Git.ps1`
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/box/impl/Install-Java.ps1`
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/box/1-Setup-Box.ps1`

### Jenkins Setup Scripts
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/jenkins/env.ps1`
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/jenkins/impl/Download-Jenkins.ps1`
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/jenkins/1-Install-Jenkins.ps1`
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/jenkins/2-Start-Jenkins.ps1`
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/jenkins/Stop-Jenkins.ps1`
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/jenkins/Uninstall-Jenkins.ps1`

### Documentation
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/README.md`
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/README.md`
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/box/README.md`
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/jenkins/README.md`
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/pipeline/README.md`

### Pipeline
- `/usr/local/workplace/mirror/thorg-root-mirror-2/Jenkinsfile.windows`

## Key Implementation Decisions

### 1. Idempotency
All installation scripts check for existing installations before attempting to install:
- `Install-Git.ps1` - Checks for `git` command availability
- `Install-Java.ps1` - Checks for Java 21 specifically
- `Download-Jenkins.ps1` - Skips download if WAR file already exists

### 2. Error Handling
- All scripts use `$ErrorActionPreference = "Stop"` for fail-fast behavior
- Orchestrator scripts verify prerequisites before running implementation scripts
- Clear error messages with actionable guidance

### 3. Administrator Checks
Both orchestrators (`1-Setup-Box.ps1` and `1-Install-Jenkins.ps1`) verify administrator privileges at the start with consistent error message.

### 4. Java Version Detection
`Install-Java.ps1` parses `java -version` output to specifically check for Java 21, not just any Java version.

### 5. JAVA_HOME Setting
Set as System environment variable (not User) to ensure Jenkins can access it. Uses `Get-Command java` to resolve the Java installation path, which is more robust than hardcoded paths and works across different installation locations.

### 6. Jenkins WAR Download
Used `Invoke-WebRequest` with error handling to download from official Jenkins LTS stable URL.

### 7. PowerShell Parameter Handling
`Download-Jenkins.ps1` uses parameters for `$JenkinsHome` and `$JenkinsWar` to make it testable and reusable, following SRP.

### 8. Stop-Jenkins Implementation
Uses `Get-CimInstance Win32_Process` to find Java processes with `jenkins.war` in command line, ensuring we only stop Jenkins processes. Uses WMI/CIM because `Get-Process` does not expose the `CommandLine` property on Windows.

## Deviations from Plan

None. Implementation follows the approved plan exactly.

## Post-Implementation Review Fixes

After the initial implementation review, the following issues were identified and fixed:

### MUST-FIX Issues (Resolved)

1. **Stop-Jenkins.ps1 - CommandLine property not accessible**
   - Problem: `Get-Process` does not expose `CommandLine` property by default in PowerShell
   - Fix: Changed to use `Get-CimInstance Win32_Process` with WMI/CIM query
   - File: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/jenkins/Stop-Jenkins.ps1`

2. **Wait-ForJenkins.ps1 not used**
   - Problem: `2-Start-Jenkins.ps1` runs Jenkins in foreground mode, making it impossible to use `Wait-ForJenkins.ps1`
   - Fix: Deleted `Wait-ForJenkins.ps1` (Option A - PARETO principle: foreground mode is simpler for Hello World)
   - Rationale: Foreground mode is deliberate for simplicity; background mode would add complexity without benefit for Hello World scope
   - File deleted: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/jenkins/impl/Wait-ForJenkins.ps1`
   - Documentation updated: Removed reference from `jenkins/README.md`

### IMPORTANT Issues (Resolved)

1. **Java path detection robustness**
   - Problem: Hardcoded path to `C:\Program Files\Eclipse Adoptium\` could fail if Java installs elsewhere
   - Fix: Changed to use `Get-Command java` and resolve path from there
   - File: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/box/impl/Install-Java.ps1`

2. **README inconsistency about setup wizard**
   - Problem: README mentioned unlocking Jenkins but setup wizard is disabled
   - Fix: Clarified that with `-Djenkins.install.runSetupWizard=false`, authentication may still be required but setup wizard is skipped
   - File: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/jenkins_windows/setup/jenkins/README.md`

## Testing Recommendations

Since this code targets Windows and we're developing on Linux, testing should be done on an actual Windows machine:

1. Test on clean Windows 10/11 VM
2. Verify box setup (Git and Java installation)
3. Verify Jenkins installation and startup
4. Verify manual job creation works
5. Test idempotency (run scripts multiple times)
6. Test stop/uninstall scripts

## Future Enhancements (Out of Scope)

As documented in the plan and READMEs:
- Jenkins CLI/REST API for automated job creation
- Windows service installation
- Configuration as Code (CASC)
- OpenSSH installation (currently deferred)

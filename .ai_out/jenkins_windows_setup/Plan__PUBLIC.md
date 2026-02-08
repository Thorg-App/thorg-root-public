# Implementation Plan: Windows Jenkins Setup for Hello World Pipeline

## Summary

Set up Jenkins on a CLEAN Windows box to run a simple "Hello World" pipeline job.

**Key Design Decisions:**
- Use winget (built into Windows 10/11) for package management
- Run Jenkins as foreground process (PARETO: simpler for Hello World)
- Skip CASC/Groovy init scripts (not needed for Hello World)
- Minimal plugins (pipeline plugin is bundled)
- **Defer OpenSSH** - Not needed for Hello World (avoids restart requirement)

---

## Directory Structure

```
/source/tools/jenkins_windows/
    README.md                           # High-level overview
    setup/
        README.md                       # Setup process documentation
        box/
            README.md                   # Box setup documentation
            impl/
                Install-Git.ps1         # Install Git for Windows
                Install-Java.ps1        # Install OpenJDK 21 (Adoptium)
            1-Setup-Box.ps1             # Orchestrator: runs all box setup
        jenkins/
            README.md                   # Jenkins setup documentation
            impl/
                Download-Jenkins.ps1    # Download Jenkins WAR
                Wait-ForJenkins.ps1     # Helper to wait for Jenkins startup
            env.ps1                     # Common environment variables
            1-Install-Jenkins.ps1       # Orchestrator: Install Jenkins
            2-Start-Jenkins.ps1         # Start Jenkins
            Stop-Jenkins.ps1            # Stop Jenkins process
            Uninstall-Jenkins.ps1       # Remove Jenkins (cleanup)
    pipeline/
        README.md                       # Pipeline scripts documentation (future)
/Jenkinsfile.windows                    # Simple Hello World pipeline
```

---

## Phase 1: Box Setup (`setup/box/`)

### 1-Setup-Box.ps1 (Orchestrator)
**Prerequisite Checks (fail fast with clear messages):**
1. Verify Administrator privileges - Exit with: "This script requires Administrator privileges. Please run from an elevated PowerShell."
2. Verify winget availability - Exit with: "winget not found. Please install App Installer from Microsoft Store or download from https://github.com/microsoft/winget-cli/releases"

**Then runs:**
- Install-Git.ps1
- Install-Java.ps1

**NO RESTART REQUIRED** (OpenSSH deferred)

### impl/Install-Git.ps1
- Check if Git already installed (idempotent)
- Install Git via `winget install --id Git.Git --accept-source-agreements --accept-package-agreements`

### impl/Install-Java.ps1
- Check if Java 21 already installed (idempotent)
- Install OpenJDK 21 via `winget install --id EclipseAdoptium.Temurin.21.JDK --accept-source-agreements --accept-package-agreements`
- Set JAVA_HOME **System** environment variable

---

## Phase 2: Jenkins Setup (`setup/jenkins/`)

### env.ps1
Variables:
- `$JENKINS_HOME` = `C:\Jenkins`
- `$JENKINS_PORT` = `8080`
- `$JENKINS_WAR` = `$JENKINS_HOME\jenkins.war`

### impl/Download-Jenkins.ps1
- Create `$JENKINS_HOME` directory if not exists
- Download Jenkins LTS WAR from `https://get.jenkins.io/war-stable/latest/jenkins.war` (skip if exists)

### impl/Wait-ForJenkins.ps1
- Poll `http://localhost:8080/login` every **5 seconds** until Jenkins responds
- Timeout after 60 attempts (5 minutes total)
- Note: Polling with state check is NOT a blind delay - we verify Jenkins readiness each iteration

### 1-Install-Jenkins.ps1 (Orchestrator)
**Prerequisite Checks:**
1. Verify Administrator privileges (same message as box setup)

**Then:**
- Source env.ps1
- Call Download-Jenkins.ps1
- Create initial directories

### 2-Start-Jenkins.ps1
- Start Jenkins: `java -Djenkins.install.runSetupWizard=false -jar jenkins.war --httpPort=8080`
- Wait for Jenkins to start
- Display initial admin password location

### Stop-Jenkins.ps1
- Find and kill Java process running jenkins.war

### Uninstall-Jenkins.ps1
- Stop Jenkins
- Remove `$JENKINS_HOME` directory

---

## Phase 3: Jenkinsfile.windows

```groovy
pipeline {
    agent any
    stages {
        stage('Hello World') {
            steps {
                echo 'HELLO WORLD'
            }
        }
    }
}
```

---

## Phase 4: Manual Job Creation

**Note:** Jenkins job must be created manually via UI for Hello World scope:
1. Navigate to http://localhost:8080
2. New Item -> Pipeline -> Name: "hello-world"
3. Pipeline script from SCM or paste Jenkinsfile content
4. Save and Build

Future iterations may automate this with Jenkins CLI or REST API.

---

## Restart Boundaries

| Script | Requires Restart? | Reason |
|--------|-------------------|--------|
| `box/1-Setup-Box.ps1` | **No** | OpenSSH deferred, PATH refresh via profile reload |
| `jenkins/1-Install-Jenkins.ps1` | No | Just downloads files |
| `jenkins/2-Start-Jenkins.ps1` | No | Starts Jenkins |

**Note:** User may need to open new PowerShell window for PATH changes to take effect.

---

## Implementation Order

1. Box setup scripts (impl/ then orchestrator)
2. Jenkins setup scripts (env.ps1, impl/, then orchestrators)
3. README files
4. Jenkinsfile.windows

---

## Convergence Status

**READY FOR IMPLEMENTATION**

All MUST-FIX items incorporated:
- [x] Admin privilege verification added to orchestrators
- [x] winget availability check with helpful error message

Key PARETO improvement:
- [x] OpenSSH deferred - removes restart requirement, simpler flow

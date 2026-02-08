# Windows Jenkins Enhancement - Implementation Plan (REVISED)

## Executive Summary

This plan details making Windows Jenkins setup on par with Mac setup by adding:
1. **Cloudflare Tunnel Setup for Windows** - `jenkins-windows` tunnel as Windows service
2. **Repository Initialization for Windows** - PowerShell equivalent of `jenkins_init_repository.sh` (scoped)
3. **Documentation Updates** - README with DNS setup instructions

## Key Design Decisions

| Decision | Rationale |
|----------|-----------|
| Use `cloudflared service install` | Official Cloudflare recommendation for Windows background process |
| Tunnel name: `jenkins-windows` | Distinct from Mac's `jenkins-tunnel` |
| Hostname: `jenkins-windows.thorg.app` | Parallel to Mac's `jenkins.thorg.app` |
| Use winget for cloudflared | Follows existing Windows setup patterns using winget |
| Config at `%USERPROFILE%\.cloudflared\` | Standard cloudflared location |
| Single-file cloudflare script | Matches Mac pattern - one file with functions (KISS, PARETO) |
| Scoped repo init | Start with submodules only; defer GlassThought dependencies |

---

## Part 1: Cloudflare Tunnel Setup for Windows

### Directory Structure (Simplified)

```
/source/tools/jenkins_windows/
    setup/
        cloudflare/
            README.md                      # Comprehensive setup + DNS documentation
            env.ps1                        # Configuration variables
            1-Setup-Tunnel.ps1             # Main script with all functions
            Uninstall-Tunnel.ps1           # Cleanup script
```

**Rationale for simplification**: Mac achieves 100% functionality in single 131-line file with 8 functions. Cloudflare setup is ONE tool with sequential steps (not 3 distinct tools like box setup).

### Configuration Variables (`env.ps1`)

```powershell
# Cloudflare tunnel configuration for Windows Jenkins
$script:TUNNEL_NAME = "jenkins-windows"
$script:JENKINS_HOSTNAME = "jenkins-windows.thorg.app"
$script:JENKINS_PORT = 8080
$script:CLOUDFLARED_DIR = "$env:USERPROFILE\.cloudflared"
$script:CONFIG_FILE = "$script:CLOUDFLARED_DIR\config.yml"
```

### Main Script (`1-Setup-Tunnel.ps1`) - Structure

Single file with functions matching Mac's `ensure_*` pattern:

```powershell
# Functions (matching Mac pattern):
function Ensure-CloudflaredInstalled { ... }      # ~20 lines
function Ensure-CloudflaredAuthenticated { ... }  # ~15 lines
function Get-TunnelUuid { ... }                   # ~10 lines
function Ensure-TunnelExists { ... }              # ~20 lines
function Get-CredentialsFile { ... }              # ~15 lines
function Ensure-ConfigFile { ... }                # ~30 lines
function Install-AsWindowsService { ... }         # ~30 lines
function main { ... }                             # ~15 lines

# Estimated total: ~155 lines (comparable to Mac's 131)
```

**Workflow (same as original, now in single file):**
1. Verify Administrator privileges
2. Install cloudflared (via winget) - idempotent
3. Authenticate cloudflared (browser auth if not authenticated)
4. Create tunnel (if not exists)
5. Create/update config.yml
6. Copy credentials to SYSTEM profile
7. Install as Windows service
8. Display DNS setup instructions

### Service Installation Details

Per Cloudflare documentation, when running as Windows service:
1. Service runs as SYSTEM user
2. Credentials must be copied to `C:\Windows\System32\config\systemprofile\.cloudflared\`
3. Use `cloudflared service install` to register the service
4. Use `Start-Service cloudflared` to start
5. **Verification step**: Confirm files exist at system profile path after copy

### DNS Setup (in README.md)

**Option 1:** Via cloudflared CLI (attempt in script with graceful fallback):
```powershell
cloudflared tunnel route dns jenkins-windows jenkins-windows.thorg.app
```

**Option 2:** Via Cloudflare Dashboard (manual fallback):
1. Go to Cloudflare Dashboard → thorg.app → DNS → Records
2. Add CNAME record:
   - Name: `jenkins-windows`
   - Target: `<tunnel-uuid>.cfargotunnel.com`
   - Proxy status: Proxied (orange cloud ON)

---

## Part 2: Repository Initialization for Windows

### Directory Structure

```
/source/tools/jenkins_windows/
    pipeline/
        repo_init/
            README.md
            Initialize-Repository.ps1     # Main repo init script
```

### Scope Definition

#### IN SCOPE (This Plan)

| Feature | Rationale |
|---------|-----------|
| `git submodule update --init --recursive` | Essential for builds, git works on Windows |
| Print commit hash and message | Diagnostics, no dependencies |
| Print environment details (BUILD_NUMBER, USERNAME, PWD, etc.) | Diagnostics, no dependencies |
| Git workspace cleanup (fetch/reset to origin/master) | Standard git, no GlassThought needed |

#### DEFERRED (Future Enhancement)

| Feature | Reason for Deferral |
|---------|---------------------|
| Run `init.sh` (ktlint, kotlin-mp init) | Bash scripts, need Windows equivalents |
| Source `_jenkins_env_source.sh` | Relies on thorg-env.sh and GlassThought |
| GlassThought commands (`eai`, `cdi`, `git.is_clean`) | Not available on Windows |
| Source `_jenkins_source_at_end.sh` | Relies on GlassThought |
| Full environment parity with Mac | Requires significant infrastructure work |

**Rationale**: Start simple. The minimum viable scope allows Windows builds to succeed for basic pipelines. Full parity requires either:
1. Porting GlassThought utilities to PowerShell, OR
2. Installing bash/WSL on Windows Jenkins, OR
3. Creating PowerShell equivalents of thorg environment setup

### Initialize-Repository.ps1 - Implementation

```powershell
$ErrorActionPreference = "Stop"

function Print-CommitDetails {
    Write-Host ""
    Write-Host "--------------------------------------------------------------------------------"
    Write-Host "## Commit Details"
    Write-Host "### Commit HASH"
    git rev-parse HEAD
    Write-Host "### Commit Message"
    git log --format=%B -n 1 HEAD
    Write-Host "--------------------------------------------------------------------------------"
}

function Print-EnvironmentDetails {
    Write-Host "BUILD_NUMBER=$env:BUILD_NUMBER"
    Write-Host "USERNAME: $env:USERNAME"
    Write-Host "USERPROFILE: $env:USERPROFILE"
    Write-Host "PWD: $(Get-Location)"
    Write-Host "JAVA_HOME: $env:JAVA_HOME"
}

function Initialize-Submodules {
    Write-Host "Starting submodule init..."
    git submodule update --init --recursive
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to initialize submodules"
    }
    Write-Host "Finished with submodule init successfully."
}

function Reset-ToOriginMaster {
    Write-Host "Resetting workspace to clean origin/master state..."
    git checkout master
    git fetch origin
    git reset --hard origin/master

    # Verify clean state
    $status = git status --porcelain
    if ($status) {
        throw "Workspace is not clean after reset: $status"
    }
    Write-Host "Workspace is clean."
}

function main {
    Initialize-Submodules
    Reset-ToOriginMaster
    Print-CommitDetails
    Print-EnvironmentDetails
}

main
```

### Jenkinsfile.windows Update

```groovy
pipeline {
    agent any
    environment {
        THORG_ROOT = "${WORKSPACE}"
    }
    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Initialize Repository') {
            steps {
                powershell '''
                    $env:THORG_ROOT = "${env:WORKSPACE}"
                    & "${env:THORG_ROOT}\\source\\tools\\jenkins_windows\\pipeline\\repo_init\\Initialize-Repository.ps1"
                '''
            }
        }

        stage('Hello World') {
            steps {
                echo 'HELLO WORLD'
            }
        }
    }
}
```

---

## Part 3: Documentation

### Files

| File | Content |
|------|---------|
| `/source/tools/jenkins_windows/setup/cloudflare/README.md` | Cloudflare setup guide + DNS setup instructions (consolidated) |
| `/source/tools/jenkins_windows/pipeline/repo_init/README.md` | Pipeline init documentation + scope clarification |
| `/source/tools/jenkins_windows/README.md` (update) | Add cloudflare and pipeline sections |

---

## Implementation Order

### Phase 1: Cloudflare Tunnel Setup
1. Create `setup/cloudflare/env.ps1`
2. Create `setup/cloudflare/1-Setup-Tunnel.ps1` (single file with all functions)
3. Create `setup/cloudflare/Uninstall-Tunnel.ps1`
4. Create `setup/cloudflare/README.md` (includes DNS setup instructions)

### Phase 2: Repository Initialization
1. Create `pipeline/repo_init/Initialize-Repository.ps1`
2. Create `pipeline/repo_init/README.md`
3. Update `Jenkinsfile.windows`

### Phase 3: Documentation
1. Update `/source/tools/jenkins_windows/README.md`

---

## Key Risks and Mitigations

| Risk | Mitigation |
|------|------------|
| Service runs as SYSTEM user, different credentials path | Copy cert.pem and credentials to system profile directory + verify |
| DNS record not created automatically | Attempt CLI command first, clear fallback instructions in README |
| winget not available on older Windows | Check winget availability with clear error message |
| Repo init scope limited | Explicit documentation of what's IN SCOPE vs DEFERRED |

---

## Changes from Original Plan

| Original | Revised | Reason |
|----------|---------|--------|
| 6 impl files for cloudflare | Single `1-Setup-Tunnel.ps1` with functions | PARETO/KISS - Mac uses single file |
| Separate `DNS-record-setup.md` | Merged into `README.md` | One less file to maintain |
| Vague repo init scope | Explicit IN SCOPE / DEFERRED sections | Clarity on what's achievable now |
| impl/ directory for cloudflare | No impl/ directory | Not needed for single-tool setup |

---

## References

- [Cloudflare: Run as Windows Service](https://developers.cloudflare.com/cloudflare-one/networks/connectors/cloudflare-tunnel/do-more-with-tunnels/local-management/as-a-service/windows/)
- Mac setup-tunnel.sh: `/source/tools/jenkins/setup/cloudflare/setup-tunnel.sh`
- Mac jenkins_init_repository.sh: `/source/tools/jenkins/pipeline/repo_init/jenkins_init_repository.sh`

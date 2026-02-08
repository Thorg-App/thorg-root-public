# Implementation Plan: Replace winget with Chocolatey

## Summary

Refactor Windows Jenkins setup scripts to use Chocolatey instead of winget as the package manager.

**Changes:**
1. Create new `Install-Chocolatey.ps1` script
2. Update 4 existing installation scripts to use `choco install`
3. Update `1-Setup-Box.ps1` orchestrator
4. Update 3 README documentation files

## Verified Chocolatey Package Names

| Software | Chocolatey Package |
|----------|-------------------|
| Git | `git` |
| Java 21 (Temurin) | `Temurin` |
| Node.js LTS | `nodejs-lts` |
| cloudflared | `cloudflared` |

---

## Phase 1: Create Install-Chocolatey.ps1

**File**: `source/tools/jenkins_windows/setup/box/impl/Install-Chocolatey.ps1`

**Key aspects:**
- Idempotent - check if `choco` command exists before installing
- Use official installation command
- Refresh PATH after installation
- Verify installation succeeded

---

## Phase 2: Update 1-Setup-Box.ps1 (Orchestrator)

**File**: `source/tools/jenkins_windows/setup/box/1-Setup-Box.ps1`

**Changes:**
1. Remove winget availability check (lines 17-23)
2. Update comment to remove winget mention
3. Add Chocolatey installation as FIRST step (after admin check, before Git)

**New order:**
1. Check admin privileges (existing)
2. **Install Chocolatey** (NEW)
3. Install Git
4. Install Java 21
5. Install Node.js LTS
6. Install OpenSSH Server

---

## Phase 3: Update Install-Git.ps1

**File**: `source/tools/jenkins_windows/setup/box/impl/Install-Git.ps1`

**Changes:**
- Update comment header
- Replace `winget install --id Git.Git ...` with `choco install git -y`
- Update error messages

---

## Phase 4: Update Install-Java.ps1

**File**: `source/tools/jenkins_windows/setup/box/impl/Install-Java.ps1`

**Changes:**
- Update comment header
- Replace `winget install --id EclipseAdoptium.Temurin.21.JDK ...` with `choco install Temurin -y`
- Update error messages
- JAVA_HOME detection logic remains unchanged (same paths)

---

## Phase 5: Update Install-NodeJS.ps1

**File**: `source/tools/jenkins_windows/setup/box/impl/Install-NodeJS.ps1`

**Changes:**
- Update comment header
- Replace `winget install OpenJS.NodeJS.LTS ...` with `choco install nodejs-lts -y`
- Update error messages

---

## Phase 6: Update 1-Setup-Tunnel.ps1 (Cloudflare)

**File**: `source/tools/jenkins_windows/setup/cloudflare/1-Setup-Tunnel.ps1`

**Changes:**
- Update message from "installing via winget" to "installing via Chocolatey"
- Replace `winget install --id Cloudflare.cloudflared ...` with `choco install cloudflared -y`
- Update error messages

---

## Phase 6.5: Update Uninstall-Tunnel.ps1

**File**: `source/tools/jenkins_windows/setup/cloudflare/Uninstall-Tunnel.ps1`

**Changes:**
- Update message from "installed via winget" to "installed via Chocolatey"
- Replace `winget uninstall Cloudflare.cloudflared` with `choco uninstall cloudflared -y`

---

## Phase 7: Update README Files

### 7.1 box/README.md
- Replace winget prerequisite with Chocolatey auto-install note
- Update scripts list to include Install-Chocolatey.ps1
- Update troubleshooting section

### 7.2 setup/README.md
- Remove winget prerequisite
- Note Chocolatey auto-installation

### 7.3 cloudflare/README.md
- Change winget references to Chocolatey
- Update uninstall command
- Update comparison table

---

## Implementation Order

1. Create `Install-Chocolatey.ps1` (new file)
2. Update `1-Setup-Box.ps1`
3. Update `Install-Git.ps1`
4. Update `Install-Java.ps1`
5. Update `Install-NodeJS.ps1`
6. Update `1-Setup-Tunnel.ps1`
7. Update `Uninstall-Tunnel.ps1`
8. Update `box/README.md`
9. Update `setup/README.md`
10. Update `cloudflare/README.md`

---

## Risks and Mitigations

| Risk | Mitigation |
|------|------------|
| Chocolatey install requires TLS 1.2+ | Add SecurityProtocol line |
| PATH not refreshed after choco install | Use Refresh-Path function |
| Temurin package installs different path | Existing path detection handles multiple paths |

---

## Testing Checklist

- [ ] Run on fresh Windows VM without Chocolatey
- [ ] Verify Chocolatey installed successfully
- [ ] Verify Git installed and in PATH
- [ ] Verify Java 21 installed, JAVA_HOME set correctly
- [ ] Verify Node.js LTS installed and in PATH
- [ ] Run setup again (idempotency test)
- [ ] Verify cloudflared tunnel setup works

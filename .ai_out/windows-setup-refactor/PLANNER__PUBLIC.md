# Windows Build Box Setup Refactoring Plan

## Problem Understanding

### Goal
Refactor Windows build box setup scripts to:
1. **Eliminate DRY violation**: Create single source of truth for build box setup
2. **Fix misleading naming**: Remove "jenkins" from generic box setup code
3. **Enable reuse**: Allow both Jenkins setup and manual pre-release testing to use shared setup

### Key Constraints
- Scripts must be **idempotent** (safe to run multiple times)
- Scripts must be **FAST** when dependencies already installed (no unnecessary work)
- OpenSSH is **Jenkins-specific**, not needed for general build box
- Must maintain backward compatibility for existing Jenkins setup workflow

### Assumptions
- PowerShell 5.1+ is available on target Windows machines
- Administrator privileges are required for installation
- Chocolatey is the preferred package manager for Windows

---

## High-Level Architecture

### Current State
```
source/tools/jenkins_windows/setup/box/
  |-- 1-Setup-Box.ps1           (orchestrator - installs ALL including OpenSSH)
  |-- impl/
       |-- Install-Chocolatey.ps1
       |-- Install-Git.ps1
       |-- Install-Java.ps1
       |-- Install-NodeJS.ps1
       |-- Install-OpenSSH.ps1   (Jenkins-specific)
```

### Target State
```
source/tools/windows_build_box/setup_box/
  |-- setup_windows_build_box.ps1    (NEW: shared orchestrator - build deps only)
  |-- impl/
       |-- Install-Chocolatey.ps1    (MOVE: unchanged)
       |-- Install-Git.ps1           (MOVE: unchanged)
       |-- Install-Java.ps1          (MOVE: unchanged)
       |-- Install-NodeJS.ps1        (MOVE: unchanged)

source/tools/jenkins_windows/setup/box/
  |-- 1-Setup-Box.ps1               (MODIFY: delegate to shared, then install OpenSSH)
  |-- impl/
       |-- Install-OpenSSH.ps1      (KEEP: Jenkins-specific)
       |-- (other impl scripts DELETED - now in shared location)

build_and_run_thorg_tests_on_windows_prior_to_release.ps1
  (MODIFY: call setup_windows_build_box.ps1 at start)
```

### Component Relationships
```
                     +-----------------------------------+
                     | setup_windows_build_box.ps1      |
                     | (shared build dependencies)       |
                     +-----------------------------------+
                                    ^
                                    | calls
          +-------------------------+-------------------------+
          |                                                   |
+---------+---------+                           +-------------+-------------+
| 1-Setup-Box.ps1   |                           | build_and_run_thorg_tests |
| (Jenkins setup)   |                           | _on_windows_prior_to_     |
|                   |                           | release.ps1               |
| + Install-OpenSSH |                           +---------------------------+
+-------------------+
```

---

## Implementation Phases

### Phase 1: Create New Shared Location Structure

**Goal**: Set up the new directory structure without breaking existing functionality.

**Components Affected**:
- `source/tools/windows_build_box/setup_box/` (new)

**Key Steps**:
1. Create directory: `source/tools/windows_build_box/setup_box/impl/`
2. Copy (not move yet) the following scripts to new location:
   - `impl/Install-Chocolatey.ps1`
   - `impl/Install-Git.ps1`
   - `impl/Install-Java.ps1`
   - `impl/Install-NodeJS.ps1`
3. Create new orchestrator: `setup_windows_build_box.ps1`

**Dependencies**: None

**Verification**:
- Directory structure exists
- All scripts are present in new location

---

### Phase 2: Create the Shared Orchestrator Script

**Goal**: Create `setup_windows_build_box.ps1` that installs build dependencies idempotently.

**Components Affected**:
- `source/tools/windows_build_box/setup_box/setup_windows_build_box.ps1` (new)

**Key Steps**:
1. Create `setup_windows_build_box.ps1` with:
   - Shebang: `#!/usr/bin/env pwsh`
   - Synopsis documenting purpose (build box setup, NOT Jenkins-specific)
   - Admin privilege check
   - Call each impl script in order:
     1. Chocolatey (prerequisite for others)
     2. Git
     3. Java 21
     4. Node.js LTS
   - Error handling with `$ErrorActionPreference = "Stop"`
   - Exit code propagation

**Script Structure** (pseudocode):
```
1. Check admin privileges -> fail fast if not admin
2. Resolve $scriptDir
3. For each dependency in [Chocolatey, Git, Java, NodeJS]:
   a. Print status header
   b. Call impl script
   c. Check $LASTEXITCODE, exit on failure
4. Print success summary
```

**Dependencies**: Phase 1 complete

**Verification**:
- Script runs successfully on fresh Windows box
- Script completes quickly on box with all dependencies installed
- Exit code is 0 on success, non-zero on failure

---

### Phase 3: Modify Jenkins Setup to Use Shared Script

**Goal**: Make `1-Setup-Box.ps1` delegate to shared setup, then install Jenkins-specific OpenSSH.

**Components Affected**:
- `source/tools/jenkins_windows/setup/box/1-Setup-Box.ps1` (modify)
- `source/tools/jenkins_windows/setup/box/impl/` (cleanup)

**Key Steps**:
1. Modify `1-Setup-Box.ps1`:
   - Keep admin privilege check
   - Compute path to shared script: `$THORG_ROOT/source/tools/windows_build_box/setup_box/setup_windows_build_box.ps1`
   - Call shared setup script first
   - Then call local `impl/Install-OpenSSH.ps1`
   - Update header comments to clarify it's Jenkins-specific
2. Delete from `source/tools/jenkins_windows/setup/box/impl/`:
   - `Install-Chocolatey.ps1`
   - `Install-Git.ps1`
   - `Install-Java.ps1`
   - `Install-NodeJS.ps1`
3. Keep only `Install-OpenSSH.ps1` in Jenkins impl/

**Dependencies**: Phase 2 complete and tested

**Verification**:
- Jenkins setup script still works end-to-end
- OpenSSH is installed after running Jenkins setup
- No duplicate code in Jenkins impl directory

---

### Phase 4: Integrate Setup into Pre-Release Test Script

**Goal**: Ensure build box is set up before running pre-release tests.

**Components Affected**:
- `build_and_run_thorg_tests_on_windows_prior_to_release.ps1` (modify)

**Key Steps**:
1. Add setup call at the beginning of the script (after Windows check):
   - Compute path to setup script
   - Call `setup_windows_build_box.ps1`
   - Handle failure gracefully with clear error message
2. Add setup duration to timing summary
3. Update script synopsis/description to mention setup step

**Integration Point**:
```powershell
# After Windows check, before test execution:
$setupScript = Join-Path $THORG_ROOT "source/tools/windows_build_box/setup_box/setup_windows_build_box.ps1"
& $setupScript
if ($LASTEXITCODE -ne 0) {
    Write-Host "Build box setup failed. Cannot proceed with tests." -ForegroundColor Red
    exit 1
}
```

**Dependencies**: Phase 2 complete and tested

**Verification**:
- Pre-release script runs setup before tests
- Script still reports all test results in summary
- Fast path: setup completes in seconds when deps installed

---

## Technical Considerations

### Idempotency Strategy
Each impl script already follows the idempotency pattern:
```
1. Check if dependency is installed (Get-Command, version check)
2. If installed -> print message, exit 0 (FAST PATH)
3. If not installed -> install via Chocolatey/native
4. Refresh PATH
5. Verify installation
```

This pattern must be preserved when moving scripts.

### Error Handling
- `$ErrorActionPreference = "Stop"` at top of each script
- Check `$LASTEXITCODE` after external calls
- Propagate non-zero exit codes immediately
- Clear error messages identifying which component failed

### Path Resolution
Scripts must resolve paths relative to their location, not CWD:
```powershell
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$THORG_ROOT = (Get-Item "$scriptDir/../../..").FullName  # adjust levels as needed
```

### Admin Privilege Detection
Reuse existing pattern:
```powershell
$isAdmin = ([Security.Principal.WindowsPrincipal] [Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
```

---

## Testing Strategy

### Key Scenarios
1. **Fresh box**: Run on Windows without any dependencies installed
   - Expected: All dependencies installed, exit code 0
2. **Fully configured box**: Run on box with all dependencies already present
   - Expected: Quick completion (< 5 seconds), no installations, exit code 0
3. **Partial setup**: Run on box with some dependencies missing
   - Expected: Only missing dependencies installed, exit code 0
4. **Permission failure**: Run without admin privileges
   - Expected: Clear error message, exit code non-zero

### Integration Points to Test
1. **Jenkins flow**: Run `1-Setup-Box.ps1`
   - Verify: Build deps + OpenSSH installed
2. **Pre-release flow**: Run `build_and_run_thorg_tests_on_windows_prior_to_release.ps1`
   - Verify: Setup runs first, then tests execute

### Edge Cases
- Network failure during Chocolatey install
- Chocolatey package unavailable
- Java version mismatch (e.g., Java 17 installed but not Java 21)
- PATH not refreshing correctly (user may need new terminal)

---

## Open Questions / Decisions Needed

### Resolved (based on requirements)
1. **OpenSSH scope**: Jenkins-specific only (confirmed in requirements)
2. **Location**: `source/tools/windows_build_box/setup_box/` (confirmed)

### For Consideration
1. **Minimum versions**: Should scripts enforce minimum versions (e.g., Node 18+)?
   - Current: Just checks if installed, not version
   - Recommendation: Keep simple for now (80/20), add version checks if issues arise

2. **Cleanup of old location**: Should we add a deprecation notice or just delete?
   - Recommendation: Clean delete - Jenkins script will call shared location

3. **Logging verbosity**: Current scripts print progress messages. Keep as-is?
   - Recommendation: Yes, helpful for debugging Windows setup issues

---

## File Summary

### Files to Create
| File | Purpose |
|------|---------|
| `source/tools/windows_build_box/setup_box/setup_windows_build_box.ps1` | Main orchestrator for build dependencies |
| `source/tools/windows_build_box/setup_box/impl/Install-Chocolatey.ps1` | Chocolatey package manager |
| `source/tools/windows_build_box/setup_box/impl/Install-Git.ps1` | Git for Windows |
| `source/tools/windows_build_box/setup_box/impl/Install-Java.ps1` | OpenJDK 21 (Temurin) |
| `source/tools/windows_build_box/setup_box/impl/Install-NodeJS.ps1` | Node.js LTS |

### Files to Modify
| File | Changes |
|------|---------|
| `source/tools/jenkins_windows/setup/box/1-Setup-Box.ps1` | Delegate to shared script, keep OpenSSH |
| `build_and_run_thorg_tests_on_windows_prior_to_release.ps1` | Call setup at beginning |

### Files to Delete
| File | Reason |
|------|--------|
| `source/tools/jenkins_windows/setup/box/impl/Install-Chocolatey.ps1` | Moved to shared |
| `source/tools/jenkins_windows/setup/box/impl/Install-Git.ps1` | Moved to shared |
| `source/tools/jenkins_windows/setup/box/impl/Install-Java.ps1` | Moved to shared |
| `source/tools/jenkins_windows/setup/box/impl/Install-NodeJS.ps1` | Moved to shared |

---

## Acceptance Criteria

1. **DRY**: Single location for build dependency installation scripts
2. **Idempotent**: Running setup multiple times is safe and fast
3. **Jenkins works**: `1-Setup-Box.ps1` installs all dependencies including OpenSSH
4. **Pre-release works**: `build_and_run_thorg_tests_on_windows_prior_to_release.ps1` ensures setup before tests
5. **Clear naming**: No "jenkins" in shared build box setup code paths
6. **No regression**: All existing functionality preserved

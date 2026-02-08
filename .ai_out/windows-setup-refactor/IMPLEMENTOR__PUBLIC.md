# Windows Setup Refactor - Implementation Summary

## Status: COMPLETED

## Changes Made

### Phase 1: Created New Directory Structure
- Created `source/tools/windows_build_box/setup_box/impl/` directory

### Phase 2: Created Shared Scripts
Created the following files in `source/tools/windows_build_box/setup_box/`:

| File | Description |
|------|-------------|
| `setup_windows_build_box.ps1` | New orchestrator for shared build dependencies |
| `impl/Install-Chocolatey.ps1` | Installs Chocolatey package manager |
| `impl/Install-Git.ps1` | Installs Git for Windows |
| `impl/Install-Java.ps1` | Installs OpenJDK 21 (Temurin) and sets JAVA_HOME |
| `impl/Install-NodeJS.ps1` | Installs Node.js LTS |

### Phase 3: Modified Jenkins Setup
1. **Modified** `source/tools/jenkins_windows/setup/box/1-Setup-Box.ps1`:
   - Now delegates to shared setup script via correct 5-level path calculation
   - Then installs Jenkins-specific OpenSSH

2. **Deleted** duplicated impl scripts from `source/tools/jenkins_windows/setup/box/impl/`:
   - `Install-Chocolatey.ps1`
   - `Install-Git.ps1`
   - `Install-Java.ps1`
   - `Install-NodeJS.ps1`

3. **Kept** only `Install-OpenSSH.ps1` in Jenkins impl/ (Jenkins-specific)

4. **Updated** `source/tools/jenkins_windows/setup/box/README.md` to reflect changes

### Phase 4: Updated Pre-Release Script
**Modified** `build_and_run_thorg_tests_on_windows_prior_to_release.ps1`:
- Added Step 0: Build Box Setup (calls shared setup script)
- Added setup duration to timing summary
- Updated synopsis to mention Administrator privilege requirement
- Fails fast if setup fails (cannot proceed with tests without dependencies)

## Architecture

```
                     +-----------------------------------+
                     | setup_windows_build_box.ps1      |
                     | (shared build dependencies)       |
                     | - Chocolatey                     |
                     | - Git                            |
                     | - Java 21                        |
                     | - Node.js LTS                    |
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

## Decisions Made

### Refresh-Path Duplication (per reviewer feedback)
Per 80/20 principle, the `Refresh-Path` function is kept duplicated in each impl script:
- It's a simple 4-line function
- Extracting would add complexity (dot-sourcing, path resolution)
- Added comment in each script documenting this decision

### Path Calculation
Used correct 5-level path calculation from `source/tools/jenkins_windows/setup/box/` to THORG_ROOT:
```powershell
$THORG_ROOT = (Get-Item "$scriptDir/../../../../..").FullName
```

## Files Summary

### Created
- `/source/tools/windows_build_box/setup_box/setup_windows_build_box.ps1`
- `/source/tools/windows_build_box/setup_box/impl/Install-Chocolatey.ps1`
- `/source/tools/windows_build_box/setup_box/impl/Install-Git.ps1`
- `/source/tools/windows_build_box/setup_box/impl/Install-Java.ps1`
- `/source/tools/windows_build_box/setup_box/impl/Install-NodeJS.ps1`

### Modified
- `/source/tools/jenkins_windows/setup/box/1-Setup-Box.ps1`
- `/source/tools/jenkins_windows/setup/box/README.md`
- `/build_and_run_thorg_tests_on_windows_prior_to_release.ps1`

### Deleted
- `/source/tools/jenkins_windows/setup/box/impl/Install-Chocolatey.ps1`
- `/source/tools/jenkins_windows/setup/box/impl/Install-Git.ps1`
- `/source/tools/jenkins_windows/setup/box/impl/Install-Java.ps1`
- `/source/tools/jenkins_windows/setup/box/impl/Install-NodeJS.ps1`

## Acceptance Criteria Met

1. **DRY**: Single location for build dependency installation scripts at `source/tools/windows_build_box/setup_box/`
2. **Idempotent**: All scripts check if dependencies are already installed before attempting installation
3. **Jenkins works**: `1-Setup-Box.ps1` installs all dependencies including OpenSSH
4. **Pre-release works**: `build_and_run_thorg_tests_on_windows_prior_to_release.ps1` ensures setup before tests
5. **Clear naming**: No "jenkins" in shared build box setup code paths
6. **No regression**: All existing functionality preserved

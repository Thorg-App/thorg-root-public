# PLANNER Private Context - Windows Build Box Refactor

## Analysis Summary

### What I Learned from Reading the Existing Code

1. **All impl scripts are already idempotent** - They check if dependency is installed before attempting install. This is good; we just need to preserve this.

2. **Common pattern: `Refresh-Path` function** - Duplicated in Git, NodeJS, Java, Chocolatey scripts. Could be extracted to shared module, but that's scope creep for this task. Keep duplication for now (PowerShell doesn't have great module story for one-off scripts).

3. **OpenSSH is clearly Jenkins-specific** - It starts sshd service and sets auto-start. This is for remote CI access, not local build.

4. **Pre-release script is well-structured** - Uses consistent patterns for timing and error handling. Integration point is clear: add setup before STEP 1.

5. **Exit code handling varies**:
   - Chocolatey: Uses `exit 1` and checks `$LASTEXITCODE`
   - Git/NodeJS: Same pattern
   - Java: Same pattern
   - OpenSSH: Uses `$ErrorActionPreference = "Stop"` for implicit throws

### Decisions Made

1. **Don't refactor impl scripts** - Just move them as-is. They work and are tested.

2. **Keep Refresh-Path duplication** - Extracting to shared module adds complexity for minimal benefit (violates 80/20).

3. **New orchestrator naming**: `setup_windows_build_box.ps1` (verb_noun_noun pattern matches PowerShell conventions while being explicit about purpose).

4. **Path resolution**: Use `$MyInvocation.MyCommand.Path` consistently - this is the reliable way in PowerShell.

### Potential Issues to Watch

1. **THORG_ROOT resolution** - The Jenkins script needs to find the shared script. Use relative path from script location, not env variable.

2. **Admin privileges** - Both entry points need admin check. Don't duplicate; let shared script handle it and exit if not admin.

3. **Exit code propagation** - PowerShell is tricky with exit codes. Must explicitly check `$LASTEXITCODE` after calling child scripts with `&`.

### Implementation Notes

For the implementer:

1. When creating `setup_windows_build_box.ps1`, model it on the existing `1-Setup-Box.ps1` but:
   - Remove OpenSSH installation
   - Update comments to remove Jenkins references
   - Keep the same error handling pattern

2. When modifying `1-Setup-Box.ps1`:
   - Calculate relative path to shared script (go up to THORG_ROOT, then down to new location)
   - Don't hard-code absolute paths

3. When modifying pre-release script:
   - Add setup step BEFORE the timing starts for tests
   - Or create separate timing for setup step (preferred for visibility)

### Out of Scope (explicitly not addressing)

1. Version pinning for dependencies
2. Extracting Refresh-Path to shared module
3. Adding Windows Defender exclusions
4. Creating uninstall scripts
5. WSL integration

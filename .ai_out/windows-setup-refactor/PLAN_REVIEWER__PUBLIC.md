# Plan Review

## Executive Summary

The plan is well-structured, addresses the DRY violation correctly, and proposes a sensible architecture with shared build dependencies. However, there is one blocking issue with **duplicated `Refresh-Path` function** across all impl scripts that the plan overlooks. The proposed solution correctly separates Jenkins-specific OpenSSH from generic build dependencies. **APPROVED WITH MINOR REVISIONS** after addressing the DRY violation within the impl scripts.

## Critical Issues (BLOCKERS)

None.

## Major Concerns

### Concern 1: DRY Violation - `Refresh-Path` Function Duplicated in Every Script
- **Why:** The plan focuses on eliminating DRY at the orchestrator level but overlooks that the `Refresh-Path` helper function is copy-pasted identically in all four impl scripts (`Install-Chocolatey.ps1`, `Install-Git.ps1`, `Install-Java.ps1`, `Install-NodeJS.ps1`). This is the exact type of knowledge duplication that CLAUDE.md principles prohibit.
- **Suggestion:** Extract `Refresh-Path` into a shared utility script (e.g., `impl/utils/Refresh-Path.ps1` or `impl/Common-Functions.ps1`) and dot-source it from each impl script. Alternatively, if the function is simple enough, inline it directly and accept the minor duplication (80/20 consideration).

### Concern 2: Path Resolution in Modified `1-Setup-Box.ps1` Uses `$THORG_ROOT`
- **Why:** The plan's Phase 3 says to "Compute path to shared script: `$THORG_ROOT/source/tools/windows_build_box/setup_box/setup_windows_build_box.ps1`". However, `$THORG_ROOT` is not defined in the current `1-Setup-Box.ps1`. The plan's "Path Resolution" section shows deriving `$THORG_ROOT` from `$scriptDir`, but the example calculates levels incorrectly - from `source/tools/jenkins_windows/setup/box/` you need **5** levels up (box -> setup -> jenkins_windows -> tools -> source -> root), not 3.
- **Suggestion:** Explicitly specify the correct relative path calculation:
  ```powershell
  $scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
  $THORG_ROOT = (Get-Item "$scriptDir/../../../../..").FullName
  ```

## Simplification Opportunities (PARETO)

### Opportunity 1: Consider Inlining `Refresh-Path` Instead of Extracting
- **Current approach:** Extract to shared utility
- **Simpler alternative:** Keep the 4-line function duplicated in each script
- **Value:** The function is trivial (4 lines), and extracting it adds complexity (dot-sourcing, path resolution). Per 80/20 principle, this duplication may be acceptable. Let implementer decide.

### Opportunity 2: Copy vs Move Strategy is Correct
- The plan correctly proposes **copying first, then deleting** rather than moving. This is the safe approach for maintaining working state during transition.

## Minor Suggestions

1. **Add shebang to impl scripts:** Only the new orchestrator mentions `#!/usr/bin/env pwsh`. For cross-platform consistency (if ever needed), consider adding it to impl scripts too. Low priority.

2. **Consider adding a version check for Java:** The plan notes Java 21 is required, and `Install-Java.ps1` already checks version. Good. No change needed.

3. **Consider logging setup duration separately in pre-release script:** The plan mentions "Add setup duration to timing summary" but doesn't provide explicit implementation. Suggest tracking `$setupStartTime` and `$setupDuration` similar to other steps, and displaying in summary table.

4. **Testing edge case - different Java version installed:** The plan mentions "Java version mismatch (e.g., Java 17 installed but not Java 21)" as an edge case. The current `Install-Java.ps1` already handles this correctly by checking specifically for version 21. Good.

## Strengths

1. **Clear separation of concerns:** Jenkins-specific (OpenSSH) vs generic build dependencies is well-defined.

2. **Idempotency is preserved:** The plan explicitly calls out the idempotency pattern and requires it be maintained.

3. **Phased approach reduces risk:** Copy-first, modify-second, delete-last is the correct sequence.

4. **Correct identification of the problem:** The plan accurately identifies the DRY violation and misleading naming.

5. **Good acceptance criteria:** Clear, testable criteria defined.

6. **Component relationship diagram:** Visual representation helps understand the architecture.

7. **Error handling strategy:** Proper use of `$ErrorActionPreference = "Stop"` and `$LASTEXITCODE` checking.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Required revisions before implementation:**
1. Fix the `$THORG_ROOT` path calculation in Phase 3 (5 levels up, not 3)
2. Make explicit decision on `Refresh-Path` duplication: accept it (with justification comment) OR extract to shared utility

**Optional improvements:**
1. Add setup duration tracking to pre-release script summary

# Implementation Plan: Windows Pre-Release PowerShell Script

## 1. Problem Understanding

### Goal
Create a PowerShell script system for Windows pre-release testing of Thorg that:
1. Runs all relevant tests on Windows before a release
2. Provides clear success/failure summary
3. Excludes percentile and endurance tests (which require special environment setup or extended runtime)

### Key Constraints
- Scripts must be PowerShell (.ps1) for Windows compatibility
- Must follow existing PowerShell patterns in the codebase (e.g., `$ErrorActionPreference = "Stop"`, exit code checking)
- Scripts should be simple and maintainable (Pareto principle)
- No hacks - robust error handling

### Assumptions
- PowerShell Core (pwsh) is available on Windows build machines
- Gradle wrapper (gradlew.ps1) is available in kotlin-mp
- npm is available for VSCode builds
- Java is properly configured for Gradle builds

---

## 2. High-Level Architecture

### Component Diagram (Text)

```
build_and_run_thorg_tests_on_windows_prior_to_release.ps1 (Root)
    |
    +---> Validates Windows environment
    |
    +---> source/libraries/kotlin-mp/clean_build_test_for_windows_release.ps1
    |         |
    |         +---> Clean (./gradlew clean)
    |         +---> Build (./gradlew buildLibs)
    |         +---> Test (./gradlew build --parallel)
    |               with env flags: ASGARD_RUN_INTEG_TESTS=true
    |                              ASGARD_RUN_LOAD_INTEG_TESTS=true
    |                              ASGARD_RUN_PERCENTILE_LOAD_INTEG_TESTS=false
    |                              ASGARD_RUN_ENDURANCE_TESTS=false
    |
    +---> source/app/thorg-vscode/clean_build_test_for_windows_release.ps1
              |
              +---> Clean (npm run gradle -- cleanAll)
              +---> Copy Kotlin artifacts (npm run gradle -- copyKotlinArtifacts)
              +---> npm install
              +---> Compile (npm run compile)
              +---> Test (npm run testAll)
```

### Data Flow
1. Root script orchestrates execution
2. Each sub-script reports success/failure via exit codes
3. Root script aggregates results and provides summary

---

## 3. Implementation Phases

### Phase 1: Create Kotlin-MP Sub-Script

**Goal**: Build and test kotlin-mp libraries with appropriate test flags

**File**: `${THORG_KOTLIN_MP_ROOT}/clean_build_test_for_windows_release.ps1`

**Key Steps**:
1. Set `$ErrorActionPreference = "Stop"` for fail-fast behavior
2. Configure environment variables for test control:
   - `ASGARD_RUN_INTEG_TESTS=true` - enable integration tests
   - `ASGARD_RUN_LOAD_INTEG_TESTS=true` - enable load tests
   - `ASGARD_RUN_PERCENTILE_LOAD_INTEG_TESTS=false` - EXCLUDE percentile tests
   - `ASGARD_RUN_ENDURANCE_TESTS=false` - EXCLUDE endurance tests
3. Run `./gradlew.ps1 clean`
4. Run `./gradlew.ps1 build --parallel` (includes compilation and tests)
5. Check `$LASTEXITCODE` after each gradle command
6. Print clear success/failure message

**Dependencies**: None (first script)

**Verification**:
- Script exits with code 0 on success
- Script exits with non-zero on any Gradle failure
- All test types run except percentile and endurance

---

### Phase 2: Create VSCode Sub-Script

**Goal**: Build and test VSCode extension with all tests

**File**: `${THORG_VSCODE_ROOT}/clean_build_test_for_windows_release.ps1`

**Key Steps**:
1. Set `$ErrorActionPreference = "Stop"`
2. Run `npm run gradle -- cleanAll` (cleans TS artifacts + kotlin artifacts in vsc)
3. Run `npm run gradle -- copyKotlinArtifacts` (copies server JAR + JS libs)
4. Run `npm install`
5. Run `npm run compile`
6. Run `npm run testAll` (includes unit, integ, and load tests)
7. Check `$LASTEXITCODE` after each npm command
8. Print clear success/failure message

**Dependencies**:
- Kotlin-MP must be built first (server JAR and JS libs must exist)

**Verification**:
- Script exits with code 0 on success
- Script exits with non-zero on any npm/compile/test failure
- All VSCode tests run (unit + integ + load)

---

### Phase 3: Create Root Orchestration Script

**Goal**: Orchestrate the full pre-release test suite with clear reporting

**File**: `${THORG_ROOT}/build_and_run_thorg_tests_on_windows_prior_to_release.ps1`

**Key Steps**:
1. Set `$ErrorActionPreference = "Stop"`
2. Validate running on Windows (`$env:OS -eq "Windows_NT"` or `$IsWindows`)
3. Validate THORG_ROOT is set or derive from script location
4. Print banner with clear indication of what's being run
5. Run kotlin-mp sub-script, track result
6. Run vscode sub-script, track result
7. Print summary table:
   - Kotlin-MP: PASSED/FAILED
   - VSCode: PASSED/FAILED
8. Exit with appropriate code (0 if all passed, 1 if any failed)

**Dependencies**: Both sub-scripts must exist

**Verification**:
- Script validates Windows environment
- Clear summary output at the end
- Exit code reflects overall success/failure

---

## 4. Technical Considerations

### Test Flag Mechanism (Kotlin-MP)

The Kotlin-MP codebase uses environment variables to control which tests run. From `integTest.kt`:

| Environment Variable | Purpose | Set To |
|---------------------|---------|--------|
| `ASGARD_RUN_INTEG_TESTS` | Enable integration tests | `true` |
| `ASGARD_RUN_LOAD_INTEG_TESTS` | Enable load tests | `true` |
| `ASGARD_RUN_PERCENTILE_LOAD_INTEG_TESTS` | Enable percentile load tests | `false` |
| `ASGARD_RUN_ENDURANCE_TESTS` | Enable endurance tests | `false` |

Tests check these at runtime via `isIntegTestEnabled()`, `isLoadTestEnabled()`, `isPercentileLoadTestEnabled()`, `isEnduranceTestEnabled()`.

### Error Handling Strategy

Follow existing patterns from `build.ps1` and `clean_hard.ps1`:

```powershell
# At script start
$ErrorActionPreference = "Stop"

# After each external command
& ./gradlew.ps1 build --parallel
if ($LASTEXITCODE -ne 0) {
    throw "Gradle build failed with exit code $LASTEXITCODE"
}
```

### Output Formatting

Use colored output for clarity (follow existing patterns):
- `Write-Host "..." -ForegroundColor Cyan` for section headers
- `Write-Host "..." -ForegroundColor Yellow` for progress
- `Write-Host "..." -ForegroundColor Green` for success
- `Write-Host "..." -ForegroundColor Red` for failure

---

## 5. Testing Strategy

### Manual Verification Checklist

1. **Kotlin-MP Script**:
   - [ ] Clean removes build artifacts
   - [ ] Build compiles all modules
   - [ ] Integration tests run
   - [ ] Load tests run
   - [ ] Percentile tests do NOT run (check console output for skip message)
   - [ ] Endurance tests do NOT run (check console output for skip message)

2. **VSCode Script**:
   - [ ] cleanAll removes dist directories
   - [ ] copyKotlinArtifacts copies server JAR and JS libs
   - [ ] npm install succeeds
   - [ ] compile succeeds
   - [ ] testAll runs unit, integ, and load tests

3. **Root Script**:
   - [ ] Windows check passes on Windows, fails gracefully on other OS
   - [ ] Summary table shows correct PASSED/FAILED status
   - [ ] Exit code is 0 when all pass, non-zero when any fail

### Edge Cases to Consider

- Script run from wrong directory (handle with clear error message)
- THORG_ROOT not set (derive from script location or fail clearly)
- Gradle daemon issues on Windows (consider `--no-daemon` flag)
- npm not in PATH (fail with clear error message)

---

## 6. File Locations Summary

| Script | Path |
|--------|------|
| Root orchestrator | `${THORG_ROOT}/build_and_run_thorg_tests_on_windows_prior_to_release.ps1` |
| Kotlin-MP sub-script | `${THORG_ROOT}/source/libraries/kotlin-mp/clean_build_test_for_windows_release.ps1` |
| VSCode sub-script | `${THORG_ROOT}/source/app/thorg-vscode/clean_build_test_for_windows_release.ps1` |

---

## 7. Open Questions / Decisions Needed

### Q1: Should we include `--no-daemon` for Gradle?
**Context**: The existing `build.ps1` for VSCode includes a `--no-daemon` flag in some places to prevent Jenkins hanging issues.
**Recommendation**: YES, include `--no-daemon` flag for the final gradle command to ensure clean exit. This prevents potential issues with the Gradle daemon holding file handles.

### Q2: Should the root script derive THORG_ROOT from its location?
**Context**: The root script sits at `${THORG_ROOT}/build_and_run_thorg_tests_on_windows_prior_to_release.ps1`.
**Recommendation**: YES, derive from script location if `$env:THORG_ROOT` is not set. This makes the script more portable and user-friendly.

### Q3: Should we add timing information?
**Context**: Pre-release testing can take significant time.
**Recommendation**: YES, add elapsed time for each phase and total. Helps identify performance regressions.

### Q4: Should we capture logs to files?
**Context**: Console output can be very long and scroll off screen.
**Recommendation**: DEFER for now. Keep it simple (Pareto). Users can redirect output if needed (`.\script.ps1 2>&1 | Tee-Object -FilePath log.txt`). Can add log capture in future iteration if needed.

---

## 8. Script Structure Templates

### Kotlin-MP Script Structure

```
1. Header comment with synopsis
2. $ErrorActionPreference = "Stop"
3. Set environment variables for test control
4. Print banner
5. Clean step
6. Build step (includes tests via './gradlew build --parallel')
7. Success message
```

### VSCode Script Structure

```
1. Header comment with synopsis
2. $ErrorActionPreference = "Stop"
3. Print banner
4. Clean step
5. Copy Kotlin artifacts step
6. npm install step
7. Compile step
8. Test step
9. Success message
```

### Root Script Structure

```
1. Header comment with synopsis
2. $ErrorActionPreference = "Stop"
3. Validate Windows
4. Resolve paths (THORG_ROOT, KOTLIN_MP_ROOT, VSCODE_ROOT)
5. Print banner with full run description
6. Invoke kotlin-mp script, capture result
7. Invoke vscode script, capture result
8. Print summary table
9. Exit with appropriate code
```

---

## 9. Alternatives Considered

### Alternative 1: Single Monolithic Script
**Rejected**: Would duplicate logic, harder to maintain, harder to run individual components.

### Alternative 2: Use Gradle for Everything
**Rejected**: VSCode already uses npm for its build/test system. Gradle just orchestrates npm calls. Keeping consistency with existing patterns.

### Alternative 3: Use Bash with WSL
**Rejected**: Adding WSL dependency is unnecessary complexity. PowerShell is native to Windows and already used for other scripts in the codebase.

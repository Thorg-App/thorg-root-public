# Linux Pre-Release Build Script - Implementation Plan (Revised)

## Feedback Response

### Response to Reviewer Feedback

| Feedback Point | Decision | Rationale |
|---------------|----------|-----------|
| **Over-Engineering: Too Many Implementation Files** | REJECTED | The reviewer was incorrect. The Windows scripts at `source/tools/windows-build-scripts/` use exactly the same `impl/` structure with 6 files (`_shared_utilities.ps1`, `run_kotlin_mp_tests.ps1`, `run_vscode_extension_tests.ps1`, `commit_release_build_log.ps1`, `write_test_summary.ps1`, `run_build_box_setup.ps1`). Additionally, the user explicitly requested "Split the script into multiple parts under .../impl/". This matches the established pattern. |
| **Duplicating Git Verification Logic** | ACCEPTED (partial) | Valid point. `verify_git_state.sh` can be removed as a separate file. The single function call `git.verify.clean_on_default_and_synced_with_origin "${THORG_ROOT}"` can be inlined in the orchestration script since it requires no additional wrapper logic. |
| **Missing Component-Level Release Scripts** | ACCEPTED | Valid point. Windows has `clean_build_test_for_windows_release.ps1` in both `kotlin-mp/` and `thorg-vscode/` directories. The plan should include creating equivalent Linux scripts in those directories. However, I will NOT follow the reviewer's suggestion to put ALL logic there - the Windows `run_kotlin_mp_tests.ps1` in `impl/` provides orchestration (timing, headers) and delegates to the component script. We follow that same pattern. |
| **Shared Utilities Overkill** | ACCEPTED (partial) | Valid point that the bash environment provides `echo.green`, `eai2`, `throw`, etc. However, we still need `_shared_utilities.sh` for functions NOT in the environment: `format_duration`, `print_banner`, `print_result_line`, `get_thorg_root_from_script_path`, `invoke_build_step`. Windows has these in `_shared_utilities.ps1` for the same reason. We will NOT duplicate existing shell environment functions. |
| **Build Log Path Complexity** | ACCEPTED (clarification) | The logic is complex but necessary for safe git operations. We keep it as a separate script (matches Windows pattern) and use the safe approach (verify sync instead of `git reset --hard`). |
| **CHROMIUM_BIN Question** | ACCEPTED | Will add Linux-specific Chrome/Chromium path detection in the component-level `clean_build_test_for_linux_release.sh`. |

### Revised File Structure

```
/usr/local/workplace/mirror/thorg-root-mirror-2/
|-- build_and_run_thorg_tests_on_linux_prior_to_release.sh   # Top-level entry point
|
|-- source/tools/linux-build-scripts/
|   |-- build_and_run_thorg_tests_on_linux_prior_to_release.sh   # Orchestration script
|   |-- impl/
|   |   |-- _shared_utilities.sh          # Utilities NOT in shell env
|   |   |-- run_kotlin_mp_tests.sh        # Delegates to component script
|   |   |-- run_vscode_extension_tests.sh # Delegates to component script
|   |   |-- commit_release_build_log.sh   # Build log commit
|   |   |-- write_test_summary.sh         # Final summary output
|   |
|   |-- build_log/
|       |-- build_log                     # Append-only log file
|
|-- source/libraries/kotlin-mp/
|   |-- clean_build_test_for_linux_release.sh  # NEW: Component-level script
|
|-- source/app/thorg-vscode/
    |-- clean_build_test_for_linux_release.sh  # NEW: Component-level script
```

**Changes from Original Plan:**
- Removed `verify_git_state.sh` (inlined in orchestration script)
- Added component-level scripts in `kotlin-mp/` and `thorg-vscode/` directories
- Total files: 9 (was 8, +2 component scripts, -1 verify_git_state)

---

## 1. Problem Understanding

### Goal
Create a Linux bash script system that runs comprehensive pre-release testing for Thorg on Linux, mirroring the Windows build script functionality but adapted for bash and Linux-specific concerns.

### Key Requirements
1. Top-level entry point at repository root for easy access
2. Modular orchestration script that delegates to implementation parts under `impl/`
3. Reuse existing shell infrastructure (eai2, ei2, throw, git.verify.*)
4. Run Kotlin-MP and VSCode tests with appropriate test flags
5. Log successful builds and commit the log
6. Component-level release scripts in `kotlin-mp/` and `thorg-vscode/` directories

### Constraints
- Must use existing bash functions from shell environment (eai2, ei2, throw, echo.green, etc.)
- Must follow Windows build script patterns exactly (same `impl/` structure)
- Must exclude endurance tests and percentile load tests (too time-consuming)
- Must verify git state before running tests

### Assumptions
- The shell environment is sourced (provides eai2, ei2, throw, echo.green, echo.dim, etc.)
- THORG_ROOT environment variable is available
- The existing gradlew, npm, and git commands work as expected

---

## 2. High-Level Architecture

### Data Flow

```
1. Top-level entry point (repo root)
       |
       v
2. Orchestration script (linux-build-scripts/)
       |
       +---> [inline] git.verify.clean_on_default_and_synced_with_origin
       |
       +---> run_kotlin_mp_tests.sh
       |         |
       |         +---> kotlin-mp/clean_build_test_for_linux_release.sh
       |
       +---> run_vscode_extension_tests.sh
       |         |
       |         +---> thorg-vscode/clean_build_test_for_linux_release.sh
       |
       +---> commit_release_build_log.sh (if all passed)
       |
       v
3. write_test_summary.sh (always runs)
```

---

## 3. Implementation Phases

### Phase 1: Shared Utilities (`impl/_shared_utilities.sh`)

**Goal**: Provide common functions NOT already available in the shell environment.

**Key Functions** (only those NOT in shell env):
1. `format_duration_seconds_to_hhmmss` - Converts seconds to HH:MM:SS format
2. `print_banner` - Prints prominent banners with consistent formatting
3. `print_result_line` - Prints component/result/duration in table format
4. `get_thorg_root_from_script_path` - Derives THORG_ROOT from script location by finding `thorg_root_marker`
5. `invoke_build_step` - Executes a build step with timing and result capture (returns via global vars)

**What we REUSE from shell environment** (NOT duplicated):
- `echo.green`, `echo.dim`, `print.dim` - colored output
- `eai2`, `ei2` - command execution with timing
- `throw` - error termination

**Dependencies**: None (foundational)

**Verification**:
- Source the file and verify functions are defined
- Test `format_duration_seconds_to_hhmmss` with known values (0, 60, 3661)

---

### Phase 2: Kotlin-MP Component Script (`kotlin-mp/clean_build_test_for_linux_release.sh`)

**Goal**: Self-contained script that performs clean build and tests for Kotlin-MP on Linux.

**Key Steps**:
1. Print banner header
2. Configure test environment variables:
   - `ASGARD_RUN_INTEG_TESTS=true`
   - `ASGARD_RUN_LOAD_INTEG_TESTS=true`
   - `ASGARD_RUN_PERCENTILE_LOAD_INTEG_TESTS=false`
   - `ASGARD_RUN_ENDURANCE_TESTS=false`
3. Set `THORG_KOTLIN_MP_ROOT` to current directory
4. Detect and set `CHROMIUM_BIN` for Karma browser tests (Linux paths: `/usr/bin/chromium`, `/usr/bin/google-chrome`, etc.)
5. Run: `./gradlew clean --no-daemon` (via eai2)
6. Run: `./gradlew build --parallel --no-daemon` (via eai2)
7. Print success/failure banner

**Design Decision**: Mirror `clean_build_test_for_windows_release.ps1` structure exactly but with Linux paths for Chrome detection.

**Dependencies**: Shell environment (eai2, throw)

---

### Phase 3: VSCode Component Script (`thorg-vscode/clean_build_test_for_linux_release.sh`)

**Goal**: Self-contained script that performs clean build and tests for VSCode extension on Linux.

**Key Steps**:
1. Print banner header
2. Run: `node gradle.js cleanAll` (via eai2)
3. Run: `node gradle.js copyKotlinArtifacts` (via eai2)
4. Run: `npm install` (via eai2)
5. Run: `npm run compile` (via eai2)
6. Run: `npm run testAll` (via eai2)
7. Run: `node gradle.js --stop` (cleanup, ignore errors via `|| true`)
8. Print success/failure banner

**Design Decision**: Mirror Windows script steps. Use `|| true` for cleanup step to prevent failure from blocking.

**Dependencies**: Shell environment (eai2)

---

### Phase 4: Run Kotlin-MP Tests (`impl/run_kotlin_mp_tests.sh`)

**Goal**: Orchestration wrapper that delegates to component script with timing.

**Key Steps**:
1. Source shared utilities
2. Print section header: "STEP 1: Kotlin-MP"
3. Calculate kotlin-mp directory path
4. Use `invoke_build_step` to run `clean_build_test_for_linux_release.sh` with timing capture
5. On failure: print failure banner, exit 1
6. On success: print success message with duration

**Design Decision**: This script provides orchestration context (step numbering, timing) while the component script does the actual work. Matches Windows `run_kotlin_mp_tests.ps1` pattern.

**Dependencies**: Phase 1, Phase 2

---

### Phase 5: Run VSCode Extension Tests (`impl/run_vscode_extension_tests.sh`)

**Goal**: Orchestration wrapper that delegates to component script with timing.

**Key Steps**:
1. Source shared utilities
2. Print section header: "STEP 2: VSCode Extension"
3. Calculate thorg-vscode directory path
4. Use `invoke_build_step` to run `clean_build_test_for_linux_release.sh` with timing capture
5. On failure: print failure banner, exit 1
6. On success: print success message with duration

**Dependencies**: Phase 1, Phase 3

---

### Phase 6: Commit Release Build Log (`impl/commit_release_build_log.sh`)

**Goal**: Append build results to log file and commit to git.

**Parameters** (via command-line args):
- `--kotlin-mp-result`, `--kotlin-mp-duration`
- `--vscode-result`, `--vscode-duration`
- `--overall-duration`

**Key Steps**:
1. Source shared utilities
2. Parse command-line arguments
3. Get short commit hash (15 chars)
4. Store original branch for restoration on failure
5. Create release branch: `<hash>_linux_release`
6. Format log entry: `YYYY-MM-DD HH:MM:SS | <commit_hash> | KotlinMP:PASSED(HH:MM:SS) VSCode:PASSED(HH:MM:SS) | Total: HH:MM:SS`
7. Append to `build_log/build_log`
8. Git add, commit
9. Fetch origin/master
10. Verify local master matches origin/master (safety check, no `git reset --hard`)
11. Checkout master, merge release branch
12. Push to origin/master
13. Delete release branch
14. On failure: restore original branch, log warning (don't fail overall since tests passed)

**Design Decision**:
- Use separate build_log for Linux (`linux-build-scripts/build_log/build_log`) to avoid merge conflicts with Windows
- No "Setup" result in log format (Linux doesn't have build box setup step)

**Dependencies**: Phase 1

---

### Phase 7: Write Test Summary (`impl/write_test_summary.sh`)

**Goal**: Display formatted summary of all test results.

**Parameters** (via command-line args):
- `--kotlin-mp-result`, `--kotlin-mp-duration`
- `--vscode-result`, `--vscode-duration`
- `--overall-duration`

**Key Steps**:
1. Source shared utilities
2. Parse command-line arguments
3. Print banner: "TEST RESULTS SUMMARY"
4. Print table header
5. Print result lines for each component using `print_result_line`
6. Print total duration
7. Determine overall pass/fail
8. Print final verdict banner (green PASSED or red FAILED)
9. Exit with appropriate code (0 if all passed, 1 otherwise)

**Dependencies**: Phase 1

---

### Phase 8: Orchestration Script (`linux-build-scripts/build_and_run_thorg_tests_on_linux_prior_to_release.sh`)

**Goal**: Tie all implementation parts together.

**Key Steps**:
1. Source shared utilities
2. Print banner: "THORG LINUX PRE-RELEASE TEST SUITE"
3. Validate THORG_ROOT is set (or derive from script path)
4. Print info: what tests will run
5. Track overall start time
6. **Git Verification** (inline, not separate script):
   - Print section header
   - Call `git.verify.clean_on_default_and_synced_with_origin "${THORG_ROOT}"`
   - On failure: print error, exit 1
7. **Kotlin-MP Tests**:
   - Execute `impl/run_kotlin_mp_tests.sh`
   - Capture result and duration
   - On failure: write summary, exit 1
8. **VSCode Extension Tests**:
   - Execute `impl/run_vscode_extension_tests.sh`
   - Capture result and duration
   - On failure: write summary, exit 1
9. Calculate overall duration
10. If all passed: execute `impl/commit_release_build_log.sh`
11. Execute `impl/write_test_summary.sh` (always)
12. Exit with final status

**Design Decision**: Git verification is inlined because it's a single function call with no need for separate timing/reporting.

**Dependencies**: All previous phases

---

### Phase 9: Top-Level Entry Point

**Goal**: Provide convenient entry point at repository root.

**File**: `build_and_run_thorg_tests_on_linux_prior_to_release.sh` at repo root

**Key Steps**:
1. Determine THORG_ROOT from script location using `get_thorg_root_from_script_path`
2. Export `THORG_ROOT`
3. Delegate to `source/tools/linux-build-scripts/build_and_run_thorg_tests_on_linux_prior_to_release.sh`

**Dependencies**: Phase 8

---

## 4. Technical Considerations

### Error Handling Strategy
- Use `set -e` for early exit on errors
- Use `set -o pipefail` for pipeline error detection
- Use existing `throw` function for explicit error termination
- Capture exit codes explicitly for step tracking
- Use trap for cleanup in commit_release_build_log.sh

### Timing Implementation
```bash
# Start timer
local start_time
start_time=$(date +%s)

# ... execute work ...

# Calculate duration
local end_time duration
end_time=$(date +%s)
duration=$((end_time - start_time))

# Format for display
formatted=$(format_duration_seconds_to_hhmmss "$duration")
```

### Chrome/Chromium Detection for Linux
```bash
# Linux Chrome paths (in order of preference)
local chrome_paths=(
    "/usr/bin/chromium"
    "/usr/bin/chromium-browser"
    "/usr/bin/google-chrome"
    "/usr/bin/google-chrome-stable"
    "/snap/bin/chromium"
)

for path in "${chrome_paths[@]}"; do
    if [[ -x "$path" ]]; then
        export CHROMIUM_BIN="$path"
        export CHROME_BIN="$path"
        break
    fi
done
```

### Build Log Entry Format (Linux version)
```
YYYY-MM-DD HH:MM:SS | <15-char-hash> | KotlinMP:PASSED(00:15:30) VSCode:PASSED(00:05:20) | Total: 00:20:55
```

Note: No "Setup" field since Linux doesn't have build box setup step.

---

## 5. Testing Strategy

### Key Scenarios to Test
1. **Clean run on valid state** - All tests pass, log committed
2. **Dirty git state** - Fails at git verification step
3. **Wrong branch** - Fails at git verification step
4. **Kotlin-MP test failure** - Fails at Kotlin-MP step, shows summary
5. **VSCode test failure** - Fails at VSCode step, shows summary
6. **Build log commit failure** - Logs warning but does not fail overall

### Integration Points
- Git operations (verify, branch, commit, merge, push)
- Gradle operations (clean, build)
- NPM operations (install, compile, testAll)
- Shell environment functions (eai2, ei2, throw, echo.green, git.verify.*)

### Edge Cases
- Script run from different directories (should work due to THORG_ROOT)
- Missing shell environment functions (should fail fast with clear error)
- Chrome not installed (should fail with helpful error message)
- Interrupted run (cleanup handled by git trap)

---

## 6. Open Questions / Decisions Needed

### Resolved Questions

1. **Build Box Setup Step**: SKIP for Linux. The shell environment (eai2, ei2, throw) implies a properly configured environment. Can be added later if needed.

2. **CHROMIUM_BIN**: INCLUDE Linux-specific Chrome detection in `clean_build_test_for_linux_release.sh` with multiple paths.

3. **Build Log Path**: USE SEPARATE log at `source/tools/linux-build-scripts/build_log/build_log` to avoid merge conflicts.

4. **asgard.say Integration**: DEFER - nice-to-have but not critical for initial implementation.

---

## 7. Summary

This revised plan creates a modular bash script system that:

1. **Mirrors Windows structure exactly**: Same `impl/` directory with equivalent scripts
2. **Reuses shell environment**: Uses existing eai2, ei2, throw, echo.green - no duplication
3. **Adds component scripts**: New `clean_build_test_for_linux_release.sh` in kotlin-mp and thorg-vscode directories
4. **Simplifies where appropriate**: Git verification inlined (single function call)
5. **Handles Linux specifics**: Chrome path detection for Karma tests

**Total files to create: 9**
- 1 top-level entry point
- 1 orchestration script
- 5 impl/ files (_shared_utilities, run_kotlin_mp_tests, run_vscode_extension_tests, commit_release_build_log, write_test_summary)
- 2 component-level scripts (kotlin-mp, thorg-vscode)

---

## 8. Ready for Implementation

This plan is ready for implementation. The structure mirrors the Windows build scripts exactly while adapting appropriately for Linux/bash conventions and leveraging the existing shell environment functions.

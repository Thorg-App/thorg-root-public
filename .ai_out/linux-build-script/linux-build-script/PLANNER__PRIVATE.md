# Planner Private State - Linux Build Script (Iteration 1)

## Context Gathered

### Existing Infrastructure Analyzed
- Windows build scripts at `/usr/local/workplace/mirror/thorg-root-mirror-2/source/tools/windows-build-scripts/`
- Shell functions available: eai2, ei2, throw, git.verify.clean_on_default_and_synced_with_origin
- Echo functions: echo.green, echo.dim, print.dim
- Environment variables: ASGARD_RUN_INTEG_TESTS, ASGARD_RUN_LOAD_INTEG_TESTS, ASGARD_RUN_PERCENTILE_LOAD_INTEG_TESTS, ASGARD_RUN_ENDURANCE_TESTS

### Windows Script Structure (Reference)
```
windows-build-scripts/
|-- build_and_run_thorg_tests_on_windows_prior_to_release.ps1 (orchestration)
|-- impl/
    |-- _shared_utilities.ps1
    |-- run_build_box_setup.ps1
    |-- run_kotlin_mp_tests.ps1
    |-- run_vscode_extension_tests.ps1
    |-- commit_release_build_log.ps1
    |-- write_test_summary.ps1
|-- build_log/
    |-- build_log
```

### Component-Level Scripts (Reference)
```
source/libraries/kotlin-mp/clean_build_test_for_windows_release.ps1
source/app/thorg-vscode/clean_build_test_for_windows_release.ps1
```

## Response to Reviewer Feedback

### Reviewer Was INCORRECT About

1. **"Over-engineering: Too Many Implementation Files"**
   - The reviewer did NOT check the Windows scripts
   - Windows uses EXACTLY the same `impl/` structure with 6 files
   - User EXPLICITLY requested "Split the script into multiple parts under .../impl/"
   - Decision: REJECTED - keep impl/ structure

2. **"Should delegate to component scripts only"**
   - Windows `run_kotlin_mp_tests.ps1` DOES delegate to component script
   - But it ALSO provides orchestration context (timing, headers)
   - Decision: REJECTED - keep wrapper scripts

### Reviewer Was CORRECT About

1. **"Duplicating Git Verification Logic"**
   - `verify_git_state.sh` unnecessary for single function call
   - Decision: ACCEPTED - inline in orchestration script

2. **"Missing Component-Level Release Scripts"**
   - Windows has `clean_build_test_for_windows_release.ps1` in component dirs
   - Decision: ACCEPTED - add to plan

3. **"Shared Utilities Overkill"**
   - Should not duplicate echo.green, eai2, throw
   - Decision: ACCEPTED - only include truly new functions

4. **"CHROMIUM_BIN Question"**
   - Valid concern for Linux Karma tests
   - Decision: ACCEPTED - include Linux Chrome detection

## Changes Made in Revision

1. Removed `verify_git_state.sh` (inlined)
2. Added component-level scripts to file list
3. Clarified shell env functions vs new functions
4. Added Chrome/Chromium detection for Linux
5. Added explicit feedback response table

## Implementation Order (Recommended)

1. `impl/_shared_utilities.sh` - foundational
2. `kotlin-mp/clean_build_test_for_linux_release.sh` - can test independently
3. `thorg-vscode/clean_build_test_for_linux_release.sh` - can test independently
4. `impl/run_kotlin_mp_tests.sh` - depends on 1, 2
5. `impl/run_vscode_extension_tests.sh` - depends on 1, 3
6. `impl/commit_release_build_log.sh` - depends on 1
7. `impl/write_test_summary.sh` - depends on 1
8. Orchestration script - depends on all above
9. Top-level entry point - depends on 8

## Technical Notes

### eai2 vs ei2 Usage
- `eai2`: Announces command, shows timing, suitable for main steps
- `ei2`: Silent execution with error handling, suitable for helper commands

### throw Function
- Interrupts script with error message
- Used for unrecoverable errors

### git.verify.clean_on_default_and_synced_with_origin
- Takes directory as argument
- Checks: clean, on default branch, fetches origin, verifies same commit as origin

### Timing in Bash
```bash
start_time=$(date +%s)
# ... work ...
end_time=$(date +%s)
duration=$((end_time - start_time))
# Format: printf '%02d:%02d:%02d' $((duration/3600)) $(((duration%3600)/60)) $((duration%60))
```

### Chrome Paths for Linux
```bash
chrome_paths=(
    "/usr/bin/chromium"
    "/usr/bin/chromium-browser"
    "/usr/bin/google-chrome"
    "/usr/bin/google-chrome-stable"
    "/snap/bin/chromium"
)
```

## Risks

1. **Chrome not installed**: Script will fail with helpful message
2. **Shell env not sourced**: Need detection and fast fail
3. **Git operations complexity**: Needs careful testing

## Status

**READY FOR IMPLEMENTATION APPROVAL**

Total files: 9
- 1 top-level entry point
- 1 orchestration script
- 5 impl/ files
- 2 component-level scripts

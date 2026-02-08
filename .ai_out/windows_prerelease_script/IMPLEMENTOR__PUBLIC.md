# Windows Pre-Release Script - Implementation Notes

## Files Created

| File | Purpose |
|------|---------|
| `${THORG_ROOT}/build_and_run_thorg_tests_on_windows_prior_to_release.ps1` | Root orchestration script |
| `${THORG_KOTLIN_MP_ROOT}/clean_build_test_for_windows_release.ps1` | Kotlin-MP sub-script |
| `${THORG_VSCODE_ROOT}/clean_build_test_for_windows_release.ps1` | VSCode extension sub-script |

## Implementation Decisions

### Pattern Matching
- Followed existing `build.ps1` patterns for VSCode (using `node gradle.js` commands)
- Followed existing `build_integ_only_no_load_tests.ps1` pattern for Kotlin-MP (using `./gradlew`)

### Environment Variables (Kotlin-MP)
- `ASGARD_RUN_INTEG_TESTS=true` - Enable integration tests
- `ASGARD_RUN_LOAD_INTEG_TESTS=true` - Enable load integration tests
- `ASGARD_RUN_PERCENTILE_LOAD_INTEG_TESTS=false` - Excluded (too time-consuming)
- `ASGARD_RUN_ENDURANCE_TESTS=false` - Excluded (too time-consuming)

### Script Features
- Windows-only validation at orchestration level
- Timing information for each component
- Summary table with PASSED/FAILED status
- Clean exit codes (0=success, 1=failure)
- Uses `--no-daemon` flag for Gradle in Kotlin-MP to ensure clean exit

### Color Coding
- Cyan: Headers/banners
- Yellow: Progress/steps
- Green: Success messages
- Red: Failure messages
- Gray: Informational/excluded items

## Usage

Run from repository root on Windows:
```powershell
./build_and_run_thorg_tests_on_windows_prior_to_release.ps1
```

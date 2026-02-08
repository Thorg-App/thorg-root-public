# Plan Review: Windows Pre-Release PowerShell Script

## Executive Summary

The plan is well-structured, follows existing codebase patterns, and correctly identifies the test control mechanism via environment variables. The three-script architecture (root + 2 sub-scripts) provides good modularity. However, there is one **critical issue** with the Gradle command that must be fixed before implementation, and a few minor improvements are recommended.

## Critical Issues (BLOCKERS)

### Issue 1: Incorrect Gradle Command for Kotlin-MP

- **Issue**: The plan proposes using `./gradlew.ps1 build --parallel` but the existing pattern uses `./gradlew build --parallel` (without `.ps1` suffix). The `gradlew.ps1` script is the wrapper that calls `gradlew` or `gradlew.bat`.

- **Evidence**: Looking at `/source/libraries/kotlin-mp/build_integ_only_no_load_tests.ps1`:
  ```powershell
  $env:ASGARD_RUN_INTEG_TESTS = "true"
  ./gradlew build --parallel
  ```

- **Impact**: Using `./gradlew.ps1` directly may work, but it deviates from the existing pattern without justification.

- **Recommendation**: Use `./gradlew` (or `./gradlew.bat` explicitly for Windows) to match existing patterns. Verify which form works correctly in PowerShell on Windows.

## Major Concerns

### Concern 1: Missing `--no-daemon` Flag Consistency

- **Description**: Plan mentions Q1 about `--no-daemon` but doesn't definitively include it in the script templates (Section 8).

- **Why**: The existing `build.ps1` uses `--no-daemon` on the final gradle command to prevent Jenkins hanging. For a pre-release script that might run on CI, this is important.

- **Suggestion**: Include `--no-daemon` in the Kotlin-MP script's final gradle command to ensure clean exit, matching the pattern from `build.ps1`:
  ```powershell
  & ./gradlew build --parallel --no-daemon
  ```

### Concern 2: Redundant Clean + Build Separation

- **Description**: The plan shows separate `./gradlew clean` and `./gradlew build --parallel` steps.

- **Why**: Running `./gradlew clean build --parallel` in a single command is more efficient (single Gradle startup) and follows Gradle best practices. The plan mentions `./gradlew clean` then `./gradlew build` as separate steps.

- **Suggestion**: Combine into single command: `./gradlew clean build --parallel --no-daemon`

### Concern 3: VSCode Script Uses `node gradle.js` Pattern

- **Description**: The plan proposes `npm run gradle -- cleanAll` but the existing `build.ps1` uses `node gradle.js buildAndTest` directly.

- **Evidence**: From `/source/app/thorg-vscode/build.ps1`:
  ```powershell
  & node gradle.js buildAndTest
  ```

- **Why**: Consistency with existing patterns. Both approaches work, but direct `node gradle.js` avoids an npm layer.

- **Suggestion**: Consider using `node gradle.js cleanAll` and `node gradle.js copyKotlinArtifacts` for consistency with `build.ps1`.

## Simplification Opportunities (PARETO)

### Opportunity 1: Combine Clean Into Build Command

- **Current**: Two separate Gradle invocations (clean, then build)
- **Simpler**: Single `./gradlew clean build --parallel --no-daemon`
- **Value**: Faster execution (single JVM startup), simpler script, matches Gradle idioms

### Opportunity 2: Consider Skipping Redundant npm install

- **Current**: Explicit `npm install` step
- **Simpler**: If `npm run compile` handles missing deps (via npm lifecycle), this might be redundant
- **Value**: Faster builds if deps already present
- **Note**: Keep if fresh build is required for pre-release

## Minor Suggestions

1. **Q3 (Timing)**: Including elapsed time is a good idea for pre-release testing. Recommend implementing with PowerShell's `Measure-Command` or simple `[DateTime]::Now` tracking.

2. **Summary Table Format**: Consider using fixed-width columns for cleaner console output:
   ```
   +--------------+--------+
   | Component    | Status |
   +--------------+--------+
   | Kotlin-MP    | PASSED |
   | VSCode       | PASSED |
   +--------------+--------+
   ```

3. **Environment Variable Verification**: The plan correctly lists all 4 environment variables for test control. The variable names match the actual code in `/source/libraries/kotlin-mp/asgardTestTools/src/jvmMain/kotlin/com/asgard/testTools/integTest.kt`.

4. **Script Location**: File locations are sensible and follow existing patterns (scripts in component roots).

## Strengths

1. **Correct Test Flag Mechanism**: The plan accurately identifies all 4 environment variables for controlling test types:
   - `ASGARD_RUN_INTEG_TESTS`
   - `ASGARD_RUN_LOAD_INTEG_TESTS`
   - `ASGARD_RUN_PERCENTILE_LOAD_INTEG_TESTS`
   - `ASGARD_RUN_ENDURANCE_TESTS`

2. **Follows Existing Patterns**: Error handling with `$ErrorActionPreference = "Stop"` and `$LASTEXITCODE` checking matches `build.ps1` and `clean_hard.ps1`.

3. **Good Modularity**: Three-script design with clear responsibilities. Each component can be run independently for debugging.

4. **Thorough Manual Verification Checklist**: Section 5 provides a solid testing plan.

5. **Clear Alternatives Analysis**: Section 9 shows good decision-making about why PowerShell was chosen over Bash/WSL.

6. **PARETO Alignment**: Decision to defer log capture (Q4) shows appropriate simplicity focus.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Required Changes Before Implementation

1. **Fix Gradle wrapper usage**: Verify and document the correct invocation (`./gradlew` vs `./gradlew.ps1`) for Windows PowerShell.

2. **Add `--no-daemon` flag** to the final Gradle command in Kotlin-MP script.

3. **Decide on VSCode gradle invocation pattern**: Use `node gradle.js` directly (like `build.ps1`) OR `npm run gradle --` (plan proposal). Pick one and be consistent.

### Optional Improvements

- Combine `clean` and `build` into single Gradle invocation
- Add timing information (recommended for pre-release)

---

**Reviewer**: Claude Plan Reviewer
**Date**: 2026-01-18

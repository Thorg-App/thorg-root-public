# Plan Review - Private Notes

## Review Methodology

I reviewed the plan against:
1. Existing PowerShell scripts in the codebase
2. The actual test control mechanism in `integTest.kt`
3. Build commands in `package.json` for VSCode
4. Existing patterns in `build.ps1` and `clean_hard.ps1`

## Key Files Referenced

- `/source/libraries/kotlin-mp/build_integ_only_no_load_tests.ps1` - Existing example of setting env vars and running gradle
- `/source/app/thorg-vscode/build.ps1` - Existing VSCode build script (good pattern to follow)
- `/source/tools/jenkins_windows/pipeline/clean_hard.ps1` - Example of robust PS1 error handling
- `/source/libraries/kotlin-mp/asgardTestTools/src/jvmMain/kotlin/com/asgard/testTools/integTest.kt` - Actual env var checking code
- `/source/app/thorg-vscode/package.json` - npm scripts for VSCode

## Environment Variables Confirmed

From `integTest.kt` lines 53-64:
- `ASGARD_RUN_PERCENTILE_LOAD_INTEG_TESTS` -> `isPercentileLoadTestEnabled()`
- `ASGARD_RUN_ENDURANCE_TESTS` -> `isEnduranceTestEnabled()`

From earlier in the file (based on grep results):
- `ASGARD_RUN_INTEG_TESTS` -> `isIntegTestEnabled()`
- `ASGARD_RUN_LOAD_INTEG_TESTS` -> `isLoadTestEnabled()`

The plan correctly identifies all four.

## Gradle Wrapper Investigation

The existing `build_integ_only_no_load_tests.ps1` uses:
```powershell
./gradlew build --parallel
```

Not `./gradlew.ps1`. This is important - `gradlew.ps1` is meant to be the cross-platform wrapper, but on Windows within PowerShell, calling `./gradlew` should work if there's a `gradlew.bat` (which there typically is in Gradle projects).

Need to verify: Does `./gradlew` work in PowerShell on Windows? Or does it need `./gradlew.bat`?

Looking at the existing script, it seems `./gradlew` works, so the plan's use of `./gradlew.ps1` is actually deviating from the existing pattern.

## npm vs node gradle.js

The `build.ps1` uses:
```powershell
& node gradle.js buildAndTest
```

The plan proposes:
```powershell
npm run gradle -- cleanAll
```

Both work. `npm run gradle` is defined as `node gradle.js` in package.json. The direct `node gradle.js` approach avoids npm overhead but both are functionally equivalent.

For consistency with the existing `build.ps1`, I'd recommend `node gradle.js` directly.

## Risk Assessment

Low risk overall. This is a relatively straightforward scripting task that:
1. Uses existing patterns
2. Has clear success criteria
3. Doesn't touch production code

Main risk is incorrect gradle/npm invocations that would cause build failures, which would be caught immediately during manual testing.

## Questions for Follow-up

1. Should the scripts be added to Jenkins pipeline? (Not covered in plan)
2. Is there a need for VS Code load test exclusion similar to kotlin-mp's percentile/endurance exclusion?

## Verdict Rationale

APPROVED WITH MINOR REVISIONS because:
- The overall architecture is sound
- The test control mechanism is correctly identified
- Minor fixes needed for gradle invocation consistency
- These are easy fixes that don't change the fundamental approach

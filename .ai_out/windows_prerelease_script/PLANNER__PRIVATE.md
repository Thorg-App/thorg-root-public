# Private Planning Notes: Windows Pre-Release PowerShell Script

## Research Summary

### Existing PowerShell Patterns Found

1. **`build.ps1` (VSCode)** - Good reference for:
   - Step numbering format: `[1/4] Description...`
   - Error handling with `$LASTEXITCODE`
   - Banner output with `Write-Host` and colors
   - Explicit `exit 0` at end
   - Flushing console streams at end

2. **`clean_hard.ps1` (Jenkins)** - Good reference for:
   - Helper functions (`Write-Step`, `Remove-DirectoryIfExists`)
   - Parameter handling with defaults
   - Validation of required paths
   - Disk space checking (not needed for this feature but good pattern)

3. **`build_integ_only_no_load_tests.ps1` (Kotlin-MP)** - Shows:
   - Simple environment variable setting
   - Direct gradle call pattern

### Test Control Mechanism (Deep Dive)

From `asgardTestTools/src/jvmMain/kotlin/com/asgard/testTools/integTest.kt`:

```kotlin
fun isPercentileLoadTestEnabled(): Boolean =
  isIntegLikeEnvVariableEnabled(
    "ASGARD_RUN_PERCENTILE_LOAD_INTEG_TESTS",
    ...
  )

fun isEnduranceTestEnabled(): Boolean =
  isIntegLikeEnvVariableEnabled(
    "ASGARD_RUN_ENDURANCE_TESTS",
    ...
  )
```

The functions check if env var equals the string `"true"`. Setting to `"false"` (or not setting) will disable.

### Build Commands Discovered

**Kotlin-MP**:
- Clean: `./gradlew clean`
- Build with tests: `./gradlew build --parallel`
- Build libs only: `./gradlew buildLibs`
- Skip tests: `./gradlew buildKotlinMpSkipTests`

**VSCode**:
- Clean: `npm run gradle -- cleanAll` (calls Gradle task that cleans TS + Kotlin artifacts)
- Copy artifacts: `npm run gradle -- copyKotlinArtifacts`
- Install: `npm install`
- Compile: `npm run compile`
- Tests without load: `npm run test_WithoutLoad`
- All tests: `npm run testAll`

### Key Files Referenced

| File | Purpose |
|------|---------|
| `/source/libraries/kotlin-mp/asgardTestTools/src/jvmMain/kotlin/com/asgard/testTools/integTest.kt` | Test flag functions |
| `/source/libraries/kotlin-mp/release.sh` | Shows full release test config |
| `/source/libraries/kotlin-mp/build_integ_only_no_load_tests.ps1` | Existing PS1 pattern |
| `/source/app/thorg-vscode/build.ps1` | Best PS1 pattern reference |
| `/source/app/thorg-vscode/build.gradle.kts` | VSCode gradle tasks |
| `/source/app/thorg-vscode/package.json` | npm scripts |
| `/source/tools/jenkins_windows/pipeline/clean_hard.ps1` | Advanced PS1 patterns |

## Complexity Assessment

**Overall Complexity**: LOW-MEDIUM

- Most of the work is orchestration
- Build systems already exist (Gradle, npm)
- Test control mechanism exists (env variables)
- Just need to wire things together correctly

**ROI Assessment**: HIGH

- Enables proper Windows testing before releases
- Catches Windows-specific issues early
- Standardizes release testing process

## Potential Issues to Watch

1. **Gradle Daemon on Windows**: May hold file locks. Consider `--no-daemon`.

2. **Console Output Volume**: Gradle and npm produce lots of output. May want to consider log files in future iteration.

3. **Environment Variable Scoping**: In PowerShell, `$env:VAR = "value"` sets for current process and children. Should work correctly.

4. **Path Separators**: PowerShell handles both `/` and `\` on Windows, but be consistent.

5. **Working Directory**: Scripts will use relative paths from their location. Need to ensure `Set-Location` or explicit paths.

## Decision Log

| Decision | Rationale |
|----------|-----------|
| Use `./gradlew build` not `./gradlew buildLibs` for kotlin-mp | `build` includes tests, `buildLibs` doesn't run tests |
| Set env vars to `"false"` string for disabled tests | Consistent with how existing bash scripts do it |
| Use `npm run testAll` for VSCode | Includes load tests which we want |
| Three separate scripts (not one) | SRP, can run individually, clearer ownership |
| Derive THORG_ROOT from script location | More user-friendly, less setup required |
| Include timing | Useful for performance tracking |

## Implementation Order

1. Kotlin-MP script (standalone, no dependencies)
2. VSCode script (depends on kotlin-mp artifacts, but script itself is independent)
3. Root orchestrator (combines both)

## Notes for Implementor

- Look at `/source/app/thorg-vscode/build.ps1` as the primary style guide
- The `[Console]::Out.Flush()` and `[Console]::Error.Flush()` at end is a good pattern
- PowerShell `try/catch` can be used for complex error handling if needed
- For simple commands, `if ($LASTEXITCODE -ne 0) { throw ... }` is sufficient

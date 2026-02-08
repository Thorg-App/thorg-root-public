# Sanity Check Implementation - PRIVATE (Internal State)

## Implementation Status: COMPLETED

## Tasks Completed

1. [x] Added Gradle tasks to build.gradle.kts:
   - `validateKotlinJsLibsPresent`
   - `validateDevCliJarPresent`
   - `runShallowCheckTests`
   - `sanityCheck`

2. [x] Added npm script `integtest:sanity` to package.json

3. [x] Created `sanity_check.sh` shell wrapper

4. [x] Created `sanity_check.ps1` PowerShell wrapper

5. [x] Tested implementation - all tasks pass

## Key Implementation Notes

### Vitest Filter Issue

The plan and reviewer recommended using `--include '**/ThorgServerClient.shallowcheck.integtest.ts'` but this flag does not exist in vitest. Instead, used positional filter:

```
vitest run -c thorg-core-ts/vitest.integtest.config.mts shallowcheck
```

This filters by filename substring and is equally robust - if the file is renamed/deleted, the test will fail with "No test files found" rather than silently passing.

### DevCli Inclusion Decision

The reviewer suggested removing DevCli validation since shallow check tests don't directly require it. However, the user explicitly requested DevCli validation to ensure "integ tests can set up the server if needed." I included it as a pure validation (no auto-build) to keep sanity check fast while meeting the user's requirement.

### Gradle Task Ordering

Used `mustRunAfter` to ensure validation tasks run before `runShallowCheckTests`:

```kotlin
tasks.named("runShallowCheckTests").get().mustRunAfter(
    "validateServerJarIsPresent",
    "validateKotlinJsLibsPresent",
    "validateDevCliJarPresent"
)
```

This ensures we fail fast on missing artifacts before attempting to run tests.

## Files Modified

| File | Changes |
|------|---------|
| `build.gradle.kts` | Added 4 new tasks at end of file |
| `package.json` | Added 1 npm script |

## Files Created

| File | Purpose |
|------|---------|
| `sanity_check.sh` | Bash wrapper (Linux/Mac) |
| `sanity_check.ps1` | PowerShell wrapper (Windows) |

## Test Results

```
BUILD SUCCESSFUL in 4s
5 actionable tasks: 5 executed
```

All 5 shallow check tests pass:
- ThorgServerClient.shallowcheck.integtest.ts (5 tests)

## Future Considerations

1. Could add `--auto-fix` flag to trigger `copyKotlinArtifacts` when artifacts missing
2. Could add sanity check to CI pipeline as pre-check before full tests
3. Could extend shallow check tests to cover more critical paths

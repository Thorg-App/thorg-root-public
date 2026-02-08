# DRY_FIXER - Private Analysis

## Files Analyzed

1. `build.gradle.kts` (lines 654-777) - Sanity check Gradle tasks
2. `sanity_check.sh` - Bash wrapper
3. `sanity_check.ps1` - PowerShell wrapper
4. `package.json` - Added npm script line

## Detailed Analysis

### 1. Gradle Validation Tasks Pattern

**Observation:** Three validation tasks follow a similar pattern:
- `validateServerJarIsPresent`
- `validateKotlinJsLibsPresent`
- `validateDevCliJarPresent`

**Pattern:**
```kotlin
tasks.register("validateXxx") {
    // Capture paths at configuration time
    val xxxPath = File(projectDir, "...")

    doLast {
        if (!xxxPath.exists()) {
            throw GradleException("""Error: ... not found ... Resolution: ...""")
        }
        println("Message")
    }
}
```

**Question: Is this knowledge duplication?**
- Different paths: YES (distinct knowledge)
- Different resolution instructions: YES (distinct knowledge)
- Different validation logic: validateKotlinJsLibsPresent checks 4 items, others check 1

**Answer: NO** - The tasks validate different artifacts with different remediation steps. If one changes (e.g., new file added to Kotlin libs check), the others should NOT change. This is code that looks similar but represents DIFFERENT knowledge.

### 2. validateKotlinJsLibsPresent Internal Structure

**Observation:** 4 similar file/directory checks:
```kotlin
if (!coreSharedPackageJson.exists()) {
    missingItems.add("kotlin-libs/thorgCoreShared/package.json")
}
if (!coreNodeJSPackageJson.exists()) {
    missingItems.add("kotlin-libs/thorgCoreNodeJS/package.json")
}
// ... 2 more for kotlin directories
```

**Question: Should this be abstracted?**
- Could use a list of paths and iterate
- Would reduce 16 lines to ~5 lines

**Answer: NO (for now)** - The current implementation is:
1. Clear and explicit
2. Easy to debug
3. Only 4 checks total
4. The implementation is small (~40 lines)

Abstracting would add complexity (helper functions, data classes) for minimal benefit. The 80/20 rule suggests leaving this as-is.

### 3. Shell Wrapper Scripts

**Observation:** Both scripts have duplicated header comments:
```
# Validates:
# - Server JAR is present
# - Kotlin JS libs are present
# - DevCli JAR is present
# - Basic server client functionality works
```

**Question: Is this knowledge duplication?**
- The authoritative source is the Gradle task's KDoc
- These are just convenience comments for developers

**Answer: BORDERLINE** - This is documentation duplication, not code duplication. The shell scripts are platform-specific by necessity. The comments help developers understand what the scripts do without reading Gradle code.

**Risk:** Comments could drift from the actual implementation.
**Mitigation:** Keep comments minimal (which they already are).

### 4. Error Message Format Consistency

**Observation:** All error messages follow:
```
Error: [description]
Resolution: [commands to fix]
```

**Question: Is this a DRY issue?**

**Answer: NO** - This is GOOD design (consistency), not duplication. Each message contains unique content appropriate to that specific failure mode.

## Decision Matrix

| Area | Similar Code? | Same Knowledge? | Should Refactor? |
|------|---------------|-----------------|------------------|
| 3 validation tasks | Yes | No (different artifacts) | No |
| Kotlin libs 4 checks | Yes | Partially (same validation approach) | No - too small |
| Shell wrapper comments | Yes | Yes | No - acceptable for platform wrappers |
| Error message format | Yes | No (different content) | No |

## Conclusion

**No significant DRY violations found.**

The code follows similar patterns but represents different knowledge. Refactoring would either:
1. Add complexity without benefit (abstracting 4 checks into a loop)
2. Create tight coupling where loose coupling is appropriate (each validation is independent)

The implementation is appropriately sized (~120 lines) and does not warrant extraction of common patterns.

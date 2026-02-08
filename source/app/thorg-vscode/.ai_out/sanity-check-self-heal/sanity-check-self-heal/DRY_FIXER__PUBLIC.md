# DRY_FIXER__PUBLIC.md

## Review Status: NO CHANGES NEEDED

After careful analysis of the implementation, no DRY violations warrant fixing.

## Files Analyzed

| File | Location |
|------|----------|
| vscTasks.gradle.kts | `/source/libraries/kotlin-mp/gradle-includes/vscTasks.gradle.kts` |
| sanityCheck.gradle.kts | `/source/app/thorg-vscode/gradle-includes/sanityCheck.gradle.kts` |
| build.gradle.kts | `/source/app/thorg-vscode/build.gradle.kts` |

## Analysis Summary

### 1. ProcessBuilder Pattern in Ensure Tasks

**Observation:** The ProcessBuilder invocation pattern is repeated in `ensureKotlinJsLibs`, `ensureServerJar`, and `ensureDevCliJar`:

```kotlin
val processBuilder = ProcessBuilder(gradleCmd, "<taskName>")
    .directory(File(kotlinMpPath))
    .inheritIO()
val process = processBuilder.start()
val exitCode = process.waitFor()
if (exitCode != 0) {
    throw GradleException("kotlin-mp task [<taskName>] failed with exit code: $exitCode")
}
```

**Verdict: NOT A VIOLATION**
- IMPLEMENTOR correctly noted this was intentionally inlined for configuration cache compatibility
- Extracting to a helper function would capture script object references, breaking configuration cache
- Each invocation represents **different knowledge** (different external build task)
- Would change independently (e.g., different error handling per task)

### 2. Cross-Platform Command Detection

**Observation:** Both `sanityCheck.gradle.kts` and `build.gradle.kts` have Windows detection:

```kotlin
// sanityCheck.gradle.kts
val isWindowsSanity: Boolean = System.getProperty("os.name").lowercase().contains("windows")
val gradleWrapperCmdForSanity: String = if (isWindowsSanity) "gradlew.bat" else "./gradlew"

// build.gradle.kts
val isWindows: Boolean = System.getProperty("os.name").lowercase().contains("windows")
fun gradleWrapperCmd(): String = if (isWindows) "gradlew.bat" else "./gradlew"
```

**Verdict: MINOR DUPLICATION - NOT WORTH FIXING**
- Variables from `build.gradle.kts` are not visible in `apply(from = ...)` scripts
- Fix would require convention plugin or shared properties file
- Added complexity outweighs benefit (80/20 rule)
- Logic is trivial (2 lines)

### 3. Error Message Templates

**Observation:** Self-heal failure messages follow similar patterns.

**Verdict: NOT A VIOLATION**
- Messages represent **different knowledge** (different artifacts)
- Would change independently (e.g., artifact-specific troubleshooting tips)
- String similarity does not equal knowledge duplication

### 4. Path Duplication Between Validate and Ensure Tasks

**Observation:** Paths like `"server/thorgServer.jar"` appear in both `validateServerJarIsPresent` (build.gradle.kts) and `ensureServerJar` (sanityCheck.gradle.kts).

**Verdict: INTENTIONAL DUPLICATION**
- Legacy validate tasks are kept for backward compatibility
- Marked as `@deprecated` with migration path to ensure tasks
- Will be removed once transition is complete
- Extracting constants would add complexity for temporary code

### 5. Copy Task Patterns in vscTasks.gradle.kts

**Observation:** `copyUberServerJarToVsc` and `copyDevCliJarToVsc` have similar structure.

**Verdict: NOT A VIOLATION**
- Each task copies a **different artifact** with **different source/destination logic**
- Version handling differs (server JAR reads version.txt, DevCli uses hardcoded version)
- Validation logic differs
- Would change independently

## Decision Rationale

Applying the DRY principle correctly means eliminating **knowledge duplication**, not **code duplication**. The key question is: "If requirements change, would this code need to change together or separately?"

For all identified duplications:
- **Configuration cache constraint** forces inline ProcessBuilder usage
- **80/20 rule** - minor duplications not worth added complexity
- **Backward compatibility** - intentional duplication during transition period
- **Different knowledge** - similar-looking code represents different concepts

## Conclusion

The implementation is well-designed with appropriate separation of concerns. The code duplications present are either:
1. Required for Gradle configuration cache compatibility
2. Too minor to justify extraction (Pareto principle)
3. Intentional for backward compatibility
4. Representing different knowledge that would change independently

**No changes made.**

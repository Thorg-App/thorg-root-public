# Planner Private Notes

## Iteration 1: Reviewer Feedback Incorporated

### Feedback Evaluation

| Feedback | Decision | Rationale |
|----------|----------|-----------|
| Use explicit package name mapping | ACCEPTED | Follows "Explicit > Implicit" principle; self-documenting; fail-fast for new libraries |
| Add validation for JSON replacement | ACCEPTED | Prevents silent failures; low cost, high safety benefit |
| Add logging | ACCEPTED | Adds transparency with minimal cost |
| Use Gradle JSON APIs | REJECTED | Overkill for this simple case; string replacement is sufficient (KISS) |

### Updated Implementation Pattern

```kotlin
// Explicit mapping - self-documenting and fail-fast
val packageNameMap = mapOf(
    "thorgCoreShared" to "@thorg/kotlin-core-shared",
    "thorgCoreNodeJS" to "@thorg/kotlin-core-nodejs"
)

// Get scoped name with clear error for unknown libraries
val scopedName = packageNameMap[libName]
    ?: throw GradleException("Unknown library: $libName - add to packageNameMap in vscTasks.gradle.kts")

// Transform and validate
val originalContent = packageJson.readText()
val newContent = originalContent.replace(
    """"name": "ThorgKotlinMP-$libName"""",
    """"name": "$scopedName", "private": true"""
)

// Fail-fast validation
if (newContent == originalContent) {
    throw GradleException("Failed to transform package.json for $libName - name field pattern not found")
}

logger.lifecycle("Transformed package name: ThorgKotlinMP-$libName -> $scopedName")
packageJson.writeText(newContent)
```

---

## Research Summary

### Current Build Structure
- Settings file: `source/libraries/kotlin-mp/settings.gradle.kts`
- Root project name: `ThorgKotlinMP`
- Build output: `build/js/packages/ThorgKotlinMP-<moduleName>/`
- Copy destination: `thorg-vscode/kotlin-libs/<moduleName>/`

### Key Files Examined
1. `/source/libraries/kotlin-mp/build-logic/src/main/kotlin/buildlogic.kotlin-multiplatform-with-shared-js.gradle.kts` - Shared JS plugin (browser + node)
2. `/source/libraries/kotlin-mp/build-logic/src/main/kotlin/buildlogic.kotlin-multiplatform-with-node-js.gradle.kts` - NodeJS-only plugin
3. `/source/libraries/kotlin-mp/gradle-includes/vscTasks.gradle.kts` - Copy task definition
4. `/source/app/thorg-vscode/kotlin-libs/thorgCoreShared/package.json` - Current output

### Current package.json (generated)
```json
{
  "name": "ThorgKotlinMP-thorgCoreShared",
  "version": "1.0.0",
  "main": "kotlin/ThorgKotlinMP-thorgCoreShared.js",
  ...
}
```

### TypeScript Path Mappings (current)
From `tsconfig.json`:
- `"ThorgKotlinMP-thorgCoreNodeJS": ["kotlin-libs/thorgCoreNodeJS/kotlin/ThorgKotlinMP-thorgCoreNodeJS"]`
- `"ThorgKotlinMP-thorgCoreShared": ["../kotlin-libs/thorgCoreShared/kotlin/ThorgKotlinMP-thorgCoreShared"]`

### Why NOT to use moduleName directly
Per Kotlin documentation and discussions:
- Scoped package names are not directly supported via `moduleName`
- Gradle project names cannot contain `/`
- The `customField` approach exists but requires restructuring
- Post-processing is the cleaner solution

### Task Document Location
`/source/app/thorg-vscode/doc/plan_non_symlinked/vsc-modular-packages/tasks/todo/00-prerequisites-gradle-kotlinjs.md`

## Decision Log

| Decision | Rationale |
|----------|-----------|
| Post-process instead of moduleName | Simpler, lower risk, follows KISS |
| String replacement for JSON | Predictable structure, Gradle-native |
| Keep main field unchanged | Must match actual JS filename |

## References Used
- Kotlin JS documentation: https://kotlinlang.org/docs/js-project-setup.html
- Kotlin discussions on scoped names: https://discuss.kotlinlang.org/t/kotlin-javascript-gradle-plugin-scoped-package-name/13410

# Task 00: Prerequisites - Gradle KotlinJS Scoped Package Names

**Status:** DONE
**Phase:** Prerequisites (before Phase 1)
**High-Level Reference:** [vsc-modular-packages-high-level.md](../../vsc-modular-packages-high-level.md#gradle-build-script-coordination)

## Goal

Update Gradle build to generate scoped npm package names for KotlinJS libraries, enabling them to work as npm workspace packages.

## Background

The Gradle build currently generates `package.json` files with names like `ThorgKotlinMP-thorgCoreShared`. This prefix comes from `rootProject.name = "ThorgKotlinMP"` in `settings.gradle.kts`. We need scoped package names for workspace compatibility.

**Note**: thorg-vscode is the ONLY consumer of KotlinJS output, so no backward compatibility concerns exist.

## Target Package Names

| Current | Target |
|---------|--------|
| `ThorgKotlinMP-thorgCoreShared` | `@thorg/kotlin-core-shared` |
| `ThorgKotlinMP-thorgCoreNodeJS` | `@thorg/kotlin-core-nodejs` |

## Requirements

### 1. Update Gradle Module Names

In `source/libraries/kotlin-mp/` build scripts:
- `buildlogic.kotlin-multiplatform-with-shared-js.gradle.kts`
- `buildlogic.kotlin-multiplatform-with-node-js.gradle.kts`

Add module name configuration:
```kotlin
kotlin {
    js {
        moduleName = "@thorg/kotlin-${project.name.lowercase()}"
        // ... existing configuration
    }
}
```

### 2. Update `copyKotlinJsLibsToVsc` Task

In `gradle-includes/vscTasks.gradle.kts`, update source path pattern:
```kotlin
// Before
val sourceDir = File(kotlinMpBuildDir, "ThorgKotlinMP-$libName")

// After
val sourceDir = File(kotlinMpBuildDir, "@thorg-kotlin-${libName.lowercase()}")
```

### 3. Verify Generated package.json

Ensure generated `package.json` includes:
```json
{
  "name": "@thorg/kotlin-core-shared",
  "main": "./kotlin/@thorg-kotlin-core-shared.js",
  "private": true
}
```

### 4. Alternative: Post-process in Copy Task

If modifying `moduleName` causes issues, the copy task can rewrite `package.json`:
```kotlin
doLast {
    val packageJson = File(destDir, "package.json")
    val json = packageJson.readText()
    val newJson = json.replace(
        """"name": "ThorgKotlinMP-$libName"""",
        """"name": "@thorg/kotlin-${libName.lowercase()}""""
    )
    packageJson.writeText(newJson)
}
```

## Acceptance Criteria

- [ ] Running `./copy_kotlin_js_libs_to_vsc.sh` produces:
  - `kotlin-libs/thorgCoreShared/package.json` with `"name": "@thorg/kotlin-core-shared"`
  - `kotlin-libs/thorgCoreNodeJS/package.json` with `"name": "@thorg/kotlin-core-nodejs"`
- [ ] Both `package.json` files include `"private": true`
- [ ] Existing imports still work (old names) during transition
- [ ] `./compile.sh` succeeds after changes

## Files to Modify

- `source/libraries/kotlin-mp/buildlogic.kotlin-multiplatform-with-shared-js.gradle.kts`
- `source/libraries/kotlin-mp/buildlogic.kotlin-multiplatform-with-node-js.gradle.kts`
- `source/libraries/kotlin-mp/gradle-includes/vscTasks.gradle.kts`

## Notes

- This task must be completed before Phase 2 (enabling workspaces)
- The Gradle changes are in a different directory (`source/libraries/kotlin-mp/`)

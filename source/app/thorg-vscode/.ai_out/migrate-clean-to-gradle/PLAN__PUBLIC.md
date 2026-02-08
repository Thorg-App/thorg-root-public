# Implementation Plan: Migrate Clean to Gradle

## Revision History
- v2: Incorporated valid review feedback (webview/tsconfig.tsbuildinfo, eai wrapper)

## Objective
Replace shell-based clean scripts with Gradle `Delete` tasks for cross-platform compatibility (Windows and Linux/Mac).

## Current Files to Modify
1. `build.gradle.kts` - Add clean tasks
2. `package.json` - Update clean script
3. `clean.sh` - Update to call Gradle

## Files to Delete (After Migration)
- `scripts/package_json_util/clean.sh`

## Implementation Steps

### Step 1: Add Gradle Clean Tasks to `build.gradle.kts`

Add the following tasks:

```kotlin
/**
 * Cleans TypeScript build artifacts from all modules.
 *
 * Removes:
 * - dist directories from all TypeScript modules
 * - tsconfig.tsbuildinfo files
 * - Generated declaration files (*.d.ts, *.d.ts.map) from src directories
 * - Root out and dist directories
 */
tasks.register<Delete>("cleanTs") {
    description = "Cleans TypeScript build artifacts from all modules"
    group = "build"

    // Root level build output directories
    delete("dist")
    delete("out")

    // Module dist directories
    delete("thorg-core-shared-ts/dist")
    delete("thorg-core-ts/dist")
    delete("thorg-vscode-shared-ts/dist")
    delete("thorg-presentation/dist")
    delete("thorg-test-tools-ts/dist")

    // tsconfig.tsbuildinfo files
    delete("tsconfig.tsbuildinfo")
    delete("thorg-core-shared-ts/tsconfig.tsbuildinfo")
    delete("thorg-core-ts/tsconfig.tsbuildinfo")
    delete("thorg-vscode-shared-ts/tsconfig.tsbuildinfo")
    delete("thorg-presentation/tsconfig.tsbuildinfo")
    delete("thorg-test-tools-ts/tsconfig.tsbuildinfo")
    delete("webview/tsconfig.tsbuildinfo")

    // Generated declaration files in source directories
    delete(fileTree("src") { include("**/*.d.ts", "**/*.d.ts.map") })
    delete(fileTree("webview") { include("**/*.d.ts", "**/*.d.ts.map") })
    delete(fileTree("thorg-core-shared-ts/src") { include("**/*.d.ts", "**/*.d.ts.map") })
    delete(fileTree("thorg-core-ts/src") { include("**/*.d.ts", "**/*.d.ts.map") })
    delete(fileTree("thorg-vscode-shared-ts/src") { include("**/*.d.ts", "**/*.d.ts.map") })
    delete(fileTree("thorg-presentation/src") { include("**/*.d.ts", "**/*.d.ts.map") })
    delete(fileTree("thorg-test-tools-ts/src") { include("**/*.d.ts", "**/*.d.ts.map") })

    doLast {
        println("Clean TypeScript artifacts completed successfully")
    }
}

/**
 * Cleans Kotlin artifacts (JS libs and server JAR).
 */
tasks.register<Delete>("cleanKotlin") {
    description = "Cleans Kotlin artifacts (JS libs and server JAR)"
    group = "build"

    delete("kotlin-libs")
    delete("server")

    doLast {
        println("Clean Kotlin artifacts completed successfully")
    }
}

/**
 * Full clean: TypeScript + Kotlin artifacts.
 */
tasks.register("cleanAll") {
    description = "Cleans all build artifacts (TypeScript + Kotlin)"
    group = "build"

    dependsOn("cleanTs")
    dependsOn("cleanKotlin")

    doLast {
        println("Full clean completed successfully")
    }
}
```

### Step 2: Update `package.json`

Change line 390:
```json
"clean": "./scripts/package_json_util/clean.sh"
```

To:
```json
"clean": "npm run gradle -- cleanTs"
```

### Step 3: Update Root `clean.sh`

Preserve `eai` wrapper pattern for consistency with project conventions:
```bash
main() {
  # Full clean using Gradle (handles TypeScript + Kotlin artifacts)
  eai npm run gradle -- cleanAll
  return 0
}
main "${@}" || exit 1
```

**Note:** `eai` is `execute_announce_or_interrupt`, a project-specific shell function for error handling and logging. This is a Linux/Mac convenience script. Windows builds use PowerShell/Gradle directly.

### Step 4: Delete Old Shell Script

Delete: `scripts/package_json_util/clean.sh`

### Step 5: Verify Implementation

```bash
./gradlew cleanTs     # TypeScript only
./gradlew cleanKotlin # Kotlin only
./gradlew cleanAll    # Full clean
npm run clean         # Via npm (calls cleanTs)
./clean.sh            # Via root script (calls cleanAll)
```

## Task Mapping

| Old Command | New Command |
|------------|-------------|
| `npm run clean` | `npm run gradle -- cleanTs` (unchanged API) |
| `./clean.sh` | `./clean.sh` (unchanged API, now calls Gradle) |

## Benefits

1. **Cross-platform**: Gradle handles file deletion on Windows and Linux/Mac
2. **Consistent**: All build tasks are now in Gradle
3. **No external dependencies**: Removes dependency on `rimraf` for cleaning
4. **Discoverable**: `./gradlew tasks --group=build` shows all tasks

## Review Feedback Disposition

| Feedback | Disposition | Rationale |
|----------|-------------|-----------|
| webview/tsconfig.tsbuildinfo | ACCEPTED | Generated during compilation, needs cleanup |
| eai wrapper | ACCEPTED | Project convention for shell scripts |
| webview/dist | REJECTED | webview outputs to `dist/webview` per tsconfig.json, already covered |
| Task group "cleanup" | REJECTED | Gradle convention is "build" group |

## Notes

- `thorg-test-tools-ts` added (missing from original clean.sh)
- `webview/tsconfig.tsbuildinfo` added (missing from original)
- Gradle `Delete` task handles non-existent directories gracefully
- webview output goes to `dist/webview` (not `webview/dist`) per tsconfig.json

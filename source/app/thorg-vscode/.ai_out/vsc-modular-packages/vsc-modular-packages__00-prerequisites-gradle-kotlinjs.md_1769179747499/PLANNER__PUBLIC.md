# Implementation Plan: Gradle KotlinJS Scoped Package Names

**STATUS: READY_FOR_IMPLEMENTATION**

---

## Problem Understanding

### Goal
Update the Gradle build to generate scoped npm package names (`@thorg/kotlin-core-shared`, `@thorg/kotlin-core-nodejs`) for KotlinJS libraries, enabling them to function as npm workspace packages.

### Current State
- Gradle generates `package.json` files with names like `ThorgKotlinMP-thorgCoreShared`
- This prefix comes from `rootProject.name = "ThorgKotlinMP"` in `settings.gradle.kts`
- Build output goes to `build/js/packages/ThorgKotlinMP-<moduleName>/`
- The copy task copies to `thorg-vscode/kotlin-libs/<moduleName>/`

### Constraints
- thorg-vscode is the ONLY consumer of KotlinJS output (no backward compatibility concerns)
- Changes must not break existing TypeScript imports during transition
- Existing tsconfig path mappings use the old names (`ThorgKotlinMP-thorgCoreShared`)

### Target Package Names

| Current | Target |
|---------|--------|
| `ThorgKotlinMP-thorgCoreShared` | `@thorg/kotlin-core-shared` |
| `ThorgKotlinMP-thorgCoreNodeJS` | `@thorg/kotlin-core-nodejs` |

## High-Level Architecture

### Data Flow

```
Gradle Build                    Copy Task                TypeScript Consumer
────────────────────────────────────────────────────────────────────────────
kotlin-mp/build/js/packages/    thorg-vscode/           tsconfig.json
  @thorg-kotlin-coreshared/ ──> kotlin-libs/            path mappings
    package.json                  thorgCoreShared/      resolve imports
    kotlin/                         package.json
      @thorg-kotlin-coreshared.js   kotlin/
```

### Key Design Decision: Post-Process vs moduleName

**Recommended Approach: Post-processing in the copy task**

Rationale:
1. **Simplicity** - The Kotlin Gradle plugin does not natively support scoped package names via `moduleName` (see [Kotlin Discussions](https://discuss.kotlinlang.org/t/kotlin-javascript-gradle-plugin-scoped-package-name/13410))
2. **Lower Risk** - Post-processing only affects the final output, not the build process
3. **Existing Pattern** - The copy task already exists and handles the transformation from build output to VSCode extension
4. **KISS Principle** - Adding `"private": true` and renaming in one place is cleaner than spreading changes across multiple build files

## Implementation Phases

### Phase 1: Update Copy Task to Post-Process package.json

**Goal:** Modify the generated `package.json` during copy to have the correct scoped name and add `"private": true`.

**File to Modify:** `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/gradle-includes/vscTasks.gradle.kts`

**Key Steps:**

1. After copying `package.json` to destination, read and parse the JSON
2. Replace the `name` field with the scoped name pattern
3. Add `"private": true` field
4. Write the modified JSON back

**Implementation Pattern:**

```kotlin
// In copyKotlinJsLibsToVsc task, after copying package.json

// EXPLICIT MAPPING: Self-documenting and fail-fast for new libraries
val packageNameMap = mapOf(
    "thorgCoreShared" to "@thorg/kotlin-core-shared",
    "thorgCoreNodeJS" to "@thorg/kotlin-core-nodejs"
)

// Get scoped name with clear error for unknown libraries
val scopedName = packageNameMap[libName]
    ?: throw GradleException("Unknown library: $libName - add to packageNameMap in vscTasks.gradle.kts")

// Read, transform, and validate
val packageJson = File(destDir, "package.json")
val originalContent = packageJson.readText()

val newContent = originalContent.replace(
    """"name": "ThorgKotlinMP-$libName"""",
    """"name": "$scopedName", "private": true"""
)

// FAIL-FAST: Ensure transformation actually occurred
if (newContent == originalContent) {
    throw GradleException("Failed to transform package.json for $libName - name field pattern not found")
}

// Log the transformation for transparency
logger.lifecycle("Transformed package name: ThorgKotlinMP-$libName -> $scopedName")

packageJson.writeText(newContent)
```

**Explicit Package Name Mapping:**

| Input libName | Output scopedName |
|---------------|-------------------|
| `thorgCoreShared` | `@thorg/kotlin-core-shared` |
| `thorgCoreNodeJS` | `@thorg/kotlin-core-nodejs` |

**Note:** When adding a new KotlinJS library, add an entry to `packageNameMap`. The build will fail with a clear error message if a library is missing from the map.

### Phase 2: Verify and Test

**Goal:** Confirm the changes work correctly end-to-end.

**Verification Steps:**

1. Run the Gradle task:
   ```bash
   cd source/libraries/kotlin-mp
   ./gradlew copyKotlinJsLibsToVsc
   ```

2. Verify generated package.json files:
   ```bash
   cat thorg-vscode/kotlin-libs/thorgCoreShared/package.json
   # Should contain: "name": "@thorg/kotlin-core-shared", "private": true

   cat thorg-vscode/kotlin-libs/thorgCoreNodeJS/package.json
   # Should contain: "name": "@thorg/kotlin-core-nodejs", "private": true
   ```

3. Verify compile still works:
   ```bash
   cd source/app/thorg-vscode
   ./compile.sh
   ```

## Technical Considerations

### JSON Modification Approach

The task document suggests string replacement. For robustness, a JSON library (e.g., `groovy.json.JsonSlurper`) could be used. However, given:
- The package.json structure is predictable (generated by Kotlin Gradle plugin)
- We only need to modify the `name` field and add `private`
- String replacement is simpler and Gradle-native

**Decision:** Use string replacement with validation. This follows KISS principle while maintaining safety.

**Safety Measures:**
1. **Explicit mapping** - Package names are defined in a map, not computed via string transformation
2. **Validation** - Build fails if the expected pattern is not found in the JSON
3. **Logging** - Transformation is logged for transparency

### Handling the `main` Field

The generated `package.json` has:
```json
"main": "kotlin/ThorgKotlinMP-thorgCoreShared.js"
```

The JS filename is controlled by the Kotlin compiler and follows the module name pattern. Since we're NOT changing the actual module name in the Gradle build (only post-processing the package.json name), the `main` field should remain unchanged.

**Important:** Do NOT change the `main` field - it must match the actual generated JS filename.

### Transition Period

During transition:
- The `package.json` will have the new scoped name
- TypeScript imports still use old path aliases (`ThorgKotlinMP-thorgCoreShared`)
- This is acceptable because tsconfig path mappings resolve to the actual file location, not the package name

## Files to Modify

| File | Change |
|------|--------|
| `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/gradle-includes/vscTasks.gradle.kts` | Add post-processing to transform `package.json` after copy |

## Testing Strategy

### Manual Verification

1. **Build KotlinJS:**
   ```bash
   cd $THORG_ROOT/source/libraries/kotlin-mp
   ./gradlew compile-js-only
   ```

2. **Run Copy Task:**
   ```bash
   ./gradlew copyKotlinJsLibsToVsc
   ```

3. **Verify package.json Content:**
   - Check `kotlin-libs/thorgCoreShared/package.json` has `"name": "@thorg/kotlin-core-shared"`
   - Check `kotlin-libs/thorgCoreNodeJS/package.json` has `"name": "@thorg/kotlin-core-nodejs"`
   - Both should have `"private": true`

4. **Verify TypeScript Compilation:**
   ```bash
   cd $THORG_ROOT/source/app/thorg-vscode
   ./compile.sh
   ```

5. **Run Full Test Suite:**
   ```bash
   npm run test
   ```

### Acceptance Criteria Checklist

- [ ] `./copy_kotlin_js_libs_to_vsc.sh` produces `kotlin-libs/thorgCoreShared/package.json` with `"name": "@thorg/kotlin-core-shared"`
- [ ] `./copy_kotlin_js_libs_to_vsc.sh` produces `kotlin-libs/thorgCoreNodeJS/package.json` with `"name": "@thorg/kotlin-core-nodejs"`
- [ ] Both `package.json` files include `"private": true`
- [ ] `./compile.sh` succeeds after changes
- [ ] Existing imports still work (via tsconfig path aliases)

## Edge Cases / Considerations

### What NOT to Do

1. **Do NOT modify `moduleName` in Gradle** - This would change the generated JS filename and require updates throughout the build system
2. **Do NOT modify the `main` field** in package.json - It must point to the actual generated JS file
3. **Do NOT change source paths** - The build output directory names remain `ThorgKotlinMP-*`

### Why This Approach Works

- The npm package `name` field is used for package identity in workspaces
- The `main` field is used for module resolution when the package is imported
- These are independent - we can change the identity without changing the file structure

## Open Questions / Decisions Needed

None - the task requirements are clear and the post-processing approach is straightforward.

## Summary

This is a focused, low-risk change that:
1. Modifies ONE file (`vscTasks.gradle.kts`)
2. Adds post-processing logic to the existing copy task
3. Uses explicit mapping for package names (self-documenting, fail-fast)
4. Validates that transformation succeeded (prevents silent failures)
5. Transforms `package.json` name to scoped format and adds `private: true`
6. Does NOT change the Kotlin build process or JS output structure

The approach follows KISS and 80/20 principles by making the minimal change needed to achieve the goal, while incorporating the "Explicit > Implicit" principle for maintainability.

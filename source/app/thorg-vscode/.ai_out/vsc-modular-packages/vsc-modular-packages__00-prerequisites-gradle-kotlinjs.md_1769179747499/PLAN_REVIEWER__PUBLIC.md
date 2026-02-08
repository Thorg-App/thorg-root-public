# Plan Review: Gradle KotlinJS Scoped Package Names

## Executive Summary

The plan proposes a sensible post-processing approach to rename package.json `name` fields from `ThorgKotlinMP-*` to `@thorg/kotlin-*` format. The PLANNER has addressed all required revisions from the initial review. The implementation is now explicit, fail-fast, and follows KISS principles appropriately.

## Revision Verification

### Required Revision 1: Explicit Package Name Mapping
**Status: ADDRESSED**

The plan now uses an explicit `Map<String, String>`:
```kotlin
val packageNameMap = mapOf(
    "thorgCoreShared" to "@thorg/kotlin-core-shared",
    "thorgCoreNodeJS" to "@thorg/kotlin-core-nodejs"
)

val scopedName = packageNameMap[libName]
    ?: throw GradleException("Unknown library: $libName - add to packageNameMap in vscTasks.gradle.kts")
```

This follows the **Explicit > Implicit** principle and provides:
- Self-documenting mappings
- Fail-fast behavior for unknown libraries
- Clear error message directing maintainers to the fix

### Required Revision 2: Validation of JSON Transformation
**Status: ADDRESSED**

The plan now validates that the replacement occurred:
```kotlin
if (newContent == originalContent) {
    throw GradleException("Failed to transform package.json for $libName - name field pattern not found")
}
```

This prevents silent failures if the JSON format changes.

### Optional Revision 3: Logging
**Status: ADDRESSED**

The plan includes transparency logging:
```kotlin
logger.lifecycle("Transformed package name: ThorgKotlinMP-$libName -> $scopedName")
```

### Optional Revision 4: Gradle JSON APIs
**Status: CORRECTLY REJECTED**

The PLANNER maintained string replacement with the rationale: "Use string replacement with validation. This follows KISS principle while maintaining safety."

I agree - for a predictable, generated JSON structure with only 2 fields to modify, a JSON library would be over-engineering.

## Remaining Concerns

None. All blocking issues have been resolved.

## Strengths

1. **Correct architectural decision:** Post-processing in copy task avoids fighting the Kotlin Gradle plugin's scoped name limitations.

2. **Single file modification:** Only `vscTasks.gradle.kts` changes - minimal blast radius.

3. **Explicit > Implicit:** Package name mapping is now a readable table, not computed string transformations.

4. **Fail-fast design:** Unknown libraries and failed transformations throw clear errors immediately.

5. **KISS applied correctly:** String replacement with validation is the right level of complexity for this task.

6. **Clear documentation:** The "What NOT to Do" section and explicit mapping table make the implementation self-documenting.

## Verdict

- [x] **APPROVED**
- [ ] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

The plan is ready for implementation. All required revisions have been incorporated, and the PLANNER made sound judgment calls on optional suggestions (accepting logging, correctly rejecting JSON library as overkill).

---

## Final Notes for Implementer

1. The file to modify is: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/gradle-includes/vscTasks.gradle.kts`

2. When adding new KotlinJS libraries in the future, add an entry to `packageNameMap`. The build will fail with a clear error if this is forgotten.

3. The `main` field in package.json should NOT be modified - it must continue pointing to the actual JS filename (`ThorgKotlinMP-*.js`).

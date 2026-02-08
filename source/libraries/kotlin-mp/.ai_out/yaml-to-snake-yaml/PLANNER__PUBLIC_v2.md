# Implementation Plan: Switch from yamlkt to SnakeYAML (Revision 1)

## Summary

Switch the YAML parsing/serialization implementation in `YamlMapperDefault` from `net.mamoe.yamlkt.Yaml` to `org.yaml.snakeyaml` to fix the issue with parsing YAML containing colons in values (e.g., git URLs like `git@github.com:user/repo.git`).

**Key insight**: SnakeYAML is JVM-only, which is acceptable since `YamlMapperDefault` is already a JVM-only implementation. The internal YAML types (`InternalYamlElement`, etc.) remain in `commonMain` and are platform-independent.

## Detailed Implementation Steps

### Step 1: Add SnakeYAML Dependency

**File**: `gradle/libs.versions.toml`
- Add snakeyaml = "2.2" to versions
- Add snakeyaml library definition

**File**: `asgardCore/asgardCore.build.gradle.kts`
- Add `implementation(libs.snakeyaml)` to jvmMain

### Step 2: Create SnakeYAML Conversion Functions

**File**: `asgardCore/src/jvmMain/kotlin/com/asgard/core/serialization/yaml/SnakeYamlConverter.kt` (NEW)

```kotlin
package com.asgard.core.serialization.yaml

fun Any?.toInternalYamlElement(): InternalYamlElement = when (this) {
    null -> InternalYamlNull
    is Map<*, *> -> InternalYamlMap(
        this.entries.associate { (k, v) ->
            InternalYamlLiteral(k.toString()) to v.toInternalYamlElement()
        }
    )
    is List<*> -> InternalYamlList(this.map { it.toInternalYamlElement() })
    is Boolean -> InternalYamlLiteral(this)  // Uses Boolean constructor
    is Number -> InternalYamlLiteral(this.toString())
    else -> InternalYamlLiteral(this.toString())
}

fun InternalYamlElement.toSnakeYamlElement(): Any? = when (this) {
    is InternalYamlMap -> this.value.entries.associate { (k, v) ->
        (k as? InternalYamlLiteral)?.value ?: k.toString() to v.toSnakeYamlElement()
    }
    is InternalYamlList -> this.value.map { it.toSnakeYamlElement() }
    is InternalYamlNull -> null
    is InternalYamlLiteral -> this.value
}
```

### Step 3: Update YamlMapperDefault to Use SnakeYAML

Replace yamlkt with SnakeYAML in `YamlMapperDefault.kt`.

### Step 4: Update Tests

Update `YamlMapperDefaultTest.kt`:
- Change imports from yamlkt to SnakeYAML
- Update mock test to use `dump()` instead of `encodeToString()`

### Step 5: DELETE yamlkt-specific Files

- DELETE `YamlUtil.kt`
- DELETE `YamlUtilTest.kt`

### Step 6: Clean Up Unused yamlkt Dependencies

Remove yamlkt from build files (asgardCore, thorgCore, thorgCoreTestTools, thorgSandbox).

## Files Modified Summary

| File | Action |
|------|--------|
| `gradle/libs.versions.toml` | MODIFY - Add snakeyaml |
| `asgardCore/asgardCore.build.gradle.kts` | MODIFY - Add snakeyaml, remove yamlkt |
| `asgardCore/src/jvmMain/.../impl/YamlMapperDefault.kt` | MODIFY |
| `asgardCore/src/jvmMain/.../SnakeYamlConverter.kt` | CREATE |
| `asgardCore/src/commonMain/.../YamlUtil.kt` | DELETE |
| `asgardCore/src/jvmTest/.../YamlMapperDefaultTest.kt` | MODIFY |
| `asgardCore/src/jvmTest/.../YamlUtilTest.kt` | DELETE |
| `thorgCore/thorgCore.build.gradle.kts` | MODIFY - Remove yamlkt |
| `thorgCoreTestTools/thorgCoreTestTools.build.gradle.kts` | MODIFY - Remove yamlkt |
| `thorgSandbox/thorgSandbox.build.gradle.kts` | MODIFY - Remove yamlkt |

## Feedback Addressed

| Feedback Item | Response |
|---------------|----------|
| Issue 1: Boolean Handling | Clarified - InternalYamlLiteral(Boolean) constructor exists, converts to string |
| Issue 2: YamlUtil.kt Cleanup | Simplified - DELETE entirely instead of move |
| Issue 3: Test Mocking Strategy | Clarified - Update mock to use dump() |
| Issue 4: SnakeYAML Version | Documented - Version 2.2 with comment |

## Status: READY_FOR_IMPLEMENTATION

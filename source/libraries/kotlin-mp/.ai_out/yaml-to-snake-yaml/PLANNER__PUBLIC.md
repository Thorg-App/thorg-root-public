# Implementation Plan: Switch from yamlkt to SnakeYAML

## Summary

Switch the YAML parsing/serialization implementation in `YamlMapperDefault` from `net.mamoe.yamlkt.Yaml` to `org.yaml.snakeyaml` to fix the issue with parsing YAML containing colons in values (e.g., git URLs like `git@github.com:user/repo.git`).

**Key insight**: SnakeYAML is JVM-only, which is acceptable since `YamlMapperDefault` is already a JVM-only implementation. The internal YAML types (`InternalYamlElement`, etc.) remain in `commonMain` and are platform-independent.

## Architecture Overview

```
                        +-----------------------+
                        |    commonMain         |
                        |  InternalYamlElement  |
                        |  InternalYamlMap      |
                        |  InternalYamlList     |  <-- Platform-independent types (NO CHANGES)
                        |  InternalYamlLiteral  |
                        |  InternalYamlNull     |
                        +-----------------------+
                                   |
                                   |
    +------------------------------+------------------------------+
    |                              |                              |
    v                              v                              v
+-----------+              +--------------+              +-------------+
| jvmMain   |              | commonMain   |              | (iosMain)   |
| YamlMapper|              | YamlMapper   |              | No impl     |
| Default   |              | (interface)  |              | needed yet  |
| (SnakeYAML)|             | expect fun   |              +-------------+
+-----------+              +--------------+
```

## Detailed Implementation Steps

### Step 1: Add SnakeYAML Dependency

**File**: `gradle/libs.versions.toml`

Add SnakeYAML to version catalog:
```toml
[versions]
snakeyaml = "2.2"

[libraries]
snakeyaml = { module = "org.yaml:snakeyaml", version.ref = "snakeyaml" }
```

**File**: `asgardCore/asgardCore.build.gradle.kts`

Add SnakeYAML as a jvmMain dependency:
```kotlin
val jvmMain by getting {
  dependencies {
    implementation(libs.snakeyaml)
    // ... existing dependencies
  }
}
```

### Step 2: Move yamlkt-specific Code from commonMain to jvmMain

**Current Problem**: `YamlUtil.kt` is in `commonMain` but imports yamlkt types, which is technically incorrect architecture (though it compiles because yamlkt is a multiplatform library).

**Files to modify**:
- `asgardCore/src/commonMain/kotlin/com/asgard/core/serialization/yaml/YamlUtil.kt` - MOVE to jvmMain
- Create: `asgardCore/src/jvmMain/kotlin/com/asgard/core/serialization/yaml/YamlUtil.kt`

**Key functions to move**:
- `YamlElement.toInternalYamlElement()`
- `InternalYamlElement.toYamlKtElement()`
- `YamlUtil.toPrimitiveMap()`

### Step 3: Create SnakeYAML Conversion Functions

**File**: `asgardCore/src/jvmMain/kotlin/com/asgard/core/serialization/yaml/SnakeYamlConverter.kt` (NEW)

Create conversion functions between SnakeYAML types and internal types:

```kotlin
package com.asgard.core.serialization.yaml

import com.asgard.core.serialization.yaml.InternalYamlElement
import com.asgard.core.serialization.yaml.InternalYamlList
import com.asgard.core.serialization.yaml.InternalYamlLiteral
import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.core.serialization.yaml.InternalYamlNull

/**
 * Converts SnakeYAML's parsed output (Any?) to InternalYamlElement.
 * 
 * SnakeYAML's load() returns:
 * - LinkedHashMap<String, Any?> for maps
 * - ArrayList<Any?> for lists
 * - String, Int, Long, Double, Boolean for primitives
 * - null for null values
 */
fun Any?.toInternalYamlElement(): InternalYamlElement = when (this) {
    null -> InternalYamlNull
    is Map<*, *> -> InternalYamlMap(
        this.entries.associate { (k, v) ->
            InternalYamlLiteral(k.toString()) to v.toInternalYamlElement()
        }
    )
    is List<*> -> InternalYamlList(this.map { it.toInternalYamlElement() })
    is Boolean -> InternalYamlLiteral(this)
    is Number -> InternalYamlLiteral(this.toString())
    else -> InternalYamlLiteral(this.toString())
}

/**
 * Converts InternalYamlElement to a structure suitable for SnakeYAML's dump().
 * Returns Map<String, Any?>, List<Any?>, or primitive values.
 */
fun InternalYamlElement.toSnakeYamlElement(): Any? = when (this) {
    is InternalYamlMap -> this.value.entries.associate { (k, v) ->
        (k as? InternalYamlLiteral)?.value ?: k.toString() to v.toSnakeYamlElement()
    }
    is InternalYamlList -> this.value.map { it.toSnakeYamlElement() }
    is InternalYamlNull -> null
    is InternalYamlLiteral -> this.value
}
```

### Step 4: Update YamlMapperDefault to Use SnakeYAML

**File**: `asgardCore/src/jvmMain/kotlin/com/asgard/core/serialization/yaml/impl/YamlMapperDefault.kt`

Replace yamlkt imports and implementation with SnakeYAML:

```kotlin
package com.asgard.core.serialization.yaml.impl

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.DeserializationException
import com.asgard.core.exception.surface.SerializationException
import com.asgard.core.file.File
import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.core.serialization.yaml.YamlFile
import com.asgard.core.serialization.yaml.YamlMapper
import com.asgard.core.serialization.yaml.toInternalYamlElement
import com.asgard.core.serialization.yaml.toSnakeYamlElement
import kotlinx.coroutines.CancellationException
import org.yaml.snakeyaml.DumperOptions
import org.yaml.snakeyaml.Yaml

/** YamlMapper implementation using SnakeYAML */
class YamlMapperDefault(
    private val snakeYaml: Yaml,
) : YamlMapper {
    constructor() : this(createDefaultYaml())

    override fun toYamlString(obj: InternalYamlMap): String {
        try {
            val snakeMap = obj.toSnakeYamlElement() as Map<*, *>
            return snakeYaml.dump(snakeMap).trimEnd()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw SerializationException("Failed to convert object to YAML", e)
        }
    }

    override fun fromYamlString(yaml: String): InternalYamlMap {
        try {
            val parsed = snakeYaml.load<Any>(yaml)
            
            if (parsed == null) {
                throw DeserializationException(
                    message = "YAML string resulted in null content",
                    cause = IllegalArgumentException("Empty or invalid YAML"),
                )
            }

            val internalElement = parsed.toInternalYamlElement()

            if (internalElement is InternalYamlMap) {
                return internalElement
            } else {
                val validationErrorMessage = "Expected YAML root to be a map, but was ${internalElement::class.simpleName}"
                throw DeserializationException(
                    message = validationErrorMessage,
                    cause = IllegalArgumentException(validationErrorMessage),
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e is DeserializationException) throw e
            throw DeserializationException("Failed to convert YAML to object", e)
        }
    }

    override fun fromYamlFile(file: File): YamlFile {
        try {
            return YamlFileImpl(file, fromYamlString(file.readText()))
        } catch (e: CancellationException) {
            throw e
        } catch (exc: Exception) {
            throw DeserializationException(
                "Failed to parse file to YAML.",
                exc,
                Val(file, ValType.FILE),
            )
        }
    }

    companion object {
        private fun createDefaultYaml(): Yaml {
            val options = DumperOptions().apply {
                defaultFlowStyle = DumperOptions.FlowStyle.BLOCK
                indent = 2
            }
            return Yaml(options)
        }
    }
}
```

### Step 5: Update Test Files

**File**: `asgardCore/src/jvmTest/kotlin/com/asgard/core/serialization/yaml/impl/YamlMapperDefaultTest.kt`

Update imports to remove yamlkt references. The mock test for serialization failure needs updating since we're now mocking SnakeYAML's `Yaml` class instead of yamlkt's.

```kotlin
// Remove these imports:
// import net.mamoe.yamlkt.Yaml
// import net.mamoe.yamlkt.YamlElement

// Add:
import org.yaml.snakeyaml.Yaml
```

**File**: `asgardCore/src/jvmTest/kotlin/com/asgard/core/serialization/yaml/YamlUtilTest.kt`

This file tests the yamlkt conversion functions directly. Two options:
1. **Option A (Recommended)**: Delete this test file since it tests yamlkt-specific conversion that won't be used
2. **Option B**: Rewrite to test SnakeYAML conversion functions

Since `toPrimitiveMap()` uses yamlkt types and is only used by tests, consider removing it if not needed elsewhere.

### Step 6: Clean Up Unused yamlkt Dependencies

**Check usage before removing**: The other modules (thorgCore, thorgCoreTestTools, thorgSandbox) have yamlkt in their dependencies but don't appear to import it directly. Verify and potentially remove:

**Files to check**:
- `thorgCore/thorgCore.build.gradle.kts` - Remove `implementation(libs.yamlkt)` from both sourceSets
- `thorgCoreTestTools/thorgCoreTestTools.build.gradle.kts` - Remove if unused
- `thorgSandbox/thorgSandbox.build.gradle.kts` - Remove if unused
- `asgardCore/asgardCore.build.gradle.kts` - Move yamlkt from commonMain to jvmMain (or remove if only used by YamlUtil which is being moved/deprecated)

**Note**: Since yamlkt is still in `commonMain` and `YamlUtil.kt` (in commonMain) uses it, we need to either:
1. Keep yamlkt in commonMain but only for the `YamlUtil.toPrimitiveMap()` function (if needed)
2. Move/delete `YamlUtil.kt` entirely and remove yamlkt from commonMain

**Recommended approach**: Move `YamlUtil.kt` to jvmMain. If `toPrimitiveMap()` is needed, rewrite it to use InternalYaml types instead of yamlkt types.

## Testing Strategy

### Unit Tests
1. Run existing test: `./gradlew singleJvmTestAuto -PtestClass="com.asgard.core.serialization.yaml.impl.YamlMapperDefaultTest"`
2. The failing test "should deserialize YAML that has colon in it" should now pass
3. All other existing tests should continue to pass

### Manual Testing
1. Verify serialization output format matches expected YAML structure
2. Test edge cases: empty maps, nested structures, special characters

### Build Verification
```bash
./gradlew asgardCore:compileKotlinJvm asgardCore:compileTestKotlinJvm
./gradlew asgardCore:jvmTest
```

## Risks and Mitigations

### Risk 1: Serialization Output Format Differences
- **Issue**: SnakeYAML may format YAML differently than yamlkt (spacing, quoting, etc.)
- **Mitigation**: The test "should serialize valid map" expects exact string match. May need to adjust expected output or use more flexible assertions.
- **DumperOptions**: Configure SnakeYAML's DumperOptions to match expected output format.

### Risk 2: Type Coercion Differences
- **Issue**: SnakeYAML automatically converts numeric strings to numbers ("123" -> 123)
- **Mitigation**: Current `toInternalYamlElement()` conversion stores everything as strings in `InternalYamlLiteral`, maintaining backward compatibility.

### Risk 3: Boolean Handling
- **Issue**: yamlkt explicitly converts "true"/"false" strings to booleans. SnakeYAML also does this.
- **Mitigation**: Current conversion handles Boolean case explicitly to ensure consistent behavior.

### Risk 4: Null Handling
- **Issue**: Different libraries handle YAML null values differently
- **Mitigation**: Explicit null check in `toInternalYamlElement()` returns `InternalYamlNull`

### Risk 5: Breaking Changes in Other Modules
- **Issue**: Other modules import yamlkt even if they don't use it directly
- **Mitigation**: Do a thorough search for yamlkt imports before removing. Current search shows no direct imports outside asgardCore.

## Files Modified Summary

| File | Action | Reason |
|------|--------|--------|
| `gradle/libs.versions.toml` | MODIFY | Add snakeyaml version and library |
| `asgardCore/asgardCore.build.gradle.kts` | MODIFY | Add snakeyaml to jvmMain, potentially adjust yamlkt |
| `asgardCore/src/jvmMain/.../impl/YamlMapperDefault.kt` | MODIFY | Switch from yamlkt to SnakeYAML |
| `asgardCore/src/jvmMain/.../SnakeYamlConverter.kt` | CREATE | Conversion functions for SnakeYAML |
| `asgardCore/src/commonMain/.../YamlUtil.kt` | DELETE/MOVE | Move to jvmMain or delete if unneeded |
| `asgardCore/src/jvmTest/.../YamlMapperDefaultTest.kt` | MODIFY | Update imports and mocking |
| `asgardCore/src/jvmTest/.../YamlUtilTest.kt` | DELETE/MODIFY | Remove yamlkt-specific tests |
| `thorgCore/thorgCore.build.gradle.kts` | MODIFY | Remove unused yamlkt dependency |
| `thorgCoreTestTools/thorgCoreTestTools.build.gradle.kts` | MODIFY | Remove unused yamlkt dependency |
| `thorgSandbox/thorgSandbox.build.gradle.kts` | MODIFY | Remove unused yamlkt dependency |

### Critical Files for Implementation

- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/asgardCore/src/jvmMain/kotlin/com/asgard/core/serialization/yaml/impl/YamlMapperDefault.kt` - Core implementation to modify, switch from yamlkt to SnakeYAML
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/serialization/yaml/InternalYaml.kt` - Platform-independent types to understand (NO CHANGES needed)
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/gradle/libs.versions.toml` - Add SnakeYAML dependency
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/asgardCore/asgardCore.build.gradle.kts` - Update dependencies
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/asgardCore/src/jvmTest/kotlin/com/asgard/core/serialization/yaml/impl/YamlMapperDefaultTest.kt` - Tests to verify and update

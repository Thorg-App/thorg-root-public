# Implementation Notes - Internal

## Iteration State - Iteration 1
- **Status**: COMPLETE
- **All tests passing**: Yes
- **Code compiles**: Yes
- **Ready for merge**: Yes

## Review Iteration 1 - Changes Made

### Critical Fixes Applied

#### 1. JsonArray Handling
**Problem**: Original `jsonElementToAny` crashed on JsonArray because it tried to access `element.jsonPrimitive` on arrays.

**Solution**: Rewrote the function to use proper type discrimination with `when (element)`:
```kotlin
when (element) {
  is JsonNull -> null
  is JsonObject -> jsonObjectToMap(element)
  is JsonArray -> element.map { jsonElementToAny(it) }
  is JsonPrimitive -> { /* handle primitives */ }
}
```

This fixed the critical bug and ensures all JSON types are handled.

#### 2. Number Type Preservation
**Problem**: Numbers in unknown fields were being converted to strings, breaking forward compatibility.

**Solution**: Added number parsing with fallback chain:
```kotlin
element.content.toLongOrNull()
  ?: element.content.toDoubleOrNull()
  ?: element.content
```

This preserves numeric types (Long/Double) when possible, falling back to String for other content.

#### 3. Removed DocValUtil.create()
**Problem**: Unnecessary wrapper method that violated KISS principle.

**Solution**:
- Deleted `create()` method from DocValUtil
- Updated tests to use constructor directly
- Removed entire "create" test section
- Updated round-trip test to use constructor

#### 4. Test Bug Fix
Fixed duplicate `runBlocking { runBlocking { ... } }` in WorkspaceConfigJsonTest line 36.

#### 5. Documentation
Added comment explaining VaultConfig content discard behavior in `extractVaults()`.

### Feedback Rejected

#### DocVal.`val` field naming
Kept backtick-escaped `val` to match TypeScript API. Consistency across implementations is more important than avoiding backticks.

#### Test cleanup improvements
Current approach works fine. Nice-to-have improvement but not blocking. Following PARETO principle.

#### File-not-found test
Error handling already works. Test would be documentation but not critical.

## Test Results - Iteration 1

All tests passing:
```bash
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.data.config.workspaceJsonConfig.WorkspaceConfigJsonTest"
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.data.config.workspaceJsonConfig.DocValUtilTest"
```

No compilation errors or warnings related to our changes.

## Files Modified - Iteration 1

1. `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/data/config/workspaceJsonConfig/WorkspaceConfigJson.kt`
   - Rewrote `jsonElementToAny()` function (lines 241-260)
   - Added comment in `extractVaults()` (lines 216-218)

2. `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/data/config/workspaceJsonConfig/DocValUtil.kt`
   - Removed `create()` method

3. `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/data/config/workspaceJsonConfig/WorkspaceConfigJsonTest.kt`
   - Fixed duplicate runBlocking (line 36)

4. `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/data/config/workspaceJsonConfig/DocValUtilTest.kt`
   - Removed "create" test section
   - Updated round-trip test to use constructor

## Implementation Approach (From Iteration 0)

### JSON Parsing Strategy
Chose manual parsing over kotlinx.serialization's `@Serializable` to support forward compatibility:

```kotlin
// Parse JSON -> JsonObject -> Map<String, Any?>
val rawJsonElement = json.parseToJsonElement(jsonText)
val rawJsonObject = rawJsonElement.jsonObject
val map = jsonObjectToMap(rawJsonObject)

// Cache for write operations
cachedRawJsonObject = rawJsonObject
```

### Type Conversion Helpers
Created helper functions for bidirectional conversion:
- `jsonObjectToMap()`: JsonObject → Map<String, Any?>
- `jsonElementToAny()`: JsonElement → Kotlin native types (NOW HANDLES ALL TYPES)
- `mapToJsonElement()`: Map<String, Any?> → JsonElement
- `anyToJsonElement()`: Kotlin value → JsonElement

These enable round-trip preservation of unknown fields.

## Issues Encountered & Resolutions (From Iteration 0)

### 1. Import Errors
**Problem**: Initial compilation failed with:
- `Unresolved reference 'annotations'` (should be `annotation`)
- `Unresolved reference 'FILE_PATH'` (should be `FILE_PATH_TYPED`)
- Wrong test import path (`com.asgard.testtools.spec` vs `com.asgard.testTools.describe_spec`)

**Resolution**: Fixed imports by searching codebase for correct patterns.

### 2. Suspend Function in Tests
**Problem**: Tests calling `read()` and `write()` failed because suspend functions can't be called from regular functions.

**Resolution**: Wrapped all suspend function calls in `runBlocking { }`.

### 3. Gradle Daemon Lock
**Problem**: Initial compilation attempts hit gradle daemon lock.

**Resolution**: Ran `./gradlew --stop` to clear locks before retrying.

## Code Patterns Learned

1. **ValType**: Use `ValType.FILE_PATH_TYPED` for FilePath values
2. **Test Imports**: `com.asgard.testTools.describe_spec.AsgardDescribeSpec`
3. **FilePath Function**: `com.asgard.core.file.impl.filePath()`
4. **AnchorPoint**: `com.asgard.core.annotation.AnchorPoint`
5. **Type-safe JSON handling**: Use `when (element)` for JsonElement discrimination

## Next Steps if Continuing

If extending this implementation:
1. Add more VaultConfig fields when requirements emerge
2. Consider adding validation for vault paths (relative, Unix format, etc.)
3. May want to add a write method that doesn't require prior read (currently supported but could be more explicit)
4. Consider adding a migration mechanism for config schema changes
5. Could improve test cleanup with tmpFileInOutDirectory if needed

## Files to Update if Architecture Changes

If the TypeScript version changes significantly:
- Update constants in `WorkspaceConfigConstants` to match
- Update validation logic in `parseAndValidate()`
- Add new fields to `WorkspaceConfigData` or `VaultConfig`
- Add corresponding tests

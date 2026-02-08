# VaultConfig JSON Serialization Bug Research

## Summary

- **Root Cause**: `VaultConfig` data class is serialized via `toString()` instead of as a JSON object
- **Bug Location**: `WorkspaceConfigJson.anyToJsonElement()` method (lines 280-289)
- **Impact**: Vault entries in `workspace_config.json` appear as `"notes": "VaultConfig(placeholder=kotlin.Unit)"` instead of `"notes": {}`
- **Fix Complexity**: Low - single method modification in `WorkspaceConfigJson.kt`
- **Recommended Fix**: Add explicit handling for `VaultConfig` type in `anyToJsonElement()` method

## Research Questions

1. Where is `WorkspaceConfig` / `VaultConfig` defined?
2. Where is workspace config written to disk?
3. How is `VaultConfig` serialized, and why is it written as a string?

## Findings

### 1. Data Model Definitions

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/data/config/workspaceJsonConfig/WorkspaceConfigData.kt`

```kotlin
/**
 * Vault configuration within a workspace.
 * Currently represents an empty configuration object.
 */
data class VaultConfig(
  val placeholder: Unit = Unit
)

/**
 * Map of vault relative paths to their configurations.
 */
typealias Vaults = Map<String, VaultConfig>

/**
 * The complete workspace configuration data structure.
 */
data class WorkspaceConfigData(
  val vaults: Vaults
)
```

**Key Observation**: `VaultConfig` is intentionally empty (placeholder for future fields), but should serialize to `{}` in JSON.

### 2. Config Write Location

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/data/config/workspaceJsonConfig/WorkspaceConfigJson.kt`

The `write()` method (lines 135-170) handles serialization:

```kotlin
suspend fun write(config: WorkspaceConfigData) {
  val vaultsMap = DocValUtil.toMap(
    "vaults",
    DocVal(config.vaults, WorkspaceConfigConstants.VAULTS_DOC_VALUE)
  )

  val knownFields = mutableMapOf<String, Any?>(
    "_docFormat" to WorkspaceConfigConstants.DOC_FORMAT_VALUE,
    "_doc" to WorkspaceConfigConstants.ROOT_DOC_VALUE
  )
  knownFields.putAll(vaultsMap)

  // ... merging with cached JSON ...

  val jsonElement = mapToJsonElement(jsonStructure)
  val jsonText = json.encodeToString(JsonElement.serializer(), jsonElement)

  file(configFilePath).writeText(jsonText)
}
```

### 3. Root Cause - Serialization Bug

**Bug Location**: `anyToJsonElement()` method (lines 279-289)

```kotlin
@Suppress("UNCHECKED_CAST")
private fun anyToJsonElement(value: Any?): JsonElement {
  return when (value) {
    null -> JsonNull
    is String -> JsonPrimitive(value)
    is Number -> JsonPrimitive(value)
    is Boolean -> JsonPrimitive(value)
    is Map<*, *> -> mapToJsonElement(value as Map<String, Any?>)
    is List<*> -> JsonArray(value.map { anyToJsonElement(it) })
    else -> JsonPrimitive(value.toString())  // <-- BUG: VaultConfig falls here
  }
}
```

**Serialization Flow**:
1. `write()` creates `vaultsMap` containing `"vaults" to mapOf("notes" to VaultConfig())`
2. `mapToJsonElement()` is called on the structure
3. For each vault entry, `anyToJsonElement(VaultConfig())` is called
4. `VaultConfig` is NOT a primitive, Map, or List
5. Falls through to `else` branch: `JsonPrimitive(value.toString())`
6. Result: `"notes": "VaultConfig(placeholder=kotlin.Unit)"`

**Expected Result**: `"notes": {}`

### 4. Supporting Evidence

The `read()` method correctly handles empty vault config objects:

```kotlin
// Line 220 in extractVaults()
val vaults = vaultsDocVal.value.mapValues { VaultConfig() }
```

This shows the intent is to have empty objects `{}` for vault configs, since it discards any existing content and creates fresh `VaultConfig()` instances.

## Approaches Comparison Table

| Approach | Description | Pros | Cons | Complexity | Best For |
|----------|-------------|------|------|------------|----------|
| **A: Add VaultConfig handling in anyToJsonElement** | Add `is VaultConfig -> JsonObject(emptyMap())` before the `else` branch | Minimal change, explicit, targeted fix | Requires update if VaultConfig gains fields | Low | Immediate fix |
| **B: Make VaultConfig implement custom serialization** | Have VaultConfig provide a `toJson()` method | Encapsulates serialization logic, self-documenting | Over-engineering for empty class | Medium | If VaultConfig gains complex fields |
| **C: Use kotlinx.serialization @Serializable** | Annotate VaultConfig with @Serializable and use proper serialization | Type-safe, idiomatic Kotlin | Requires refactoring anyToJsonElement to use serializers, more invasive change | High | Full JSON serialization overhaul |
| **D: Convert VaultConfig to Map in write()** | Transform vaults map before serialization | Keeps serialization logic pure | Adds complexity to write(), obscures intent | Medium | If anyToJsonElement is untouchable |

## Recommended Fix: Approach A

**Modify `anyToJsonElement()` in WorkspaceConfigJson.kt:**

```kotlin
private fun anyToJsonElement(value: Any?): JsonElement {
  return when (value) {
    null -> JsonNull
    is String -> JsonPrimitive(value)
    is Number -> JsonPrimitive(value)
    is Boolean -> JsonPrimitive(value)
    is Map<*, *> -> mapToJsonElement(value as Map<String, Any?>)
    is List<*> -> JsonArray(value.map { anyToJsonElement(it) })
    is VaultConfig -> JsonObject(emptyMap())  // <-- ADD THIS LINE
    else -> JsonPrimitive(value.toString())
  }
}
```

**Rationale**:
- Minimal code change (1 line)
- Explicit handling makes intent clear
- No risk of breaking other serialization paths
- Easy to extend when VaultConfig gains fields in the future

**Future Consideration**: When `VaultConfig` gains fields, update the case to:
```kotlin
is VaultConfig -> JsonObject(mapOf(
  "fieldName" to anyToJsonElement(value.fieldName),
  // ... more fields
))
```

## File Locations

| File | Purpose | Key Lines |
|------|---------|-----------|
| `thorgCore/src/commonMain/kotlin/com/thorg/core/data/config/workspaceJsonConfig/WorkspaceConfigData.kt` | Data model definitions | 9-51 |
| `thorgCore/src/commonMain/kotlin/com/thorg/core/data/config/workspaceJsonConfig/WorkspaceConfigJson.kt` | JSON read/write logic | 135-170 (write), 279-289 (bug location) |
| `thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/vault/impl/VaultConfigStoreImpl.kt` | Persistence layer using WorkspaceConfigJson | All |
| `thorgCore/src/jvmTest/kotlin/com/thorg/core/data/config/workspaceJsonConfig/WorkspaceConfigJsonTest.kt` | Existing tests | All |

## Open Questions

1. **Test Coverage**: Should a specific test be added to verify vault configs serialize as `{}`? (Recommended: yes)
2. **Future VaultConfig Fields**: When VaultConfig gains fields, should the serialization use `@Serializable` annotation for type safety?
3. **Existing Data**: Are there workspace_config.json files in the wild with malformed `VaultConfig(placeholder=...)` strings that need migration?

## Sources

All code examined from:
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/`

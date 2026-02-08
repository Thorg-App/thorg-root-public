# FrontMatter Serialization - Implementation Complete

## What Was Implemented

Custom kotlinx.serialization serializers that serialize `InternalYamlElement` hierarchy and `FrontMatter` to/from natural JSON form (YAML-to-JSON style conversion).

### Mapping Rules
- `InternalYamlMap` -> JSON object with string keys
- `InternalYamlList` -> JSON array
- `InternalYamlLiteral` -> typed JSON primitive (Long, Double, Boolean, or String via type detection)
- `InternalYamlNull` -> JSON null

## Files Created

1. **`asgardCore/src/commonMain/kotlin/com/asgard/core/serialization/yaml/InternalYamlElementSerializer.kt`**
   - `InternalYamlElementSerializer` - Custom `KSerializer<InternalYamlElement>` that produces natural JSON
   - Contains `toJsonElement()` and `fromJsonElement()` conversion functions (internal visibility)
   - Contains `requireJsonEncoder()` / `requireJsonDecoder()` DRY helpers (internal visibility)
   - Works only with `JsonEncoder`/`JsonDecoder` (throws `AsgardIllegalStateException` for other formats)

2. **`asgardCore/src/commonMain/kotlin/com/asgard/core/serialization/yaml/InternalYamlMapSerializer.kt`**
   - `InternalYamlMapSerializer` - Custom `KSerializer<InternalYamlMap>` that delegates to the element serializer
   - Needed because `FrontMatter.data` is typed as `InternalYamlMap` (not `InternalYamlElement`)

3. **`thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/FrontMatterSerializer.kt`**
   - `FrontMatterSerializer` - Custom `KSerializer<FrontMatter>` that delegates to `InternalYamlMapSerializer`

4. **`asgardCore/src/jvmTest/kotlin/com/asgard/core/serialization/yaml/InternalYamlElementSerializerTest.kt`**
   - 24 tests covering serialization, deserialization, round-trip, and NaN/Infinity edge cases

5. **`thorgCore/src/jvmTest/kotlin/com/thorg/core/data/core/FrontMatterSerializerTest.kt`**
   - 7 tests covering FrontMatter serialization, deserialization, and round-trip

## Files Modified

1. **`asgardCore/src/commonMain/kotlin/com/asgard/core/serialization/yaml/InternalYaml.kt`**
   - Changed `@Serializable` to `@Serializable(with = InternalYamlElementSerializer::class)` on `InternalYamlElement`, `InternalYamlList`, `InternalYamlLiteral`, `InternalYamlNull`
   - Changed `@Serializable` to `@Serializable(with = InternalYamlMapSerializer::class)` on `InternalYamlMap`
   - Removed old comment about serialization complexity on `InternalYamlMap.value`

2. **`thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/FrontMatter.kt`**
   - Added `@Serializable(with = FrontMatterSerializer::class)` annotation
   - Replaced comment "No longer directly serializable with kotlinx.serialization" with proper KDoc
   - Added `kotlinx.serialization.Serializable` import

## Review Feedback Response

All 6 review items addressed:

| # | Severity | Status | Action Taken |
|---|----------|--------|-------------|
| IMPORTANT-1 | IMPORTANT | ADDRESSED | Replaced all `IllegalArgumentException` with `AsgardIllegalStateException` using `Val(className, ValType.CLASS)` |
| IMPORTANT-2 | IMPORTANT | ADDRESSED | Replaced `else` with exhaustive `when` branches for all 4 sealed subtypes |
| IMPORTANT-3 | IMPORTANT | ADDRESSED | Removed 3 unused `kotlinx.serialization.json` imports |
| MINOR-1 | MINOR | ADDRESSED | Removed unreachable check, replaced with direct cast + invariant comment |
| SUGGESTION-1 | SUGGESTION | ACCEPTED | Extracted `requireJsonEncoder()`/`requireJsonDecoder()` DRY helpers |
| SUGGESTION-2 | SUGGESTION | ACCEPTED | Added `.takeIf { it.isFinite() }` guard + 3 new tests for NaN/Infinity |

## Design Decisions

1. **JSON-only serializers**: The serializers require `JsonEncoder`/`JsonDecoder` because natural form serialization (type-detected primitives, string-keyed objects) is inherently a JSON concept. Other formats would need different serializers.

2. **Separate `InternalYamlMapSerializer`**: Needed because `FrontMatter.data` is typed as `InternalYamlMap`, not `InternalYamlElement`. Without a dedicated serializer on `InternalYamlMap`, kotlinx.serialization would not know to use the natural form.

3. **Type detection order**: Long -> Double (finite only) -> Boolean -> String. This matches YAML-to-JSON conversion semantics. NaN/Infinity values are treated as strings since JSON does not support them.

4. **Deserialization restores string representation**: All JSON primitives (numbers, booleans) are stored back as their string representation in `InternalYamlLiteral.value`, preserving the YAML convention that literals are strings.

## Test Results

- **InternalYamlElementSerializerTest**: 24/24 PASSED (including 3 new NaN/Infinity tests)
- **FrontMatterSerializerTest**: 7/7 PASSED
- **Build compilation**: SUCCESS for asgardCore and thorgCore (main + test)
- **Existing tests unaffected**

## Notes

- The `toJsonElement()` and `fromJsonElement()` functions are `internal` visibility, available for direct use within the asgardCore module if needed.
- The `requireJsonEncoder()` and `requireJsonDecoder()` DRY helpers are `internal`, shared by both serializer files.
- No deviations from the task requirements.

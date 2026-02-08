# FrontMatter Serialization - Private Context

## Status: COMPLETE (Review feedback addressed)

## Implementation Summary

Created custom kotlinx.serialization serializers for InternalYamlElement hierarchy and FrontMatter.

### Files Created
- `asgardCore/src/commonMain/kotlin/com/asgard/core/serialization/yaml/InternalYamlElementSerializer.kt`
- `asgardCore/src/commonMain/kotlin/com/asgard/core/serialization/yaml/InternalYamlMapSerializer.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/FrontMatterSerializer.kt`
- `asgardCore/src/jvmTest/kotlin/com/asgard/core/serialization/yaml/InternalYamlElementSerializerTest.kt`
- `thorgCore/src/jvmTest/kotlin/com/thorg/core/data/core/FrontMatterSerializerTest.kt`

### Files Modified
- `asgardCore/src/commonMain/kotlin/com/asgard/core/serialization/yaml/InternalYaml.kt` - wired custom serializers
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/FrontMatter.kt` - added @Serializable annotation

### Review Feedback Round (completed)
All 6 review items addressed:
- IMPORTANT-1: IllegalArgumentException -> AsgardIllegalStateException
- IMPORTANT-2: else -> exhaustive when branches
- IMPORTANT-3: Unused imports removed
- MINOR-1: Unreachable code removed, direct cast with comment
- SUGGESTION-1: DRY helpers extracted (requireJsonEncoder/requireJsonDecoder)
- SUGGESTION-2: NaN/Infinity guard added with 3 new tests

### Build Verification
- Full compilation passed
- All tests pass (24 element serializer + 7 front matter serializer = 31 total)
- All existing tests unaffected

### Key Design Notes
- Serializers are JSON-only (require JsonEncoder/JsonDecoder)
- Type detection: Long -> Double (finite only) -> Boolean -> String
- "007" serializes as integer 7 (consistent with YAML semantics, but lossy for leading zeros)
- NaN/Infinity/"-Infinity" serialize as JSON strings (not numbers)
- toJsonElement/fromJsonElement are internal functions in asgardCore
- requireJsonEncoder/requireJsonDecoder are internal DRY helpers shared by both serializers

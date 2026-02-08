# Plan Reviewer Private Notes

## Review Session Summary

**Date**: 2026-01-28
**Plan reviewed**: PLAN.md for YAML key order preservation

## Files Examined

1. `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/serialization/yaml/InternalYaml.kt`
   - Line 9-13: `InternalYamlMap` class - needs KDoc update per plan

2. `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/asgardCore/src/jvmMain/kotlin/com/asgard/core/serialization/yaml/SnakeYamlConverter.kt`
   - Line 18-24: `toInternalYamlElement()` Map case - uses `.associate{}`
   - Line 51-56: `toSnakeYamlElement()` Map case - uses `.associate{}`
   - Both need explicit `linkedMapOf()` per plan

3. `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/serialization/yaml/InternalYamlElementSerializer.kt`
   - Line 71-75: `toJsonElement()` Map case - uses `.associate{}`
   - Line 118-122: `fromJsonElement()` Map case - uses `.associate{}`
   - Both need explicit `linkedMapOf()` per plan

4. `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/serialization/yaml/InternalYamlMapSerializer.kt`
   - Delegates to `toJsonElement`/`fromJsonElement` - no direct changes needed

5. `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/asgardCore/src/jvmTest/kotlin/com/asgard/core/serialization/yaml/InternalYamlElementSerializerTest.kt`
   - Existing tests use `mapOf()` - plan proposes new tests with `linkedMapOf()`

6. `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/doc/yaml-key-order-preservation.md`
   - Design document - matches plan

## Key Findings

### Plan Accuracy
- All line numbers verified as accurate
- All change sites correctly identified
- No missing conversion points found

### Code Pattern Analysis
The plan proposes `linkedMapOf(*list.toTypedArray())` which:
- Creates intermediate array allocation
- Is explicit about intent
- Works correctly

Alternative patterns considered:
- `buildMap { }` - cleaner, uses LinkedHashMap internally
- `LinkedHashMap().also { }` - explicit but verbose
- Extension function - adds abstraction

### Test Coverage Assessment
- Current tests don't verify key ordering
- Proposed tests explicitly verify ordering
- 4 test cases cover: simple, nested, deep, mixed structures

## Decision Rationale

Approved with minor revisions because:
1. Plan is technically correct
2. All conversion sites identified
3. Test coverage is adequate
4. Minor suggestions are optional improvements

The `toJsonElement()` change is debatable (already preserves order) but acceptable for documentation value.

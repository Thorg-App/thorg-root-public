# PLANNER Private Notes

## Analysis Completed

Examined the following files:
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/doc/yaml-key-order-preservation.md` - Design document
- `asgardCore/src/jvmMain/kotlin/com/asgard/core/serialization/yaml/SnakeYamlConverter.kt` - YAML conversion
- `asgardCore/src/commonMain/kotlin/com/asgard/core/serialization/yaml/InternalYaml.kt` - Data classes
- `asgardCore/src/commonMain/kotlin/com/asgard/core/serialization/yaml/InternalYamlElementSerializer.kt` - JSON serialization
- `asgardCore/src/jvmTest/kotlin/com/asgard/core/serialization/yaml/InternalYamlElementSerializerTest.kt` - Existing tests

## Key Observations

1. Current code uses `.associate { }` which returns `LinkedHashMap` on JVM but this is implicit behavior.

2. Existing tests use `mapOf()` which also creates `LinkedHashMap` on JVM, but no tests explicitly verify key order.

3. `JsonObject` in kotlinx.serialization already uses `linkedMapOf()` internally, but for clarity and future-proofing we should be explicit in our code.

4. The pattern `linkedMapOf(*list.toTypedArray())` is idiomatic Kotlin for creating ordered maps from iterables.

## Decisions Made

- No need for custom extension function - the explicit pattern is clear enough
- Tests should explicitly check key order using list comparison, not just structural equality
- All 4 code sites need changes even though some might work "by accident"

## Test Strategy

Tests use non-alphabetical key names (like "zebra", "alpha", "middle") to ensure the test would fail if ordering was alphabetical rather than insertion-based.

# Implementation Review

## Summary

The implementation correctly makes YAML key ordering preservation explicit by replacing `.associate{}` calls with `buildMap{}` at all 4 conversion sites, and adds comprehensive tests for roundtrip key order preservation at various nesting levels.

The implementation follows the reviewer's suggestion to use `buildMap{}` instead of `linkedMapOf(*...toTypedArray())`, which is a cleaner pattern that avoids intermediate array allocation while providing the same `LinkedHashMap` guarantee.

## Approval Status: APPROVED

---

## Checklist Results

| Item | Status | Notes |
|------|--------|-------|
| KDoc clearly documents the ordering contract | PASS | `InternalYamlMap` now has clear KDoc stating iteration order matches YAML key order and callers MUST use order-preserving Map implementations |
| All 4 conversion sites use explicit ordering | PASS | All 4 sites now use `buildMap{}` which creates `LinkedHashMap` internally |
| Tests cover simple, nested, and deeply nested maps | PASS | 4 tests added covering: simple (1 level), nested (2 levels), deeply nested (3 levels), and maps-in-lists-in-maps |
| Tests verify key ORDER explicitly (not just structural equality) | PASS | Each test explicitly extracts and verifies key ordering with assertions like `keys shouldBe listOf("zebra", "alpha", "middle")` |
| Code follows DRY/SRP/KISS principles | PASS | Minimal changes, focused scope, clean `buildMap` pattern |
| No unnecessary changes outside scope | PASS | Only the 4 identified files were modified |

---

## Detailed Findings

### Code Changes Verified

**1. InternalYaml.kt (KDoc)**
```kotlin
/**
 * Represents a YAML map (key-value pairs).
 *
 * **Order preservation**: Iteration order of [value] matches the original YAML key order.
 * Callers MUST use order-preserving Map implementations (e.g., [LinkedHashMap] via [linkedMapOf]).
 */
```
Clear and actionable documentation.

**2. SnakeYamlConverter.kt - toInternalYamlElement() (line 20)**
```kotlin
is Map<*, *> -> {
  InternalYamlMap(
    buildMap {
      this@toInternalYamlElement.entries.forEach { (k, v) ->
        put(InternalYamlLiteral(k.toString()), v.toInternalYamlElement())
      }
    },
  )
}
```
Correctly uses `buildMap` for order preservation.

**3. SnakeYamlConverter.kt - toSnakeYamlElement() (line 54)**
```kotlin
is InternalYamlMap -> {
  buildMap {
    this@toSnakeYamlElement.value.entries.forEach { (k, v) ->
      val key = (k as? InternalYamlLiteral)?.value ?: k.toString()
      put(key, v.toSnakeYamlElement())
    }
  }
}
```
Correctly uses `buildMap` for order preservation.

**4. InternalYamlElementSerializer.kt - toJsonElement() (line 72)**
```kotlin
is InternalYamlMap -> JsonObject(
  buildMap {
    element.value.entries.forEach { (key, value) ->
      put(mapKeyToString(key), toJsonElement(value))
    }
  }
)
```
Correctly uses `buildMap` for order preservation.

**5. InternalYamlElementSerializer.kt - fromJsonElement() (line 121)**
```kotlin
is JsonObject -> InternalYamlMap(
  buildMap {
    element.entries.forEach { (key, value) ->
      put(InternalYamlLiteral(key), fromJsonElement(value))
    }
  }
)
```
Correctly uses `buildMap` for order preservation.

### Test Coverage

All 4 key order preservation tests are well-structured:

1. **Simple map key order** - Uses keys `["zebra", "alpha", "middle"]` (not alphabetical) and verifies exact order after roundtrip
2. **Nested maps (2 levels)** - Verifies order at outer (`["outer_z", "outer_a", "outer_m"]`) and inner (`["inner_z", "inner_a", "inner_m"]`) levels
3. **Deeply nested (3+ levels)** - Verifies order at levels 1, 2, and 3
4. **Maps in lists in maps** - Verifies order in top-level map and in maps nested within list elements

All tests explicitly verify key ordering (not just structural equality).

### Build Verification

Tests pass successfully:
```
BUILD SUCCESSFUL in 1s
```

---

## Observations

### Positive

1. **Clean implementation**: Using `buildMap{}` is cleaner than the originally planned `linkedMapOf(*...toTypedArray())` pattern
2. **Comprehensive tests**: The test coverage addresses the requirements well
3. **Explicit intent**: The `buildMap{}` pattern, combined with KDoc, makes the ordering guarantee explicit

### Notes

1. The existing tests in `InternalYamlElementSerializerTest` still use `mapOf()` (not `linkedMapOf()`), which is fine because those tests verify structural correctness, not key ordering. The new tests specifically use `linkedMapOf()` to create test data with explicit ordering.

2. `buildMap` in Kotlin stdlib is documented to return a `LinkedHashMap` (insertion-ordered). This is consistent across JVM and JS targets.

---

## Feedback Items

None. Implementation is correct and complete.

---

## Documentation Updates Needed

None required. The KDoc update on `InternalYamlMap` adequately documents the ordering contract.

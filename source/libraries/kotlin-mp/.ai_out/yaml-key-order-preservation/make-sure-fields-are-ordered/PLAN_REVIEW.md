# Plan Review

## Executive Summary

The plan is **solid, well-reasoned, and correctly identifies all conversion points**. The approach of making implicit behavior explicit via `linkedMapOf()` is appropriate. However, there are two concerns: (1) the proposed `linkedMapOf(*list.toTypedArray())` pattern creates unnecessary intermediate allocations, and (2) the plan misses one additional consideration regarding `toJsonElement()` for consistency.

## Approval Status: APPROVED WITH MINOR REVISIONS

---

## Feedback Items

### 1. Unnecessary Intermediate Allocations with toTypedArray()

**Severity**: Minor / Suggestion

**Description**: The plan proposes using `linkedMapOf(*list.toTypedArray())` pattern at all 4 sites. While correct, this creates an unnecessary intermediate array allocation. A cleaner pattern exists.

**Current Plan:**
```kotlin
linkedMapOf(*this.entries.map { (k, v) ->
  InternalYamlLiteral(k.toString()) to v.toInternalYamlElement()
}.toTypedArray())
```

**Recommendation**: Use `associateTo` with a pre-created `LinkedHashMap`:
```kotlin
LinkedHashMap<InternalYamlElement, InternalYamlElement>().also { map ->
  this.entries.forEach { (k, v) ->
    map[InternalYamlLiteral(k.toString())] = v.toInternalYamlElement()
  }
}
```

Or create a simple extension function (aligns with plan's "Alternative Considered" section):
```kotlin
private inline fun <K, V> Iterable<Pair<K, V>>.toLinkedHashMap(): LinkedHashMap<K, V> =
  LinkedHashMap<K, V>().also { map -> forEach { (k, v) -> map[k] = v } }
```

**Impact**: Micro-optimization only. The `linkedMapOf(*...toTypedArray())` pattern is explicit and clear. This is a suggestion, not a blocker. The plan's chosen pattern is acceptable.

---

### 2. toJsonElement() Change is Actually Unnecessary

**Severity**: Minor

**Description**: The plan includes changing `toJsonElement()` (Phase 3, Change 1) for "consistency". However, the plan itself notes that `JsonObject` already uses `linkedMapOf()` internally. Passing an ordered map to `JsonObject` preserves order regardless of whether we use `.associate{}` or `linkedMapOf()` because:
1. `.associate{}` on JVM returns `LinkedHashMap`
2. The iteration order is preserved when constructing `JsonObject`

The change to `toJsonElement()` adds no functional value - it only adds visual consistency.

**Recommendation**: Either:
- **Option A**: Remove this change (reduces scope, KISS)
- **Option B**: Keep for documentation value (the explicit `linkedMapOf` signals intent)

**Impact**: Neither choice is wrong. If the goal is purely explicitness-as-documentation, keep it. If the goal is minimal changes, remove it.

---

### 3. Test Structure Verification

**Severity**: Verification Pass

**Description**: The existing test file (`InternalYamlElementSerializerTest.kt`) uses `mapOf()` in its test data construction (lines 119, 135, 145, 146, 151, etc.). The plan correctly proposes using `linkedMapOf()` in the *new* key-order-preservation tests.

However, the existing tests using `mapOf()` still pass because:
1. `mapOf()` on JVM returns `LinkedHashMap`
2. The tests don't verify key ordering

This is fine - the new tests specifically verify ordering, while existing tests verify structural correctness.

**No action required.**

---

### 4. Missing: End-to-End YAML Roundtrip Test

**Severity**: Suggestion

**Description**: The plan tests JSON serialization roundtrip but does not include a test for the full YAML roundtrip chain:
```
YAML string -> SnakeYAML -> InternalYamlMap -> JSON -> InternalYamlMap -> SnakeYAML -> YAML string
```

The current tests verify:
- `InternalYamlMap -> JSON -> InternalYamlMap` (proposed tests)

But not:
- `YAML -> InternalYamlMap` (SnakeYamlConverter.toInternalYamlElement)
- `InternalYamlMap -> YAML` (SnakeYamlConverter.toSnakeYamlElement)

**Recommendation**: Consider adding one end-to-end test in a separate test class (e.g., `YamlMapperKeyOrderPreservationTest`) that parses YAML, roundtrips through JSON, and verifies the output YAML preserves key order.

**Impact**: Optional enhancement. The current test coverage is sufficient for the stated goal. This would be a "nice to have" for completeness.

---

## Simplification Opportunities (PARETO)

1. **Remove toJsonElement() change**: If `JsonObject` already preserves order, the change is purely cosmetic.

2. **Consider `buildMap` alternative**: Kotlin's `buildMap` uses `LinkedHashMap`:
   ```kotlin
   buildMap {
     entries.forEach { (k, v) -> put(InternalYamlLiteral(k.toString()), v.toInternalYamlElement()) }
   }
   ```
   This is cleaner than `linkedMapOf(*...toTypedArray())`.

---

## Minor Suggestions

1. **Test naming**: The proposed test names are clear and follow BDD style. Good.

2. **KDoc wording**: The proposed KDoc is clear. Consider adding a note about JavaScript numeric key reordering limitation (already documented in design doc, could be referenced).

---

## Strengths

1. **Comprehensive change identification**: All 4 conversion sites correctly identified and verified against actual code.

2. **Clear phased approach**: The phases are logically ordered - document first, then implement, then test.

3. **Good test coverage**: The 4 test cases cover the critical scenarios (simple, nested, deeply nested, mixed structures).

4. **Explicit design rationale**: The "Why linkedMapOf pattern" and "JsonObject Internal Behavior" sections show good technical reasoning.

5. **Realistic time estimate**: 1 hour is reasonable for this scope.

6. **Code matches plan**: Verified that lines 20, 52, 72, 119 in the actual source files match what the plan expects to change.

---

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Required revisions before implementation:**
None - the plan can proceed as-is.

**Recommended (optional) revisions:**
1. Consider removing `toJsonElement()` change for KISS, or keep for explicit documentation value.
2. Consider using `buildMap` instead of `linkedMapOf(*...toTypedArray())` for cleaner syntax.

The plan is ready for implementation. The minor suggestions above are optional improvements.

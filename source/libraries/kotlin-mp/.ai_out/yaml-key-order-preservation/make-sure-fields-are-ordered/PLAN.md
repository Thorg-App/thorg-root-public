# Implementation Plan: YAML Frontmatter Key Ordering Preservation

## Problem Understanding

**Goal:** Make YAML key ordering preservation explicit throughout the roundtrip chain:
`YAML -> Kotlin -> JSON -> TypeScript -> JSON -> Kotlin -> YAML`

**Current State:** Order preservation works but relies on implicit JVM behavior (`.associate{}` returns `LinkedHashMap` on JVM). This is fragile and undocumented.

**Requirements:**
1. Use explicit `linkedMapOf()` at all construction sites
2. Document the ordering contract on `InternalYamlMap`
3. Add comprehensive roundtrip tests verifying key order preservation

## Design Validation

The design document at `doc/yaml-key-order-preservation.md` is **valid and current**. No modifications needed.

The identified change sites match the current code:
- `SnakeYamlConverter.toInternalYamlElement()` - line 20
- `SnakeYamlConverter.toSnakeYamlElement()` - line 52
- `InternalYamlElementSerializer.fromJsonElement()` - line 119
- `InternalYamlElementSerializer.toJsonElement()` - line 72 (for `JsonObject` conversion)

**Note on `toJsonElement()`:** The `JsonObject` constructor already uses `linkedMapOf()` internally, but we should still use explicit ordering in our code for consistency and clarity.

---

## Implementation Phases

### Phase 1: Document the Contract on InternalYamlMap

**Goal:** Establish the ordering guarantee as a documented contract.

**File:** `asgardCore/src/commonMain/kotlin/com/asgard/core/serialization/yaml/InternalYaml.kt`

**Changes:**
1. Update KDoc on `InternalYamlMap` class to document the ordering contract:

```kotlin
/**
 * Represents a YAML map (key-value pairs).
 *
 * **Order preservation**: Iteration order of [value] matches the original YAML key order.
 * Callers MUST use order-preserving Map implementations (e.g., [LinkedHashMap] via [linkedMapOf]).
 */
@Serializable(with = InternalYamlMapSerializer::class)
data class InternalYamlMap(
  val value: Map<InternalYamlElement, InternalYamlElement>,
) : InternalYamlElement
```

**Verification:** Code compiles; KDoc visible in IDE.

---

### Phase 2: Make SnakeYamlConverter Use Explicit linkedMapOf

**Goal:** Ensure YAML parsing produces order-preserving maps explicitly.

**File:** `asgardCore/src/jvmMain/kotlin/com/asgard/core/serialization/yaml/SnakeYamlConverter.kt`

**Change 1 - `toInternalYamlElement()` (around line 16-23):**

Replace:
```kotlin
is Map<*, *> -> {
  InternalYamlMap(
    this.entries.associate { (k, v) ->
      InternalYamlLiteral(k.toString()) to v.toInternalYamlElement()
    },
  )
}
```

With:
```kotlin
is Map<*, *> -> {
  InternalYamlMap(
    linkedMapOf(*this.entries.map { (k, v) ->
      InternalYamlLiteral(k.toString()) to v.toInternalYamlElement()
    }.toTypedArray()),
  )
}
```

**Change 2 - `toSnakeYamlElement()` (around line 50-55):**

Replace:
```kotlin
is InternalYamlMap -> {
  this.value.entries.associate { (k, v) ->
    val key = (k as? InternalYamlLiteral)?.value ?: k.toString()
    key to v.toSnakeYamlElement()
  }
}
```

With:
```kotlin
is InternalYamlMap -> {
  linkedMapOf(*this.value.entries.map { (k, v) ->
    val key = (k as? InternalYamlLiteral)?.value ?: k.toString()
    key to v.toSnakeYamlElement()
  }.toTypedArray())
}
```

**Verification:** Code compiles; existing tests pass.

---

### Phase 3: Make InternalYamlElementSerializer Use Explicit linkedMapOf

**Goal:** Ensure JSON-to-InternalYaml conversion preserves order explicitly.

**File:** `asgardCore/src/commonMain/kotlin/com/asgard/core/serialization/yaml/InternalYamlElementSerializer.kt`

**Change 1 - `toJsonElement()` (around line 70-74):**

Replace:
```kotlin
is InternalYamlMap -> JsonObject(
  element.value.entries.associate { (key, value) ->
    mapKeyToString(key) to toJsonElement(value)
  }
)
```

With:
```kotlin
is InternalYamlMap -> JsonObject(
  linkedMapOf(*element.value.entries.map { (key, value) ->
    mapKeyToString(key) to toJsonElement(value)
  }.toTypedArray())
)
```

**Change 2 - `fromJsonElement()` (around line 117-121):**

Replace:
```kotlin
is JsonObject -> InternalYamlMap(
  element.entries.associate { (key, value) ->
    InternalYamlLiteral(key) to fromJsonElement(value)
  }
)
```

With:
```kotlin
is JsonObject -> InternalYamlMap(
  linkedMapOf(*element.entries.map { (key, value) ->
    InternalYamlLiteral(key) to fromJsonElement(value)
  }.toTypedArray())
)
```

**Verification:** Code compiles; existing tests pass.

---

### Phase 4: Add Roundtrip Tests for Key Order Preservation

**Goal:** Add explicit tests that verify key ordering is preserved through the roundtrip.

**File:** `asgardCore/src/jvmTest/kotlin/com/asgard/core/serialization/yaml/InternalYamlElementSerializerTest.kt`

**New Test Section:** Add a new `describe` block for key order preservation tests.

**Test Cases:**

#### Test 1: Simple Map Key Order

```kotlin
describe("key order preservation") {

  describe("GIVEN a simple map with specific key order") {
    it("THEN JSON roundtrip preserves key order") {
      // Keys intentionally NOT in alphabetical order
      val original = InternalYamlMap(
        linkedMapOf(
          InternalYamlLiteral("zebra") to InternalYamlLiteral("last"),
          InternalYamlLiteral("alpha") to InternalYamlLiteral("first"),
          InternalYamlLiteral("middle") to InternalYamlLiteral("between"),
        )
      )

      val serialized = json.encodeToString(InternalYamlElementSerializer, original)
      val deserialized = json.decodeFromString(InternalYamlElementSerializer, serialized)

      // Verify structure equality
      deserialized shouldBe original

      // Verify key order explicitly
      val keys = (deserialized as InternalYamlMap).value.keys.map {
        (it as InternalYamlLiteral).value
      }
      keys shouldBe listOf("zebra", "alpha", "middle")
    }
  }
}
```

#### Test 2: Nested Map Key Order

```kotlin
describe("GIVEN nested maps with specific key order") {
  it("THEN JSON roundtrip preserves key order at all nesting levels") {
    val original = InternalYamlMap(
      linkedMapOf(
        InternalYamlLiteral("outer_z") to InternalYamlLiteral("value1"),
        InternalYamlLiteral("outer_a") to InternalYamlMap(
          linkedMapOf(
            InternalYamlLiteral("inner_z") to InternalYamlLiteral("nested1"),
            InternalYamlLiteral("inner_a") to InternalYamlLiteral("nested2"),
            InternalYamlLiteral("inner_m") to InternalYamlLiteral("nested3"),
          )
        ),
        InternalYamlLiteral("outer_m") to InternalYamlLiteral("value2"),
      )
    )

    val serialized = json.encodeToString(InternalYamlElementSerializer, original)
    val deserialized = json.decodeFromString(InternalYamlElementSerializer, serialized)

    // Verify outer key order
    val outerKeys = (deserialized as InternalYamlMap).value.keys.map {
      (it as InternalYamlLiteral).value
    }
    outerKeys shouldBe listOf("outer_z", "outer_a", "outer_m")

    // Verify inner key order
    val innerMap = deserialized.value[InternalYamlLiteral("outer_a")] as InternalYamlMap
    val innerKeys = innerMap.value.keys.map { (it as InternalYamlLiteral).value }
    innerKeys shouldBe listOf("inner_z", "inner_a", "inner_m")
  }
}
```

#### Test 3: Deeply Nested Structure (3+ levels)

```kotlin
describe("GIVEN deeply nested structure with 3+ levels") {
  it("THEN JSON roundtrip preserves key order at all depths") {
    val original = InternalYamlMap(
      linkedMapOf(
        InternalYamlLiteral("level1_b") to InternalYamlMap(
          linkedMapOf(
            InternalYamlLiteral("level2_z") to InternalYamlMap(
              linkedMapOf(
                InternalYamlLiteral("level3_c") to InternalYamlLiteral("deep"),
                InternalYamlLiteral("level3_a") to InternalYamlLiteral("deeper"),
              )
            ),
            InternalYamlLiteral("level2_a") to InternalYamlLiteral("value"),
          )
        ),
        InternalYamlLiteral("level1_a") to InternalYamlLiteral("top"),
      )
    )

    val serialized = json.encodeToString(InternalYamlElementSerializer, original)
    val deserialized = json.decodeFromString(InternalYamlElementSerializer, serialized)

    // Verify level 1 order
    val level1Keys = (deserialized as InternalYamlMap).value.keys.map {
      (it as InternalYamlLiteral).value
    }
    level1Keys shouldBe listOf("level1_b", "level1_a")

    // Verify level 2 order
    val level2 = deserialized.value[InternalYamlLiteral("level1_b")] as InternalYamlMap
    val level2Keys = level2.value.keys.map { (it as InternalYamlLiteral).value }
    level2Keys shouldBe listOf("level2_z", "level2_a")

    // Verify level 3 order
    val level3 = level2.value[InternalYamlLiteral("level2_z")] as InternalYamlMap
    val level3Keys = level3.value.keys.map { (it as InternalYamlLiteral).value }
    level3Keys shouldBe listOf("level3_c", "level3_a")
  }
}
```

#### Test 4: Map Inside List Inside Map

```kotlin
describe("GIVEN map containing list containing maps") {
  it("THEN JSON roundtrip preserves key order in maps within lists") {
    val original = InternalYamlMap(
      linkedMapOf(
        InternalYamlLiteral("items") to InternalYamlList(
          listOf(
            InternalYamlMap(
              linkedMapOf(
                InternalYamlLiteral("z_field") to InternalYamlLiteral("first_item"),
                InternalYamlLiteral("a_field") to InternalYamlLiteral("first_value"),
              )
            ),
            InternalYamlMap(
              linkedMapOf(
                InternalYamlLiteral("y_field") to InternalYamlLiteral("second_item"),
                InternalYamlLiteral("b_field") to InternalYamlLiteral("second_value"),
              )
            ),
          )
        ),
        InternalYamlLiteral("metadata") to InternalYamlLiteral("info"),
      )
    )

    val serialized = json.encodeToString(InternalYamlElementSerializer, original)
    val deserialized = json.decodeFromString(InternalYamlElementSerializer, serialized)

    // Verify top-level order
    val topKeys = (deserialized as InternalYamlMap).value.keys.map {
      (it as InternalYamlLiteral).value
    }
    topKeys shouldBe listOf("items", "metadata")

    // Verify first list item map order
    val list = deserialized.value[InternalYamlLiteral("items")] as InternalYamlList
    val firstItemKeys = (list.value[0] as InternalYamlMap).value.keys.map {
      (it as InternalYamlLiteral).value
    }
    firstItemKeys shouldBe listOf("z_field", "a_field")

    // Verify second list item map order
    val secondItemKeys = (list.value[1] as InternalYamlMap).value.keys.map {
      (it as InternalYamlLiteral).value
    }
    secondItemKeys shouldBe listOf("y_field", "b_field")
  }
}
```

**Verification:** All new tests pass; test output shows correct key ordering.

---

## Acceptance Criteria

1. **Code Changes:**
   - [ ] `InternalYamlMap` has KDoc documenting the ordering contract
   - [ ] `SnakeYamlConverter.toInternalYamlElement()` uses explicit `linkedMapOf()`
   - [ ] `SnakeYamlConverter.toSnakeYamlElement()` uses explicit `linkedMapOf()`
   - [ ] `InternalYamlElementSerializer.toJsonElement()` uses explicit `linkedMapOf()`
   - [ ] `InternalYamlElementSerializer.fromJsonElement()` uses explicit `linkedMapOf()`

2. **Tests:**
   - [ ] Test for simple map key order preservation
   - [ ] Test for nested map (2 levels) key order preservation
   - [ ] Test for deeply nested (3+ levels) key order preservation
   - [ ] Test for maps inside lists inside maps key order preservation

3. **Build:**
   - [ ] `./gradlew asgardCore:compileKotlinJvm asgardCore:compileTestKotlinJvm` succeeds
   - [ ] `./gradlew singleJvmTestAuto -PtestClass="com.asgard.core.serialization.yaml.InternalYamlElementSerializerTest"` passes

---

## Technical Notes

### Why `linkedMapOf(*list.toTypedArray())` Pattern?

The `linkedMapOf()` function creates an explicitly ordered `LinkedHashMap`. The spread operator with `toTypedArray()` is needed because:
1. `linkedMapOf()` takes vararg `Pair<K, V>` not an `Iterable`
2. This pattern clearly signals intent: "I want ordered map, not default map"

### Alternative Considered: Custom Extension Function

Could create `fun <K, V> Iterable<Pair<K, V>>.toLinkedMap() = linkedMapOf(*this.toTypedArray())`

**Decision:** Not recommended for this task. The explicit pattern is clear enough and avoids adding another abstraction. If this pattern spreads, consider adding the extension later.

### JsonObject Internal Behavior

`kotlinx.serialization.json.JsonObject` already uses `linkedMapOf()` internally in its constructor. However, we still use explicit ordering in our code for:
1. Clarity of intent
2. Protection against future library changes
3. Consistency across all conversion points

---

## Estimated Effort

- Phase 1 (KDoc): 5 minutes
- Phase 2 (SnakeYamlConverter): 10 minutes
- Phase 3 (InternalYamlElementSerializer): 10 minutes
- Phase 4 (Tests): 30 minutes
- Verification: 10 minutes

**Total:** ~1 hour

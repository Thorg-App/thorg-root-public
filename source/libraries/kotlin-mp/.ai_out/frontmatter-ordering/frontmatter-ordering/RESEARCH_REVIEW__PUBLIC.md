# Research Review: Preserving YAML Frontmatter Key Order Through JSON Roundtrip

## Overall Assessment: APPROVE (with minor suggestions)

The research is thorough, technically accurate, and provides a sound recommendation that aligns with the 80/20 principle.

---

## Strengths

1. **Comprehensive coverage of the data flow**: The research correctly traces the complete path from YAML parsing through JSON serialization to JavaScript and back, identifying all relevant touchpoints.

2. **Accurate technical claims**: The claims about SnakeYAML, `associate()`, `JsonObject`, and JavaScript ordering behavior are correct and verified against the actual codebase.

3. **Pragmatic risk assessment**: The observation that numeric string keys in frontmatter are rare is well-founded - typical frontmatter uses descriptive keys like `title`, `id`, `tags`, etc.

---

## Verification Results

### Claim: SnakeYAML returns LinkedHashMap
**VERIFIED**: `SnakeYamlConverter.kt` line 7 documents this: `LinkedHashMap<String, Any?> for maps`

### Claim: `associate()` preserves order
**VERIFIED**: In `SnakeYamlConverter.kt` lines 19-24 and `InternalYamlElementSerializer.kt` lines 118-122, the code uses `.associate { }` which returns `LinkedHashMap` on JVM. However, the research correctly notes this is an implementation detail, not a documented contract.

### Claim: InternalYamlMap uses plain `Map` type
**VERIFIED**: In `InternalYaml.kt` line 12: `val value: Map<InternalYamlElement, InternalYamlElement>`

### Claim: toSnakeYamlElement also uses associate
**VERIFIED**: In `SnakeYamlConverter.kt` line 52: `this.value.entries.associate { ... }` - this preserves order when converting back for YAML output.

### Missing serializer check
The `InternalYamlMapSerializer.kt` delegates to `fromJsonElement()` which uses `.associate { }` - order is preserved.

---

## Critical Issues

None. The research is sound.

---

## Suggestions (Non-blocking)

### [SUGGESTION] Add test for explicit order preservation

- **Issue**: The existing tests in `InternalYamlElementSerializerTest.kt` do not explicitly verify key ordering is preserved through the roundtrip. They test equality of the deserialized object, but since `InternalYamlMap` is a data class using `Map`, equality might pass even if order differs (depends on Map implementation).
- **Impact**: Without explicit order testing, regressions could go undetected.
- **Recommendation**: Add a test that explicitly checks key order:
  ```kotlin
  it("THEN key order is preserved in roundtrip") {
    val original = InternalYamlMap(
      linkedMapOf(
        InternalYamlLiteral("z_last") to InternalYamlLiteral("1"),
        InternalYamlLiteral("a_first") to InternalYamlLiteral("2"),
        InternalYamlLiteral("m_middle") to InternalYamlLiteral("3"),
      )
    )
    val serialized = json.encodeToString(InternalYamlElementSerializer, original)
    val deserialized = json.decodeFromString(InternalYamlElementSerializer, serialized)

    deserialized.value.keys.map { (it as InternalYamlLiteral).value } shouldBe
      listOf("z_last", "a_first", "m_middle")
  }
  ```

### [SUGGESTION] Document the order preservation contract

- **Issue**: The recommendation includes adding KDoc to `InternalYamlMap`, but doesn't specify the exact wording.
- **Impact**: Unclear documentation could lead to future developers inadvertently breaking the contract.
- **Recommendation**: The KDoc should explicitly state:
  ```kotlin
  /**
   * Represents a YAML map (key-value pairs).
   *
   * **Order preservation contract**: The iteration order of [value] MUST match the original
   * YAML key order. Implementations MUST use order-preserving Map implementations
   * (e.g., [LinkedHashMap]) when constructing instances.
   */
  ```

### [SUGGESTION] Consider using `linkedMapOf` in toSnakeYamlElement

- **Issue**: The research focuses on `toInternalYamlElement()` and `fromJsonElement()`, but `toSnakeYamlElement()` at line 52 also uses `.associate { }` which should be made explicit.
- **Impact**: Minor - SnakeYAML respects LinkedHashMap order when dumping.
- **Recommendation**: For consistency, also use explicit `linkedMapOf()` in `toSnakeYamlElement()`.

---

## Missing Perspectives

### Alternative: Factory function vs constructor change

The research proposes a factory function `InternalYamlMap.of(...)` but also mentions changing the property type to `LinkedHashMap` as "breaking but more explicit." A clearer recommendation on which to prefer would be helpful.

**My assessment**: The factory function approach is better - it's non-breaking and provides a clear API. Changing the type to `LinkedHashMap` would be unnecessarily restrictive since the interface `Map` with documented ordering contract is sufficient.

### JS target consideration

The research mentions Kotlin MP but doesn't verify whether `linkedMapOf()` has the same guarantees on the JS target. Since this is in `commonMain`, it should work on JS as well, but this could be explicitly verified.

---

## Verdict

**APPROVE**

The research correctly identifies that:
1. Order IS already preserved in practice through the current chain
2. The main issue is reliance on implicit behavior
3. Approach A (explicit `linkedMapOf()`) is the right fix based on 80/20 principle
4. Numeric keys in frontmatter are rare edge cases not worth the complexity of Approach B

The recommendation is sound, implementable, and appropriately scoped.

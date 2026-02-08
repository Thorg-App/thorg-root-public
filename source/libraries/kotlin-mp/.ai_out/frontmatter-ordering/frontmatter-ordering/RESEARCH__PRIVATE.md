# Research Private Notes: Frontmatter Key Ordering

## Investigation Summary

### Files Examined

1. `thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/FrontMatter.kt`
   - Wraps `InternalYamlMap`
   - Uses `FrontMatterSerializer` for kotlinx.serialization

2. `asgardCore/src/commonMain/kotlin/com/asgard/core/serialization/yaml/InternalYaml.kt`
   - `InternalYamlMap` uses `Map<InternalYamlElement, InternalYamlElement>`
   - Type is abstract `Map`, not concrete `LinkedHashMap`

3. `asgardCore/src/commonMain/kotlin/com/asgard/core/serialization/yaml/InternalYamlElementSerializer.kt`
   - `toJsonElement()` - converts to `JsonObject` via `.associate { }`
   - `fromJsonElement()` - converts from `JsonObject` via `.associate { }`
   - Both use implicit order preservation through `.associate { }`

4. `asgardCore/src/commonMain/kotlin/com/asgard/core/serialization/yaml/InternalYamlMapSerializer.kt`
   - Delegates to `InternalYamlElementSerializer`

5. `asgardCore/src/jvmMain/kotlin/com/asgard/core/serialization/yaml/SnakeYamlConverter.kt`
   - `toInternalYamlElement()` - converts from SnakeYAML's `LinkedHashMap`
   - `toSnakeYamlElement()` - converts to Map for SnakeYAML dump
   - Uses `.associate { }` which returns `LinkedHashMap` on JVM

6. `asgardCore/src/jvmMain/kotlin/com/asgard/core/serialization/yaml/impl/YamlMapperDefault.kt`
   - Uses SnakeYAML with `DumperOptions.FlowStyle.BLOCK`
   - SnakeYAML preserves order when using `LinkedHashMap`

### Key Technical Findings

#### kotlinx.serialization JsonObject Source Code

Confirmed via GitHub that `buildJsonObject` uses `linkedMapOf()`:
```kotlin
private val content: MutableMap<String, JsonElement> = linkedMapOf()
```

This means `JsonObject` preserves insertion order.

#### Kotlin .associate { } Returns LinkedHashMap

On JVM, `Iterable.associate { }` returns `LinkedHashMap`:
```kotlin
public inline fun <T, K, V> Iterable<T>.associate(transform: (T) -> Pair<K, V>): Map<K, V> {
    val capacity = mapCapacity(collectionSizeOrDefault(10)).coerceAtLeast(16)
    return associateTo(LinkedHashMap<K, V>(capacity), transform)
}
```

So the current code DOES preserve order, but it's implicit/undocumented.

#### JavaScript Numeric Key Reordering

This is a real issue in ES2015+. Example:
```javascript
JSON.parse('{"foo":1,"2":"two","bar":3}')
// Result: {2: "two", foo: 1, bar: 3}
// "2" moved to front!
```

However, this only affects keys that are valid array indices (non-negative integers).

### Decision Rationale

Chose Approach A (Explicit LinkedHashMap) because:

1. **Pareto principle**: 80% of the value with minimal effort
2. **Realistic assessment**: Numeric keys in frontmatter are extremely rare
3. **Low risk**: Current behavior already works, just making it explicit
4. **No breaking changes**: Client API remains the same

If numeric keys become important later, Approach B can be added as an opt-in feature.

### Potential Future Enhancement

If needed, could add a "strict mode" serialization that uses array format:
```kotlin
object StrictOrderFrontMatterSerializer : KSerializer<FrontMatter> {
  // Serializes as [["key1", value1], ["key2", value2], ...]
}
```

But this should only be done if there's actual demand.

### Test Recommendations

1. **Unit test**: Verify `InternalYamlMap` created via `.associate` preserves order
2. **Integration test**: Full YAML -> JSON -> YAML roundtrip with 10+ keys
3. **Edge case test**: Numeric string keys (if we want to document the limitation)

### Open Items for Follow-up

- [ ] Check if there's existing client-side code that processes frontmatter
- [ ] Verify no existing frontmatter in the vault uses numeric keys
- [ ] Consider adding `@JvmInline value class OrderPreservingMap` for type safety

---

*Notes compiled: 2026-01-28*

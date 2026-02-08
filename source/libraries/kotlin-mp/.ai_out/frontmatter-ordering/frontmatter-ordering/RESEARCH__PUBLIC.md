# Research: Preserving YAML Frontmatter Key Order Through JSON Roundtrip

## Summary

- **Key order IS already preserved** in the current implementation chain: SnakeYAML uses `LinkedHashMap`, Kotlin's `mapOf()` preserves insertion order, kotlinx.serialization's `JsonObject` uses `LinkedHashMap` internally, and ES2015+ JavaScript preserves string key order during JSON parse/stringify.
- **The main risk** is numeric string keys in frontmatter (e.g., `"1": "value"`) which JavaScript will reorder to come first, before non-numeric keys.
- **The current `InternalYamlMap` uses `Map<InternalYamlElement, InternalYamlElement>`** without explicitly specifying `LinkedHashMap`, which relies on implicit behavior that varies by call site.
- **Simple fix recommended**: Change `InternalYamlMap` construction to explicitly use `linkedMapOf()` to guarantee order preservation at all call sites.
- **Alternative (array-of-entries format)** provides bulletproof order preservation but adds complexity to the client-side API.

## Research Questions

1. What guarantees does JSON actually provide for key ordering?
2. What does ES2015+ JavaScript/TypeScript guarantee for object key ordering?
3. What does kotlinx.serialization do with Map serialization?
4. How does YAML parsing preserve order when reading?
5. How does YAML serialization respect order when writing?
6. What approaches exist for preserving order through the roundtrip?

## Findings

### 1. JSON Specification and Key Ordering

The JSON specification (RFC 8259) states that "an object is an **unordered** collection of zero or more name/value pairs." However, in practice:

- Most JSON parsers preserve key order from the input
- `JSON.stringify()` preserves key order for string keys (with the numeric key exception below)
- `JSON.parse()` preserves key order for string keys

**Key insight**: JSON itself doesn't guarantee order, but implementations typically preserve it.

### 2. ES2015+ JavaScript Object Key Ordering

ES2015 introduced a defined iteration order for object properties (Section 9.1.12 `[[OwnPropertyKeys]]`):

1. **Integer/numeric indices** (keys that parse to non-negative integers like `"0"`, `"1"`, `"42"`) - sorted numerically, come FIRST
2. **String keys** - in insertion/creation order, come SECOND
3. **Symbol keys** - in insertion order, come LAST

**Critical implication**: If frontmatter contains numeric string keys like `"1"`, `"2"`, or `"123"`, JavaScript will reorder them to come before non-numeric keys, breaking the original YAML order.

Example:
```javascript
const obj = { "foo": "a", "1": "b", "bar": "c" };
Object.keys(obj); // ["1", "foo", "bar"] - "1" moved to front!
```

This is the **primary risk** for frontmatter roundtrip order preservation.

### 3. kotlinx.serialization JsonObject Behavior

- `JsonObject` wraps a `Map<String, JsonElement>` via delegation
- `buildJsonObject { }` internally uses `linkedMapOf()` which creates a `LinkedHashMap`
- When parsing JSON, the library uses ordered map construction
- **Iteration order IS preserved** for the keys as they appear in the JSON

Verified in source code:
```kotlin
// JsonElementBuilders.kt
private val content: MutableMap<String, JsonElement> = linkedMapOf()
```

### 4. Kotlin Standard Library Map Behavior

- `mapOf()` and `mutableMapOf()` return `LinkedHashMap` on JVM, which preserves insertion order
- However, this is an **implementation detail**, not a guaranteed contract
- For explicit order preservation, use `linkedMapOf()`

### 5. SnakeYAML Behavior (Current YAML Parser)

From `SnakeYamlConverter.kt` comments and documentation:
- SnakeYAML's `load()` returns `LinkedHashMap<String, Any?>` for maps by default
- **Order IS preserved** when loading YAML
- When dumping, using `LinkedHashMap` preserves the order in output

Current code in `SnakeYamlConverter.kt`:
```kotlin
is Map<*, *> -> {
  InternalYamlMap(
    this.entries.associate { (k, v) ->
      InternalYamlLiteral(k.toString()) to v.toInternalYamlElement()
    },
  )
}
```

The `.associate { }` returns a `LinkedHashMap` on JVM, preserving order.

### 6. Current InternalYamlMap Implementation

From `InternalYaml.kt`:
```kotlin
data class InternalYamlMap(
  val value: Map<InternalYamlElement, InternalYamlElement>,
)
```

**Issue**: The type is `Map`, not `LinkedHashMap`. While construction typically uses order-preserving operations, there's no compile-time guarantee. A caller could pass a `HashMap` and lose order.

### 7. JSON-to-InternalYaml Deserialization

From `InternalYamlElementSerializer.kt`:
```kotlin
is JsonObject -> InternalYamlMap(
  element.entries.associate { (key, value) ->
    InternalYamlLiteral(key) to fromJsonElement(value)
  }
)
```

The `.associate { }` on `JsonObject.entries` preserves the order from the JSON, but again relies on implicit behavior.

## Approaches Comparison Table

| Approach | Description | Complexity | Client Ergonomics | Code Changes | Pros | Cons |
|----------|-------------|------------|-------------------|--------------|------|------|
| **A: Explicit LinkedHashMap** | Change `InternalYamlMap` to explicitly use/require `LinkedHashMap` | Low | Excellent (no change) | Minimal - add factory function or change constructors | Simple, no client changes, maintains current API | Doesn't fix JS numeric key reordering issue |
| **B: Array-of-Entries JSON Format** | Serialize maps as `[[key, value], ...]` arrays instead of `{key: value}` | Medium | Poor - requires map reconstruction | Moderate - new serializers, client-side utilities | Bulletproof order preservation, handles numeric keys | Awkward client API, breaks natural JSON form, more code |
| **C: Separate Order Metadata** | Send `{data: {...}, keyOrder: ["key1", "key2"]}` | Medium | Fair - need to use helper to iterate | Moderate - wrapper type, client utilities | Maintains natural JSON for data access | Redundancy, synchronization risk, more data over wire |
| **D: Status Quo + Documentation** | Document that numeric keys may be reordered | None | Excellent | None | Zero effort | Doesn't solve the numeric key issue |
| **E: Hybrid (Natural + Order Array)** | `{entries: {...}, order: [...]}` only for maps with numeric keys | High | Fair - conditional logic | Significant - detection, dual formats | Best of both worlds when needed | Complexity, inconsistent format |

## Detailed Approach Analysis

### Approach A: Explicit LinkedHashMap (RECOMMENDED)

**Changes Required:**
1. Add factory function `InternalYamlMap.of(vararg pairs)` that explicitly uses `linkedMapOf()`
2. Update `InternalYamlMap` constructor KDoc to document order-preservation requirement
3. Optionally change the `value` property type to `LinkedHashMap` (breaking but more explicit)

**Example:**
```kotlin
data class InternalYamlMap(
  val value: Map<InternalYamlElement, InternalYamlElement>,
) : InternalYamlElement {
  companion object {
    fun of(vararg pairs: Pair<InternalYamlElement, InternalYamlElement>): InternalYamlMap =
      InternalYamlMap(linkedMapOf(*pairs))
  }
}
```

**Trade-off**: Does NOT solve the JavaScript numeric key reordering problem. If a frontmatter key is `"1"` or `"123"`, JavaScript will still reorder it.

### Approach B: Array-of-Entries JSON Format

**JSON Format:**
```json
{
  "entries": [
    ["title", "My Note"],
    ["id", "abc123"],
    ["1", "numeric key preserved"],
    ["tags", ["a", "b"]]
  ]
}
```

**Client-Side:**
```typescript
// To work with the data:
const entries: [string, JsonValue][] = frontmatter.entries;
const asMap = new Map(entries);
const asObject = Object.fromEntries(entries); // Warning: may reorder numeric keys
```

**Trade-off**: Bulletproof but awkward to use. Client needs utilities to work with entries.

### Approach C: Separate Order Metadata

**JSON Format:**
```json
{
  "data": {
    "title": "My Note",
    "id": "abc123",
    "1": "numeric key"
  },
  "keyOrder": ["title", "id", "1"]
}
```

**Trade-off**: Natural data access but redundant, and requires discipline to use `keyOrder` for iteration.

## Risk Assessment: Numeric Keys in Frontmatter

**Question**: How likely are numeric string keys in YAML frontmatter?

Typical frontmatter:
```yaml
---
title: My Note
id: abc123
created: 1700000000
tags:
  - kotlin
  - serialization
---
```

Keys like `title`, `id`, `created`, `tags` are all non-numeric strings. Numeric keys would be unusual:
```yaml
---
1: first item
2: second item
---
```

**Assessment**: Numeric string keys in frontmatter are **rare**. Most frontmatter follows conventions with descriptive string keys.

## Sources

- [Property order is predictable in JavaScript objects since ES2015](https://www.stefanjudis.com/today-i-learned/property-order-is-predictable-in-javascript-objects-since-es2015/)
- [The Order of Javascript Object Keys - DEV Community](https://dev.to/frehner/the-order-of-js-object-keys-458d)
- [JSON.stringify() - MDN](https://developer.mozilla.org/en-US/docs/Web/JavaScript/Reference/Global_Objects/JSON/stringify)
- [Parsing YAML with SnakeYAML - Baeldung](https://www.baeldung.com/java-snake-yaml)
- [linkedMapOf - Kotlin Documentation](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin.collections/linked-map-of.html)
- [Working With Maps in Kotlin - Baeldung](https://www.baeldung.com/kotlin/maps)
- [kotlinx.serialization JsonObject](https://kotlinlang.org/api/kotlinx.serialization/kotlinx-serialization-json/kotlinx.serialization.json/-json-object/)
- [Preserve front matter ordering - python-frontmatter Issue #26](https://github.com/eyeseast/python-frontmatter/issues/26)
- [YAML key order preservation discussion - eemeli/yaml](https://github.com/eemeli/yaml/discussions/608)

## Open Questions

1. **Does Thorg have any use cases with numeric frontmatter keys?** If not, Approach A is sufficient.
2. **What is the client-side code that handles frontmatter?** Need to verify it doesn't inadvertently convert to `Object` losing order.
3. **Is there existing TypeScript code that iterates frontmatter keys?** If using `for-in` or `Object.keys()`, order should be preserved for non-numeric keys.

## Recommendation

**Approach A (Explicit LinkedHashMap)** is recommended based on the 80/20 principle:

1. **Low complexity**: Minimal code changes
2. **No client changes**: Maintains current natural JSON API
3. **Sufficient for real-world use**: Numeric keys in frontmatter are rare
4. **Explicit is better**: Makes order preservation a documented contract, not implicit behavior

### Implementation Steps

1. Add `linkedMapOf()` explicitly in `SnakeYamlConverter.toInternalYamlElement()`:
   ```kotlin
   is Map<*, *> -> {
     InternalYamlMap(
       linkedMapOf(*this.entries.map { (k, v) ->
         InternalYamlLiteral(k.toString()) to v.toInternalYamlElement()
       }.toTypedArray())
     )
   }
   ```

2. Add `linkedMapOf()` explicitly in `InternalYamlElementSerializer.fromJsonElement()`:
   ```kotlin
   is JsonObject -> InternalYamlMap(
     linkedMapOf(*element.entries.map { (key, value) ->
       InternalYamlLiteral(key) to fromJsonElement(value)
     }.toTypedArray())
   )
   ```

3. Update `InternalYamlMap` KDoc to document order-preservation guarantee

4. Add a test that verifies key order is preserved through the full roundtrip:
   YAML -> InternalYamlMap -> JSON -> TypeScript (simulated) -> JSON -> InternalYamlMap -> YAML

### If Numeric Keys Become a Requirement

If the need arises for bulletproof numeric key handling, Approach B (array-of-entries) can be implemented as an **optional alternative serialization mode**, keeping the natural JSON format as default.

---

*Research completed: 2026-01-28*

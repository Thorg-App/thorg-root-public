# YAML Frontmatter Key Order Preservation

## Problem

Preserve YAML frontmatter key ordering through the roundtrip:
`YAML → Kotlin → JSON → TypeScript → JSON → Kotlin → YAML`

## Current State

Order **IS preserved** through the existing chain:

| Component | Behavior |
|-----------|----------|
| SnakeYAML | Returns `LinkedHashMap` when parsing |
| Kotlin `.associate{}` | Returns `LinkedHashMap` on JVM |
| kotlinx.serialization `JsonObject` | Uses `linkedMapOf()` internally |
| ES2015+ JavaScript | Preserves string key insertion order |

**Issue**: Current code relies on implicit behavior, not explicit guarantees.

## Solution

Make order preservation explicit by using `linkedMapOf()` at construction sites.

### Implementation

1. **SnakeYamlConverter.toInternalYamlElement()** - use explicit `linkedMapOf()`:
   ```kotlin
   is Map<*, *> -> InternalYamlMap(
     linkedMapOf(*this.entries.map { (k, v) ->
       InternalYamlLiteral(k.toString()) to v.toInternalYamlElement()
     }.toTypedArray())
   )
   ```

2. **InternalYamlElementSerializer.fromJsonElement()** - use explicit `linkedMapOf()`:
   ```kotlin
   is JsonObject -> InternalYamlMap(
     linkedMapOf(*element.entries.map { (key, value) ->
       InternalYamlLiteral(key) to fromJsonElement(value)
     }.toTypedArray())
   )
   ```

3. **SnakeYamlConverter.toSnakeYamlElement()** - use explicit `linkedMapOf()` for consistency

4. **InternalYamlMap KDoc** - document the contract:
   ```kotlin
   /**
    * Represents a YAML map (key-value pairs).
    *
    * **Order preservation**: Iteration order of [value] matches original YAML key order.
    * Callers MUST use order-preserving Map implementations (e.g., [LinkedHashMap]).
    */
   ```

5. **Add roundtrip test** verifying key order preservation

## Known Limitation

JavaScript reorders numeric string keys (`"1"`, `"42"`) before non-numeric keys per ES2015 spec. This does not affect Thorg as numeric frontmatter keys are not used.

## References

- [ES2015 Object Key Order](https://www.stefanjudis.com/today-i-learned/property-order-is-predictable-in-javascript-objects-since-es2015/)
- [SnakeYAML LinkedHashMap behavior](https://www.baeldung.com/java-snake-yaml)
- [Kotlin linkedMapOf](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin.collections/linked-map-of.html)

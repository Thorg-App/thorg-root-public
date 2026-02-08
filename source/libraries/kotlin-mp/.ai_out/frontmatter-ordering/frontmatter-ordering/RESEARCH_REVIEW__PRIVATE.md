# Research Review - Private Notes

## Files Examined

- `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/serialization/yaml/InternalYaml.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/serialization/yaml/InternalYamlElementSerializer.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/serialization/yaml/InternalYamlMapSerializer.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/asgardCore/src/jvmMain/kotlin/com/asgard/core/serialization/yaml/SnakeYamlConverter.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/asgardCore/src/jvmMain/kotlin/com/asgard/core/serialization/yaml/impl/YamlMapperDefault.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/asgardCore/src/jvmTest/kotlin/com/asgard/core/serialization/yaml/InternalYamlElementSerializerTest.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/FrontMatterSerializer.kt`

## Key Verification Points

1. **SnakeYAML behavior**: The converter comment on line 7 confirms LinkedHashMap usage.

2. **associate() behavior**: Used in 3 places:
   - `SnakeYamlConverter.toInternalYamlElement()` line 20
   - `InternalYamlElementSerializer.fromJsonElement()` line 119
   - `SnakeYamlConverter.toSnakeYamlElement()` line 52

3. **Test coverage gap**: The existing roundtrip test uses `shouldBe` which compares equality. Since `InternalYamlMap` is a data class wrapping `Map`, and `Map.equals()` compares contents regardless of order, the test WOULD pass even if order was not preserved. This is a subtle but important gap.

4. **JsonObject internals**: The research cites `buildJsonObject` using `linkedMapOf()` internally. This is correct per kotlinx.serialization implementation. The `JsonObject.entries` iteration order matches parse order.

## Implementation Notes for Executor

The implementation should change these specific locations:

1. `SnakeYamlConverter.kt` line 19-24:
   ```kotlin
   is Map<*, *> -> {
     InternalYamlMap(
       linkedMapOf(*this.entries.map { (k, v) ->
         InternalYamlLiteral(k.toString()) to v.toInternalYamlElement()
       }.toTypedArray())
     )
   }
   ```

2. `InternalYamlElementSerializer.kt` line 118-122:
   ```kotlin
   is JsonObject -> InternalYamlMap(
     linkedMapOf(*element.entries.map { (key, value) ->
       InternalYamlLiteral(key) to fromJsonElement(value)
     }.toTypedArray())
   )
   ```

3. `SnakeYamlConverter.kt` line 51-55 (toSnakeYamlElement):
   ```kotlin
   is InternalYamlMap -> {
     linkedMapOf(*this.value.entries.map { (k, v) ->
       val key = (k as? InternalYamlLiteral)?.value ?: k.toString()
       key to v.toSnakeYamlElement()
     }.toTypedArray())
   }
   ```

4. Add KDoc to `InternalYaml.kt` for `InternalYamlMap`.

5. Add explicit order verification test.

## Potential Issues Not Covered

- What if a user directly constructs `InternalYamlMap(hashMapOf(...))` elsewhere in the codebase? A grep for `InternalYamlMap(` would reveal all construction sites.

- The `toJsonElement()` function in `InternalYamlElementSerializer.kt` lines 71-75 uses `.associate { }` on `element.value.entries` - this also needs to be explicit for consistency (though JsonObject construction handles this).

Actually, looking more closely at line 71-75:
```kotlin
is InternalYamlMap -> JsonObject(
  element.value.entries.associate { (key, value) ->
    mapKeyToString(key) to toJsonElement(value)
  }
)
```

This creates a `JsonObject` from the map. The `JsonObject` constructor takes a `Map<String, JsonElement>` and internally stores it. Since `associate` returns `LinkedHashMap` and `JsonObject` wraps this map, order is preserved. But for explicitness, this could also use `linkedMapOf`.

# PLANNER Private Notes: yaml-to-snake-yaml

## Research Summary

### Current State Analysis

1. **yamlkt Library**
   - Version: 0.13.0
   - Multiplatform: JVM, JS, Native
   - Issue: Fails to parse YAML with colons in values (e.g., `git@github.com:user/repo.git`)
   - Location: `commonMain` dependency in asgardCore

2. **SnakeYAML Library**
   - Version to use: 2.2 (latest stable)
   - JVM-only
   - Properly handles colons in values
   - Already used as runtime dependency in thorgServer

3. **Architecture Observations**
   - `YamlMapper` interface in commonMain with `expect fun yamlMapper()`
   - Only JVM `actual` implementation exists (`YamlMapperDefault`)
   - iOS doesn't have yamlMapper implementation (which is fine)
   - `InternalYamlElement` family provides platform-independent YAML representation

### Key Technical Details

**SnakeYAML API:**
```kotlin
// Parsing
val yaml = Yaml()
val result: LinkedHashMap<String, Any?> = yaml.load(yamlString)

// Serialization  
val options = DumperOptions().apply {
    defaultFlowStyle = DumperOptions.FlowStyle.BLOCK
}
val yaml = Yaml(options)
val yamlString: String = yaml.dump(map)
```

**SnakeYAML Return Types:**
- Maps -> `LinkedHashMap<String, Any?>`
- Lists -> `ArrayList<Any?>`
- Strings -> `String`
- Numbers -> `Integer`, `Long`, `Double` (auto-coerced)
- Booleans -> `Boolean`
- Null -> `null`

### Decision Points

1. **Where to put SnakeYAML conversion code?**
   - Decision: New file `SnakeYamlConverter.kt` in jvmMain
   - Rationale: Keeps conversion logic separate and testable

2. **What to do with YamlUtil.kt?**
   - Current location: commonMain (wrong - uses yamlkt types)
   - Options:
     a. Move to jvmMain (keeps yamlkt-specific code)
     b. Delete and replace with SnakeYAML version
     c. Keep in commonMain but remove yamlkt dependencies
   - Decision: Delete or move to jvmMain. `toPrimitiveMap()` is only used in tests.

3. **Should we keep yamlkt at all?**
   - Current usage: Only in YamlUtil.kt conversion functions
   - Other modules: Have dependency but don't import directly
   - Decision: Remove from commonMain, potentially keep in jvmMain only if YamlUtil.kt is kept

4. **Test strategy for mocking:**
   - yamlkt's Yaml class is easily mockable
   - SnakeYAML's Yaml class can also be mocked
   - Existing mock test needs to be updated for new Yaml class

### Potential Issues to Watch

1. **Serialization format:**
   - Current test expects: `"name: test\nvalue: 123"`
   - SnakeYAML with BLOCK style should produce similar output
   - May need `trimEnd()` to remove trailing newline

2. **Type coercion:**
   - SnakeYAML: "123" -> Integer
   - Our conversion: Integer.toString() -> "123" in InternalYamlLiteral
   - Should be backward compatible

3. **Boolean handling:**
   - yamlkt: Explicit conversion of "true"/"false" strings
   - SnakeYAML: Auto-converts to Boolean
   - Our conversion: Boolean -> InternalYamlLiteral(true) works correctly

### Files Explored

- `asgardCore/src/jvmMain/kotlin/com/asgard/core/serialization/yaml/impl/YamlMapperDefault.kt`
- `asgardCore/src/commonMain/kotlin/com/asgard/core/serialization/yaml/YamlUtil.kt`
- `asgardCore/src/commonMain/kotlin/com/asgard/core/serialization/yaml/InternalYaml.kt`
- `asgardCore/src/commonMain/kotlin/com/asgard/core/serialization/yaml/YamlMapper.kt`
- `asgardCore/src/jvmMain/kotlin/com/asgard/core/serialization/yaml/YamlMapper.jvm.kt`
- `asgardCore/src/jvmTest/kotlin/com/asgard/core/serialization/yaml/impl/YamlMapperDefaultTest.kt`
- `asgardCore/src/jvmTest/kotlin/com/asgard/core/serialization/yaml/YamlUtilTest.kt`
- `gradle/libs.versions.toml`
- `asgardCore/asgardCore.build.gradle.kts`
- Various build files for dependency analysis

### Questions Considered

1. Q: Should we create iOS yamlMapper?
   A: No - out of scope, iOS doesn't need it currently

2. Q: Should we use SnakeYAML's typed loading?
   A: No - generic load() with Any? is sufficient for our use case

3. Q: What about YAML 1.2 vs 1.1?
   A: SnakeYAML 2.x supports YAML 1.1 by default, which is fine

### Implementation Order

1. Add dependency (low risk)
2. Create conversion functions (new code, no breaking changes)
3. Update YamlMapperDefault (core change)
4. Update tests (verification)
5. Clean up unused dependencies (final cleanup)

### Web Search Sources Used

- [Baeldung - Parsing YAML with SnakeYAML](https://www.baeldung.com/java-snake-yaml)
- [Stack Overflow - SnakeYAML examples](https://stackoverflow.com/questions/28551081/parsing-a-yaml-document-with-a-map-at-the-root-using-snakeyaml)
- [SnakeYAML JavaDoc](https://javadoc.io/doc/org.yaml/snakeyaml/latest/org/yaml/snakeyaml/Yaml.html)
- [GitHub - yamlkt](https://github.com/Him188/yamlkt)

# Task 5: Move parseFrontmatterJson to FrontMatter Companion

## Summary

Moved the `parseFrontmatterJson` method from `ThorgMarkdownEditorModelImpl` to `FrontMatter` companion object as requested in human review.

## Changes Made

### 1. FrontMatter.kt
**Path:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/FrontMatter.kt`

- Added imports for `Json`, `JsonObject`, and `fromJsonElement`
- Added new `parseFromJson(jsonString: String): FrontMatter` method to companion object
- Method parses JSON string to `FrontMatter` instance
- Includes private `JSON` instance with `ignoreUnknownKeys = true` configuration

### 2. ThorgMarkdownEditorModelImpl.kt
**Path:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/ThorgMarkdownEditorModelImpl.kt`

- Removed private `parseFrontmatterJson` method
- Removed unused `json` field
- Removed unused imports: `InternalYamlMap`, `fromJsonElement`, `Json`, `JsonObject`
- Added import for `FrontMatter`
- Updated `writeContentToFile` to use `FrontMatter.parseFromJson()`

### 3. FrontMatterParseFromJsonTest.kt (NEW)
**Path:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/data/core/FrontMatterParseFromJsonTest.kt`

- Added unit tests for the new `parseFromJson` method
- Tests valid JSON objects, empty objects, and error cases (arrays, primitives)

## API Change

```kotlin
// Before (internal to ThorgMarkdownEditorModelImpl):
private fun parseFrontmatterJson(frontmatterJson: String): InternalYamlMap

// After (public in FrontMatter companion):
fun FrontMatter.Companion.parseFromJson(jsonString: String): FrontMatter
```

The new method returns a `FrontMatter` instance instead of raw `InternalYamlMap`, which is more type-safe and consistent with the FrontMatter class API.

## Verification

- Compilation: PASSED
- Tests: `ThorgMarkdownEditorModelImplTest` - PASSED
- Tests: `FrontMatterParseFromJsonTest` - PASSED (new test added)

## Notes

- The `JSON` instance is private to the companion object, ensuring consistent parsing configuration
- Error messages preserved: "Frontmatter JSON must be an object, got: [...]"
- KDoc preserved explaining the JSON-over-wire, YAML-in-file design

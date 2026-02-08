# Completed: Separate Change Status Types for Native vs Webview

## What was done:

- **Extracted parsing logic** into dedicated `parseNativeDocument()` method with clear `NativeDocumentParseResult` sealed class
- **Split API response types**: Native and webview endpoints now return distinct response types with appropriate status enums
  - `NativeEditorChangeApiResponse` with `NativeEditorChangeStatus` (includes all statuses)
  - `WebviewEditorChangeApiResponse` with `WebviewEditorChangeStatus` (only shared statuses)
- **Updated serialization configuration** for Micronaut Serde
- **Fixed integration test** that needed valid frontmatter to test path validation

## Files modified:

- `thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/vsc/MarkdownEditorChangeApiResponse.kt` - New separate types
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/ThorgMarkdownEditorModelImpl.kt` - Extracted parsing
- `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/response/vsc/MarkdownEditorChangeApiResponseMapper.kt` - Split mappers
- `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/vsc/MarkdownEditorChangeController.kt` - New return types
- `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/config/MarkdownEditorChangeStatusSerdeFactory.kt` - Serde for new enums
- `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/config/SerdeConfiguration.kt` - Updated imports
- `kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/controller/vsc/MarkdownEditorChangeControllerIntegTest.kt` - Test fix
- `dendron_notes/thorg-vault/t.int.vsc.design.WYSIWYG-editor-server-modeling.md` - Updated design doc

## Tests:

- All unit tests pass (`ThorgMarkdownEditorModelImplTest`)
- All integration tests pass (`MarkdownEditorChangeControllerIntegTest`)
- Full build passes (`./gradlew buildLibs`)

## Notes:

- **Internal types unchanged**: The internal `MarkdownEditorChangeResult` sealed class remains unified (DRY principle)
- **Type safety at API layer**: The controller now has compile-time guarantees about which statuses can be returned
- **Runtime guard**: `toWebviewEditorApiResponse()` throws an error if accidentally passed a native-only result (bug indicator)

## Key code snippets:

### New status enums:

```kotlin
// thorgCoreShared/.../MarkdownEditorChangeApiResponse.kt

enum class WebviewEditorChangeStatus {
    PROCESSED,
    DROPPED_AS_ECHO,
    VALIDATION_ERROR,
}

enum class NativeEditorChangeStatus {
    PROCESSED,
    DROPPED_AS_ECHO,
    VALIDATION_ERROR,
    MALFORMED,                    // Native-only
    FRONTMATTER_NOT_PRESENT,      // Native-only
    FRONTMATTER_MISSING_ID,       // Native-only
}
```

### Extracted parsing method:

```kotlin
// thorgCore/.../ThorgMarkdownEditorModelImpl.kt

private suspend fun parseNativeDocument(
    fullDocument: String,
    filePath: String,
): NativeDocumentParseResult {
    val parsedDocument = MarkdownUtil.trySplit(fullDocument)
    // ... validation logic ...
}

private sealed class NativeDocumentParseResult {
    data class Success(val markdown: String, val frontmatterJson: String)
    data object FrontmatterNotPresent
    data object FrontmatterMissingId
    data class Malformed(val reason: String)
}
```

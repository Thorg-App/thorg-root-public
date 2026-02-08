# Implementation Plan: Separate Change Status Types - COMPLETED

## Task Understanding

**What I built:**
1. Separate API response types/status enums for native vs webview changes
2. Extracted parsing logic into its own method

**Completion criteria met:**
- Type system enforces that native-only statuses (MALFORMED, FRONTMATTER_NOT_PRESENT, FRONTMATTER_MISSING_ID) cannot be returned from webview changes
- Parsing logic is extracted into a dedicated method with a clear contract
- All tests pass

## Completed Steps

- [x] 1. Read and understand current implementation
- [x] 2. Extract parsing logic into dedicated `parseNativeDocument` method in `ThorgMarkdownEditorModelImpl`
- [x] 3. Create separate status enums: `WebviewEditorChangeStatus` and `NativeEditorChangeStatus`
- [x] 4. Create separate response classes: `WebviewEditorChangeApiResponse` and `NativeEditorChangeApiResponse`
- [x] 5. Update mapper with two extension functions: `toNativeEditorApiResponse()` and `toWebviewEditorApiResponse()`
- [x] 6. Update controller to return appropriate response types
- [x] 7. Update SerDe configuration for new types
- [x] 8. Fix test that needed valid frontmatter to test path validation
- [x] 9. Run tests - all pass
- [x] 10. Update design doc

## Files Modified

1. `thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/vsc/MarkdownEditorChangeApiResponse.kt`
   - Replaced single enum/response with separate types for native and webview

2. `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/ThorgMarkdownEditorModelImpl.kt`
   - Extracted parsing logic into `parseNativeDocument()` method
   - Added `NativeDocumentParseResult` sealed class

3. `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/response/vsc/MarkdownEditorChangeApiResponseMapper.kt`
   - Split `toApiResponse()` into `toNativeEditorApiResponse()` and `toWebviewEditorApiResponse()`

4. `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/vsc/MarkdownEditorChangeController.kt`
   - Updated return types and mapper calls

5. `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/config/MarkdownEditorChangeStatusSerdeFactory.kt`
   - Updated Serde for new status enums

6. `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/config/SerdeConfiguration.kt`
   - Updated SerdeImport annotations

7. `kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/controller/vsc/MarkdownEditorChangeControllerIntegTest.kt`
   - Fixed test to include valid frontmatter

8. `dendron_notes/thorg-vault/t.int.vsc.design.WYSIWYG-editor-server-modeling.md`
   - Updated design doc to reflect new types

## Design Decisions

1. **Kept internal `MarkdownEditorChangeResult` unified** - The sealed class in thorgCore remains unchanged. This is the single source of truth for internal logic, following DRY principle.

2. **Split only at API layer** - The API types are what clients see. By having separate response types, we get compile-time safety in the controller: webview endpoint returns `WebviewEditorChangeApiResponse` which can only contain valid webview statuses.

3. **Error at runtime for invalid mapping** - The `toWebviewEditorApiResponse()` function throws an error if a native-only result type is passed. This is a "should never happen" guard that indicates a bug if triggered.

4. **Parsing extracted cleanly** - The new `parseNativeDocument()` method has a clear contract and returns its own sealed class `NativeDocumentParseResult` with all possible outcomes.

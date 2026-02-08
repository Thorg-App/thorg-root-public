# Implementation Plan: Split MarkdownEditorChangeApiRequest

## 1. Problem Understanding

### Goal
Split the unified `MarkdownEditorChangeApiRequest` into two distinct API request types to reflect the fundamental difference between the two editor sources:

1. **Native VSCode Editor**: Sends the **complete document** (markdown content INCLUDING frontmatter if any)
2. **WYSIWYG Webview Editor**: Sends **split content** (markdown body WITHOUT frontmatter, plus frontmatterJson separately)

### Why This Split Matters
The native VSCode editor works with the raw file content as-is. It has no knowledge of frontmatter parsing - it just sees text. Sending the complete document is the natural format.

The WYSIWYG editor, however, has already parsed the document into structured components (markdown body, frontmatter object). Sending these separately is its natural format.

### Constraints
- OmniExported types must be in `thorgCoreShared` (for TypeScript client consumption)
- Follow existing patterns for API request/response handling
- Maintain DRY principle - the model can handle both formats internally
- Keep type safety - two distinct types prevent mixing up the formats

### Assumptions
- The current `MarkdownEditorChange` in thorgCoreShared is for WYSIWYG format (split)
- Native editor format needs a new type with full document content
- Response type (`MarkdownEditorChangeApiResponse`) needs update to include MALFORMED status

### Human Requirement: Two Model Methods
The human explicitly requires:
> "Also note we will need to have 2 methods in ThorgMarkdownEditorModel one for native one for our editor as we know the shapes of requests differ (and as we can just pass these API requests straight through since they will be OMNI exported)."

This means:
- Two model methods IS a requirement, not a suggestion
- OmniExported API requests pass straight through to model
- This is simpler (fewer intermediate types), not more complex

---

## 2. High-Level Architecture

### Current Flow
```
TypeScript Client (uses MarkdownEditorChange)
    |
    v
Controller (uses MarkdownEditorChangeApiRequest) ---> converts to ---> MarkdownEditorChangeRequest
    |
    v
ThorgMarkdownEditorModel.handleChange(MarkdownEditorChangeRequest, origin)
```

### Proposed Flow
```
TypeScript Client
    |
    +-- sendChangeFromNative(MarkdownNativeEditorChangeApiRequest)
    |       |
    |       v
    |   Controller.handleChangeFromNative(MarkdownNativeEditorChangeApiRequest)
    |       |
    |       v
    |   ThorgMarkdownEditorModel.handleChangeFromNative(request)
    |
    +-- sendChangeFromWebview(MarkdownThorgWYSIWYGEditorChangeApiRequest)
            |
            v
        Controller.handleChangeFromWebview(MarkdownThorgWYSIWYGEditorChangeApiRequest)
            |
            v
        ThorgMarkdownEditorModel.handleChangeFromWebview(request)
```

### Key Design Decision: Eliminate Intermediate Layer
The task specifies that OmniExported API request types should pass "straight through" to the model layer. This means:
- No `MarkdownEditorChangeRequest` internal type
- No conversion in controller layer
- Model directly accepts the OmniExported API types

This is a simplification that reduces code duplication (DRY) while maintaining type safety.

---

## 3. Implementation Phases

### Phase 1: Create New OmniExported API Types

**Goal**: Define the two new API request types and update response type in thorgCoreShared

**Components Affected**:
- `/source/libraries/kotlin-mp/thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/vsc/`

**Key Steps**:
1. Create `MarkdownNativeEditorChangeApiRequest.kt`:
   ```kotlin
   @OmniExport
   @Serializable
   data class MarkdownNativeEditorChangeApiRequest(
       val filePath: String,
       val fullDocument: String,  // Complete document content including frontmatter
       val timestampMillis: Long,
   )
   ```

2. Create `MarkdownThorgWYSIWYGEditorChangeApiRequest.kt`:
   ```kotlin
   @OmniExport
   @Serializable
   data class MarkdownThorgWYSIWYGEditorChangeApiRequest(
       val filePath: String,
       val markdown: String,       // Body without frontmatter
       val frontmatterJson: String?,
       val timestampMillis: Long,
   )
   ```

3. Update `MarkdownEditorChangeStatus` - add MALFORMED status (keep existing names):
   ```kotlin
   @OmniExport
   @Serializable
   enum class MarkdownEditorChangeStatus {
       @SerialName("processed")
       PROCESSED,

       @SerialName("dropped_as_echo")
       DROPPED_AS_ECHO,

       @SerialName("validation_error")
       VALIDATION_ERROR,

       @SerialName("malformed")
       MALFORMED,  // NEW: Note has malformed frontmatter that prevents WYSIWYG editing
   }
   ```

4. Update `MarkdownEditorChangeStatusSerdeFactory.kt` to include new MALFORMED value

5. Response `MarkdownEditorChangeApiResponse` already has a `message` field - use it for MALFORMED error details (no new field needed)

**Dependencies**: None

**Verification**: Build `thorgCoreShared` and verify types are exported to JS

---

### Phase 2: Update ThorgMarkdownEditorModel Interface

**Goal**: Split `handleChange` into two type-specific methods

**Components Affected**:
- `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/vsc/ThorgMarkdownEditorModel.kt`

**Key Steps**:
1. Replace single `handleChange` method with two methods:
   ```kotlin
   suspend fun handleChangeFromNative(
       request: MarkdownNativeEditorChangeApiRequest,
       origin: MarkdownChangeOrigin = MarkdownChangeOrigin.NativeEditor
   ): MarkdownEditorChangeResult

   suspend fun handleChangeFromWebview(
       request: MarkdownThorgWYSIWYGEditorChangeApiRequest,
       origin: MarkdownChangeOrigin = MarkdownChangeOrigin.WebviewEditor
   ): MarkdownEditorChangeResult
   ```

2. Note: The `origin` parameter has a sensible default but is kept for flexibility/testing.

**Dependencies**: Phase 1

**Verification**: Code compiles (implementation will break temporarily)

---

### Phase 2b: Add trySplit Helper for Frontmatter Parsing

**Goal**: Add a helper method that can parse documents without frontmatter gracefully using a sealed class

**Components Affected**:
- `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/markdown/shallowParse/impl/MarkdownUtil.kt`

**Key Steps**:
1. Create a sealed class for parse results:
   ```kotlin
   sealed class ParsedNativeDocument {
       /** Document has frontmatter - both parts available */
       data class WithFrontmatter(
           val frontmatterRaw: String,
           val markdownRaw: String,
       ) : ParsedNativeDocument()

       /** Document has no frontmatter - entire content is markdown */
       data class MarkdownOnly(
           val markdownRaw: String,
       ) : ParsedNativeDocument()
   }
   ```

2. Add `trySplit` method that returns `ParsedNativeDocument`:
   ```kotlin
   fun trySplit(noteEntireContentRaw: String): ParsedNativeDocument {
       val parts = noteEntireContentRaw.split(
           TokenConstants.FRONT_MATTER_SEPARATOR,
           limit = 3,
       )
       if (parts.size < 3) {
           // No frontmatter found - entire content is markdown
           return ParsedNativeDocument.MarkdownOnly(noteEntireContentRaw)
       }
       return ParsedNativeDocument.WithFrontmatter(
           frontmatterRaw = cleanFromExtraNewLineAtStart(parts[1]),
           markdownRaw = cleanFromExtraNewLineAtStart(parts[2]),
       )
   }
   ```

**Note**: MALFORMED detection happens during YAML parsing (Phase 3), not during the split operation. The split only detects the presence of frontmatter delimiters.

**Dependencies**: None

**Verification**: Unit test for documents with and without frontmatter

---

### Phase 3: Update ThorgMarkdownEditorModelImpl

**Goal**: Implement the two new methods with MALFORMED handling

**Components Affected**:
- `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/ThorgMarkdownEditorModelImpl.kt`

**Key Steps**:
1. Implement `handleChangeFromNative`:
   - Parse the `fullDocument` using `trySplit()` to extract frontmatter and markdown body
   - When result is `MarkdownOnly`: treat entire content as markdown, frontmatterJson = null
   - When result is `WithFrontmatter`: convert YAML to JSON
     - **IF YAML conversion fails** (malformed YAML):
       - Return `MarkdownEditorChangeApiResponse(status = MALFORMED, message = "...")`
       - Include descriptive error message from the YAML parser exception
     - **IF YAML conversion succeeds**:
       - Continue with existing validation and echo detection logic

2. Implement `handleChangeFromWebview`:
   - Accept pre-split content directly (no parsing needed)
   - Continue with existing validation and echo detection logic
   - No MALFORMED status possible here (already parsed)

3. Extract shared logic into private helper method `handleChangeInternal` that both call after parsing

4. The key difference:
   - Native: needs to PARSE the full document, may return MALFORMED
   - WYSIWYG: receives pre-parsed, cannot be MALFORMED

**Dependencies**: Phase 2, Phase 2b

**Verification**: Unit tests pass (after updating tests in Phase 6)

---

### Phase 4: Update Server Controller

**Goal**: Use new API request types directly

**Components Affected**:
- `/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/vsc/MarkdownEditorChangeController.kt`
- `/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/config/SerdeConfiguration.kt`

**Key Steps**:
1. Update `handleChangeFromNative`:
   ```kotlin
   @Post(ThorgServerConstants.VSC.PerView.ActiveMarkdownEditor.Suffix.CHANGE_FROM_NATIVE)
   suspend fun handleChangeFromNative(
       @Body request: MarkdownNativeEditorChangeApiRequest,
   ): MarkdownEditorChangeApiResponse
   ```

2. Update `handleChangeFromWebview`:
   ```kotlin
   @Post(ThorgServerConstants.VSC.PerView.ActiveMarkdownEditor.Suffix.CHANGE_FROM_WEBVIEW)
   suspend fun handleChangeFromWebview(
       @Body request: MarkdownThorgWYSIWYGEditorChangeApiRequest,
   ): MarkdownEditorChangeApiResponse
   ```

3. Register new types in `SerdeConfiguration`:
   ```kotlin
   @SerdeImport(MarkdownNativeEditorChangeApiRequest::class)
   @SerdeImport(MarkdownThorgWYSIWYGEditorChangeApiRequest::class)
   ```

4. Remove private `handleChange` helper - each endpoint calls model directly

**Dependencies**: Phase 3

**Verification**: Server builds and starts

---

### Phase 5: Update TypeScript Client

**Goal**: Use new API request types from Kotlin

**Components Affected**:
- `/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/MarkdownEditorThorgServerClient.ts`
- `/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/impl/MarkdownEditorThorgServerClientImpl.ts`

**Key Steps**:
1. Update type aliases in `MarkdownEditorThorgServerClient.ts`:
   ```typescript
   type MarkdownNativeEditorChangeApiRequest = com.thorg.core.shared.vsc.MarkdownNativeEditorChangeApiRequest;
   type MarkdownThorgWYSIWYGEditorChangeApiRequest = com.thorg.core.shared.vsc.MarkdownThorgWYSIWYGEditorChangeApiRequest;
   ```

2. Update interface methods:
   ```typescript
   sendChangeFromNative(request: MarkdownNativeEditorChangeApiRequest): Promise<MarkdownEditorChangeApiResponse>;
   sendChangeFromWebview(request: MarkdownThorgWYSIWYGEditorChangeApiRequest): Promise<MarkdownEditorChangeApiResponse>;
   ```

3. Update implementation to use new types

4. Update re-exports

**Dependencies**: Phase 1 (need Kotlin build for types), Phase 4 (server must accept new format)

**Verification**: TypeScript compiles, client tests pass

---

### Phase 6: Update Tests

**Goal**: Update all affected tests

**Components Affected**:
- `/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/ThorgMarkdownEditorModelImplTest.kt`
- `/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/controller/vsc/MarkdownEditorChangeControllerIntegTest.kt`
- TypeScript client tests if any

**Key Steps**:
1. Update model tests to use new methods and request types
2. Update controller integration tests
3. Verify echo detection works for both formats

**Dependencies**: Phases 3-5

**Verification**: All tests pass

---

### Phase 7: Cleanup

**Goal**: Remove deprecated types and code

**Components Affected**:
- `/source/libraries/kotlin-mp/thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/vsc/MarkdownEditorChange.kt` (DELETE)
- `/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/request/vsc/MarkdownEditorChangeApiRequest.kt` (DELETE)
- `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/data/internalApi/vsc/MarkdownEditorChangeRequest.kt` (DELETE)

**Key Steps**:
1. Delete `MarkdownEditorChange.kt` from thorgCoreShared
2. Delete `MarkdownEditorChangeApiRequest.kt` from serverInterface
3. Delete `MarkdownEditorChangeRequest.kt` from kernel internal API
4. Remove any remaining references
5. Clean up unused imports

**Dependencies**: All previous phases complete and verified

**Verification**: Full build and test pass with no deprecated code

---

## 4. Technical Considerations

### Frontmatter Parsing for Native Editor
The native editor sends the full document. The model needs to parse this to extract:
- Frontmatter (if present) as JSON
- Markdown body (without frontmatter)

**Current Limitation**: The existing `MarkdownUtil.split()` throws `MissingFrontmatterException` if no frontmatter is found. For native editor support, we need a method that handles documents without frontmatter gracefully.

**Implementation**: Add `trySplit()` returning a sealed class `ParsedNativeDocument` with two variants:
- `WithFrontmatter(frontmatterRaw, markdownRaw)` - document has frontmatter
- `MarkdownOnly(markdownRaw)` - entire content is markdown

This is cleaner than exception-based control flow and ensures no content is lost.

The `FrontMatterProcessor` already handles:
- YAML frontmatter delimited by `---`
- Converting YAML to map structure
- Separating body from frontmatter

### Content Hash Calculation
Both formats must produce the same hash for identical logical content. The hash is computed from:
- Markdown body (without frontmatter)
- Frontmatter JSON (if present)

For native: parse first, then hash
For WYSIWYG: hash directly

### Error Handling: Malformed Frontmatter from Native Editor

**Scenario**: Native editor sends a document with malformed YAML frontmatter (e.g., `---\ninvalid: [\n---`).

**Behavior**:
When the server parses the native document and encounters malformed frontmatter:
1. The response includes a **MALFORMED** status indicator
2. The response includes a human-readable error message explaining what's wrong
3. WYSIWYG receives this status and **MUST NOT allow editing** until the note is fixed
4. WYSIWYG displays the error message to the user

**Implementation**:
- Add a new status value to `MarkdownEditorChangeStatus`: `MALFORMED`
- Use the existing `message` field in `MarkdownEditorChangeApiResponse` for the error description
- When parsing fails in `handleChangeFromNative`:
  - Return `MarkdownEditorChangeApiResponse` with `status = MALFORMED`
  - Set `message` to describe what's wrong (e.g., "Invalid YAML frontmatter: unterminated array")
- WYSIWYG must check for this status and enter a read-only/error state

**Rationale**: This prevents WYSIWYG from sending partial/corrupted data back. The user must fix the malformed note in the native editor before WYSIWYG can work with it.

### Standard Error Handling
- WYSIWYG format: no parsing needed, validation only checks vault membership
- Non-vault files: return appropriate error (not MALFORMED)

---

## 5. Testing Strategy

### Key Scenarios to Test

**Native Editor Flow**:
1. Document with YAML frontmatter
2. Document without frontmatter
3. Document with malformed frontmatter - returns MALFORMED status with message
4. Echo detection works correctly

**Malformed Document Handling**:
1. Malformed YAML syntax returns MALFORMED status
2. Error message is descriptive and actionable
3. WYSIWYG receives MALFORMED and disables editing

**WYSIWYG Editor Flow**:
1. Content with frontmatterJson
2. Content without frontmatterJson (null)
3. Echo detection works correctly

**Cross-Editor Sync**:
1. Change from native echoed correctly to WYSIWYG
2. Change from WYSIWYG echoed correctly to native
3. Same logical content produces matching hashes for echo detection

### Integration Points
- Controller receives correct request type per endpoint
- Serde correctly deserializes both formats
- TypeScript client sends correct format per method

---

## 6. Design Decisions (Confirmed)

### Decision: Malformed Frontmatter Handling

**Decision**: Return MALFORMED status with error message in existing `message` field.

When the native editor sends a document with malformed YAML frontmatter:
1. Detect the parsing failure
2. Return `MarkdownEditorChangeApiResponse` with `status = MALFORMED`
3. Set `message` to human-readable error description
4. WYSIWYG displays the error and disables editing until fixed in native editor

This approach:
- Protects data integrity (WYSIWYG cannot send corrupted data back)
- Provides clear feedback to the user
- User must fix the note in native editor before WYSIWYG can work with it
- Uses existing API structure (no new fields needed)

### Decision: Origin Parameter

**Decision**: Keep the parameter with default value.

The `origin` parameter remains on the model methods with sensible defaults. This allows:
- Testing with explicit origin values
- Flexibility for future needs
- Explicit is better than implicit

---

## 7. Implementation Detail: MALFORMED Status

### Changes to MarkdownEditorChangeStatus

Add `MALFORMED` to the enum (keep existing status names):
```kotlin
@OmniExport
@Serializable
enum class MarkdownEditorChangeStatus {
    @SerialName("processed")
    PROCESSED,

    @SerialName("dropped_as_echo")
    DROPPED_AS_ECHO,

    @SerialName("validation_error")
    VALIDATION_ERROR,

    @SerialName("malformed")
    MALFORMED,  // NEW: Note has malformed frontmatter
}
```

### MarkdownEditorChangeApiResponse - No Changes Needed

The existing `message` field suffices for MALFORMED error details:
```kotlin
@OmniExport
@Serializable
data class MarkdownEditorChangeApiResponse(
    val status: MarkdownEditorChangeStatus,
    val message: String,  // EXISTING - use for MALFORMED error description
)
```

### WYSIWYG Behavior

When receiving `status = MALFORMED`:
1. Display `message` to the user (contains the YAML parsing error)
2. Enter read-only/disabled state
3. Do NOT send any changes back to server
4. Clear the malformed state when a new successful response is received

This ensures the WYSIWYG never corrupts data by sending partial content back to the server.

---

## 8. Reviewer Feedback Resolution

### Accepted Feedback

| Issue | Resolution |
|-------|------------|
| Status enum naming mismatch | Keep existing `PROCESSED`, `DROPPED_AS_ECHO`, `VALIDATION_ERROR` names. Add `MALFORMED` with `@SerialName("malformed")`. |
| `trySplit` returning null loses markdown | Use sealed class `ParsedNativeDocument` with `WithFrontmatter` and `MarkdownOnly` variants. No content is lost. |
| Use existing `message` field | Use existing `message` field for MALFORMED error details. No new `malformedMessage` field needed. |

### Rejected Feedback (with rationale)

| Suggestion | Rejection Rationale |
|------------|---------------------|
| "Keep single model method" | **Human requirement explicitly states two model methods.** The design intent is that API request types pass straight through - this is simpler, not more complex. |
| "Model split violates SRP" | Having two methods for two distinct operations (native vs WYSIWYG) does NOT violate SRP. Each method has a single responsibility for its respective source. The parsing concern is part of that responsibility. |
| "Eliminating intermediate layer violates SRP" | The intermediate layer (`MarkdownEditorChangeRequest`) duplicates the OmniExported types. Human explicitly wants OmniExported types to flow through directly. This reduces duplication (DRY) while maintaining type safety. |
| "Controller should parse, not model" | The human requirement is explicit: model accepts OmniExported types directly. Parsing is an implementation detail of `handleChangeFromNative`. |

# Private Planning Context

## Research Findings

### Current Architecture Summary

**OmniExport Pattern**:
- Types in `thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/`
- Annotated with `@OmniExport` and `@Serializable`
- Consumed in TypeScript via `com.thorg.core.shared.vsc.TypeName` from `@thorg/kotlin-core-shared`

**Current Type Hierarchy**:
```
MarkdownEditorChange (thorgCoreShared, OmniExported)
    - filePath: String
    - markdown: String (without frontmatter)
    - frontmatterJson: String?
    - timestampMillis: Long

MarkdownEditorChangeApiRequest (serverInterface, Serdeable)
    - Same fields as MarkdownEditorChange
    - Has toInternal() conversion method

MarkdownEditorChangeRequest (kernel/data/internalApi)
    - Same fields again
    - Used by ThorgMarkdownEditorModel
```

Observation: There's significant duplication. The task asks us to:
1. Split by editor type
2. Let OmniExported types flow through directly (eliminating intermediate types)

### Files to Modify

**Kotlin - thorgCoreShared** (CREATE):
- `MarkdownNativeEditorChangeApiRequest.kt`
- `MarkdownThorgWYSIWYGEditorChangeApiRequest.kt`

**Kotlin - thorgCoreShared** (DELETE):
- `MarkdownEditorChange.kt` (replaced by above)

**Kotlin - serverInterface** (DELETE):
- `MarkdownEditorChangeApiRequest.kt`

**Kotlin - thorgCore kernel data** (DELETE):
- `MarkdownEditorChangeRequest.kt`

**Kotlin - thorgCore kernel internalApi** (MODIFY):
- `ThorgMarkdownEditorModel.kt` - split handleChange into two methods

**Kotlin - thorgCore kernel impl** (MODIFY):
- `ThorgMarkdownEditorModelImpl.kt` - implement both methods

**Kotlin - thorgServer controller** (MODIFY):
- `MarkdownEditorChangeController.kt` - use new request types

**Kotlin - thorgServer config** (MODIFY):
- `SerdeConfiguration.kt` - register new types

**TypeScript - thorg-core-shared-ts** (MODIFY):
- `MarkdownEditorThorgServerClient.ts` - new type aliases
- `MarkdownEditorThorgServerClientImpl.ts` - use new types

### Key Insight: Native vs WYSIWYG Content Format

Looking at `ThorgMarkdownEditorModelImpl`:
- `writeContentToFile` uses `FrontMatterProcessor.rejoin(frontmatter.data, markdown)` to combine
- This means the WYSIWYG format (split) is the internal canonical format
- Native format (full document) needs to be PARSED into split format

The model's internal logic works with split format. So:
- WYSIWYG: pass through directly
- Native: parse fullDocument into markdown + frontmatterJson first

### Content Hash Consistency

Both paths must produce identical hashes for the same logical content. The hash is computed as:
```kotlin
val combined = if (frontmatterJson != null) {
    "$markdown|$frontmatterJson"
} else {
    markdown
}
return DocumentHash(MURMUR3_128.hashString(combined, Charsets.UTF_8).toString())
```

For native editor:
1. Parse fullDocument -> (markdown, frontmatter)
2. Convert frontmatter to JSON
3. Compute hash with same formula

The parsing must be consistent - same input should always produce same parsed output.

### Existing FrontMatterProcessor Usage

From `ThorgMarkdownEditorModelImpl`:
```kotlin
private val frontMatterProcessor = FrontMatterProcessor(yamlMapper())
```

And in `writeContentToFile`:
```kotlin
val frontmatter = FrontMatter.parseFromJson(change.frontmatterJson)
frontMatterProcessor.rejoin(frontmatter.data, change.markdown)
```

We need the reverse operation for native editor:
- `FrontMatterProcessor.splitParseFrontMatter(content, fileForLogging)` exists

**IMPORTANT FINDING**: `MarkdownUtil.split()` throws `MissingFrontmatterException` if no frontmatter found.
For native editor, we need to handle documents without frontmatter.

Options:
1. Add `MarkdownUtil.trySplit()` that returns null for missing frontmatter
2. Catch exception in model (not clean)

Going with Option 1 - need to add this helper method.

### MALFORMED Note Handling (Human Decision)

**Scenario**: Native editor sends malformed YAML frontmatter (e.g., `---\ninvalid: [\n---`)

**Decision**: Return MALFORMED status with error message.

**Implementation Flow**:
```
handleChangeFromNative(request):
    parsed = trySplit(request.fullDocument)

    when (parsed) {
        is MarkdownOnly -> {
            // No frontmatter - that's fine, treat entire doc as markdown
            return handleChangeInternal(markdown=parsed.markdownRaw, frontmatterJson=null, ...)
        }
        is WithFrontmatter -> {
            // Has frontmatter - validate YAML
            try:
                frontmatterJson = yamlToJson(parsed.frontmatterRaw)
                return handleChangeInternal(markdown=parsed.markdownRaw, frontmatterJson, ...)
            catch YamlParseException:
                // MALFORMED frontmatter
                return MarkdownEditorChangeApiResponse(
                    status = MALFORMED,
                    message = "Invalid YAML frontmatter: ${exception.message}"
                )
        }
    }

handleChangeFromWebview(request):
    // Already parsed by WYSIWYG, no MALFORMED possible
    return handleChangeInternal(request.markdown, request.frontmatterJson, ...)
```

**Key Points**:
- `trySplit()` returns sealed class - no data loss
- `MarkdownOnly`: entire content is markdown (valid case)
- `WithFrontmatter`: frontmatter/body pair extracted
- YAML parsing happens AFTER split - this is where malformed detection occurs
- WYSIWYG never sends MALFORMED (already parsed client-side)

**Response Type Changes**:
```kotlin
enum class MarkdownEditorChangeStatus {
    @SerialName("processed")
    PROCESSED,

    @SerialName("dropped_as_echo")
    DROPPED_AS_ECHO,

    @SerialName("validation_error")
    VALIDATION_ERROR,

    @SerialName("malformed")
    MALFORMED,  // NEW
}

// No change needed to MarkdownEditorChangeApiResponse - use existing `message` field
data class MarkdownEditorChangeApiResponse(
    val status: MarkdownEditorChangeStatus,
    val message: String,  // EXISTING - use for MALFORMED error description
)
```

**WYSIWYG Behavior** (TypeScript side):
- Check response status
- If MALFORMED: display `malformedMessage`, disable editing
- If not MALFORMED: continue normal operation

### Serde Registration

Current SerdeConfiguration:
```kotlin
@SerdeImport(MarkdownEditorChangeApiResponse::class)
@SerdeImport(MarkdownEditorChangeStatus::class)
```

Need to add:
```kotlin
@SerdeImport(MarkdownNativeEditorChangeApiRequest::class)
@SerdeImport(MarkdownThorgWYSIWYGEditorChangeApiRequest::class)
```

### Test Files to Update

Model tests:
- `ThorgMarkdownEditorModelImplTest.kt`

Controller tests:
- `MarkdownEditorChangeControllerIntegTest.kt`

### Potential Simplification

The task says the origin is already determined by the endpoint path, not a field. The model methods could:
1. Have origin as parameter with default (current plan - more flexible)
2. Have origin hardcoded in each method (simpler but less testable)

Going with option 1 for testability.

### trySplit Design Decision

Changed from returning `MarkdownFrontmatter?` to sealed class `ParsedNativeDocument` to avoid losing markdown content when no frontmatter is present.

The sealed class has two variants:
- `WithFrontmatter(frontmatterRaw, markdownRaw)` - document has frontmatter
- `MarkdownOnly(markdownRaw)` - no frontmatter, entire content is markdown

Note: MALFORMED is NOT a variant of ParsedNativeDocument because:
1. `trySplit` only detects frontmatter delimiters (structural parsing)
2. YAML validation happens separately after split
3. Separating these concerns keeps trySplit simple and reusable

### Risk: Breaking Changes

This is a breaking change to the API. Both server and client must be updated together.
Since each VSCode release packages its own thorg-server (per CLAUDE.md), this is acceptable.

### Build Order

1. Build thorgCoreShared first (JS output needed for TypeScript)
2. Build thorgCore (model changes)
3. Build thorgServer (controller changes)
4. Build TypeScript client

### Test Cases for MALFORMED Handling

**Native Editor Tests to Add**:
1. Valid YAML frontmatter - SUCCESS/ECHO as appropriate
2. No frontmatter at all - SUCCESS/ECHO (treat full doc as markdown)
3. Malformed YAML frontmatter (unclosed array) - MALFORMED with message
4. Malformed YAML frontmatter (invalid syntax) - MALFORMED with message
5. Valid frontmatter delimiters but empty YAML - SUCCESS (empty frontmatter is valid)

**Response Verification**:
- MALFORMED status has non-null malformedMessage
- Non-MALFORMED status has null malformedMessage
- Error message is actionable and describes the YAML issue

## Iteration Notes

### Iteration 2: MALFORMED Handling (Human Feedback)
Human specified: Mark note as MALFORMED, send to WYSIWYG so it knows NOT to edit.
- Added MALFORMED status to enum
- Added malformedMessage field to response
- Updated phases to include MALFORMED handling
- Removed open questions (both answered)

### Iteration 3: Reviewer Feedback Resolution

**Accepted Feedback**:

1. **Status Enum Naming**: Reviewer correctly identified that current enum uses `PROCESSED`, `DROPPED_AS_ECHO`, `VALIDATION_ERROR` - not `SUCCESS`, `ECHO`, `FILE_NOT_IN_VAULT` as I had in the plan. Fixed to keep existing names and add `MALFORMED` with proper `@SerialName("malformed")` annotation.

2. **`trySplit` Returning Null**: Reviewer correctly identified that returning `null` when no frontmatter found loses the markdown content. Changed to use sealed class:
   ```kotlin
   sealed class ParsedNativeDocument {
       data class WithFrontmatter(val frontmatterRaw: String, val markdownRaw: String) : ParsedNativeDocument()
       data class MarkdownOnly(val markdownRaw: String) : ParsedNativeDocument()
   }
   ```
   Note: MALFORMED detection happens during YAML parsing in the model, not during split.

3. **Use Existing `message` Field**: Reviewer correctly identified that `MarkdownEditorChangeApiResponse` already has a `message` field. No need to add `malformedMessage`. When status is MALFORMED, `message` contains the error details.

**Rejected Feedback (Human constraint overrides)**:

1. **"Keep single model method"** - REJECTED. Human explicitly requires: "we will need to have 2 methods in ThorgMarkdownEditorModel one for native one for our editor". This is a REQUIREMENT, not a suggestion.

2. **"Model split violates SRP"** - REJECTED. Two methods for two distinct operations is NOT an SRP violation. Each method has a single responsibility for its source type.

3. **"Eliminating intermediate layer violates SRP"** - REJECTED. Human explicitly states: "we can just pass these API requests straight through since they will be OMNI exported". The intermediate `MarkdownEditorChangeRequest` type is duplication that human wants eliminated.

4. **"Controller should parse, not model"** - REJECTED. Human's design intent is that OmniExported types flow directly to model. Parsing is an implementation detail of `handleChangeFromNative`, which is appropriate since native format is the source's concern.

**Updated Files in SerdeConfiguration**:
Also need to update `MarkdownEditorChangeStatusSerdeFactory.kt` to map `"malformed"` to `MALFORMED` enum value.

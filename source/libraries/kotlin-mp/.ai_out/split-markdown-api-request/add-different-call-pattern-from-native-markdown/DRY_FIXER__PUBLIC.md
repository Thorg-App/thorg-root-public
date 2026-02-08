# DRY Analysis Report

## DRY_VIOLATIONS_FOUND

None

## CHANGES_MADE

None

## RATIONALE

### Analysis Summary

The implementation was analyzed for knowledge duplication across these files:
1. `MarkdownNativeEditorChangeApiRequest.kt`
2. `MarkdownThorgWYSIWYGEditorChangeApiRequest.kt`
3. `ThorgMarkdownEditorModelImpl.kt`
4. `MarkdownUtil.kt`
5. `MarkdownEditorChangeController.kt`

### Why No DRY Violations Were Found

#### 1. Two Request Types Represent Different Knowledge

`MarkdownNativeEditorChangeApiRequest` and `MarkdownThorgWYSIWYGEditorChangeApiRequest` appear similar (both have `filePath` and `timestampMillis`) but represent fundamentally different knowledge:

- **Native Editor Request**: Sends `fullDocument` (raw document including frontmatter) - caller has no knowledge of Thorg's document structure
- **WYSIWYG Request**: Sends `markdown` + `frontmatterJson` (pre-parsed) - caller already understands document structure

**Key DRY question**: "Will these change together or separately?"
**Answer**: Separately. If the WYSIWYG editor adds a new field (e.g., cursor position), the native editor would not need that field. If the native editor adds support for binary files, the WYSIWYG editor would not need that.

This is NOT knowledge duplication - these are two distinct conceptual models that happen to share some common properties.

#### 2. ParsedNativeDocument vs MarkdownFrontmatter - Different Purposes

`ParsedNativeDocument` (sealed class with `WithFrontmatter` and `MarkdownOnly`) and `MarkdownFrontmatter` (data class) might appear similar, but serve different purposes:

- `ParsedNativeDocument`: Result of **optional** parsing - handles documents that may or may not have frontmatter (returns sealed class to represent both cases)
- `MarkdownFrontmatter`: Result of **required** parsing - assumes frontmatter exists (throws if missing)

These represent different knowledge about parsing requirements:
- `trySplit()` -> "document might have frontmatter" (returns ParsedNativeDocument)
- `split()` -> "document MUST have frontmatter" (returns MarkdownFrontmatter, throws otherwise)

Merging these would conflate two different semantic meanings.

#### 3. Common Properties (filePath, timestampMillis) Are Incidental

While both request types share `filePath: String` and `timestampMillis: Long`, extracting these into a shared base would:
- Add unnecessary abstraction
- Not reduce knowledge duplication (the knowledge IS different - "path from native editor" vs "path from webview")
- Violate KISS without providing value

#### 4. Controller Methods Are Appropriately Separate

`handleChangeFromNative()` and `handleChangeFromWebview()` in the controller have the same structure but:
- Accept different request types
- Call different kernel methods
- Have different documentation (correctly describing different behavior)

This is not DRY violation - they are thin wrappers that SHOULD mirror the kernel's API.

#### 5. handleChangeInternal() Already Extracts Common Logic

The implementation correctly extracted common logic into `handleChangeInternal()`:
- Echo detection
- Vault validation
- Content hashing
- Event emission

The differences (parsing for native vs pass-through for WYSIWYG) are appropriately kept separate in `handleChangeFromNative()` and `handleChangeFromWebview()`.

### Conclusion

The implementation follows DRY correctly by:
1. Extracting truly common logic (`handleChangeInternal`)
2. Keeping conceptually different things separate (two request types)
3. Not over-abstracting incidental similarities

No refactoring is needed.

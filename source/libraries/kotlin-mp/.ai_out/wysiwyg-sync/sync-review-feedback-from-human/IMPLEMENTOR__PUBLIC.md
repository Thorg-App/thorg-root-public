# Completed: Prevent File Writes for NativeEditor Origin

## Summary

Implemented the critical safety fix to prevent file writes when changes originate from VSCode's native text editor. The native editor already writes to disk, so the server writing would create two concurrent writers to the same file - a recipe for data corruption.

## What Was Done

1. **Made file writing conditional on change origin** in `ThorgMarkdownEditorModelImpl.handleChangeInternal`:
   - Changes from `WebviewEditor` -> Write to file (webview doesn't write itself)
   - Changes from `NativeEditor` -> Skip file write (VSCode already wrote)

2. **Added clear documentation** explaining:
   - WHY native editor changes don't trigger file writes
   - The danger of having 2 writers to the same file
   - That VSCode is the authority for native editor changes

3. **Updated tests** to verify the conditional behavior:
   - `handleChangeFromNativeEditor` does NOT write to file
   - `handleChangeFromWebview` DOES write to file

## Files Modified

### `/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/ThorgMarkdownEditorModelImpl.kt`

**`handleChangeInternal` method** - Added conditional file write:
```kotlin
// Step 4: Write to file (ONLY for webview changes)
// CRITICAL: We MUST NOT write to file when change came from NativeEditor.
// VSCode's native text editor already writes to disk. If we also wrote,
// we'd have two concurrent writers to the same file - a recipe for data corruption.
// The webview editor does NOT write to disk, so we must handle that here.
if (receivedFrom == MarkdownChangeOrigin.WebviewEditor) {
    writeContentToFile(change)
}
```

**`writeContentToFile` method** - Added KDoc explaining when to use:
```kotlin
/**
 * Writes combined frontmatter + markdown content to file.
 *
 * IMPORTANT: This should ONLY be called for changes from [MarkdownChangeOrigin.WebviewEditor].
 * The webview editor does not write to disk itself, so the server must persist changes.
 *
 * For [MarkdownChangeOrigin.NativeEditor], VSCode's native text editor already writes to disk.
 * Calling this for native editor changes would create TWO concurrent writers to the same file,
 * which can cause data corruption and lost edits. The native editor is the authority for its writes.
 * ...
 */
```

### `/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/ThorgMarkdownEditorModelImplTest.kt`

Updated tests to verify correct behavior:
- `handleChangeFromNativeEditor is called THEN emits event but does NOT write file`
- `handleChangeFromWebview is called THEN writes file and emits event`
- `handleChangeFromWebview is called THEN writes file with YAML frontmatter`

## Decision: Did NOT Move to NoteMutator (PARETO)

The human review suggested moving file writing "down into NoteMutator." After analysis:

- `NoteMutator.writeToFile()` requires a `Note` object
- `ThorgMarkdownEditorModelImpl` operates with raw strings (markdown + frontmatterJson)
- Creating a `Note` from raw strings would require significant infrastructure changes
- The current location already has all necessary dependencies

**Following PARETO principle**: Kept the write logic where it is but made it conditional and well-documented. The critical fix (preventing dual writers) is fully addressed. The code location is appropriate since this is editor-specific logic.

## Test Results

All tests pass:
```
BUILD SUCCESSFUL
```

## Flow Summary

**Correct behavior now implemented:**

| Origin | File Write | Event Broadcast | Why |
|--------|------------|-----------------|-----|
| NativeEditor | NO | YES (to webview) | VSCode already wrote; avoid 2 writers |
| WebviewEditor | YES | YES (to native) | Webview doesn't write; server must persist |

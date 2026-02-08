# Implementation Plan: Add OS_UPDATED_MILLIS to Lucene Index

## Overview

This plan adds the OS filesystem modification time (`osUpdatedMillis`) to the Lucene index to support incremental re-indexing on startup. The implementation flows through several layers:

1. **Shallow Parser Layer** - Capture OS file modification time during parsing
2. **Data Model Layer** - Expose `osUpdatedMillis` through interfaces and classes
3. **Index Layer** - Add field to Lucene documents for termsEnum queries

## Files to Modify (in dependency order)

---

### 1. `thorgCore/src/commonMain/kotlin/com/thorg/core/markdown/shallowParse/data/ShallowParsedData.kt`

**Purpose**: Add `osUpdatedMillis` property to the interface

**Changes**:
```kotlin
// Add after fmCreatedMillis (around line 70):

/** OS filesystem last modified time as millis since epoch.
 *
 *  This is the actual file modification time from the filesystem,
 *  NOT the front-matter 'updated' field. Used for incremental
 *  re-indexing to detect file changes. */
val osUpdatedMillis: Long
```

---

### 2. `thorgCore/src/commonMain/kotlin/com/thorg/core/markdown/shallowParse/data/ShallowParsedDataImpl.kt`

**Purpose**: Add `osUpdatedMillis` field to the data class

**Changes**:
```kotlin
// Add after fmCreatedMillis parameter:
@Serializable
data class ShallowParsedDataImpl(
  // ... existing fields ...
  override val fmUpdatedMillis: Long,
  override val fmCreatedMillis: Long,
  override val osUpdatedMillis: Long,  // ADD THIS
  override val fileNameWithoutExtensionLowercase: String,
  // ... rest of fields ...
) : ShallowParsedData
```

---

### 3. `thorgCore/src/commonMain/kotlin/com/thorg/core/markdown/shallowParse/NoteShallowParserL1.kt`

**Purpose**: Capture OS file modification time when shallow parsing

**Changes** in `NoteShallowParserL1Impl.shallowParse()`:
```kotlin
override fun shallowParse(file: File): ShallowParsedData {
  val separated = frontMatterProcessor.splitParseFrontMatter(file)

  // ... existing code ...

  // ADD: Get OS file modification time
  val osUpdatedMillis = file.lastModifiedEpochMillis()

  return ShallowParsedDataImpl(
    fileNameWithoutExtension = fileNameWithoutExtension,
    // ... existing fields ...
    fmUpdatedMillis = extractDate("updated", file, frontMatter),
    fmCreatedMillis = extractDate("created", file, frontMatter),
    osUpdatedMillis = osUpdatedMillis,  // ADD THIS
    fileNameWithoutExtensionLowercase = fileNameWithoutExtensionLowercase,
    // ... rest of fields ...
  )
}
```

---

### 4. `thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/Note.kt`

**Purpose**: Add `osUpdatedMillis` property to the Note sealed interface

**Changes**:
```kotlin
// Add after createdMillis:

/** OS filesystem last modified time, in millis since epoch.
 *
 *  This is the actual file modification time from the filesystem,
 *  distinct from [[updatedMillis]] which comes from front-matter.
 *  Used for incremental re-indexing. */
val osUpdatedMillis: Long
```

---

### 5. `thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/impl/NoteImpl.kt`

**Purpose**: Expose `osUpdatedMillis` from ShallowParsedData

**Changes**:
```kotlin
// Add after createdMillis getter:
override val osUpdatedMillis: Long
  get() = shallowParsed.osUpdatedMillis
```

---

### 6. `thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/impl/StubNoteImpl.kt`

**Purpose**: Handle `osUpdatedMillis` for stub notes (which don't have real files)

**Changes**:
```kotlin
// Add after createdMillis:

/** Stub notes do not have a real file, so no OS modification time.
 *  Return 0 similar to updatedMillis/createdMillis. */
override val osUpdatedMillis: Long
  get() = 0
```

---

### 7. `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/IndexDocumentFieldName.kt`

**Purpose**: Add enum value for the new index field

**Changes**:
```kotlin
// Add after VISITED_MILLIS:

/** OS filesystem last modified time.
 *
 *  Used for incremental re-indexing to detect file changes
 *  via termsEnum approach. Indexed as NumericDocValuesField only
 *  (no LongPoint needed - only value lookup, no range queries). */
OS_UPDATED_MILLIS("os_updated_millis", AnalyzerType.STANDARD),
```

---

### 8. `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/IndexDocumentFactory.kt`

**Purpose**: Add `NumericDocValuesField` for `OS_UPDATED_MILLIS`

**Changes** in `buildDocument()`:
```kotlin
// Add after the existing NumericDocValuesField lines:

/** OS filesystem modification time for incremental re-indexing.
 *  Only NumericDocValuesField needed (not LongPoint) - we use
 *  termsEnum approach for value lookup, not range queries. */
doc.add(NumericDocValuesField(IndexDocumentFieldName.OS_UPDATED_MILLIS.fieldName, note.osUpdatedMillis))
```

---

## Test Updates Required

### 9. `thorgCore/src/commonTest/kotlin/com/thorg/core/index/NoteTestUtil.kt`

**Purpose**: Update test utility to include `osUpdatedMillis`

**Changes** in test utility:
```kotlin
// Add osUpdatedMillis to ShallowParsedDataImpl creation:
val shallowParsed = ShallowParsedDataImpl(
  // ... existing fields ...
  fmUpdatedMillis = 6666666666,
  fmCreatedMillis = 5555555555,
  osUpdatedMillis = 7777777777,  // ADD THIS - use distinct value for testing
  fileNameWithoutExtensionLowercase = noteName.lowercase(),
  // ... rest of fields ...
)
```

---

### 10. `thorgCore/src/commonMain/kotlin/com/thorg/core/mutate/newNote/impl/NewNoteFactoryImpl.kt`

**Purpose**: Handle `osUpdatedMillis` for newly created notes (not yet written to disk)

**Changes** in `createNewNoteFromFormattedDataWithoutFileWrite()`:
```kotlin
private fun createNewNoteFromFormattedDataWithoutFileWrite(
  fileMetadata: BasicNoteMetadata,
  frontMatter: FrontMatter,
  rawNoteContent: String,
  vault: Vault,
): Note {
  val shallowParsedData =
    ShallowParsedDataImpl(
      // ... existing fields ...
      fmUpdatedMillis = (frontMatter.get("updated") as InternalYamlLiteral).value.toLong(),
      fmCreatedMillis = (frontMatter.get("created") as InternalYamlLiteral).value.toLong(),
      osUpdatedMillis = currentMillis(),  // ADD THIS - approximation since file doesn't exist yet
      // ... rest of fields ...
    )
  return NoteImpl.create(shallowParsedData, vault, noteSupportProviders)
}
```

**Rationale**:
- New notes are written to disk immediately after creation
- The timestamp difference will be negligible (< 100ms typically)
- Incremental re-indexing will work correctly once file exists and is re-parsed

---

### 11. `thorgCoreTestTools/src/commonMain/kotlin/com/thorg/testsetup/TestShallowParsedDataFactory.kt`

**Purpose**: Update test factory to include `osUpdatedMillis`

**Changes**:
```kotlin
fun create(fileNameWithoutExtension: String = "fileNameWithoutExtension"): ShallowParsedData =
  ShallowParsedDataImpl(
    // ... existing fields ...
    fmUpdatedMillis = 0,
    fmCreatedMillis = 0,
    osUpdatedMillis = 0,  // ADD THIS
    fileNameWithoutExtensionLowercase = "fileNameWithoutExtensionLowercase",
    // ... rest of fields ...
  )
```

---

## Testing Approach

1. **Unit Test for ShallowParser**: Verify `osUpdatedMillis` is correctly captured from `file.lastModifiedEpochMillis()` in `NoteShallowParserL1Impl`

2. **Unit Test for NoteImpl**: Verify `osUpdatedMillis` is correctly exposed through the Note interface

3. **Integration Test for Lucene Index**: Verify the field is correctly indexed and can be read via NumericDocValues

Example test structure:
```kotlin
describe("osUpdatedMillis") {
  it("captures OS file modification time during shallow parse") {
    // GIVEN: A markdown file with known modification time
    val testFile = tmpMarkdownFile().writeText("...")

    // WHEN: Shallow parsing the file
    val parsed = shallowParser.shallowParse(testFile)

    // THEN: osUpdatedMillis reflects OS file modification time
    parsed.osUpdatedMillis shouldBeGreaterThan 0
  }
}
```

---

## Edge Cases

1. **File system precision**: Different OS may have different precision for file modification times (seconds vs milliseconds). The `lastModifiedEpochMillis()` abstraction already handles this.

2. **File not found**: The `lastModifiedEpochMillis()` will throw if file doesn't exist. This is acceptable since `shallowParse` requires an existing file.

3. **Stub notes**: Return 0 for `osUpdatedMillis` since stub notes don't have physical files (consistent with `updatedMillis`/`createdMillis` behavior for stubs).

4. **Index consistency**: When a note file is modified externally, the next shallow parse will capture the new OS modification time, enabling detection of changes.

5. **Newly created notes**: For notes created via NewNoteFactory but not yet written to disk, `osUpdatedMillis` uses `currentMillis()` as approximation. The value will be corrected on next shallow parse after file write completes.

---

## Implementation Order

1. Start with data layer changes (ShallowParsedData interface and impl)
2. Update parser (NoteShallowParserL1)
3. Update NewNoteFactoryImpl (new note creation)
4. Update Note interface and implementations (NoteImpl, StubNoteImpl)
5. Add Lucene indexing (IndexDocumentFieldName, IndexDocumentFactory)
6. Update test utilities (NoteTestUtil, TestShallowParsedDataFactory)
7. Verify existing tests pass

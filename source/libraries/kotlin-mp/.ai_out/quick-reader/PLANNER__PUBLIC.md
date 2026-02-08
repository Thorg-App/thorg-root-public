# Implementation Plan: FullIndexNoteOsUpdatedReader

## Overview

Create a reader that efficiently retrieves all note-ids with their corresponding OS_UPDATED_MILLIS values from the Lucene index using the TermsEnum approach (3.8x faster than document iteration).

## 1. File Locations

### New Files to Create

| File | Location | Purpose |
|------|----------|---------|
| `NoteIdWithOsUpdated.kt` | `thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/` | Data class holding NoteId and OS_UPDATED_MILLIS |
| `FullIndexNoteOsUpdatedReader.kt` | `thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/` | Interface for reading |
| `FullIndexNoteOsUpdatedReaderImpl.kt` | `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/` | JVM implementation using TermsEnum |
| `FullIndexNoteOsUpdatedReaderImplTest.kt` | `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/` | Unit/Integration tests |

## 2. Interface Design

### 2.1 NoteIdWithOsUpdated (Data Class)

```kotlin
// thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/NoteIdWithOsUpdated.kt
package com.thorg.core.index.searchIndex

import com.thorg.core.data.core.NoteId

/**
 * Holds a note's ID and its OS filesystem modification timestamp.
 * Used for incremental re-indexing to detect file changes.
 *
 * @property noteId The unique identifier for the note (dendron ID)
 * @property osUpdatedMillis The OS-level file modification time in milliseconds
 */
data class NoteIdWithOsUpdated(
  val noteId: NoteId,
  val osUpdatedMillis: Long,
)
```

### 2.2 FullIndexNoteOsUpdatedReader (Interface)

```kotlin
// thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/FullIndexNoteOsUpdatedReader.kt
package com.thorg.core.index.searchIndex

import com.thorg.core.data.environment.directories.DirectoryLuceneIndex

/**
 * Reader for efficiently retrieving all note IDs with their OS modification timestamps
 * from the Lucene index.
 *
 * Uses TermsEnum approach for optimal performance (~3.8x faster than document iteration).
 */
interface FullIndexNoteOsUpdatedReader {
  /**
   * Reads all note IDs with their OS modification timestamps from the index.
   *
   * @param indexDir The Lucene index directory
   * @return List of all notes with their OS modification timestamps.
   *         Returns empty list if index does not exist.
   */
  fun readAll(indexDir: DirectoryLuceneIndex): List<NoteIdWithOsUpdated>
}
```

## 3. Implementation Approach

### 3.1 FullIndexNoteOsUpdatedReaderImpl

```kotlin
// thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/FullIndexNoteOsUpdatedReaderImpl.kt
package com.thorg.core.index.searchIndex.impl

import com.asgard.core.file.toJavaPath
import com.thorg.core.data.environment.directories.DirectoryLuceneIndex
import com.thorg.core.index.searchIndex.FullIndexNoteOsUpdatedReader
import com.thorg.core.index.searchIndex.NoteIdWithOsUpdated
import org.apache.lucene.index.DirectoryReader
import org.apache.lucene.search.DocIdSetIterator
import org.apache.lucene.store.FSDirectory

/**
 * Implementation that reads note IDs and OS modification timestamps using TermsEnum.
 *
 * Algorithm:
 * 1. Iterate note_ids via TermsEnum (fast - term dictionary is sorted)
 * 2. Get docId from postings (term -> docId mapping)
 * 3. Lookup timestamp via NumericDocValues using docId (O(1) - column-oriented)
 */
class FullIndexNoteOsUpdatedReaderImpl : FullIndexNoteOsUpdatedReader {

  override fun readAll(indexDir: DirectoryLuceneIndex): List<NoteIdWithOsUpdated> {
    val results = mutableListOf<NoteIdWithOsUpdated>()

    FSDirectory.open(indexDir.toJavaPath()).use { directory ->
      if (!DirectoryReader.indexExists(directory)) {
        return emptyList()
      }

      DirectoryReader.open(directory).use { reader ->
        for (leafReaderContext in reader.leaves()) {
          val leafReader = leafReaderContext.reader()
          
          val terms = leafReader.terms(IndexDocumentFieldName.NOTE_ID.fieldName)
            ?: continue

          // Get NumericDocValues for OS_UPDATED_MILLIS
          val osUpdatedMillisDocValues = leafReader.getNumericDocValues(
            IndexDocumentFieldName.OS_UPDATED_MILLIS.fieldName
          )

          val termsEnum = terms.iterator()
          while (termsEnum.next() != null) {
            val noteId = termsEnum.term().utf8ToString()

            // Get posting list for this term to find the document ID
            val postings = termsEnum.postings(null)
            if (postings.nextDoc() != DocIdSetIterator.NO_MORE_DOCS) {
              val docId = postings.docID()

              // Read osUpdatedMillis from DocValues (O(1) lookup)
              val osUpdatedMillis = if (osUpdatedMillisDocValues != null &&
                osUpdatedMillisDocValues.advanceExact(docId)
              ) {
                osUpdatedMillisDocValues.longValue()
              } else {
                0L
              }

              results.add(NoteIdWithOsUpdated(noteId, osUpdatedMillis))
            }
          }
        }
      }
    }
    return results
  }
}
```

## 4. Integration Points

### 4.1 Where This Will Be Used
- Incremental re-indexing to detect file changes
- Comparing OS file modification times with indexed values to find stale entries

### 4.2 No Dependencies Required
- This is a standalone reader
- No need to add to any factory or wire-up - direct instantiation is fine for this simple reader
- Thread-safe: Lucene DirectoryReader is thread-safe for reads

## 5. Testing Strategy

### 5.1 Test File Location
`thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/FullIndexNoteOsUpdatedReaderImplTest.kt`

### 5.2 Test Structure (using AsgardDescribeSpec)

```kotlin
@OptIn(ExperimentalKotest::class)
class FullIndexNoteOsUpdatedReaderImplTest : AsgardDescribeSpec({

  describe("GIVEN Lucene index with notes").config(enabledIf = { isIntegTestEnabled() }) {
    
    it("WHEN readAll is called THEN returns all note IDs with their OS timestamps") {
      // Setup: Use ThorgKernelTestSetup to create index with notes
      // Exercise: Call readAll()
      // Verify: Check returned list contains expected noteIds and timestamps > 0
    }
    
    it("WHEN index does not exist THEN returns empty list") {
      // Setup: Point to non-existent index directory
      // Exercise: Call readAll()
      // Verify: Returns emptyList()
    }
  }
})
```

### 5.3 Key Test Cases

1. **Happy Path**: Index with multiple notes, verify all returned with correct osUpdatedMillis
2. **Empty Index**: Index exists but has no documents
3. **Non-existent Index**: Directory doesn't contain valid Lucene index
4. **Multi-segment Index**: Ensure iteration works across multiple leaf readers

## 6. Implementation Sequence

1. Create `NoteIdWithOsUpdated.kt` data class in commonMain
2. Create `FullIndexNoteOsUpdatedReader.kt` interface in commonMain  
3. Create `FullIndexNoteOsUpdatedReaderImpl.kt` implementation in jvmMain
4. Create `FullIndexNoteOsUpdatedReaderImplTest.kt` tests in jvmTest
5. Verify with `./gradlew thorgCore:compileKotlinJvm thorgCore:compileTestKotlinJvm`
6. Run tests with `./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.FullIndexNoteOsUpdatedReaderImplTest"`

## 7. Potential Challenges

| Challenge | Mitigation |
|-----------|------------|
| NumericDocValues may be null for some docs | Handle gracefully with default value 0L |
| Multi-segment indexes | Already handled by iterating `reader.leaves()` |
| Deleted documents | TermsEnum only returns terms for live documents |

## 8. Alignment with Codebase Patterns

- **Interface/Impl split**: Following `IndexSearcherFactory`/`IndexSearcherFactoryImpl` pattern
- **Data class naming**: Similar to `IndexedNoteMetadata` from benchmark
- **File organization**: Interfaces in commonMain, Impls in jvmMain
- **Resource management**: Using `.use {}` for auto-cleanup (following existing patterns)
- **No logging**: Simple reader doesn't need OutFactory (follows KISS principle)

---

### Critical Files for Implementation

1. `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/thorgSandbox/src/jvmMain/kotlin/com/benchmark/lucene/reading/LuceneIndexNoteIdReader_TermsEnum.kt` - Reference implementation to follow
2. `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/IndexDocumentFieldName.kt` - Field names (NOTE_ID, OS_UPDATED_MILLIS)
3. `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/IndexSearcherFactory.kt` - Pattern for interface design
4. `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/IndexSearcherFactoryImplJVM.kt` - Pattern for JVM implementation
5. `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/NoteId.kt` - NoteId type definition

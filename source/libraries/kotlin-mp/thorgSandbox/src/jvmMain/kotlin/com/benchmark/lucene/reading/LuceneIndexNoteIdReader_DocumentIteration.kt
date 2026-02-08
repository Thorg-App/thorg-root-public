package com.benchmark.lucene.reading

import com.thorg.core.data.environment.directories.DirectoryLuceneIndex
import com.thorg.core.index.searchIndex.impl.data.IndexDocumentFieldName
import org.apache.lucene.index.DirectoryReader
import org.apache.lucene.store.FSDirectory
import java.nio.file.Paths

/**
 * Approach 1: Reads note metadata from Lucene index by iterating through all documents.
 *
 * This approach uses storedFields to retrieve the note_id and NumericDocValues to retrieve
 * the updatedMillis timestamp. It iterates through each leaf reader segment and processes
 * all live (non-deleted) documents.
 *
 * Characteristics:
 * - Can read multiple fields per document in a single pass
 * - Uses storedFields API (efficient for stored fields)
 * - Uses NumericDocValues API (efficient for numeric doc values)
 * - Scales linearly with document count
 */
class LuceneIndexNoteIdReader_DocumentIteration {
  /**
   * Reads all note IDs from the index.
   *
   * @param indexDir The Lucene index directory
   * @return Set of all note IDs in the index
   */
  fun readAllNoteIds(indexDir: DirectoryLuceneIndex): Set<String> {
    val noteIds = mutableSetOf<String>()
    val path = Paths.get(indexDir.absoluteNormalizedPathStr)

    FSDirectory.open(path).use { directory ->
      if (!DirectoryReader.indexExists(directory)) {
        return emptySet()
      }

      DirectoryReader.open(directory).use { reader ->
        for (leafReaderContext in reader.leaves()) {
          val leafReader = leafReaderContext.reader()
          val liveDocs = leafReader.liveDocs
          // Request only the note_id field for efficiency
          val storedFields = leafReader.storedFields()

          for (docId in 0 until leafReader.maxDoc()) {
            // Skip deleted documents
            if (liveDocs != null && !liveDocs.get(docId)) {
              continue
            }

            val doc =
              storedFields.document(
                docId,
                setOf(IndexDocumentFieldName.NOTE_ID.fieldName),
              )
            val noteId = doc.get(IndexDocumentFieldName.NOTE_ID.fieldName)
            if (noteId != null) {
              noteIds.add(noteId)
            }
          }
        }
      }
    }
    return noteIds
  }

  /**
   * Reads all note metadata (note_id + updatedMillis) from the index.
   *
   * @param indexDir The Lucene index directory
   * @return List of IndexedNoteMetadata for all notes in the index
   */
  fun readAllNoteMetadata(indexDir: DirectoryLuceneIndex): List<IndexedNoteMetadata> {
    val results = mutableListOf<IndexedNoteMetadata>()
    val path = Paths.get(indexDir.absoluteNormalizedPathStr)

    FSDirectory.open(path).use { directory ->
      if (!DirectoryReader.indexExists(directory)) {
        return emptyList()
      }

      DirectoryReader.open(directory).use { reader ->
        for (leafReaderContext in reader.leaves()) {
          val leafReader = leafReaderContext.reader()
          val liveDocs = leafReader.liveDocs
          val storedFields = leafReader.storedFields()

          // Get NumericDocValues for updatedMillis
          val updatedMillisDocValues =
            leafReader.getNumericDocValues(
              IndexDocumentFieldName.UPDATED_MILLIS.fieldName,
            )

          for (docId in 0 until leafReader.maxDoc()) {
            // Skip deleted documents
            if (liveDocs != null && !liveDocs.get(docId)) {
              continue
            }

            val doc =
              storedFields.document(
                docId,
                setOf(IndexDocumentFieldName.NOTE_ID.fieldName),
              )
            val noteId = doc.get(IndexDocumentFieldName.NOTE_ID.fieldName) ?: continue

            // Read updatedMillis from DocValues
            val updatedMillis =
              if (updatedMillisDocValues != null &&
                updatedMillisDocValues.advanceExact(docId)
              ) {
                updatedMillisDocValues.longValue()
              } else {
                0L
              }

            results.add(IndexedNoteMetadata(noteId, updatedMillis))
          }
        }
      }
    }
    return results
  }
}

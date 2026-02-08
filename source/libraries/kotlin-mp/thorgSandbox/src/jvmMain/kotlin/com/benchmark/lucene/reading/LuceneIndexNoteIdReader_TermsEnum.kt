package com.benchmark.lucene.reading

import com.thorg.core.data.environment.directories.DirectoryLuceneIndex
import com.thorg.core.index.searchIndex.impl.data.IndexDocumentFieldName
import org.apache.lucene.index.DirectoryReader
import org.apache.lucene.store.FSDirectory
import java.nio.file.Paths

/**
 * Approach 2: Reads note IDs from Lucene index by iterating the term dictionary.
 *
 * This approach uses TermsEnum to iterate over all indexed terms in the note_id field.
 * Since NOTE_ID is a StringField (indexed as KEYWORD), each unique note ID is stored
 * as a term in the inverted index.
 *
 * Characteristics:
 * - Very efficient for getting unique term values
 * - Does NOT iterate through documents - iterates through the term dictionary
 * - Cannot retrieve document-level metadata (like updatedMillis) without additional lookups
 * - Best suited for getting just the set of unique values for a field
 *
 * Limitation: This approach can only retrieve indexed STRING terms, not numeric values
 * stored via LongPoint or NumericDocValuesField. For full metadata, use document iteration.
 */
class LuceneIndexNoteIdReader_TermsEnum {
  /**
   * Reads all note IDs from the index using term dictionary iteration.
   *
   * This is potentially faster than document iteration when you only need unique
   * string field values, as it doesn't need to access stored fields or doc values.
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
          val terms =
            leafReaderContext.reader().terms(IndexDocumentFieldName.NOTE_ID.fieldName)
              ?: continue

          val termsEnum = terms.iterator()
          while (termsEnum.next() != null) {
            noteIds.add(termsEnum.term().utf8ToString())
          }
        }
      }
    }
    return noteIds
  }

  /**
   * Reads note metadata by first getting IDs via TermsEnum, then looking up DocValues.
   *
   * Note: This approach is less efficient than document iteration for getting full metadata,
   * because it requires:
   * 1. Iterating terms to get note IDs
   * 2. For each term, getting the posting list (doc IDs)
   * 3. Looking up DocValues for each doc ID
   *
   * This method is provided for comparison purposes only. For production use,
   * prefer document iteration when you need both note ID and metadata.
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
          val terms =
            leafReader.terms(IndexDocumentFieldName.NOTE_ID.fieldName)
              ?: continue

          // Get NumericDocValues for updatedMillis
          val updatedMillisDocValues =
            leafReader.getNumericDocValues(
              IndexDocumentFieldName.UPDATED_MILLIS.fieldName,
            )

          val termsEnum = terms.iterator()
          while (termsEnum.next() != null) {
            val noteId = termsEnum.term().utf8ToString()

            // Get posting list for this term to find the document ID
            val postings = termsEnum.postings(null)
            if (postings.nextDoc() != org.apache.lucene.search.DocIdSetIterator.NO_MORE_DOCS) {
              val docId = postings.docID()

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
    }
    return results
  }
}

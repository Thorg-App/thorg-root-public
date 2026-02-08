package com.thorg.core.index.searchIndex.impl

import com.asgard.core.file.toJavaPath
import com.thorg.core.data.environment.directories.DirectoryLuceneIndex
import com.thorg.core.index.searchIndex.FullIndexNoteOsUpdatedReader
import com.thorg.core.index.searchIndex.NoteIdWithOsUpdated
import com.thorg.core.index.searchIndex.impl.data.IndexDocumentFieldName
import org.apache.lucene.index.DirectoryReader
import org.apache.lucene.index.LeafReader
import org.apache.lucene.index.NumericDocValues
import org.apache.lucene.index.PostingsEnum
import org.apache.lucene.index.Terms
import org.apache.lucene.search.DocIdSetIterator
import org.apache.lucene.store.FSDirectory
import org.apache.lucene.util.Bits

/**
 * Implementation that reads note IDs and OS modification timestamps.
 *
 * Approach:
 * 1. Build a map of docId -> noteId by iterating the terms dictionary
 * 2. Build a map of docId -> osUpdatedMillis by iterating NumericDocValues
 * 3. Join the two maps by docId
 *
 * This avoids relying on iteration order alignment between terms and doc values.
 * While keeping still being quite performant
 * (Benchmarking reading 8000 notes on 7945HX CPU was about 10ms for P90,
 *  not sure how much of the reads were coming from memory cached files though).
 *
 *
 * ### Low priority [Optimization Candidate](thorg://notes/p9ctz0lssyyt3rlrarzli0v)
 *  is to attempt to put the reads from leaves on their own co-routines.
 *  This is low priority as the current approach appears to be quite fast
 *  already but if we get different data from real world usage this could
 *  be one of the first approaches we optimize this code.
 */
class FullIndexNoteOsUpdatedReaderImpl : FullIndexNoteOsUpdatedReader {
  override fun readAll(indexDir: DirectoryLuceneIndex): List<NoteIdWithOsUpdated> {
    FSDirectory.open(indexDir.toJavaPath()).use { directory ->
      if (!DirectoryReader.indexExists(directory)) {
        return emptyList()
      }

      DirectoryReader.open(directory).use { reader ->
        return reader.leaves().flatMap { leafReaderContext ->
          readFromLeaf(leafReaderContext.reader())
        }
      }
    }
  }

  private fun readFromLeaf(leafReader: LeafReader): List<NoteIdWithOsUpdated> {
    val liveDocsFilter = LiveDocsFilter(leafReader.liveDocs)
    val docIdToNoteId = buildDocIdToNoteIdMap(leafReader, liveDocsFilter)
    if (docIdToNoteId.isEmpty()) return emptyList()

    val docIdToOsUpdated = buildDocIdToOsUpdatedMap(leafReader, liveDocsFilter)

    // Early check: if we have noteIds but no osUpdated values, the index is incomplete
    if (docIdToNoteId.isNotEmpty() && docIdToOsUpdated.isEmpty()) {
      error(
        "Index has NOTE_ID entries but no OS_UPDATED_MILLIS field. " +
          "This indicates an incompatible or corrupted index.",
      )
    }

    return docIdToNoteId.map { (docId, noteId) ->
      val osUpdatedMillis =
        checkNotNull(docIdToOsUpdated[docId]) {
          "Missing OS_UPDATED_MILLIS for docId=$docId, noteId=$noteId. " +
            "This indicates an incomplete or corrupted index."
        }
      NoteIdWithOsUpdated(noteId, osUpdatedMillis)
    }
  }

  private fun buildDocIdToNoteIdMap(
    leafReader: LeafReader,
    liveDocsFilter: LiveDocsFilter,
  ): Map<Int, String> {
    val terms =
      leafReader.terms(IndexDocumentFieldName.NOTE_ID.fieldName)
        ?: return emptyMap()

    return terms
      .asSequence()
      .flatMap { (noteId, postings) ->
        postings
          .docIds()
          .filter { docId -> liveDocsFilter.isAlive(docId) }
          .map { docId -> docId to noteId }
      }.toMapNoDuplicateKeys()
  }

  private fun buildDocIdToOsUpdatedMap(
    leafReader: LeafReader,
    liveDocsFilter: LiveDocsFilter,
  ): Map<Int, Long> {
    val docValues =
      leafReader.getNumericDocValues(IndexDocumentFieldName.OS_UPDATED_MILLIS.fieldName)
        ?: return emptyMap()

    return docValues
      .docIdsWithValues()
      .filter { (docId, _) -> liveDocsFilter.isAlive(docId) }
      .toMap()
  }
}

/**
 * Wrapper around Lucene's [Bits] liveDocs that provides a clear API for checking document liveness.
 *
 * In Lucene, [LeafReader.getLiveDocs] returns null when there are no deleted documents in the segment,
 * meaning all documents are alive. This wrapper encapsulates that behavior to avoid the confusing
 * `liveDocs == null || liveDocs.get(docId)` pattern scattered throughout the code.
 */
private class LiveDocsFilter(
  private val liveDocs: Bits?,
) {
  /**
   * Returns true if the document is alive (not deleted).
   */
  fun isAlive(docId: Int): Boolean = liveDocs == null || liveDocs.get(docId)
}

// Extension functions to wrap Lucene's imperative iterators

/**
 * Converts Lucene's Terms iterator to a Kotlin Sequence of (noteId, postings) pairs.
 *
 * WARNING: This sequence wraps a stateful iterator and can only be consumed once.
 * Do not store or reuse the returned sequence.
 */
private fun Terms.asSequence(): Sequence<Pair<String, PostingsEnum>> {
  val termsEnum = this.iterator()
  return generateSequence {
    if (termsEnum.next() != null) {
      termsEnum.term().utf8ToString() to termsEnum.postings(null)
    } else {
      null
    }
  }
}

/**
 * Converts PostingsEnum to a sequence of document IDs.
 *
 * WARNING: This sequence wraps a stateful iterator and can only be consumed once.
 * Do not store or reuse the returned sequence.
 */
private fun PostingsEnum.docIds(): Sequence<Int> =
  generateSequence {
    val doc = this.nextDoc()
    if (doc != DocIdSetIterator.NO_MORE_DOCS) doc else null
  }

/**
 * Returns a sequence of (docId, value) pairs.
 * Must capture both docId and value together since the iterator advances on each nextDoc() call.
 *
 * WARNING: This sequence wraps a stateful iterator and can only be consumed once.
 * Do not store or reuse the returned sequence.
 */
private fun NumericDocValues.docIdsWithValues(): Sequence<Pair<Int, Long>> =
  generateSequence {
    val doc = this.nextDoc()
    if (doc != DocIdSetIterator.NO_MORE_DOCS) {
      doc to this.longValue()
    } else {
      null
    }
  }

/**
 * Converts a sequence of pairs to a map, throwing if duplicate keys are found.
 * Unlike [toMap], this fails fast on duplicates rather than silently overwriting.
 */
private fun <K, V> Sequence<Pair<K, V>>.toMapNoDuplicateKeys(): Map<K, V> {
  val result = mutableMapOf<K, V>()
  for ((key, value) in this) {
    check(key !in result) {
      "Duplicate docId=$key found when building noteId map. " +
        "This indicates an unexpected index structure - a single docId should map to exactly one noteId."
    }
    result[key] = value
  }
  return result
}

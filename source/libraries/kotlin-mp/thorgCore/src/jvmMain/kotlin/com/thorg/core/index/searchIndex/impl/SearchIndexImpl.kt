package com.thorg.core.index.searchIndex.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.util.time.currentMillis
import com.thorg.core.data.core.Note
import com.thorg.core.data.environment.directories.DirectoryLuceneIndex
import com.thorg.core.data.response.LookupReply
import com.thorg.core.data.response.SearchReply
import com.thorg.core.index.NoteIdIndex
import com.thorg.core.index.data.IndexUpdateRequest
import com.thorg.core.index.searchIndex.*
import com.thorg.core.index.searchIndex.impl.data.IndexDocumentFieldName
import com.thorg.core.index.searchIndex.impl.queryExecutor.QueryFactory
import com.thorg.core.index.searchIndex.impl.queryExecutor.SearchQueryExecutor
import com.thorg.core.index.searchIndex.impl.queryExecutor.SearchQueryExecutorImpl
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.apache.lucene.index.IndexWriter
import org.apache.lucene.index.Term

/** [SearchIndex](thorg://notes/dxh01e8ankk7q20d88nv5g7) */
@AnchorPoint("anchor_point.Io3fpWLhj1cG4RMB9us6k9z1")
class SearchIndexImpl(
  override val directoryLuceneIndex: DirectoryLuceneIndex,
  private val indexWriterFactory: IndexWriterFactory,
  private val indexDocumentFactory: IndexDocumentFactory,
  private val indexSearcherFactory: IndexSearcherFactory,
  private val queryFactory: QueryFactory,
  private val noteIdIndex: NoteIdIndex,
  private val newNoteInSearchEligibilityChecker: NewNoteInSearchEligibilityChecker,
  private val outFactory: OutFactory,
) : SearchIndex {
  /**
   * Lucene thread-safety guarantees:
   *
   * IndexWriter: "IndexWriter instances are completely thread safe, meaning multiple threads can
   * call any of its methods, concurrently."
   * https://lucene.apache.org/core/7_3_0/core/org/apache/lucene/index/IndexWriter.html
   *
   * IndexReader/IndexSearcher: Thread-safe for concurrent reads. Multiple threads can safely
   * call search methods simultaneously. However, reopening requires external synchronization.
   * https://lucene.apache.org/core/7_3_0/core/org/apache/lucene/search/IndexSearcher.html
   * */
  lateinit var indexWriter: IndexWriter

  private val out: Out = outFactory.getOutForClass(SearchIndexImpl::class)
  lateinit var searcher: LuceneSearchExecutor

  // Lifecycle state tracking for thread-safe coordination (initialization and close)
  private val stateTracker = SearchIndexStateTracker()
  private var searchQueryExecutor: SearchQueryExecutor? = null

  val writeLock = Mutex()

  override suspend fun initialize(notes: List<Note>) {
    initLuceneIndexWithLock(notes)
  }

  override suspend fun close() {
    // Make close() idempotent - safe to call multiple times
    if (stateTracker.closedOrClosing) {
      out.info("preventing_double_close__close_already_called_or_in_progress")
      return
    }

    // Acquire writeLock to ensure mutual exclusion with write operations
    // This prevents close() from running while Lucene is in prepareCommit state
    writeLock.withLock {
      // Set flag first to prevent new operations
      stateTracker.markAsClosing()

      // Double-check after acquiring lock (another thread might have closed)
      if (stateTracker.closed) {
        out.info("close_already_completed_by_another_thread")
        return
      }

      out.info("closing_search_index")

      // Close in reverse dependency order: searcher -> indexWriter
      if (::searcher.isInitialized) {
        searcher.close()
      }
      indexWriter.close()

      stateTracker.markAsClosed()
      out.info("search_index_closed")
    }
  }

  override suspend fun updateIndexThreadSafe(indexUpdateRequest: IndexUpdateRequest) {
    stateTracker.throwIfClosedOrClosingOnUpdate("updateIndexThreadSafe")

    val stampMillis = currentMillis()

    updateIndexInternalWithLock(
      indexUpdateRequest,
    )

    val timeTaken = currentMillis() - stampMillis

    out.info(
      "updated_search_index",
      Val(indexUpdateRequest.addedOrModifiedNotes.size, ValType.NUMBER_OF_NOTES, "added_or_modified_notes_count"),
      Val(indexUpdateRequest.deletedNoteIDs.size, ValType.NUMBER_OF_NOTES, "deleted_notes_count"),
      Val(timeTaken, ValType.METRIC_MILLIS, name = "update_index_duration"),
    )
  }

  override suspend fun sizeOfNoteIdToNoteMap(): Int = this.noteIdIndex.size()

  override suspend fun devData(): SearchIndexDevData =
    SearchIndexDevData(
      this.noteIdIndex.toMap(),
    )

  override suspend fun recentlyUsedNotes(count: Int): List<Note> {
    stateTracker.ensureReadyForGETOperation("recentlyUsedNotes")

    return this.searchQueryExecutor!!.recentlyUsedNotesInternal(count)
  }

  @AnchorPoint("anchor_point.T0LtkL5DaHsoDpeWfF1rNe7F")
  override suspend fun search(simpleSearchRequest: SimpleSearchRequest): SearchReply {
    stateTracker.ensureReadyForGETOperation("search")

    return this.searchQueryExecutor!!.searchInternal(simpleSearchRequest)
  }

  @AnchorPoint("anchor_point.GL2nVWwdpdqu3SukSDN8O6Eq")
  override suspend fun lookup(lookupRequest: WildcardLookupRequest): LookupReply {
    stateTracker.ensureReadyForGETOperation("lookup")

    return this.searchQueryExecutor!!.lookupInternal(lookupRequest)
  }

  @AnchorPoint("anchor_point.pR4sWqXvK8mNhYzLcTbE9JdG")
  override suspend fun lookupNoteNameOnly(request: NoteNameLookupRequest): LookupReply {
    stateTracker.ensureReadyForGETOperation("lookupNoteNameOnly")

    return this.searchQueryExecutor!!.lookupNoteNameOnlyInternal(request)
  }

  private suspend fun initLuceneIndexWithLock(notes: List<Note>) {
    executeWriteOperationWithLock {
      initLuceneIndex(notes)
    }
  }

  /**
   * To ensure index correctness, only call this function with the [writeLock] held (see
   * [initLuceneIndexWithLock] and [updateIndexInternalWithLock]).
   */
  @AnchorPoint("anchor_point.RySvPS5ydZtDxb7wGLRCPIBz")
  private suspend fun initLuceneIndex(notes: List<Note>) {
    // Make sure index exists.
    directoryLuceneIndex.mkdirs()
    this.indexWriter = indexWriterFactory.getIndexWriter(directoryLuceneIndex)

    out.info(
      "Starting initial lucene search index creation",
      Val(notes.size, ValType.NUMBER_OF_NOTES),
    )

    processNotesIntoIndex(
      IndexUpdateRequest(
        addedOrModifiedNotes = notes,
        deletedNoteIDs = emptyList(),
      ),
    )

    // Commits all pending changes to the index, and syncs all referenced index files,
    // such that a reader will see the changes
    indexWriter.commit()

    if (!::searcher.isInitialized) {
      searcher = indexSearcherFactory.openSearcher(directoryLuceneIndex)
    }
    /**
     * #optimization-candidate: [Have to Refresh Reader](thorg://notes/r1casmjb4n92yok4baorx7d/)
     *
     * See note above for general explanation of why we refresh.
     * */
    searcher.refresh()

    searchQueryExecutor =
      SearchQueryExecutorImpl(newNoteInSearchEligibilityChecker, searcher, queryFactory, noteIdIndex, outFactory)

    stateTracker.markAsInitiated()
  }

  private suspend fun updateIndexInternalWithLock(indexUpdateRequest: IndexUpdateRequest) {
    executeWriteOperationWithLock { updateIndexInternal(indexUpdateRequest) }
  }

  /**
   * To ensure index correctness, only call this function with the [writeLock] held (see
   * [initLuceneIndexWithLock] and [updateIndexInternalWithLock]).
   */
  private suspend fun updateIndexInternal(indexUpdateRequest: IndexUpdateRequest) {
    // Check if we're closing/closed while holding the lock
    if (stateTracker.closedOrClosing) {
      out.info(
        "update_rejected_index_is_closing_or_closed",
        Val(indexUpdateRequest.addedOrModifiedNotes.size, ValType.NUMBER_OF_NOTES, "added_or_modified_count"),
        Val(indexUpdateRequest.deletedNoteIDs.size, ValType.NUMBER_OF_NOTES, "deleted_count"),
      )
      return
    }

    if (indexUpdateRequest.isNotEmpty()) {
      processNotesIntoIndex(indexUpdateRequest)
    }
  }

  private suspend fun executeWriteOperationWithLock(block: suspend () -> Unit) {
    writeLock.withLock {
      block()
    }
  }

  /**
   * NOTE: All of the calling functions ([updateIndexThreadSafe], [initLuceneIndex]) are synchronized by [writeLock].
   * ONLY CALL THIS FUNCTION IF YOUR THREAD POSSESSES THE [writeLock].
   */
  @AnchorPoint("anchor_point.9QqgFo5ECDPOFhfUd1eixCZv")
  private suspend fun processNotesIntoIndex(indexUpdateRequest: IndexUpdateRequest) {
    indexUpdateRequest.deletedNoteIDs.forEach {
      indexWriter.deleteDocuments(Term(IndexDocumentFieldName.NOTE_ID.fieldName, it))
    }

    // ## Performance note
    // [indexWriter.updateDocument] is what shows to take the most time when we are updating/building
    // the index. My attempts to parallelize calls to it using different techniques
    // (using coroutines, java-parallel streams) have been quite fruitless. Although,
    // [indexWriter.updateDocument] is supposed to be designed for multithreaded performant use
    // according to Claude, there can be some other bottlenecks that need to be configured further.
    //
    // ### Next steps: addDocument on init
    // Check the difference with using [addDocument] instead of [updateDocument] on initialization
    // as we know that the documents do not exist in the index yet. Hence, we can use
    // the [addDocument] that is supposed to be faster (as it does less work).
    // [Optimization Candidate](thorg://notes/p9ctz0lssyyt3rlrarzli0v)
    indexUpdateRequest.addedOrModifiedNotes.forEach { note ->
      /** [Only Call Update Once](thorg://notes/vwnuxop5l8crt2q249b84bn/) */
      indexWriter.updateDocument(
        Term(IndexDocumentFieldName.NOTE_ID.fieldName, note.id),
        indexDocumentFactory.buildDocument(note),
      )
    }
    // Commits all pending changes to the index, and syncs all referenced index files,
    // such that a reader will see the changes
    //
    // Temporary anchor point temporary_anchor_point.ntatXRFFAFsFUXHWPtvIvD1y:
    // we do not get pass this line when attempting to commit against Nickolay's
    // vault snapshot.
    // [snapshot-having-thorg-server-fail-initialization](thorg://notes/sn5mfd89yuaif7aaqd4tk19)
    indexWriter.commit()

    if (!::searcher.isInitialized) {
      searcher = indexSearcherFactory.openSearcher(directoryLuceneIndex)
    }
    /**
     * #optimization-candidate: [Have to Refresh Reader](thorg://notes/r1casmjb4n92yok4baorx7d/)
     *
     * See note above for general explanation of why we refresh.
     * */
    searcher.refresh()
  }
}

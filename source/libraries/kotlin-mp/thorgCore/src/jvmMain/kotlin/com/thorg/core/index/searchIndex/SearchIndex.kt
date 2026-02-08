package com.thorg.core.index.searchIndex

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.lifecycle.AsgardCloseable
import com.thorg.core.data.core.Note
import com.thorg.core.data.environment.directories.DirectoryLuceneIndex
import com.thorg.core.data.response.LookupReply
import com.thorg.core.data.response.SearchReply
import com.thorg.core.index.data.IndexUpdateRequest

/**
 *  [SearchIndex](thorg://notes/dxh01e8ankk7q20d88nv5g7)
 *
 *  MUST call [initialize] prior to using this index.
 *  */
@AnchorPoint("anchor_point.R63h7Ffg9VnzihVyiedY2xPQ")
interface SearchIndex : AsgardCloseable {
  val directoryLuceneIndex: DirectoryLuceneIndex

  suspend fun search(simpleSearchRequest: SimpleSearchRequest): SearchReply

  suspend fun lookup(lookupRequest: WildcardLookupRequest): LookupReply

  /**
   * Lookup notes by name only (for auto-completion).
   * Unlike [lookup], this searches ONLY the note name field, not content.
   */
  suspend fun lookupNoteNameOnly(request: NoteNameLookupRequest): LookupReply

  suspend fun updateIndexThreadSafe(indexUpdateRequest: IndexUpdateRequest)

  /**
   * Prepares the index to receive queries. Initialization is successful if this method throws no errors.
   *
   * This method MUST be called once upon initialization.
   */
  suspend fun initialize(notes: List<Note>)

  suspend fun sizeOfNoteIdToNoteMap(): Int

  /**
   * To be used for development troubleshooting NOT meant to be used in
   * production code paths. */
  suspend fun devData(): SearchIndexDevData

  suspend fun recentlyUsedNotes(count: Int): List<Note>
}

/**
 * Meant to be used for development/troubleshooting and not production code paths. */
data class SearchIndexDevData(
  val idToNoteMapCopy: Map<String, Note>,
)

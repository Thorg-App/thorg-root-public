package com.thorg.core.index.searchIndex.impl.queryExecutor

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.data.core.Note
import com.thorg.core.data.response.LookupReply
import com.thorg.core.data.response.SearchReply
import com.thorg.core.index.searchIndex.NoteNameLookupRequest
import com.thorg.core.index.searchIndex.SimpleSearchRequest
import com.thorg.core.index.searchIndex.WildcardLookupRequest

interface SearchQueryExecutor {
  @AnchorPoint("anchor_point.cbs9GKLHVDIZQiBzgXzIRM6I")
  suspend fun lookupInternal(lookupRequest: WildcardLookupRequest): LookupReply

  /**
   * Name-only lookup for auto-completion.
   * Searches ONLY against note name field, not content.
   */
  @AnchorPoint("anchor_point.hX7vKpLmN9sQwRtY3jB2cZeA")
  suspend fun lookupNoteNameOnlyInternal(request: NoteNameLookupRequest): LookupReply

  @AnchorPoint("anchor_point.jocWJ7MnmqXLAwdhwQ9H6rgO")
  suspend fun searchInternal(simpleSearchRequest: SimpleSearchRequest): SearchReply

  suspend fun recentlyUsedNotesInternal(count: Int): List<Note>
}

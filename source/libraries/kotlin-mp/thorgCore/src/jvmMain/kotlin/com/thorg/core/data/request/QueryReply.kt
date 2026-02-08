package com.thorg.core.index.data

import com.thorg.core.data.response.FoundNoteBundle
import com.thorg.core.data.response.LookupReply
import com.thorg.core.data.response.SearchReply
import kotlinx.serialization.Serializable

@Serializable
data class QueryReply(
  val noteBundle: FoundNoteBundle,
) {
  constructor(searchReply: SearchReply) : this(searchReply.noteBundle)
  constructor(lookupReply: LookupReply) : this(lookupReply.noteBundle)
}

package com.thorg.core.data.response

import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.index.data.QueryReply
import com.thorg.core.kernel.logic.noteCreation.NoteCreationEligibilityApiReply
import kotlinx.serialization.Serializable

@Serializable
data class SearchReply(
  val noteBundle: FoundNoteBundle,
  /**
   * The initial prompting use case for this is to make it easier for assertions
   * to add the originating search request into the failure messaging to make it
   * easy to reproduce.
   *
   * However, beyond the assertion messaging this could be useful if our
   * users serialize the results of their queries to be able to see not
   * only the results but what was used to query for these results.
   * (also note I am presuming here that SimpleSearchRequestUI will
   * soon be renamed to SearchRequestUI) */
  val originatingSearchRequest: SimpleSearchRequestUI,
  val noteCreationEligibility: NoteCreationEligibilityApiReply,
) {
  /** Convenience property for backward compatibility and simpler boolean checks. */
  val isEligibleForNewNote: Boolean
    get() = noteCreationEligibility.isEligibleForNewNote
}

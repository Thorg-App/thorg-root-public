package com.thorg.core.index.linkIndex.unresolved

import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId
import com.thorg.core.data.core.OriginNoteId
import com.thorg.core.index.linkIndex.unresolved.impl.UnresolvedLinksIndexImpl
import com.thorg.core.markdown.parse.data.PointsToAnchorlessLowercase
import com.thorg.core.markdown.resolve.data.EvaluatedNoteLink
import com.thorg.core.markdown.resolve.data.UnresolvedNoteLink

/** [UnresolvedLinksIndex](thorg://notes/ccgx0mj40q2wbytenkiqad1) */
interface UnresolvedLinksIndex {
  suspend fun clearUnresolvedTargetsFrom(
    previouslyUnresolvedPointsToAnchorless: List<PointsToAnchorlessLowercase>,
    originNoteId: NoteId,
  )

  suspend fun removeUnresolvedLink(unresolvedLinkToClear: EvaluatedNoteLink)

  suspend fun getUnresolvedThatTarget(targetNote: Note): Collection<NoteId>

  suspend fun addUnresolved(unresolvedNoteLink: UnresolvedNoteLink)

  /**
   * For testing purposes. Creates a copy of the internal map. */
  suspend fun toMap(): Map<PointsToAnchorlessLowercase, MutableSet<OriginNoteId>>

  companion object {
    fun standard(): UnresolvedLinksIndex = UnresolvedLinksIndexImpl()
  }
}

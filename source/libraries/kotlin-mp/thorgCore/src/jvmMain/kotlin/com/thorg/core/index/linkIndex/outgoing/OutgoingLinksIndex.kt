package com.thorg.core.index.linkIndex.outgoing

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.out.OutFactory
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId
import com.thorg.core.data.core.OriginNoteId
import com.thorg.core.index.NoteIdIndex
import com.thorg.core.index.linkIndex.outgoing.impl.OutgoingLinksIndexImpl
import com.thorg.core.markdown.resolve.data.EvaluatedNoteLink
import com.thorg.core.markdown.resolve.data.ResolvedNoteLink
import com.thorg.core.markdown.resolve.data.UnresolvedNoteLink

/** [OutgoingLinksIndex](thorg://notes/82hx47xyvit5syh3p09dpca)
 *
 *  Indexed by ORIGIN NOTE ID.
 *  */
@AnchorPoint("anchor_point.kLf7hYfvAJt0euHndT4dd9Q4")
interface OutgoingLinksIndex {
  /**
   * Returns previous set of links associated with origin note id or
   * null if there were none. */
  suspend fun removeOutgoingFrom(originNote: Note) = removeOutgoingFrom(originNote.id)

  /**
   * Returns previous set of links associated with origin note id or
   * null if there were none. */
  suspend fun removeOutgoingFrom(originNoteId: OriginNoteId): OutgoingLinks?

  suspend fun getOutgoingLinks(originNote: Note): OutgoingLinks = getOutgoingLinks(originNote.id)

  suspend fun getOutgoingLinks(originNoteId: OriginNoteId): OutgoingLinks

  suspend fun addOutgoingLink(evaluatedLink: EvaluatedNoteLink)

  suspend fun addOutgoingLinks(evaluatedLink: List<EvaluatedNoteLink>)

  suspend fun removeOutgoingUnresolved(
    originNoteId: NoteId,
    previouslyUnresolvedNote: Note,
  ): List<UnresolvedNoteLink>

  suspend fun replaceLink(
    oldLink: ResolvedNoteLink,
    newLink: EvaluatedNoteLink,
  )

  /** For testing purposes. Makes a copy of internal map. */
  suspend fun toMap(): Map<OriginNoteId, MutableSet<EvaluatedNoteLink>>

  companion object {
    fun standard(
      noteIdIndex: NoteIdIndex,
      outFactory: OutFactory,
    ): OutgoingLinksIndex =
      OutgoingLinksIndexImpl(
        noteIdIndex,
        outFactory,
      )
  }
}

data class OutgoingLinks(
  val unsortedLinks: Set<EvaluatedNoteLink>,
) {
  val size: Int = unsortedLinks.size

  val sortedLinks by lazy {
    unsortedLinks.sortedBy { it.location.startOffsetZeroBasedInclusive }
  }

  inline fun forEach(action: (EvaluatedNoteLink) -> Unit) {
    sortedLinks.forEach(action)
  }

  fun filter(predicate: (EvaluatedNoteLink) -> Boolean): List<EvaluatedNoteLink> = sortedLinks.filter(predicate)

  fun first(): EvaluatedNoteLink = sortedLinks.first()

  fun single(): EvaluatedNoteLink = unsortedLinks.single()

  val resolved: List<ResolvedNoteLink> by lazy {
    sortedLinks.filter { it.isResolved }.map { it as ResolvedNoteLink }
  }

  val unresolved: List<EvaluatedNoteLink> by lazy {
    sortedLinks.filter { !it.isResolved }
  }
}

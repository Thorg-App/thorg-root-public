package com.thorg.core.index.linkIndex.backlink

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.out.OutFactory
import com.asgard.core.testTools.out.CommonTestFactory.Companion.outFactory
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.OriginNoteId
import com.thorg.core.data.core.TargetNoteId
import com.thorg.core.index.NoteIdIndex
import com.thorg.core.index.linkIndex.backlink.impl.IncomingBacklinksIndexImpl
import com.thorg.core.markdown.resolve.data.ResolvedNoteLink

/** [IncomingLinksIndex](thorg://notes/26476mdzmxbquwa5iazdxkm) */
@AnchorPoint("anchor_point.752Dwu3rdJcNb4XvC7WV3NeX")
interface IncomingBacklinksIndex {
  /**
   * Clear the connections that are coming from the origin note
   * on the requested targets. */
  suspend fun removeComingFromOnTargets(
    originNoteId: OriginNoteId,
    targetIds: Collection<TargetNoteId>,
  )

  suspend fun addBacklinkToSingleTargetNote(
    targetNoteId: TargetNoteId,
    resolvedNoteLink: ResolvedNoteLink,
  )

  /** Clears the set of backlinks that are pointing to the target note id. */
  suspend fun removeComingTo(targetNoteId: TargetNoteId): Set<ResolvedNoteLink>?

  suspend fun removeComingTo(targetNote: Note): Set<ResolvedNoteLink>? = removeComingTo(targetNote.id)

  suspend fun addBacklinkToAllTargetNotes(resolvedNoteLink: ResolvedNoteLink)

  suspend fun addBacklinkToAllTargetNotes(resolvedNoteLinks: List<ResolvedNoteLink>)

  suspend fun getBacklinksTargeting(targetNoteId: TargetNoteId): Set<ResolvedNoteLink>

  suspend fun getBacklinksTargeting(targetNote: Note): Set<ResolvedNoteLink> = getBacklinksTargeting(targetNote.id)

  suspend fun replaceLinkOnAllTargets(
    oldLink: ResolvedNoteLink,
    newLink: ResolvedNoteLink,
  )

  suspend fun replaceLinkOnTargets(
    oldLink: ResolvedNoteLink,
    newLink: ResolvedNoteLink,
    targets: Set<TargetNoteId>,
  )

  /**
   * Here for testing purposes should not be used in production code.
   *
   * Makes a COPY of the internal map.*/
  suspend fun toMap(): Map<TargetNoteId, MutableSet<ResolvedNoteLink>>

  /** Completely dev only function.
   *
   *  TODO: Remove, as it gets the map without synchronization. */
  suspend fun toMapUnsynced(): Map<TargetNoteId, MutableSet<ResolvedNoteLink>>

  /** Remove this backlink from all the target notes that it points to,
   *
   *  Use case: when the origin note got removed. */
  suspend fun removeBacklink(removedLink: ResolvedNoteLink)

  companion object {
    fun standard(
      noteIdIndex: NoteIdIndex,
      outFactory: OutFactory,
    ): IncomingBacklinksIndex = IncomingBacklinksIndexImpl(noteIdIndex, outFactory)
  }
}

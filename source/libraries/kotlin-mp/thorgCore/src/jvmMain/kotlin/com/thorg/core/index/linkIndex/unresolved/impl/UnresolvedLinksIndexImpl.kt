package com.thorg.core.index.linkIndex.unresolved.impl

import com.asgard.core.annotation.KnownThreadSafePattern
import com.asgard.core.annotation.ThreadSafe
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId
import com.thorg.core.data.core.OriginNoteId
import com.thorg.core.index.linkIndex.unresolved.UnresolvedLinksIndex
import com.thorg.core.markdown.parse.data.PointsToAnchorlessLowercase
import com.thorg.core.markdown.resolve.data.EvaluatedNoteLink
import com.thorg.core.markdown.resolve.data.UnresolvedNoteLink
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class UnresolvedLinksIndexImpl : UnresolvedLinksIndex {
  private val unsynced = UnresolvedLinksIndexUnsyncedImpl()
  private val mutex = Mutex()

  override suspend fun clearUnresolvedTargetsFrom(
    previouslyUnresolvedPointsToAnchorless: List<PointsToAnchorlessLowercase>,
    originNoteId: NoteId,
  ) {
    mutex.withLock {
      unsynced.clearUnresolvedTargetsFrom(previouslyUnresolvedPointsToAnchorless, originNoteId)
    }
  }

  override suspend fun removeUnresolvedLink(unresolvedLinkToClear: EvaluatedNoteLink) {
    mutex.withLock {
      unsynced.removeUnresolvedLink(
        unresolvedLinkToClear,
      )
    }
  }

  override suspend fun getUnresolvedThatTarget(targetNote: Note): Collection<NoteId> =
    mutex.withLock {
      unsynced.getUnresolvedThatTarget(targetNote)
    }

  override suspend fun addUnresolved(unresolvedNoteLink: UnresolvedNoteLink) {
    mutex.withLock {
      unsynced.addUnresolved(unresolvedNoteLink)
    }
  }

  override suspend fun toMap(): Map<PointsToAnchorlessLowercase, MutableSet<OriginNoteId>> =
    mutex.withLock {
      unsynced.toMap()
    }
}

private fun PointsToAnchorlessLowercase.Companion.possiblePointersFor(targetNote: Note): List<PointsToAnchorlessLowercase> =
  listOf(
    PointsToAnchorlessLowercase(targetNote.noteNameLowercase),
    PointsToAnchorlessLowercase(targetNote.fullyQualifiedNameLowercase),
  )

@ThreadSafe(whyThreadSafeByPattern = KnownThreadSafePattern.PRIVATE_CLASS_HAS_LOCKING_DECORATOR)
private class UnresolvedLinksIndexUnsyncedImpl : UnresolvedLinksIndex {
  private val index =
    mutableMapOf<PointsToAnchorlessLowercase, MutableSet<OriginNoteId>>()

  override suspend fun clearUnresolvedTargetsFrom(
    previouslyUnresolvedPointsToAnchorless: List<PointsToAnchorlessLowercase>,
    originNoteId: NoteId,
  ) {
    previouslyUnresolvedPointsToAnchorless.forEach { clearUnresolvedTargetFrom(it, originNoteId) }
  }

  override suspend fun removeUnresolvedLink(unresolvedLinkToClear: EvaluatedNoteLink) {
    clearUnresolvedTargetFrom(
      unresolvedLinkToClear.pointsToAnchorlessLowercase,
      unresolvedLinkToClear.originId,
    )
  }

  private fun clearUnresolvedTargetFrom(
    pointsToLowercase: PointsToAnchorlessLowercase,
    originNoteId: NoteId,
  ) {
    val set = index[pointsToLowercase]

    if (set != null) {
      set.remove(originNoteId)

      if (set.isEmpty()) {
        index.remove(pointsToLowercase)
      }
    }
  }

  override suspend fun getUnresolvedThatTarget(targetNote: Note): Collection<NoteId> =
    PointsToAnchorlessLowercase
      .possiblePointersFor(targetNote)
      .mapNotNull { index[it] }
      .flatten()

  override suspend fun addUnresolved(unresolvedNoteLink: UnresolvedNoteLink) {
    index
      .getOrPut(unresolvedNoteLink.pointsToAnchorlessLowercase) { mutableSetOf() }
      .apply { add(unresolvedNoteLink.originId) }
  }

  override suspend fun toMap(): Map<PointsToAnchorlessLowercase, MutableSet<OriginNoteId>> = index.toMap()
}

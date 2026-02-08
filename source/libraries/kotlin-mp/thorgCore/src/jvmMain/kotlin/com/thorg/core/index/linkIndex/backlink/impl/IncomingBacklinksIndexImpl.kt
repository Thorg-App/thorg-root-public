package com.thorg.core.index.linkIndex.backlink.impl

import com.asgard.core.annotation.KnownThreadSafePattern
import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.LogLevel
import com.asgard.core.out.OutFactory
import com.thorg.core.data.core.NoteId
import com.thorg.core.data.core.OriginNoteId
import com.thorg.core.data.core.TargetNoteId
import com.thorg.core.index.NoteIdIndex
import com.thorg.core.index.linkIndex.backlink.IncomingBacklinksIndex
import com.thorg.core.markdown.resolve.data.ResolvedNoteLink
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** See [IncomingBacklinksIndex] */
class IncomingBacklinksIndexImpl(
  val noteIdIndex: NoteIdIndex,
  outFactory: OutFactory,
) : IncomingBacklinksIndex {
  /**
   * Non synced implementation of index that does the actual processing, later we can
   * look into whether we can make the locks tighter (less time under lock), for now
   * we will approach it in simpler manner.
   * */
  private val unsynced = IncomingBacklinksIndexUnsyncedImpl(noteIdIndex, outFactory)
  private val mutex = Mutex()

  override suspend fun removeComingFromOnTargets(
    originNoteId: OriginNoteId,
    targetIds: Collection<TargetNoteId>,
  ) {
    mutex.withLock {
      unsynced.removeComingFromOnTargets(originNoteId, targetIds)
    }
  }

  override suspend fun addBacklinkToSingleTargetNote(
    targetNoteId: NoteId,
    resolvedNoteLink: ResolvedNoteLink,
  ) {
    mutex.withLock {
      unsynced.addBacklinkToSingleTargetNote(targetNoteId, resolvedNoteLink)
    }
  }

  override suspend fun removeComingTo(targetNoteId: TargetNoteId): Set<ResolvedNoteLink>? =
    mutex.withLock {
      unsynced.removeComingTo(targetNoteId)
    }

  override suspend fun addBacklinkToAllTargetNotes(resolvedNoteLink: ResolvedNoteLink) {
    mutex.withLock {
      unsynced.addBacklinkToAllTargetNotes(resolvedNoteLink)
    }
  }

  override suspend fun addBacklinkToAllTargetNotes(resolvedNoteLinks: List<ResolvedNoteLink>) {
    if (resolvedNoteLinks.isEmpty()) return

    mutex.withLock {
      unsynced.addBacklinkToAllTargetNotes(resolvedNoteLinks)
    }
  }

  override suspend fun getBacklinksTargeting(targetNoteId: TargetNoteId): Set<ResolvedNoteLink> =
    mutex.withLock {
      unsynced.getBacklinksTargeting(targetNoteId)
    }

  override suspend fun replaceLinkOnAllTargets(
    oldLink: ResolvedNoteLink,
    newLink: ResolvedNoteLink,
  ) {
    mutex.withLock {
      unsynced.replaceLinkOnAllTargets(oldLink, newLink)
    }
  }

  override suspend fun replaceLinkOnTargets(
    oldLink: ResolvedNoteLink,
    newLink: ResolvedNoteLink,
    targets: Set<TargetNoteId>,
  ) {
    mutex.withLock {
      unsynced.replaceLinkOnTargets(oldLink, newLink, targets)
    }
  }

  override suspend fun toMap(): Map<TargetNoteId, MutableSet<ResolvedNoteLink>> =
    mutex.withLock {
      unsynced.toMap()
    }

  override suspend fun toMapUnsynced(): Map<TargetNoteId, MutableSet<ResolvedNoteLink>> = unsynced.toMapUnsynced()

  override suspend fun removeBacklink(removedLink: ResolvedNoteLink) {
    mutex.withLock {
      unsynced.removeBacklink(removedLink)
    }
  }
}

@ThreadSafe(whyThreadSafeByPattern = KnownThreadSafePattern.PRIVATE_CLASS_HAS_LOCKING_DECORATOR)
private class IncomingBacklinksIndexUnsyncedImpl(
  private val noteIdIndex: NoteIdIndex,
  outFactory: OutFactory,
) : IncomingBacklinksIndex {
  private val out = outFactory.getOutForClass(IncomingBacklinksIndexUnsyncedImpl::class)
  private val targetToBacklinks = mutableMapOf<TargetNoteId, MutableSet<ResolvedNoteLink>>()

  override suspend fun removeComingFromOnTargets(
    originNoteId: OriginNoteId,
    targetIds: Collection<TargetNoteId>,
  ) {
    targetIds.forEach { targetId -> clearComingFrom(originNoteId, targetId) }
  }

  private fun clearComingFrom(
    originNoteId: OriginNoteId,
    targetId: TargetNoteId,
  ) {
    val set = targetToBacklinks[targetId]

    if (set != null) {
      set.removeAll { resolvedNoteLink ->
        resolvedNoteLink.originId == originNoteId
      }

      if (set.isEmpty()) {
        targetToBacklinks.remove(targetId)
      }
    }
  }

  override suspend fun addBacklinkToSingleTargetNote(
    targetNoteId: NoteId,
    resolvedNoteLink: ResolvedNoteLink,
  ) {
    targetToBacklinks
      .getOrPut(targetNoteId) { mutableSetOf() }
      .add(resolvedNoteLink)
  }

  override suspend fun removeComingTo(targetNoteId: TargetNoteId): Set<ResolvedNoteLink>? = targetToBacklinks.remove(targetNoteId)

  override suspend fun addBacklinkToAllTargetNotes(resolvedNoteLink: ResolvedNoteLink) {
    addBacklinkToTargetIds(resolvedNoteLink.directTargets.ids(), resolvedNoteLink)
  }

  private suspend fun IncomingBacklinksIndexUnsyncedImpl.addBacklinkToTargetIds(
    ids: Set<NoteId>,
    resolvedNoteLink: ResolvedNoteLink,
  ) {
    ids.forEach { targetNoteId ->
      addBacklinkToSingleTargetNote(targetNoteId, resolvedNoteLink)
    }
  }

  override suspend fun addBacklinkToAllTargetNotes(resolvedNoteLinks: List<ResolvedNoteLink>) {
    resolvedNoteLinks.forEach { resolvedNoteLink ->
      addBacklinkToAllTargetNotes(resolvedNoteLink)
    }
  }

  override suspend fun getBacklinksTargeting(targetNoteId: TargetNoteId): Set<ResolvedNoteLink> =
    targetToBacklinks[targetNoteId]?.toSet() ?: emptySet()

  override suspend fun replaceLinkOnAllTargets(
    oldLink: ResolvedNoteLink,
    newLink: ResolvedNoteLink,
  ) {
    removeLinkFromAllTargetsExpectedToExist(
      oldLink,
      WhyWeExpectLinkToExist.BecauseWeAreReplacingIt,
    )

    addBacklinkToAllTargetNotes(newLink)
  }

  override suspend fun replaceLinkOnTargets(
    oldLink: ResolvedNoteLink,
    newLink: ResolvedNoteLink,
    targets: Set<TargetNoteId>,
  ) {
    removeLinkFromTargetsExpectedToExist(
      targets,
      oldLink,
      WhyWeExpectLinkToExist.BecauseWeAreReplacingIt,
    )

    addBacklinkToTargetIds(
      targets,
      newLink,
    )
  }

  override suspend fun toMap(): Map<TargetNoteId, MutableSet<ResolvedNoteLink>> = targetToBacklinks.toMap()

  override suspend fun toMapUnsynced(): Map<TargetNoteId, MutableSet<ResolvedNoteLink>> = toMap()

  override suspend fun removeBacklink(removedLink: ResolvedNoteLink) {
    this.removeLinkFromAllTargetsExpectedToExist(
      removedLink,
      WhyWeExpectLinkToExist.BecauseWeAreRemovingLinkThatWeExpectToExist,
    )
  }

  /** Remove link that is expected to exist from all targets. */
  private suspend fun removeLinkFromAllTargetsExpectedToExist(
    oldLink: ResolvedNoteLink,
    whyWeExpectLinkToExist: WhyWeExpectLinkToExist,
  ) {
    removeLinkFromTargetsExpectedToExist(
      oldLink.directTargets.ids(),
      oldLink,
      whyWeExpectLinkToExist,
    )
  }

  private suspend fun IncomingBacklinksIndexUnsyncedImpl.removeLinkFromTargetsExpectedToExist(
    ids: Set<NoteId>,
    oldLink: ResolvedNoteLink,
    whyWeExpectLinkToExist: WhyWeExpectLinkToExist,
  ) {
    ids.forEach { targetId ->
      removeLinkFromTargetExpectedToExist(
        targetId,
        oldLink,
        whyWeExpectLinkToExist,
      )
    }
  }

  /** Remove link from target, the link is expected to exist. */
  private suspend fun removeLinkFromTargetExpectedToExist(
    targetId: NoteId,
    oldLink: ResolvedNoteLink,
    whyWeExpectLinkToExist: WhyWeExpectLinkToExist,
  ) {
    val backlinks = this.targetToBacklinks[targetId]

    if (backlinks == null) {
      out.warn(
        "We did not find a backlink set that was expected to exist. Why did we expect to exist=[$whyWeExpectLinkToExist]",
        Val(targetId, ValType.NOTE_ID, "target-note-id-which-didnt-have-expected-link"),
        oldLink.toVal(),
      )
    } else {
      val wasRemoved = backlinks.remove(oldLink)

      if (!wasRemoved) {
        val values = mutableListOf<Val>()
        values.add(oldLink.toVal())

        val originNote = this.noteIdIndex.getById(oldLink.originId)
        if (originNote != null) {
          values.add(oldLink.toVal())
        }

        out.log(
          LogLevel.WARN,
          "We did not find backlink within the backlink set that was expected to exist. Why did we expect to exist=[$whyWeExpectLinkToExist].",
        ) {
          values
        }
      }

      if (backlinks.isEmpty()) {
        targetToBacklinks.remove(targetId)
      }
    }
  }
}

private enum class WhyWeExpectLinkToExist {
  BecauseWeAreReplacingIt,
  BecauseWeAreRemovingLinkThatWeExpectToExist,
}

package com.thorg.core.index.linkIndex.outgoing.impl

import com.asgard.core.annotation.KnownThreadSafePattern
import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.data.value.Val
import com.asgard.core.out.LogLevel
import com.asgard.core.out.OutFactory
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId
import com.thorg.core.data.core.OriginNoteId
import com.thorg.core.index.NoteIdIndex
import com.thorg.core.index.linkIndex.outgoing.OutgoingLinks
import com.thorg.core.index.linkIndex.outgoing.OutgoingLinksIndex
import com.thorg.core.markdown.resolve.data.EvaluatedNoteLink
import com.thorg.core.markdown.resolve.data.ResolvedNoteLink
import com.thorg.core.markdown.resolve.data.UnresolvedNoteLink
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class OutgoingLinksIndexImpl(
  noteIdIndex: NoteIdIndex,
  outFactory: OutFactory,
) : OutgoingLinksIndex {
  private val unsynced = OutgoingLinksIndexUnsyncedImpl(noteIdIndex, outFactory)
  private val mutex = Mutex()

  override suspend fun removeOutgoingFrom(originNoteId: OriginNoteId): OutgoingLinks? =
    mutex.withLock {
      unsynced.removeOutgoingFrom(originNoteId)
    }

  override suspend fun getOutgoingLinks(originNoteId: NoteId): OutgoingLinks =
    mutex.withLock {
      unsynced.getOutgoingLinks(originNoteId)
    }

  override suspend fun addOutgoingLink(evaluatedLink: EvaluatedNoteLink) {
    mutex.withLock {
      unsynced.addOutgoingLink(evaluatedLink)
    }
  }

  override suspend fun addOutgoingLinks(evaluatedLink: List<EvaluatedNoteLink>) {
    if (evaluatedLink.isEmpty()) return

    mutex.withLock {
      unsynced.addOutgoingLinks(evaluatedLink)
    }
  }

  override suspend fun removeOutgoingUnresolved(
    originNoteId: NoteId,
    previouslyUnresolvedNote: Note,
  ): List<UnresolvedNoteLink> =
    mutex.withLock {
      unsynced.removeOutgoingUnresolved(originNoteId, previouslyUnresolvedNote)
    }

  override suspend fun replaceLink(
    oldLink: ResolvedNoteLink,
    newLink: EvaluatedNoteLink,
  ) {
    mutex.withLock {
      unsynced.replaceLink(oldLink, newLink)
    }
  }

  override suspend fun toMap(): Map<OriginNoteId, MutableSet<EvaluatedNoteLink>> =
    mutex.withLock {
      unsynced.toMap()
    }
}

@ThreadSafe(whyThreadSafeByPattern = KnownThreadSafePattern.PRIVATE_CLASS_HAS_LOCKING_DECORATOR)
private class OutgoingLinksIndexUnsyncedImpl(
  val noteIdIndex: NoteIdIndex,
  outFactory: OutFactory,
) : OutgoingLinksIndex {
  val out = outFactory.getOutForClass(OutgoingLinksIndexImpl::class)

  /** Will hold both resolved and unresolved evaluated links. */
  private val originToOutgoing = mutableMapOf<OriginNoteId, MutableSet<EvaluatedNoteLink>>()

  override suspend fun removeOutgoingFrom(originNoteId: OriginNoteId): OutgoingLinks? {
    val removed = originToOutgoing.remove(originNoteId)
    return if (removed == null) {
      null
    } else {
      OutgoingLinks(
        unsortedLinks = removed,
      )
    }
  }

  override suspend fun getOutgoingLinks(originNoteId: NoteId): OutgoingLinks =
    OutgoingLinks(
      unsortedLinks = originToOutgoing[originNoteId] ?: emptySet(),
    )

  override suspend fun addOutgoingLink(evaluatedLink: EvaluatedNoteLink) {
    originToOutgoing
      .getOrPut(evaluatedLink.originId) { mutableSetOf() }
      .add(evaluatedLink)
  }

  override suspend fun addOutgoingLinks(evaluatedLink: List<EvaluatedNoteLink>) {
    evaluatedLink.forEach { addOutgoingLink(it) }
  }

  override suspend fun removeOutgoingUnresolved(
    originNoteId: NoteId,
    previouslyUnresolvedNote: Note,
  ): List<UnresolvedNoteLink> {
    val set = originToOutgoing[originNoteId]

    if (set != null) {
      val whatWeNeedToRemove =
        set.filter {
          it.isUnresolved &&
            it.pointsToAnchorlessLowercase.doesPointToNote(previouslyUnresolvedNote)
        }

      set.removeAll(whatWeNeedToRemove.toSet())

      if (set.isEmpty()) {
        originToOutgoing.remove(originNoteId)
      }

      return whatWeNeedToRemove.map { it as UnresolvedNoteLink }
    }

    return emptyList()
  }

  override suspend fun replaceLink(
    oldLink: ResolvedNoteLink,
    newLink: EvaluatedNoteLink,
  ) {
    removeOldLinkThatExpectedToExist(oldLink, WhyExpectLinkToExist.BecauseWeAreReplacingTheLink)

    addOutgoingLink(newLink)
  }

  override suspend fun toMap(): Map<OriginNoteId, MutableSet<EvaluatedNoteLink>> = originToOutgoing.toMap()

  private suspend fun removeOldLinkThatExpectedToExist(
    oldLink: ResolvedNoteLink,
    whyExpectLinkToExist: WhyExpectLinkToExist,
  ) {
    val originId = oldLink.originId
    val set = originToOutgoing[originId]

    if (set == null) {
      logWarn(
        "We did not find an outgoing link set that was expected to exist. Why did we expect to exist=[$whyExpectLinkToExist]",
        oldLink,
      )
    } else {
      val wasRemoved = set.remove(oldLink)

      if (!wasRemoved) {
        logWarn(
          "We did not find outgoing link within the outgoing set that was expected to exist. Why did we expect to exist=[$whyExpectLinkToExist].",
          oldLink,
        )
      }

      if (set.isEmpty()) {
        originToOutgoing.remove(originId)
      }
    }
  }

  private suspend fun logWarn(
    message: String,
    oldLink: ResolvedNoteLink,
  ) {
    val values = mutableListOf<Val>()

    values.add(oldLink.toVal())

    val origin = this.noteIdIndex.getById(oldLink.originId)
    if (origin != null) {
      values.add(origin.toVal("link-origin-note"))
    }

    out.log(LogLevel.WARN, message) {
      values
    }
  }
}

private enum class WhyExpectLinkToExist {
  BecauseWeAreReplacingTheLink,
}

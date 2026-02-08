package com.thorg.core.markdown.resolve.impl.addedModified.impl

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId
import com.thorg.core.index.linkIndex.backlink.IncomingBacklinksIndex
import com.thorg.core.index.linkIndex.outgoing.OutgoingLinksIndex
import com.thorg.core.index.linkIndex.unresolved.UnresolvedLinksIndex
import com.thorg.core.index.nameIndex.VaultAwareNoteNameIndex
import com.thorg.core.markdown.resolve.data.UnresolvedNoteLink
import com.thorg.core.testing.chaos.ChaosSnail
import com.thorg.core.testing.chaos.ChaosSnail.InteractionPointWithNoteId.*

/** [Resolve Links Previously Unresolved](thorg://notes/lcdg8fztd68xmm9bddo5728) */
@AnchorPoint("anchor_point.Iabg9IYlrvPsd9J2USjNKXpt")
class ResolvePreviouslyUnresolvedLinks(
  private val unresolvedLinksIndex: UnresolvedLinksIndex,
  private val outgoingLinksIndex: OutgoingLinksIndex,
  private val incomingBacklinksIndex: IncomingBacklinksIndex,
  private val vaultAwareNoteNameIndex: VaultAwareNoteNameIndex,
  private val chaosSnail: ChaosSnail,
) {
  suspend fun process(targetNote: Note) {
    val unresolvedThatTarget = unresolvedLinksIndex.getUnresolvedThatTarget(targetNote)

    unresolvedThatTarget.forEach {
      processUnresolvedOriginId(it, targetNote)
    }
  }

  private suspend fun processUnresolvedOriginId(
    originNoteId: NoteId,
    targetNoteThatWasUnresolved: Note,
  ) {
    // ## Race Condition: two same named target notes (Deemed safe)
    // 1. We can have 2 target notes happening at the same time that are resolving previously
    //    unresolved link.
    //    1a. Let's say we started with A.md having [[B]] unresolved link in it.
    //    1b. Then we get vault-1/B.md and vault-2/B.md, both in parallel come into this method,
    //        as targetNoteThatWasUnresolved.
    //    1c. Both vault-1/B and vault-2/B will end up calling removeOutgoingUnresolved,
    //        the first one will get previouslyUnresolvedList the 2nd one will get empty list.
    //
    //  There is a race, described above. However, the 1st one that wins the race will end up
    //  calling vaultAwareNoteNameIndex which will already have [vault-1/B] and [vault-2/B].
    //  Hence, even though the 2nd one lost the race it will still be picked up at the next step.
    //  Therefore, deeming this particular race condition safe.
    //  --------------------------------------------------------------------------------
    //
    // ## Race Condition: unresolved target note is modified while origin note is modified:
    // [Race Prev Unresolved Target Is Added While Origin Is Modified](thorg://notes/m766q64bvw6vcy3f20rg1uo)
    //
    // Race accounted for by having a single thread that can modify the indexes.

    chaosSnail.touchSnailWithNoteId(MARKDOWN_UNRESOLVED_PROCESSING_PRE_UNRESOLVED_LINK_GET, originNoteId)

    val previouslyUnresolvedList: List<UnresolvedNoteLink> =
      clearUnresolved(originNoteId, targetNoteThatWasUnresolved)

    chaosSnail.touchSnailWithNoteId(MARKDOWN_UNRESOLVED_PROCESSING_POST_UNRESOLVED_LINK_GET, originNoteId)

    addResolved(previouslyUnresolvedList)
  }

  private suspend fun clearUnresolved(
    originNoteId: NoteId,
    targetNoteThatWasUnresolved: Note,
  ): List<UnresolvedNoteLink> {
    val previouslyUnresolvedList: List<UnresolvedNoteLink> =
      outgoingLinksIndex.removeOutgoingUnresolved(
        originNoteId,
        targetNoteThatWasUnresolved,
      )

    previouslyUnresolvedList.forEach {
      unresolvedLinksIndex.removeUnresolvedLink(it)
    }

    return previouslyUnresolvedList
  }

  private suspend fun addResolved(previouslyUnresolvedList: List<UnresolvedNoteLink>) {
    val resolved =
      previouslyUnresolvedList.map { prevUnresolved ->
        // Vault name is only going to be present if the link is fully qualified.
        // [Fully Qualified Note Name](thorg://notes/bciwunu0tizpfjz7y661o1l)
        // otherwise we will get the notes from all vaults.
        val optionalVaultName: String? = prevUnresolved.parsedLink.vaultNameLowercase

        // [Optimization Candidate](thorg://notes/p9ctz0lssyyt3rlrarzli0v):
        // instead of querying for the notes, if we did end up adding a lock by the
        // file name during link processing, then we should be able to just use the
        // targetNoteThatWasUnresolved note as the target note.
        val targets =
          vaultAwareNoteNameIndex.notesForName(
            prevUnresolved.parsedLink.noteNameLowercase,
            optionalVaultName,
          )

        prevUnresolved.toResolved(targets)
      }

    outgoingLinksIndex.addOutgoingLinks(resolved)
    incomingBacklinksIndex.addBacklinkToAllTargetNotes(resolved)
  }
}

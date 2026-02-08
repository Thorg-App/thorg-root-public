package com.thorg.core.markdown.resolve.impl.deleted.impl

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.data.core.Note
import com.thorg.core.index.linkIndex.LinkIndexBundle
import com.thorg.core.markdown.resolve.data.ResolvedNoteLink
import com.thorg.core.markdown.resolve.data.UnresolvedNoteLink
import com.thorg.core.markdown.resolve.impl.deleted.DeletedResolutionProcessor

/** [Going into Removed Processing](thorg://notes/nke0bpgrvc1xw5bxk6v78cl)
 *
 *  Part of [DeletedResolutionProcessor]*/
@AnchorPoint("anchor_point.8AB7GHo9Qi3V6SUeoz64NqGt")
class GoingIntoRemovedProcessing(
  linkIndexBundle: LinkIndexBundle,
) {
  private val incomingBacklinksIndex = linkIndexBundle.incomingBacklinksIndex
  private val outgoingLinksIndex = linkIndexBundle.outgoingLinksIndex
  private val unresolvedLinksIndex = linkIndexBundle.unresolvedLinksIndex

  suspend fun process(removedTarget: Note) {
    val removed = incomingBacklinksIndex.removeComingTo(removedTarget)

    removed?.let {
      it.forEach { removedLink ->
        processRemovedBacklink(removedLink, removedTarget)
      }
    }
  }

  private suspend fun processRemovedBacklink(
    removedBacklinkLink: ResolvedNoteLink,
    removedTarget: Note,
  ) {
    val copyWithRemovedTarget = removedBacklinkLink.copyWithRemovedTarget(removedTarget)

    // We have one less target in the link, hence all the outgoing links that pointed to
    // this target need to be updated.
    outgoingLinksIndex.replaceLink(removedBacklinkLink, copyWithRemovedTarget)

    when (copyWithRemovedTarget) {
      is ResolvedNoteLink -> {
        // LINK is still RESOLVED (we removed target, link had tyozka target notes):
        // We need to update the link for all tyozka notes in their back link indexes.
        // Link is still resolved so we do NOT need to update unresolved index.
        incomingBacklinksIndex.replaceLinkOnTargets(
          removedBacklinkLink,
          copyWithRemovedTarget,
          // We need to only replace on targets of the new copy link since we already
          // removed the backlinks for the removed target note as the first step in this
          // processing.
          copyWithRemovedTarget.directTargets.ids(),
        )
      }

      is UnresolvedNoteLink -> {
        // LINK is now UNRESOLVED (we removed target, that was the only target): We need to register this
        // link with unresolved index. We do NOT need to update the backlink index on any other targets,
        // as our removed target was the only one, and we removed those as the first step.

        unresolvedLinksIndex.addUnresolved(copyWithRemovedTarget)
      }
    }
  }
}

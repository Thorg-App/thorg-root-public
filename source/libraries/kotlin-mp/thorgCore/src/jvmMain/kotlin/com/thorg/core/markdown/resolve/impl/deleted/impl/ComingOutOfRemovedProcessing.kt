package com.thorg.core.markdown.resolve.impl.deleted.impl

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.data.core.Note
import com.thorg.core.index.linkIndex.LinkIndexBundle
import com.thorg.core.markdown.resolve.data.EvaluatedNoteLink
import com.thorg.core.markdown.resolve.data.ResolvedNoteLink
import com.thorg.core.markdown.resolve.data.UnresolvedNoteLink
import com.thorg.core.markdown.resolve.impl.deleted.DeletedResolutionProcessor

/**
 * [Coming Out from Removed Processing](thorg://notes/29v8x5a8b36c7a1bnpylprz)
 *
 * This processing is responsible for removing references from perspective of
 * removed note being ORIGIN.
 *
 * Part of [DeletedResolutionProcessor]
 *  */
@AnchorPoint("anchor_point.4De5d8CZKnsEQwqPmuBiqROH")
class ComingOutOfRemovedProcessing(
  linkIndexBundle: LinkIndexBundle,
) {
  private val outgoingLinksIndex = linkIndexBundle.outgoingLinksIndex
  private val incomingBacklinksIndex = linkIndexBundle.incomingBacklinksIndex
  private val notesWithUnresolvedLinksIndex = linkIndexBundle.unresolvedLinksIndex

  suspend fun process(removedNote: Note) {
    val removedOutgoingSet = outgoingLinksIndex.removeOutgoingFrom(removedNote)

    removedOutgoingSet?.let {
      it.forEach { removedLink ->
        processRemovedOutgoingLink(removedLink)
      }
    }
  }

  private suspend fun processRemovedOutgoingLink(removedLink: EvaluatedNoteLink) {
    when (removedLink) {
      is ResolvedNoteLink -> {
        incomingBacklinksIndex.removeBacklink(removedLink)
      }

      is UnresolvedNoteLink -> {
        notesWithUnresolvedLinksIndex.removeUnresolvedLink(removedLink)
      }
    }
  }
}

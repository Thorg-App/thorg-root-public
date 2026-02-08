package com.thorg.core.markdown.resolve.impl.addedModified.impl

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId
import com.thorg.core.index.linkIndex.LinkIndexBundle
import com.thorg.core.index.linkIndex.outgoing.OutgoingLinksIndex
import com.thorg.core.index.nameIndex.VaultAwareNoteNameIndex
import com.thorg.core.markdown.parse.data.MarkdownParsedAST
import com.thorg.core.markdown.parse.data.ParsedNoteLink
import com.thorg.core.markdown.resolve.data.EvaluatedNoteLink
import com.thorg.core.markdown.resolve.data.EvaluatedNoteLinkUtil
import com.thorg.core.markdown.resolve.data.ResolvedNoteLink
import com.thorg.core.markdown.resolve.data.UnresolvedNoteLink
import com.thorg.core.markdown.resolve.impl.TargetNoteResolver
import com.thorg.core.testing.chaos.ChaosSnail
import com.thorg.core.testing.chaos.ChaosSnail.InteractionPointWithNoteId.MARKDOWN_RESOLUTION_POST_CLEAR_PREVIOUS_LINKS
import com.thorg.core.testing.chaos.ChaosSnail.InteractionPointWithNoteId.MARKDOWN_RESOLUTION_PRE_CLEAR_PREVIOUS_LINKS

/** [Process Origin Note's Links](thorg://notes/99tj27stxq3nps5d1avs2r1)
 *
 *  Deeming as thread safe this far as we are NOT modifying collections
 *  outside the indexes, we only send updates to the index, and the updates happen
 *  under a lock. */
@AnchorPoint("anchor_point.vTL451npfj3tYCyLbBFu8v8j")
class ProcessOriginNotesLinks(
  private val linkIndexBundle: LinkIndexBundle,
  private val vaultAwareNoteNameIndex: VaultAwareNoteNameIndex,
  private val chaosSnail: ChaosSnail,
) {
  private val outgoingLinksIndex: OutgoingLinksIndex = linkIndexBundle.outgoingLinksIndex
  private val incomingBacklinksIndex = linkIndexBundle.incomingBacklinksIndex
  private val unresolvedLinksIndex = linkIndexBundle.unresolvedLinksIndex
  private val targetNoteResolver = TargetNoteResolver(vaultAwareNoteNameIndex)

  suspend fun process(
    originNote: Note,
    markdownParsedAST: MarkdownParsedAST,
  ) {
    clearPreviousLinks(originNote)

    repopulate(
      originNote,
      markdownParsedAST,
    )
  }

  private suspend fun repopulate(
    originNote: Note,
    markdownParsedAST: MarkdownParsedAST,
  ) {
    val links = markdownParsedAST.getLinks()

    links.forEach {
      evaluateParsedAndStore(originNote, it)
    }
  }

  private suspend fun evaluateParsedAndStore(
    originNote: Note,
    parsedNoteLink: ParsedNoteLink,
  ) {
    val evaluatedLink = evaluatedNoteLink(parsedNoteLink, originNote.id)

    when (evaluatedLink) {
      is ResolvedNoteLink -> {
        incomingBacklinksIndex.addBacklinkToAllTargetNotes(evaluatedLink)
      }

      is UnresolvedNoteLink -> {
        unresolvedLinksIndex.addUnresolved(evaluatedLink)
      }
    }

    outgoingLinksIndex.addOutgoingLink(evaluatedLink)
  }

  private suspend fun evaluatedNoteLink(
    parsedNoteLink: ParsedNoteLink,
    originId: NoteId,
  ): EvaluatedNoteLink {
    val targetNotes =
      targetNoteResolver.getTargetNoteIds(
        originId,
        parsedNoteLink,
      )

    return EvaluatedNoteLinkUtil.createLink(
      parsedNoteLink,
      originId,
      targetNotes,
    )
  }

  private suspend fun clearPreviousLinks(originNote: Note) {
    chaosSnail.touchSnailWithNoteId(MARKDOWN_RESOLUTION_PRE_CLEAR_PREVIOUS_LINKS, originNote.id)

    // Firstly clear the all outgoing links as we are re-processing this origin
    // note and find out the targets of the cleared links.
    val previousOutgoingLinks = outgoingLinksIndex.removeOutgoingFrom(originNote)

    if (previousOutgoingLinks != null) {
      incomingBacklinksIndex.removeComingFromOnTargets(
        originNote.id,
        previousOutgoingLinks.resolved.map { it.directTargets.ids() }.flatten(),
      )

      unresolvedLinksIndex.clearUnresolvedTargetsFrom(
        previousOutgoingLinks.unresolved.map { it.parsedLink.pointsToAnchorlessLowercase },
        originNote.id,
      )
    }

    chaosSnail.touchSnailWithNoteId(MARKDOWN_RESOLUTION_POST_CLEAR_PREVIOUS_LINKS, originNote.id)
  }
}

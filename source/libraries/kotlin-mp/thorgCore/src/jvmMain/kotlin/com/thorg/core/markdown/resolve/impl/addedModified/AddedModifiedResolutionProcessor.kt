package com.thorg.core.markdown.resolve.impl.addedModified

import com.asgard.core.threading.dev_only.BreakpointActivator
import com.thorg.core.data.core.Note
import com.thorg.core.index.linkIndex.LinkIndexBundle
import com.thorg.core.index.nameIndex.NoteNameIndex
import com.thorg.core.index.nameIndex.VaultAwareNoteNameIndex
import com.thorg.core.markdown.parse.data.MarkdownParsedAST
import com.thorg.core.markdown.resolve.impl.addedModified.impl.ProcessOriginNotesLinks
import com.thorg.core.markdown.resolve.impl.addedModified.impl.ReEvaluateResolvedLinks
import com.thorg.core.markdown.resolve.impl.addedModified.impl.ResolvePreviouslyUnresolvedLinks
import com.thorg.core.testing.chaos.ChaosSnail

/** [Added Modified Flowchart (Multi Part)](thorg://notes/gt4zjtnrslwqs1ld77jht1y) */
class AddedModifiedResolutionProcessor(
  linkIndexBundle: LinkIndexBundle,
  vaultAwareNoteNameIndex: VaultAwareNoteNameIndex,
  noteNameIndex: NoteNameIndex,
  chaosSnail: ChaosSnail,
) {
  private val processOriginNoteLinks =
    ProcessOriginNotesLinks(
      linkIndexBundle,
      vaultAwareNoteNameIndex,
      chaosSnail,
    )

  private val resolvePreviouslyUnresolvedLinks =
    ResolvePreviouslyUnresolvedLinks(
      linkIndexBundle.unresolvedLinksIndex,
      linkIndexBundle.outgoingLinksIndex,
      linkIndexBundle.incomingBacklinksIndex,
      vaultAwareNoteNameIndex,
      chaosSnail,
    )

  private val reEvaluateResolvedLinksForMultiVaultTargets =
    ReEvaluateResolvedLinks(
      noteNameIndex,
      linkIndexBundle.incomingBacklinksIndex,
      linkIndexBundle.outgoingLinksIndex,
    )

  suspend fun process(
    note: Note,
    markdownParsedAST: MarkdownParsedAST,
  ) {
    processOriginNoteLinks.process(note, markdownParsedAST)
    resolvePreviouslyUnresolvedLinks.process(note)
    reEvaluateResolvedLinksForMultiVaultTargets.process(note)
  }
}

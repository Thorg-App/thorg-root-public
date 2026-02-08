package com.thorg.core.markdown.resolve

import com.asgard.core.out.OutFactory
import com.thorg.core.index.fileChangeProcessor.data.RemovedNotes
import com.thorg.core.index.fileChangeProcessor.data.UpsertedNotes
import com.thorg.core.index.linkIndex.LinkIndexBundle
import com.thorg.core.index.nameIndex.NoteNameIndex
import com.thorg.core.index.nameIndex.VaultAwareNoteNameIndex
import com.thorg.core.markdown.parse.MarkdownASTParser
import com.thorg.core.markdown.parse.data.MarkdownParsedAST
import com.thorg.core.markdown.resolve.impl.MarkdownResolutionProcessorImpl
import com.thorg.core.markdown.resolve.impl.SingleNoteResolutionProcessor
import com.thorg.core.orchestration.config.ThorgConfigManager
import com.thorg.core.testing.chaos.ChaosSnail

/**
 * Responsible for tying to together pieces for required for markdown resolution.
 *
 * Feeding changes through this will result in getting a temporary [MarkdownParsedAST].
 *
 * In initial implementation we will primarily care about using the AST for resolving links.
 *
 * ### Related note
 * - [Markdown Resolution](thorg://notes/8s4tmcaeppin53qk3tlwgm8)
 * */
interface MarkdownResolutionProcessor {
  suspend fun process(
    upsertedNotes: UpsertedNotes,
    removedNotes: RemovedNotes,
  )

  suspend fun processAddedOrModified(upsertedNotes: UpsertedNotes)

  public companion object {
    fun standard(
      markdownASTParser: MarkdownASTParser,
      thorgConfigManager: ThorgConfigManager,
      linkIndexBundle: LinkIndexBundle,
      vaultAwareNoteNameIndex: VaultAwareNoteNameIndex,
      noteNameIndex: NoteNameIndex,
      chaosSnail: ChaosSnail,
      outFactory: OutFactory,
    ): MarkdownResolutionProcessor =
      MarkdownResolutionProcessorImpl(
        singleNoteResolutionProcessor =
          SingleNoteResolutionProcessor(
            markdownASTParser,
            linkIndexBundle,
            vaultAwareNoteNameIndex,
            noteNameIndex,
            chaosSnail,
            outFactory,
          ),
        thorgConfigManager,
        outFactory,
      )
  }
}

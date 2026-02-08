package com.thorg.core.markdown.resolve.impl

import com.asgard.core.out.OutFactory
import com.thorg.core.data.core.Note
import com.thorg.core.index.linkIndex.LinkIndexBundle
import com.thorg.core.index.nameIndex.NoteNameIndex
import com.thorg.core.index.nameIndex.VaultAwareNoteNameIndex
import com.thorg.core.markdown.parse.MarkdownASTParser
import com.thorg.core.markdown.parse.data.MarkdownSource
import com.thorg.core.markdown.resolve.impl.addedModified.AddedModifiedResolutionProcessor
import com.thorg.core.markdown.resolve.impl.deleted.DeletedResolutionProcessor
import com.thorg.core.testing.chaos.ChaosSnail
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SingleNoteResolutionProcessor(
  private val markdownASTParser: MarkdownASTParser,
  linkIndexBundle: LinkIndexBundle,
  vaultAwareNoteNameIndex: VaultAwareNoteNameIndex,
  noteNameIndex: NoteNameIndex,
  chaosSnail: ChaosSnail,
  outFactory: OutFactory,
) {
  /**
   * This lock is to lock up index updates, while allowing the markdown AST to
   * parse in parallel.
   *
   * While the chances of getting race conditions with current setup are small
   * and the individual indexes are thread safe, the updates of indexes by multiple
   * threads could cause race scenarios. An example of race scenario is described
   * in [Race Prev Unresolved Target Is Added While Origin Is Modified](thorg://notes/m766q64bvw6vcy3f20rg1uo)
   * which was reproduced with a test (using [ChaosSnail], look at anchor point for
   * that note to see the test).
   *
   * Using this mutex got rid of the above reproducible scenario.
   * */
  private val indexUpdateLock = Mutex()

  private val addedModifiedResolutionProcessor: AddedModifiedResolutionProcessor =
    AddedModifiedResolutionProcessor(
      linkIndexBundle,
      vaultAwareNoteNameIndex,
      noteNameIndex,
      chaosSnail,
    )

  private val deletionResolutionProcessor: DeletedResolutionProcessor =
    DeletedResolutionProcessor(
      linkIndexBundle,
      outFactory = outFactory,
    )

  /** [Added Modified Flowchart (Multi Part)](thorg://notes/gt4zjtnrslwqs1ld77jht1y) */
  suspend fun processAddedOrModified(note: Note) {
    val markdownParsedAST =
      markdownASTParser.parseMarkdownIntoAST(
        note.markdownContentRaw(),
        MarkdownSource(note.file),
      )

    indexUpdateLock.withLock {
      addedModifiedResolutionProcessor.process(
        note,
        markdownParsedAST,
      )
    }
  }

  suspend fun processRemoved(note: Note) {
    indexUpdateLock.withLock {
      deletionResolutionProcessor.processDeleted(note)
    }
  }
}

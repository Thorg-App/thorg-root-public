package com.thorg.testsetup.kernelForTest.testNote

import com.thorg.core.data.core.Note
import com.thorg.core.data.extensions.toLinkString
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.markdown.format.data.Link
import com.thorg.core.markdown.parse.data.ParsedNoteLink
import com.thorg.testsetup.TestConstants

/** Responsibility: simplify test data creation. */
class TestNote(
  val note: Note,
  private val factory: TestNoteFactory,
  private val kernel: ThorgKernel,
) {
  companion object {
    val DEFAULT_LINK_TYPE = Link.DEFAULT_LINK_TYPE
    val DEFAULT_IS_VAULT_LESS = Link.DEFAULT_IS_VAULT_LESS
  }

  /**
   * @param childSuffixName suffix of the name (not entire name), example if you already
   * have a note 'h1.h2' and want to add a child 'h3', childSuffixName would just be 'h3'
   *
   * @return child test note
   * */
  suspend fun createChildNote(childSuffixName: String): TestNote = factory.createChildNote(this, childSuffixName)

  suspend fun addLinkAsNewLineTo(
    note: TestNote,
    linkType: ParsedNoteLink.Type = DEFAULT_LINK_TYPE,
  ): TestNote =
    addLinkAsNewLineTo(
      note.note,
      linkType,
    )

  suspend fun addLinkAsNewLineTo(
    otherNote: Note,
    linkType: ParsedNoteLink.Type = DEFAULT_LINK_TYPE,
  ): TestNote {
    val builder = StringBuilder()
    builder.append(this.note.markdownContentRaw())
    builder.appendLine()
    builder.append(otherNote.toLinkString(linkType))

    // Note mutator is in charge of signalling file changes.
    kernel.noteMutator.updateNoteContentAndWriteToFile(
      this.note,
      builder.toString(),
    )

    kernel.awaitZeroOutstandingEventsNoMinDelay(
      timeout = TestConstants.Timeout.POST_NOTE_UPDATE_FOR_KERNEL_TO_SETTLE,
    )
    return this
  }

  suspend fun updateContent(newContent: String): TestNote {
    // Note mutator is in charge of signalling file changes.
    kernel.noteMutator.updateNoteContentAndWriteToFile(
      this.note,
      newContent,
    )

    kernel.awaitZeroOutstandingEventsNoMinDelay(
      timeout = TestConstants.Timeout.POST_NOTE_UPDATE_FOR_KERNEL_TO_SETTLE,
    )
    return this
  }
}

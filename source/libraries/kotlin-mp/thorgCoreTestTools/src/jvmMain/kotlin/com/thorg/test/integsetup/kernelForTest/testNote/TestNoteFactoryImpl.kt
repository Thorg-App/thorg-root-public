package com.thorg.test.integsetup.kernelForTest.testNote

import com.thorg.core.data.core.Vault
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.noteName.NoteNameUtil
import com.thorg.testsetup.TestConstants
import com.thorg.testsetup.kernelForTest.testNote.TestNote
import com.thorg.testsetup.kernelForTest.testNote.TestNoteFactory

class TestNoteFactoryImpl(
  val kernel: ThorgKernel,
) : TestNoteFactory {
  override suspend fun createTestNote(
    name: String,
    markdownRawContent: String,
    vault: Vault?,
  ): TestNote {
    resolveVault(vault)

    val newNote =
      kernel.noteMutator.createNewNote(
        noteName = name,
        rawNoteContent = markdownRawContent,
        vault = resolveVault(vault),
      )

    kernel.awaitZeroOutstandingEventsNoMinDelay(timeout = TestConstants.Timeout.POST_NOTE_CREATE_FOR_KERNEL_TO_SETTLE)

    return TestNote(newNote, this, kernel)
  }

  private suspend fun resolveVault(vault: Vault?): Vault {
    if (vault != null) {
      return vault
    }

    return kernel.workspace().getVaults().first()
  }

  override suspend fun createChildNote(
    parent: TestNote,
    childSuffixName: String,
    markdownRawContent: String,
  ): TestNote {
    val newNote =
      kernel.noteMutator.createNewNote(
        noteName =
          NoteNameUtil.Companion.formatChildName(
            parent.note.noteNameOriginalCase,
            childSuffixName,
          ),
        rawNoteContent = markdownRawContent,
        vault = parent.note.vault,
      )

    return TestNote(newNote, this, kernel)
  }
}

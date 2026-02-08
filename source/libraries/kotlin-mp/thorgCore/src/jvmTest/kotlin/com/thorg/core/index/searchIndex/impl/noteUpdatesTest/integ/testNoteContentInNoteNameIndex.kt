package com.thorg.core.index.searchIndex.impl.noteUpdatesTest.integ

import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.testExtensions.getOneAndOnlyByOriginalName
import io.kotest.core.spec.style.scopes.DescribeSpecContainerScope
import io.kotest.matchers.string.shouldContain

suspend fun DescribeSpecContainerScope.testNoteContentInNoteNameIndex(
  request: NoteContentFromIndexAfterUpdate,
  thorgKernel: ThorgKernel,
) {
  val describeMsg = "Checking that NoteNameIndex has note with updated content after Update"
  describe(describeMsg) {
    it("Should have note with updated content. ($describeMsg)") {
      val noteNameIndex = thorgKernel.workspace().noteNameIndex()
      val note =
        noteNameIndex
          .notesForName(request.noteName.lowercase())
          .getOneAndOnlyByOriginalName(request.noteName)

      note.markdownContentRaw() shouldContain request.expectedToContain
    }
  }
}

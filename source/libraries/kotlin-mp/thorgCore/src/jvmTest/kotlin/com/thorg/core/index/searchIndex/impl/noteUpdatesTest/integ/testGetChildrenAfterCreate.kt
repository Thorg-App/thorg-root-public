package com.thorg.core.index.searchIndex.impl.noteUpdatesTest.integ

import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.testExtensions.shouldHaveOnlyTheFollowingNoteNames
import io.kotest.core.spec.style.scopes.DescribeSpecContainerScope

/**
 * Related to where we do update for this test case. However, we care about
 * by the child lookup. Rather than the content search.
 *
 * [[com.thorg.core.testing.TestCase.UPDATE_CONTENT_HOTTENTOT_BUTTONQUAIL]] */
suspend fun DescribeSpecContainerScope.testGetChildrenAfterCreate(
  parentChildTestRequest: ParentChildTestRequest,
  thorgKernel: ThorgKernel,
) {
  val describeMsg = "Getting children after create (Tests NoteNameIndex)"
  describe(describeMsg) {
    val noteNameIndex = thorgKernel.workspace().noteNameIndex()
    val parentName = parentChildTestRequest.parentNoteName

    val children = noteNameIndex.childrenOf(parentName)

    it("Should have children for parent note name=$parentName after create of children. ($describeMsg)") {
      children.shouldHaveOnlyTheFollowingNoteNames(parentChildTestRequest.childNoteNames)
    }
  }
}

package com.thorg.core.index.linkIndex.modification

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.markdown.parse.data.ParsedNoteLink
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.testsetup.extensions.*
import com.thorg.testsetup.linkIndex.LinkTestNoteFactory
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest

private val factory =
  LinkTestNoteFactory.standard(
    vaultNamesToPrecreate = listOf("vault-1", "vault-2"),
  )

@OptIn(ExperimentalKotest::class)
class AddFullyQualifiedLinkToContentIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe(AddFullyQualifiedLinkToContentIntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

        factory.registerEventEmitter(kernel.fileChangesEventEmitter)

        it("test") {

          val noteA = factory.newTestNote("A", "vault-1")
          val noteBV1 = factory.newTestNote("B", "vault-1")
          val noteBV2 = factory.newTestNote("B", "vault-2")

          noteA.addResolvedFullQualifiedLinkTo(noteBV2, ParsedNoteLink.Type.WIKI)

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          val actualNoteA = kernel.getByIdOrThrow(noteA.id)
          val actualNoteBV1 = kernel.getByIdOrThrow(noteBV1.id)
          val actualNoteBV2 = kernel.getByIdOrThrow(noteBV2.id)

          // Assert links are as expected
          noteA.assertLinksMatchWhatWasExpected(actualNoteA)
          noteBV1.assertLinksMatchWhatWasExpected(actualNoteBV1)
          noteBV2.assertLinksMatchWhatWasExpected(actualNoteBV2)

          withClue("We should have link to fully qualified target") {
            actualNoteA.shouldHaveOutgoingLinkTo(actualNoteBV2)

            actualNoteBV2.shouldHaveIncomingLinkFrom(actualNoteA)
          }

          withClue("Note with the same name as target but in different vault should not be linked from fully qualified link") {
            actualNoteA.assertNoOutgoingLinksTo(actualNoteBV1)

            actualNoteBV1.shouldNotHaveIncomingLinks()
          }

          withClue("Origin note should not have any incoming links") {
            actualNoteA.shouldNotHaveIncomingLinks()
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTestForWorkspace(factory.workspaceDir),
  )

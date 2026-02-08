package com.thorg.core.index.linkIndex.modification

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.markdown.parse.data.ParsedNoteLink
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.testsetup.extensions.shouldHaveIncomingLinkFrom
import com.thorg.testsetup.extensions.shouldHaveOutgoingLinkTo
import com.thorg.testsetup.linkIndex.LinkTestNoteFactory
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.maps.shouldHaveSize
import io.kotest.matchers.shouldBe

private val factory =
  LinkTestNoteFactory.standard(
    vaultNamesToPrecreate = listOf("vault-1", "vault-2"),
  )

@OptIn(ExperimentalKotest::class)
class AddVaultLessLinkToContentIntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(AddVaultLessLinkToContentIntegTest::class)

      describe(AddVaultLessLinkToContentIntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

        it("test") {
          factory.registerEventEmitter(kernel.fileChangesEventEmitter)

          val noteA = factory.newTestNote("A")
          val noteNameB = "B"
          val noteBV1 = factory.newTestNote(noteNameB, "vault-1")
          val noteBV2 = factory.newTestNote(noteNameB, "vault-2")

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // Sanity check that there are no links
          noteA.expectedResolvedOutgoing shouldHaveSize 0
          val actualNoteA = kernel.getByIdOrThrow(noteA.id)
          noteA.assertLinksMatchWhatWasExpected(actualNoteA)

          // Add link A->B
          noteA.addLinkWithoutModifyingExpectedData(noteNameB, ParsedNoteLink.Type.WIKI)

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          withClue("should be one link from A note") {
            actualNoteA.outgoingLinks().resolved shouldHaveSize 1
            actualNoteA.outgoingLinks().sortedLinks shouldHaveSize 1
          }

          withClue("The link should have both targets as it was a vault less link") {
            actualNoteA
              .outgoingLinks()
              .resolved
              .single()
              .directTargets
              .size() shouldBe 2
          }

          val actualNoteBV1 = kernel.getByIdOrThrow(noteBV1.id)
          val actualNoteBV2 = kernel.getByIdOrThrow(noteBV2.id)

          actualNoteA.shouldHaveOutgoingLinkTo(actualNoteBV1)
          actualNoteA.shouldHaveOutgoingLinkTo(actualNoteBV2)

          actualNoteBV1.shouldHaveIncomingLinkFrom(actualNoteA)
          actualNoteBV1.incomingBacklinks().links shouldHaveSize 1

          actualNoteBV2.shouldHaveIncomingLinkFrom(actualNoteA)
          actualNoteBV2.incomingBacklinks().links shouldHaveSize 1
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTestForWorkspace(factory.workspaceDir),
  )

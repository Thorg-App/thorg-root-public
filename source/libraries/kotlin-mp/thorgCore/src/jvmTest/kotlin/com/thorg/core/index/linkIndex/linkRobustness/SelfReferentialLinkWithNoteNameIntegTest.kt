package com.thorg.core.index.linkIndex.linkRobustness

import com.asgard.core.annotation.LLMAssisted
import com.asgard.core.data.LLMModel
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.index.linkIndex.shouldBeEmpty // For UnresolvedLinksIndex.shouldBeEmpty()
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.testsetup.linkIndex.LinkTestNoteFactory
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldBeEmpty // For List/Set.shouldBeEmpty()
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe

// Factory setup outside the class for the config lambda
private val factory = LinkTestNoteFactory.standard(vaultNamesToPrecreate = listOf("vault1"))

@LLMAssisted([LLMModel.Gemini_2_5])
@OptIn(ExperimentalKotest::class)
class SelfReferentialLinkWithNoteNameIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("Self-Referential Links: A.md contains [[A]]")
        .config(enabledIf = { isIntegTestEnabled() }) {
          factory.registerEventEmitter(kernel.fileChangesEventEmitter)

          // GIVEN: A.md exists and will contain [[A]]
          val noteNameA = "A"
          val vaultName = "vault1"

          // 1. Create the note A.md
          val testNoteA_setup = factory.newTestNote(noteNameA, vaultName)
          // Ensure note is created and indexed before adding the self-referential link
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // 2. Modify A.md to include the link [[A]]
          val selfLinkText = "[[${testNoteA_setup.noteName}]]"
          testNoteA_setup.file.appendText("\n$selfLinkText")

          // 3. Emit modification event for A.md
          kernel.fileChangesEventEmitter.emitFilesModified(listOf(testNoteA_setup.file.path))

          // 4. Wait for link resolution
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // THEN: Retrieve the actual Note object for A from the kernel
          val actualNoteA = kernel.getByIdOrThrow(testNoteA_setup.id)

          it("Link should resolve to A.md (itself)") {
            withClue("Note A outgoing links: resolved count should be 1") {
              actualNoteA.outgoingLinks().resolved shouldHaveSize 1
            }
            withClue("Note A outgoing links: unresolved count should be 0") {
              actualNoteA.outgoingLinks().unresolved.shouldBeEmpty()
            }
          }

          it("A.md should have an outgoing link to itself") {
            val outgoingLinkFromA = actualNoteA.outgoingLinks().resolved.single()
            withClue("Note A outgoing link should target Note A itself") {
              outgoingLinkFromA.directTargets.ids() shouldContainExactly setOf(actualNoteA.id)
            }
            withClue("Note A outgoing link's parsed text should point to A's name (lowercase)") {
              outgoingLinkFromA.parsedLink.pointsToAnchorlessLowercase.noteName() shouldBe noteNameA.lowercase()
            }
          }

          it("A.md should have an incoming backlink from itself") {
            withClue("Note A incoming backlinks: count should be 1") {
              actualNoteA.incomingBacklinks().links shouldHaveSize 1
            }

            val incomingBacklinkToA = actualNoteA.incomingBacklinks().links.single()
            withClue("Note A incoming backlink should originate from Note A itself") {
              incomingBacklinkToA.originId shouldBe actualNoteA.id
            }
            withClue("Note A incoming backlink's own targets (the link A->A) should be Note A itself") {
              // The backlink object represents the link A->A, so its direct target is A.
              incomingBacklinkToA.directTargets.ids() shouldContainExactly setOf(actualNoteA.id)
            }
          }

          it("UnresolvedLinksIndex should be empty after successful resolution") {
            // Uses the extension function from com.thorg.core.index.linkIndex.Extensions.kt
            kernel.internalObjects().unresolvedLinksIndex.shouldBeEmpty()
          }
        }
    },
    // Configure the ThorgKernelDescribeSpec for integration testing
    config = ThorgKernelDescribeSpecConfig.forIntegTestForWorkspace(factory.workspaceDir),
  )

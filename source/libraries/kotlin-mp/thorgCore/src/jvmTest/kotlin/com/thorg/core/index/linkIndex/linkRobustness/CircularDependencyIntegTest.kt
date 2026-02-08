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
class CircularDependencyIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("Circular Dependencies: A.md contains [[B]], B.md contains [[A]]")
        .config(enabledIf = { isIntegTestEnabled() }) {
          factory.registerEventEmitter(kernel.fileChangesEventEmitter)

          // GIVEN
          val noteAName = "A"
          val noteBName = "B"
          val vaultName = "vault1"

          // Create notes first.
          // LinkTestNoteFactory.newTestNote emits creation events if an emitter is registered.
          val testNoteA_setup = factory.newTestNote(noteAName, vaultName)
          val testNoteB_setup = factory.newTestNote(noteBName, vaultName)

          // Ensure notes are created and indexed before adding links
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // Modify notes to create circular links
          // Using LinkedTestNote.file.appendText to directly modify content
          testNoteA_setup.file.appendText("\n[[${testNoteB_setup.noteName}]]")
          testNoteB_setup.file.appendText("\n[[${testNoteA_setup.noteName}]]")

          // Emit modification events
          kernel.fileChangesEventEmitter.emitFilesModified(
            listOf(testNoteA_setup.file.path, testNoteB_setup.file.path),
          )
          // Wait for link resolution. This also implicitly tests for infinite loops.
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // THEN: Retrieve actual Note objects from the kernel
          val actualNoteA = kernel.getByIdOrThrow(testNoteA_setup.id)
          val actualNoteB = kernel.getByIdOrThrow(testNoteB_setup.id)

          it("Note A should correctly resolve its link to Note B and have correct backlinks") {
            // --- Assertions for Note A ---

            // Outgoing link from A to B
            withClue("Note A outgoing links: resolved count should be 1") {
              actualNoteA.outgoingLinks().resolved shouldHaveSize 1
            }
            withClue("Note A outgoing links: unresolved count should be 0") {
              actualNoteA.outgoingLinks().unresolved.shouldBeEmpty()
            }

            val outgoingLinkFromA = actualNoteA.outgoingLinks().resolved.single()
            withClue("Note A outgoing link should target Note B") {
              outgoingLinkFromA.directTargets.ids() shouldContainExactly setOf(actualNoteB.id)
            }
            withClue("Note A outgoing link's parsed text should point to B's name (lowercase)") {
              outgoingLinkFromA.parsedLink.pointsToAnchorlessLowercase.noteName() shouldBe noteBName.lowercase()
            }

            // Incoming backlink to A from B
            withClue("Note A incoming backlinks: count should be 1") {
              actualNoteA.incomingBacklinks().links shouldHaveSize 1
            }

            val incomingBacklinkToA = actualNoteA.incomingBacklinks().links.single()
            withClue("Note A incoming backlink should originate from Note B") {
              incomingBacklinkToA.originId shouldBe actualNoteB.id
            }
            withClue("Note A incoming backlink's own targets (the link B->A) should be Note A") {
              // The backlink object represents the link B->A, so its direct target is A.
              incomingBacklinkToA.directTargets.ids() shouldContainExactly setOf(actualNoteA.id)
            }
          }

          it("Note B should correctly resolve its link to Note A and have correct backlinks") {
            // --- Assertions for Note B ---

            // Outgoing link from B to A
            withClue("Note B outgoing links: resolved count should be 1") {
              actualNoteB.outgoingLinks().resolved shouldHaveSize 1
            }
            withClue("Note B outgoing links: unresolved count should be 0") {
              actualNoteB.outgoingLinks().unresolved.shouldBeEmpty()
            }

            val outgoingLinkFromB = actualNoteB.outgoingLinks().resolved.single()
            withClue("Note B outgoing link should target Note A") {
              outgoingLinkFromB.directTargets.ids() shouldContainExactly setOf(actualNoteA.id)
            }
            withClue("Note B outgoing link's parsed text should point to A's name (lowercase)") {
              outgoingLinkFromB.parsedLink.pointsToAnchorlessLowercase.noteName() shouldBe noteAName.lowercase()
            }

            // Incoming backlink to B from A
            withClue("Note B incoming backlinks: count should be 1") {
              actualNoteB.incomingBacklinks().links shouldHaveSize 1
            }

            val incomingBacklinkToB = actualNoteB.incomingBacklinks().links.single()
            withClue("Note B incoming backlink should originate from Note A") {
              incomingBacklinkToB.originId shouldBe actualNoteA.id
            }
            withClue("Note B incoming backlink's own targets (the link A->B) should be Note B") {
              // The backlink object represents the link A->B, so its direct target is B.
              incomingBacklinkToB.directTargets.ids() shouldContainExactly setOf(actualNoteB.id)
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

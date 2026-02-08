package com.thorg.core.index.linkIndex.linkRobustness

import com.asgard.core.annotation.LLMAssisted
import com.asgard.core.data.LLMModel
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.testsetup.linkIndex.LinkTestNoteFactory
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.shouldBe

private val factory = LinkTestNoteFactory.standard(vaultNamesToPrecreate = listOf("vault1"))

@LLMAssisted([LLMModel.Gemini_2_5])
@OptIn(ExperimentalKotest::class)
class LinkCaseInsensitivityIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("Case Sensitivity in Links vs. Note Names").config(enabledIf = { isIntegTestEnabled() }) {
        factory.registerEventEmitter(kernel.fileChangesEventEmitter)

        // GIVEN: NoteName.md exists.
        val targetNoteOriginalName = "NoteName"
        val targetVault = "vault1"
        val targetTestNote = factory.newTestNote(targetNoteOriginalName, targetVault)
        // Ensure the target note is created and indexed before origins link to it.
        kernel.awaitZeroOutstandingEventsWithoutDelay()

        // GIVEN: Three origin notes
        val origin1TestNote = factory.newTestNote("Origin1", targetVault)
        val origin2TestNote = factory.newTestNote("Origin2", targetVault)
        val origin3TestNote = factory.newTestNote("Origin3", targetVault)
        // Ensure origin notes are created before their content is modified.
        kernel.awaitZeroOutstandingEventsWithoutDelay()

        // WHEN: Links with different casing are created from these origin notes
        val linkTexts = listOf("notename", "NoteName", "NOTENAME")
        origin1TestNote.file.appendText("\n[[${linkTexts[0]}]]")
        origin2TestNote.file.appendText("\n[[${linkTexts[1]}]]")
        origin3TestNote.file.appendText("\n[[${linkTexts[2]}]]")

        kernel.fileChangesEventEmitter.emitFilesModified(
          listOf(
            origin1TestNote.file.path,
            origin2TestNote.file.path,
            origin3TestNote.file.path,
          ),
        )
        kernel.awaitZeroOutstandingEventsWithoutDelay()

        // THEN: All links should resolve to NoteName.md
        val actualTargetNote = kernel.getByIdOrThrow(targetTestNote.id)
        val actualOrigin1 = kernel.getByIdOrThrow(origin1TestNote.id)
        val actualOrigin2 = kernel.getByIdOrThrow(origin2TestNote.id)
        val actualOrigin3 = kernel.getByIdOrThrow(origin3TestNote.id)

        val originsAndLinkTexts =
          listOf(
            actualOrigin1 to linkTexts[0],
            actualOrigin2 to linkTexts[1],
            actualOrigin3 to linkTexts[2],
          )

        originsAndLinkTexts.forEach { (originNote, linkText) ->
          it("${originNote.noteNameOriginalCase}'s link [[$linkText]] should resolve to ${targetTestNote.noteName}.md") {
            withClue("Origin note ${originNote.noteNameOriginalCase} should have one resolved outgoing link") {
              originNote.outgoingLinks().resolved shouldHaveSize 1
              originNote.outgoingLinks().unresolved.shouldBeEmpty()
            }

            val outgoingLink = originNote.outgoingLinks().resolved.single()
            withClue(
              "The outgoing link from ${originNote.noteNameOriginalCase} should point to ${actualTargetNote.noteNameOriginalCase}",
            ) {
              outgoingLink.directTargets.ids() shouldContainExactly setOf(actualTargetNote.id)
            }
            withClue("Parsed link text should match the input") {
              outgoingLink.parsedLink.pointsToAnchorlessLowercase.value shouldBe linkText.lowercase()
            }
          }
        }

        it("target note ${targetTestNote.noteName}.md should have incoming backlinks from all three origins") {
          withClue(
            "Target note ${actualTargetNote.noteNameOriginalCase} should have 3 incoming backlinks",
          ) {
            actualTargetNote.incomingBacklinks().links shouldHaveSize 3
          }

          val incomingOriginIds =
            actualTargetNote
              .incomingBacklinks()
              .links
              .map { it.originId }
              .toSet()
          withClue(
            "The origin IDs of incoming backlinks should match all three created origin notes",
          ) {
            incomingOriginIds shouldContainExactlyInAnyOrder
              setOf(
                actualOrigin1.id,
                actualOrigin2.id,
                actualOrigin3.id,
              )
          }

          actualTargetNote.incomingBacklinks().links.forEach { backlink ->
            withClue(
              "Each backlink on [${actualTargetNote.noteNameOriginalCase}] from origin_id=[${backlink.originId}] should point back to [${actualTargetNote.noteNameOriginalCase}]",
            ) {
              backlink.directTargets.ids() shouldContainExactly setOf(actualTargetNote.id)
            }
          }
        }

        it("UnresolvedLinksIndex should be empty") {
          kernel
            .internalObjects()
            .unresolvedLinksIndex
            .toMap()
            .shouldBeEmpty()
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTestForWorkspace(factory.workspaceDir),
  )

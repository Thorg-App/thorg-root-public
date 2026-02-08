package com.thorg.core.index.linkIndex.modification.rename

import com.asgard.core.annotation.LLMAssisted
import com.asgard.core.data.LLMModel
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.core.Note
import com.thorg.core.markdown.parse.data.PointsToAnchorlessLowercase
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.testsetup.linkIndex.LinkTestNoteFactory
import com.thorg.testsetup.linkIndex.LinkedTestNote // For setup only
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

private val factory = LinkTestNoteFactory.standard(vaultNamesToPrecreate = listOf("default-vault"))

@LLMAssisted([LLMModel.Gemini_2_5])
@OptIn(ExperimentalKotest::class)
class RenameNoteMakesPreviouslyUnresolvedLinkResolvableIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("Test Case: Rename a note that makes a previously unresolved link resolvable")
        .config(isIntegTestEnabled()) {
          factory.registerEventEmitter(kernel.fileChangesEventEmitter)

          val originNoteName = "origin"
          val unresolvedTargetName = "non-existent"
          val tempNoteName = "temp"
          val vaultName = "default-vault"

          // GIVEN: origin.md has [[non-existent]]
          val originTestNote: LinkedTestNote = factory.newTestNote(originNoteName, vaultName)
          // Manually add the link text to the file.
          // LinkedTestNote's addXLink methods also update its internal expected state,
          // which we are not using for assertions here as per requirements.
          originTestNote.file.appendText("\n[[$unresolvedTargetName]]")
          kernel.fileChangesEventEmitter.emitFilesModified(listOf(originTestNote.file.path))
          kernel.awaitZeroOutstandingEventsWithMinDelay()

          val initialOriginNote: Note = kernel.getByIdOrThrow(originTestNote.id)

          // GIVEN: temp.md exists
          val tempTestNote: LinkedTestNote = factory.newTestNote(tempNoteName, vaultName)
          kernel.awaitZeroOutstandingEventsWithMinDelay() // Ensure temp.md is processed by the kernel
          val tempNoteOriginalId = tempTestNote.id

          it("initial state: origin.md should have an unresolved link to '$unresolvedTargetName'") {
            withClue("Origin note '$originNoteName' should have one unresolved link") {
              initialOriginNote.outgoingLinks().unresolved shouldHaveSize 1
              initialOriginNote.outgoingLinks().resolved.shouldBeEmpty()
            }
            val unresolvedLink = initialOriginNote.outgoingLinks().unresolved.single()
            withClue("Unresolved link in '$originNoteName' should point to '$unresolvedTargetName'") {
              unresolvedLink.pointsToAnchorlessLowercase.noteName() shouldBe unresolvedTargetName.lowercase()
            }
            withClue("UnresolvedLinksIndex should track this link for the origin note '$originNoteName'") {
              val unresolvedIndexMap = kernel.internalObjects().unresolvedLinksIndex.toMap()
              val keyForUnresolved = PointsToAnchorlessLowercase(unresolvedTargetName.lowercase())
              unresolvedIndexMap[keyForUnresolved] shouldNotBe null
              unresolvedIndexMap[keyForUnresolved]!! shouldContain initialOriginNote.id
            }
          }

          // WHEN: temp.md is renamed to non-existent.md
          // This is simulated by deleting temp.md and creating non-existent.md with temp.md's content (and thus its ID).
          val tempNoteFile = tempTestNote.file
          val tempNoteContent = tempNoteFile.readText() // This content includes temp.md's ID in frontmatter.

          val newFileNameWithExtension = "$unresolvedTargetName.md"
          val newFileInVault = tempTestNote.file.parentDirectory.resolve(newFileNameWithExtension)

          tempNoteFile.delete()
          newFileInVault.writeText(tempNoteContent) // Write content with original ID to the new file name.

          kernel.fileChangesEventEmitter.emitFilesDeleted(listOf(tempNoteFile.path))
          kernel.fileChangesEventEmitter.emitFilesCreated(listOf(newFileInVault.path))
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // Retrieve notes after rename operation
          val finalOriginNote: Note = kernel.getByIdOrThrow(originTestNote.id)
          // The ID of the note remains stable because we preserved the frontmatter ID.
          val resolvedTargetNote: Note = kernel.getByIdOrThrow(tempNoteOriginalId)

          it("THEN the renamed note should have the new name '$unresolvedTargetName' and its original ID") {
            resolvedTargetNote.noteNameOriginalCase shouldBe unresolvedTargetName
            resolvedTargetNote.id shouldBe tempNoteOriginalId
          }

          it("THEN the link in origin.md should become resolved to the renamed note ('$unresolvedTargetName.md')") {
            withClue("Origin note '$originNoteName' should now have one resolved link and no unresolved links") {
              finalOriginNote.outgoingLinks().resolved shouldHaveSize 1
              finalOriginNote.outgoingLinks().unresolved.shouldBeEmpty()
            }

            val outgoingLink = finalOriginNote.outgoingLinks().resolved.single()
            withClue("Outgoing link from '$originNoteName' should point to the resolved target note '$unresolvedTargetName.md'") {
              outgoingLink.directTargets.ids() shouldContainExactly setOf(resolvedTargetNote.id)
            }
          }

          it("THEN the renamed note ('$unresolvedTargetName.md') should have an incoming backlink from origin.md") {
            withClue("Resolved target note '$unresolvedTargetName.md' should have one incoming backlink") {
              resolvedTargetNote.incomingBacklinks().links shouldHaveSize 1
            }
            val incomingLink = resolvedTargetNote.incomingBacklinks().links.single()
            withClue(
              "Incoming backlink to '$unresolvedTargetName.md' should originate from '$originNoteName' and point to '$unresolvedTargetName.md'",
            ) {
              incomingLink.originId shouldBe finalOriginNote.id
              incomingLink.directTargets.ids() shouldContainExactly setOf(resolvedTargetNote.id)
            }
          }

          it(
            "THEN UnresolvedLinksIndex should no longer track the link from origin.md to '$unresolvedTargetName' as unresolved for this origin",
          ) {
            val unresolvedIndexMap = kernel.internalObjects().unresolvedLinksIndex.toMap()
            val keyForUnresolved = PointsToAnchorlessLowercase(unresolvedTargetName.lowercase())

            val originsForThisTargetName = unresolvedIndexMap[keyForUnresolved]
            withClue(
              "The origin note ID '${originTestNote.id}' should not be present in the unresolved set for '$unresolvedTargetName'",
            ) {
              if (originsForThisTargetName != null) {
                // If other notes still link to "non-existent" unresolved, the set might exist but not contain our origin.
                originsForThisTargetName shouldNotContain originTestNote.id
              }
              // If originsForThisTargetName is null, it means the key was removed (no unresolved links to this target name),
              // which is also a correct state and implicitly passes this check.
            }
          }
        }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTestForWorkspace(factory.workspaceDir),
  )

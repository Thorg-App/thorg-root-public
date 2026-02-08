package com.thorg.core.index.linkIndex.modification.move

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
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

private val factory =
  LinkTestNoteFactory.standard(
    vaultNamesToPrecreate = listOf("vault1", "vault2"),
  )

@LLMAssisted([LLMModel.Gemini_2_5])
@OptIn(ExperimentalKotest::class)
class MoveTargetToDifferentVaultMakesLinkUnresolvedIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("Test Case: Move a target note to a different vault, becomes unresolved.")
        .config(isIntegTestEnabled()) {
          factory.registerEventEmitter(kernel.fileChangesEventEmitter)

          val originVaultName = "vault1"
          val targetVaultNameInitial = "vault1"
          val targetVaultNameFinal = "vault2"
          val originNoteName = "origin"
          val targetNoteName = "target"

          // GIVEN: vault1/target.md exists.
          val targetTestNote: LinkedTestNote = factory.newTestNote(targetNoteName, targetVaultNameInitial)
          val targetNoteOriginalId = targetTestNote.id

          // GIVEN: origin.md (in vault1) has [[vault1/target]].
          val originTestNote: LinkedTestNote = factory.newTestNote(originNoteName, originVaultName)
          val linkText = "[[${targetTestNote.vaultName}/${targetTestNote.noteName}]]" // [[vault1/target]]
          originTestNote.file.appendText("\n$linkText")
          kernel.fileChangesEventEmitter.emitFilesModified(listOf(originTestNote.file.path))
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // Initial state verification
          val initialOriginNote: Note = kernel.getByIdOrThrow(originTestNote.id)
          val initialTargetNote: Note = kernel.getByIdOrThrow(targetNoteOriginalId)

          withClue("Initial state: Origin note should have a resolved link to target note") {
            initialOriginNote.outgoingLinks().resolved shouldHaveSize 1
            initialOriginNote.outgoingLinks().unresolved.shouldBeEmpty()
            initialOriginNote
              .outgoingLinks()
              .resolved
              .single()
              .directTargets
              .ids() shouldContain initialTargetNote.id
          }
          withClue("Initial state: Target note should have an incoming backlink from origin note") {
            initialTargetNote.incomingBacklinks().links shouldHaveSize 1
            initialTargetNote
              .incomingBacklinks()
              .links
              .single()
              .originId shouldBe initialOriginNote.id
          }

          // WHEN: Move vault1/target.md to vault2/target.md.
          val targetContentWithId = targetTestNote.file.readText() // Preserves frontmatter ID
          val oldTargetPath = targetTestNote.file.path

          targetTestNote.file.delete() // Delete from vault1

          val vault2Dir = factory.workspaceDir.resolveDirectory(targetVaultNameFinal)
          val newTargetFile = vault2Dir.resolve("$targetNoteName.md")
          newTargetFile.writeText(targetContentWithId) // Create in vault2 with same content/ID

          kernel.fileChangesEventEmitter.emitFilesDeleted(listOf(oldTargetPath))
          kernel.fileChangesEventEmitter.emitFilesCreated(listOf(newTargetFile.path))
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // THEN: [[vault1/target]] in origin should become unresolved.
          val finalOriginNote: Note = kernel.getByIdOrThrow(originTestNote.id)
          val movedTargetNote: Note = kernel.getByIdOrThrow(targetNoteOriginalId) // ID is stable

          it("THEN the moved target note should be in the new vault ('$targetVaultNameFinal') with its original ID and name") {
            movedTargetNote.vault.name shouldBe targetVaultNameFinal
            movedTargetNote.noteNameOriginalCase shouldBe targetNoteName
            movedTargetNote.id shouldBe targetNoteOriginalId
          }

          describe("THEN the link '$linkText' in origin note '$originNoteName' should become unresolved") {
            it("Origin should have one unresolved link") {
              finalOriginNote.outgoingLinks().unresolved shouldHaveSize 1
            }

            it("Origin should have no resolved links") {
              finalOriginNote.outgoingLinks().resolved.shouldBeEmpty()
            }

            val unresolvedLink = finalOriginNote.outgoingLinks().unresolved.single()
            val expectedUnresolvedLinkTarget = "$targetVaultNameInitial/$targetNoteName".lowercase()
            it("Unresolved link in '$originNoteName' should point to '$expectedUnresolvedLinkTarget'") {
              unresolvedLink.pointsToAnchorlessLowercase.value shouldBe expectedUnresolvedLinkTarget
            }
          }

          it(
            "THEN the moved target note (now in '$targetVaultNameFinal') should have no incoming backlinks for the original link '$linkText'",
          ) {
            withClue(
              "Moved target note '${movedTargetNote.filePath}' should have no incoming backlinks from origin for '$linkText'",
            ) {
              // The link in origin is [[vault1/target]], which no longer points to the moved note.
              movedTargetNote.incomingBacklinks().links.shouldBeEmpty()
            }
          }

          it("THEN UnresolvedLinksIndex should track the link from origin.md to '$targetVaultNameInitial/$targetNoteName' as unresolved") {
            val unresolvedIndexMap = kernel.internalObjects().unresolvedLinksIndex.toMap()
            val keyForUnresolved = PointsToAnchorlessLowercase("$targetVaultNameInitial/$targetNoteName".lowercase())

            withClue("UnresolvedLinksIndex should contain the key '$keyForUnresolved'") {
              unresolvedIndexMap[keyForUnresolved] shouldNotBe null
            }
            withClue(
              "The set of origins for '$keyForUnresolved' in UnresolvedLinksIndex should contain '${finalOriginNote.id}'",
            ) {
              unresolvedIndexMap[keyForUnresolved]!! shouldContain finalOriginNote.id
            }
          }
        }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTestForWorkspace(factory.workspaceDir),
  )

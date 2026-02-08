package com.thorg.core.index.linkIndex.sanityCheck.embed

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.markdown.parse.data.ParsedNoteLink
import com.thorg.core.markdown.parse.data.PointsToAnchorlessLowercase
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.testsetup.linkIndex.LinkTestNoteFactory
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.maps.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

private val factory = LinkTestNoteFactory.standard(vaultNamesToPrecreate = listOf("vault1"))

@OptIn(ExperimentalKotest::class)
class SimpleEmbedLinkResolutionIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("SimpleEmbedLinkResolutionIntegTest: Unresolved embed link `![[target]]` becoming resolved")
        .config(isIntegTestEnabled()) {
          factory.registerEventEmitter(kernel.fileChangesEventEmitter)

          val originNoteName = "OriginNoteWithEmbed"
          val targetNoteName = "TargetEmbedNote"
          val vaultName = "vault1"

          // 1. Create origin note with an unresolved embed link ![[TargetEmbedNote]]
          val originTestNote = factory.newTestNote(originNoteName, vaultName)
          // addUnresolvedVaultLessLink will append "![[TargetEmbedNote]]" to the file content
          // and update originTestNote's internal expected state (which we are not primarily using for assertions here).
          originTestNote.addUnresolvedVaultLessLink(targetNoteName, ParsedNoteLink.Type.EMBED)

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          val actualOriginNote = kernel.getByIdOrThrow(originTestNote.id)

          it("Origin note should initially have one unresolved embed link") {
            withClue("Origin note '${actualOriginNote.noteNameOriginalCase}' outgoing links") {
              actualOriginNote.outgoingLinks().resolved.shouldBeEmpty()
              actualOriginNote.outgoingLinks().unresolved shouldHaveSize 1
            }

            val unresolvedLink = actualOriginNote.outgoingLinks().unresolved.single()
            withClue("Unresolved link details") {
              unresolvedLink.parsedLink.type shouldBe ParsedNoteLink.Type.EMBED
              unresolvedLink.pointsToAnchorlessLowercase.noteName() shouldBe targetNoteName.lowercase()
              unresolvedLink.originId shouldBe actualOriginNote.id
            }
          }

          it("UnresolvedLinksIndex should contain the unresolved embed link from origin") {
            val unresolvedIndexMap = kernel.internalObjects().unresolvedLinksIndex.toMap()
            val keyForUnresolved = PointsToAnchorlessLowercase(targetNoteName.lowercase())

            withClue("UnresolvedLinksIndex map for key '$keyForUnresolved'") {
              unresolvedIndexMap[keyForUnresolved] shouldNotBe null
              unresolvedIndexMap[keyForUnresolved]!! shouldContain actualOriginNote.id
              unresolvedIndexMap[keyForUnresolved]!! shouldHaveSize 1 // Only this origin has this unresolved link
            }
            // If this is the only unresolved link in the system
            unresolvedIndexMap shouldHaveSize 1
          }

          describe("WHEN the target note for the embed link ('$targetNoteName.md') is created") {
            val targetTestNote = factory.newTestNote(targetNoteName, vaultName)
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            val actualTargetNote = kernel.getByIdOrThrow(targetTestNote.id)
            // Re-fetch origin note to get its updated state after target creation and link resolution
            val updatedActualOriginNote = kernel.getByIdOrThrow(originTestNote.id)

            it("THEN the embed link in the origin note should become resolved") {
              withClue("Origin note '${updatedActualOriginNote.noteNameOriginalCase}' outgoing links after target creation") {
                updatedActualOriginNote.outgoingLinks().unresolved.shouldBeEmpty()
                updatedActualOriginNote.outgoingLinks().resolved shouldHaveSize 1
              }

              val resolvedLink = updatedActualOriginNote.outgoingLinks().resolved.single()
              withClue("Resolved link details") {
                resolvedLink.parsedLink.type shouldBe ParsedNoteLink.Type.EMBED
                resolvedLink.pointsToAnchorlessLowercase.noteName() shouldBe targetNoteName.lowercase()
                resolvedLink.originId shouldBe updatedActualOriginNote.id
                resolvedLink.directTargets.ids() shouldContainExactly setOf(actualTargetNote.id)
              }
            }

            it(
              "THEN the target note ('${actualTargetNote.noteNameOriginalCase}') should have an incoming embed backlink from the origin note",
            ) {
              withClue("Target note '${actualTargetNote.noteNameOriginalCase}' incoming backlinks") {
                actualTargetNote.incomingBacklinks().links shouldHaveSize 1
              }

              val backlink = actualTargetNote.incomingBacklinks().links.single()
              withClue("Incoming backlink details") {
                backlink.originId shouldBe updatedActualOriginNote.id
                backlink.parsedLink.type shouldBe ParsedNoteLink.Type.EMBED
                backlink.pointsToAnchorlessLowercase.noteName() shouldBe targetNoteName.lowercase()
                // The backlink object itself represents the link from origin to target,
                // so its directTargets should be the target note itself.
                backlink.directTargets.ids() shouldContainExactly setOf(actualTargetNote.id)
              }
            }

            it("THEN the UnresolvedLinksIndex should be empty (or the specific entry removed)") {
              val finalUnresolvedIndexMap = kernel.internalObjects().unresolvedLinksIndex.toMap()
              // Since the link is now resolved, the index should be empty if this was the only unresolved link.
              finalUnresolvedIndexMap.shouldBeEmpty()
            }
          }
        }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTestForWorkspace(factory.workspaceDir),
  )

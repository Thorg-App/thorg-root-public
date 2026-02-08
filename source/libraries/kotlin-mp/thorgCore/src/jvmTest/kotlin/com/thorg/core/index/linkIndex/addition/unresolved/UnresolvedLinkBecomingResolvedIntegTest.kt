package com.thorg.core.index.linkIndex.addition.unresolved

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.markdown.parse.data.ParsedNoteLink
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.testsetup.extensions.*
import com.thorg.testsetup.linkIndex.LinkTestNoteFactory
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.maps.shouldHaveSize

private val factory =
  LinkTestNoteFactory.standard(
    vaultNamesToPrecreate = listOf("vault-1", "vault-2"),
  )

@OptIn(ExperimentalKotest::class)
class UnresolvedLinkBecomingResolvedIntegTest :
  ThorgKernelDescribeSpec(
    {

      describe(UnresolvedLinkBecomingResolvedIntegTest::class.simpleName!!).config(isIntegTestEnabled()) {
        factory.registerEventEmitter(
          kernel.fileChangesEventEmitter,
        )

        describe("WHEN we add an unresolved vault-less link") {
          val unresolvedTargetNoteName = "vault-less-target"
          val originWithVaultLessTargetTestNote =
            factory
              .newTestNote("origin-with-vault-less-target")
              .addUnresolvedVaultLessLink(
                unresolvedTargetNoteName,
                ParsedNoteLink.Type.WIKI,
              )
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          val actualOrigin = kernel.getByIdOrThrow(originWithVaultLessTargetTestNote.id)

          it("THEN origin should contain unresolved link as expected") {
            // this should check thoroughly against expected unresolved
            originWithVaultLessTargetTestNote.assertLinksMatchWhatWasExpected(actualOrigin)

            // sanity check
            actualOrigin.shouldHaveUnresolvedLinks()
          }

          describe("WHEN matching target is added") {
            val matchingTargetNote = factory.newTestNote(unresolvedTargetNoteName)
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            it("Origin does not have any unresolved links") {
              val actualTarget = kernel.getByIdOrThrow(matchingTargetNote.id)

              actualOrigin.shouldNotHaveUnresolvedLinks()
              actualOrigin.shouldHaveOutgoingLinkTo(actualTarget)
              actualTarget.shouldHaveIncomingLinkFrom(actualOrigin)
            }

            it("Unresolved index is cleaned up") {
              kernel.internalObjects().unresolvedLinksIndex.toMap() shouldHaveSize 0
            }
          }
        }

        describe("WHEN you add unresolved fully qualified (with vault) link") {
          val targetNoteName = "target-note"
          val originTestNote =
            factory
              .newTestNote("origin-with-fully-qualified-link")
              .addUnresolvedFullyQualifiedLink(
                targetNoteName,
                ParsedNoteLink.Type.WIKI,
                "vault-2",
              )
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          val originNote = kernel.getByIdOrThrow(originTestNote.id)
          it("THEN the link from origin starts out as unresovled") {
            originNote.shouldHaveUnresolvedLinks()
            originTestNote.assertLinksMatchWhatWasExpected(originNote)
          }

          describe("WHEN we add matching note name but in wrong vault") {
            val targetInWrongVaultTestNote =
              factory.newTestNote(
                targetNoteName,
                "vault-1",
              )
            kernel.awaitZeroOutstandingEventsWithoutDelay()
            val targetInWrongVault = kernel.getByIdOrThrow(targetInWrongVaultTestNote.id)

            it("THEN the link from origin remains as unresovled") {
              originNote.shouldHaveUnresolvedLinks()
              originNote.shouldNotHaveResolvedLinks()

              originTestNote.assertLinksMatchWhatWasExpected(originNote)
            }

            it("THEN target in wrong vault has no backlinks") {
              targetInWrongVault.shouldNotHaveIncomingLinks()
            }
          }

          describe("WHEN we add matching note in the right vault") {
            val targetInRightVaultTestNote =
              factory.newTestNote(
                targetNoteName,
                "vault-2",
              )
            kernel.awaitZeroOutstandingEventsWithoutDelay()
            val targetInRightVault = kernel.getByIdOrThrow(targetInRightVaultTestNote.id)

            it("THEN the link from origin is resolved") {
              originNote.shouldNotHaveUnresolvedLinks()
              originNote.shouldHaveSingleOutgoingLinkToSingleTarget(targetInRightVault)
            }

            it("THEN target added has backlink from origin") {
              targetInRightVault.shouldHaveIncomingLinkFrom(originNote)
            }
          }
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTestForWorkspace(
        factory.workspaceDir,
      ),
  )

package com.thorg.core.index.linkIndex.modification

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.markdown.parse.data.ParsedNoteLink
import com.thorg.core.testsetup.extensions.awaitKernelAndGetActualNote
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.testsetup.extensions.*
import com.thorg.testsetup.linkIndex.LinkTestNoteFactory
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.maps.shouldHaveSize
import io.kotest.matchers.shouldBe

private val factory =
  LinkTestNoteFactory.standard(
    vaultNamesToPrecreate = listOf("vault-1", "vault-2"),
  )

@OptIn(ExperimentalKotest::class)
class AddFullyQualifiedLinkToUnresolvedIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe(AddFullyQualifiedLinkToUnresolvedIntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

        factory.registerEventEmitter(kernel.fileChangesEventEmitter)
        it("test") {

          val noteA =
            factory
              .newTestNote("A", "vault-1")
              .addLinkWithoutModifyingExpectedDataGetTestNoteBack(
                "B",
                ParsedNoteLink.Type.WIKI,
                vaultNameForFullyQualified = "vault-2",
              ).awaitKernelAndGetActualNote(kernel)

          noteA.shouldHaveUnresolvedLinks()

          val noteBNonMatchingVault =
            factory
              .newTestNote(
                "B",
                "vault-1",
              ).awaitKernelAndGetActualNote(kernel)

          noteA.shouldHaveUnresolvedLinks()
          noteA.shouldNotHaveResolvedLinks()

          val noteBMatchingVault =
            factory
              .newTestNote(
                "B",
                "vault-2",
              ).awaitKernelAndGetActualNote(kernel)

          noteA.shouldNotHaveUnresolvedLinks()
          noteA.shouldHaveOutgoingLinkTo(noteBMatchingVault)

          noteA
            .outgoingLinks()
            .resolved
            .single()
            .directTargets
            .ids()
            .single() shouldBe noteBMatchingVault.id

          noteBMatchingVault.shouldHaveIncomingLinkFrom(noteA)
          noteBNonMatchingVault.shouldNotHaveIncomingLinksFrom(noteA)

          kernel.internalObjects().unresolvedLinksIndex.toMap() shouldHaveSize 0
          kernel.internalObjects().outgoingLinksIndex.toMap() shouldHaveSize 1
          kernel.internalObjects().incomingBacklinksIndex.toMap() shouldHaveSize 1
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTestForWorkspace(factory.workspaceDir),
  )

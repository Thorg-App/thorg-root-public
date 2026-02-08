package com.thorg.core.index.linkIndex.addition.oneToManyTyozkaCase.inlineTestData

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.core.Note
import com.thorg.core.markdown.parse.data.ParsedNoteLink
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.testsetup.linkIndex.LinkTestNoteFactory
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe

private val factory =
  LinkTestNoteFactory.standard(
    vaultNamesToPrecreate = listOf("vault-1", "vault-2", "vault-3"),
  )

/** This one has less, notes than data provider tyoska case but easier to perform custom asserts. */
@OptIn(ExperimentalKotest::class)
class SimpleOneToManyIntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(SimpleOneToManyIntegTest::class)

      describe(SimpleOneToManyIntegTest::class.simpleName!!).config(isIntegTestEnabled()) {
        factory.registerEventEmitter(
          kernel.fileChangesEventEmitter,
        )

        describe("WHEN note is added with multiple targets (targets added sequentially)") {
          val testNoteA = factory.newTestNote("A", "vault-1")
          val noteNameB = "B"
          testNoteA.addUnresolvedVaultLessLink(noteNameB, ParsedNoteLink.Type.WIKI)
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          val testNoteBV1 = factory.newTestNote(noteNameB, "vault-1")
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          val testNoteBV2 = factory.newTestNote(noteNameB, "vault-2")
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          val testNoteBV3 = factory.newTestNote(noteNameB, "vault-3")
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          val noteA = kernel.getByIdOrThrow(testNoteA.id)
          val noteBV1 = kernel.getByIdOrThrow(testNoteBV1.id)
          val noteBV2 = kernel.getByIdOrThrow(testNoteBV2.id)
          val noteBV3 = kernel.getByIdOrThrow(testNoteBV3.id)
          val bNoteIds =
            setOf(
              noteBV1.id,
              noteBV2.id,
              noteBV3.id,
            )

          it("origin should have one link") {
            noteA.outgoingLinks().size shouldBe 1
          }

          it("origin one link should have all targets") {
            noteA
              .outgoingLinks()
              .single()
              .directTargets
              .ids() shouldBe (bNoteIds)
          }

          it("Targets should have one incoming link which also contains all targets") {
            val assertion: suspend (Note) -> Unit = { note: Note ->

              val actualIds =
                note
                  .incomingBacklinks()
                  .links
                  .single()
                  .directTargets
                  .ids()

              actualIds shouldBe bNoteIds
            }

            assertion(noteBV1)
            assertion(noteBV2)
            assertion(noteBV3)
          }
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTestForWorkspace(
        factory.workspaceDir,
      ),
  )

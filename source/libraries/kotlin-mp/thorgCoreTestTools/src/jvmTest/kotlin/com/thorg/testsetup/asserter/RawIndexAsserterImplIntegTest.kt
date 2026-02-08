package com.thorg.testsetup.asserter

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.testExtensions.createNewNote
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe

@OptIn(ExperimentalKotest::class)
class RawIndexAsserterImplIntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(RawIndexAsserterImplIntegTest::class)

      describe("GIVEN a brand new kernel with 2 vaults").config(isIntegTestEnabled()) {
        val vaultIdProvider = kernel.internalObjects().vaultIdProvider

        it("SANITY-CHECK: vaults size") {
          val vaults = kernel.vaults()
          vaults.size shouldBe 2
        }

        it("THEN asserter passes finding root note ids") {
          // Vault ids come from root.md note ids.
          kernel.rawIndexAsserter.assertContainsNoteIds(
            kernel.vaults().map { vaultIdProvider.getVaultId(it).toString() },
          )
        }

        it("THEN asserter passes with correct size of documents") {
          kernel.rawIndexAsserter.assertSizeOfDocuments(2)
        }

        it("THEN assertContainsNoteId throws on non existent id") {
          shouldThrow<Throwable> {
            kernel.rawIndexAsserter.assertContainsNoteId("i-dont-exist")
          }
        }

        it("THEN assertDoesNotContainNoteId passes with non i-dont-exist id") {
          kernel.rawIndexAsserter.assertDoesNotContainNoteId("i-dont-exist")
        }

        describe("WHEN we add 2 notes into the index") {
          val note1 = kernel.createNewNote("note-1")
          val note2 = kernel.createNewNote("note-2")
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          it("THEN asserter finds note1") {
            kernel.rawIndexAsserter.assertContainsNoteId(note1.id)
          }
          it("THEN asserter finds note2") {
            kernel.rawIndexAsserter.assertContainsNoteId(note2.id)
          }

          it("THEN the size passed with 4") {
            kernel.rawIndexAsserter.assertSizeOfDocuments(4)
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTest(),
  )

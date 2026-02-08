package com.thorg.test.integsetup.impl

import com.asgard.core.testTools.tmpTestDir
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

@OptIn(ExperimentalKotest::class)
class TestNoteProviderImplIntegTest :
  AsgardDescribeSpec({

    describe("TestNoteProviderImplIntegTest").config(isIntegTestEnabled()) {
      val provider = TestNoteProviderImpl.instance()

      it("should be able to get instance and parse all notes") {
        provider shouldNotBe null

        provider.verifyAbleToParseAllNotes()
      }

      it("We should get a chunk of notes by lexicographical preference") {
        val copied500 = provider.preCopyToStaging(500, tmpTestDir().mkdirs())
        val copied100 = provider.preCopyToStaging(100, tmpTestDir().mkdirs())

        val chunk100From500 =
          copied500.stagedAsIs
            .noteNames()
            .sortedBy { it }
            .take(100)

        withClue("chunk100From500 should be equal to copied100") {
          chunk100From500 shouldBe copied100.stagedAsIs.noteNames().sortedBy { it }
        }
      }
    }
  })

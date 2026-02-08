package com.thorg.core.data.core.impl

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.testExtensions.createNewNote
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.testsetup.kernelForTest.firstVault
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain

@OptIn(ExperimentalKotest::class)
class NoteImplIntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(NoteImplIntegTest::class)

      describe(NoteImplIntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

        val vault = kernel.firstVault()
        val note =
          kernel.createNewNote(
            noteName = "some.name-1",
            noteContent = "some.content",
            vault = vault,
          )
        kernel.awaitZeroOutstandingEventsWithoutDelay()

        describe("WHEN note serialized is serialized with Val") {
          val json = Val(note, ValType.NOTE).toJson()

          it("should contain name") {
            json shouldContain "some.name-1"
          }

          it("should contain id") {
            json shouldContain note.id
          }

          it("should contain vault name") {
            json shouldContain vault.name
          }

          it("should NOT contain content") {
            json shouldNotContain "some.content"
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTest(),
  )

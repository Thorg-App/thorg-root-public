package com.thorgCoreTestTools.kernelForTest.testNote

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalKotest::class)
class TestNoteFactoryIntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(TestNoteFactoryIntegTest::class)

      describe(TestNoteFactoryIntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

        it("test: createChildNote") {

          val origin =
            kernel.testNoteFactory.createTestNote(
              "parent",
              "Content",
            )

          origin.note.children().size shouldBe 0

          origin.createChildNote("child_1")
          kernel.awaitZeroOutstandingEventsNoMinDelay(5.seconds)

          origin.note.children().size shouldBe 1
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTest(),
  )

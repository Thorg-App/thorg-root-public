package com.thorg.core.orchestration.impl.thorg_kernel_impl

import com.asgard.test.mock.Mocker.Companion.coEvery
import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.markdown.shallowParse.FakeNoteShallowParserL2Factory
import com.thorg.core.markdown.shallowParse.NoteShallowParserL2
import com.thorg.core.orchestration.impl.ThorgKernelTestFactory
import com.thorg.core.testing.TestDataCommit
import com.thorg.core.testutil.TF
import com.thorg.core.testutil.setStateTo
import com.thorg.core.testutil.wait
import com.thorg.test.integsetup.InstantiationErrorEventListener
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.mockk.mockk
import kotlinx.coroutines.runBlocking

val eventListener = InstantiationErrorEventListener()

@OptIn(ExperimentalKotest::class)
class ThorgKernelImplNotParserThrowsIntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = TF.outFactory.getOutForClass(ThorgKernelImplNotParserThrowsIntegTest::class)

      describe("ThorgKernelImplTest").config(isIntegTestEnabled()) {
        describe("WHEN note parser throws") {
          it("THEN send error to event listener") {

            out.info("Starting kernel for workspace")

            wait().until {
              runBlocking {
                out.info("Waiting for error event")
              }
              eventListener.isInstantiationErrorEventReceived
            }

            eventListener.isInstantiationErrorEventReceived shouldBe true
            eventListener.event shouldNotBe null
            val event = eventListener.event!!

            event.error.message shouldContain "Parsing failed-1"
            event.error.stackTrace shouldNotBe ""
            event.error.stackTrace shouldNotContain "Caused by"

            // Verify initialization tracker also has the error
            val initError = kernel.initializationTracker.getInitializationError()
            initError shouldNotBe null
            initError!!.message shouldContain "Parsing failed-1"
          }
        }
      }
    },
    config = testConfig(),
  )

private fun testConfig(): ThorgKernelDescribeSpecConfig {
  val thorgTestContext = ThorgTestContext.empty()

  return ThorgKernelDescribeSpecConfig(
    thorgTestContext = thorgTestContext,
    kernelFactoryMethod = {
      val gitDrivenTester1 = TF.gitDrivenTester("ThorgKernelImplNotParserThrowsIntegTest")
      gitDrivenTester1.setStateTo(TestDataCommit.LIGHT_2_VAULT_WORKSPACE_WITH_SELF_CONTAINED)
      val gitDrivenTester = gitDrivenTester1

      val noteShallowParserL2Throws = mockk<NoteShallowParserL2>()
      coEvery { noteShallowParserL2Throws.shallowParse(any(), any()) } throws RuntimeException("Parsing failed-1")

      ThorgKernelTestFactory.createStartedKernel(
        DirectoryWorkspace.standard(gitDrivenTester.repoDirectory().path),
        listOf(eventListener),
        waitForInitialization = false,
        noteShallowParserL2Factory = FakeNoteShallowParserL2Factory(noteShallowParserL2Throws),
      )
    },
    asgardDescribeSpecConfig =
      AsgardDescribeSpecConfig(
        testOutManager = thorgTestContext.testOutManager,
        /**
         * We send an error event in this test on purpose which logs an error. Hence, turning
         * off auto verification of log levels.
         *  */
        /**
         * We send an error event in this test on purpose which logs an error. Hence, turning
         * off auto verification of log levels.
         *  */
        /**
         * We send an error event in this test on purpose which logs an error. Hence, turning
         * off auto verification of log levels.
         *  */
        /**
         * We send an error event in this test on purpose which logs an error. Hence, turning
         * off auto verification of log levels.
         *  */
        afterTestLogLevelVerifyConfig = AfterTestLogLevelVerifyConfig.DONT_VERIFY,
      ),
  )
}

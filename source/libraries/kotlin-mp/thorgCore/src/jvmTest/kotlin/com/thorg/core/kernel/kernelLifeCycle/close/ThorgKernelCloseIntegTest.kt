package com.thorg.core.kernel.kernelLifeCycle.close

import com.asgard.core.util.uuidFactory
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.test.integsetup.ThorgKernelTestSetup
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.testsetup.kernelForTest.ThorgKernelForTests
import io.kotest.common.ExperimentalKotest
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.seconds

private lateinit var kernel: ThorgKernelForTests

@OptIn(ExperimentalKotest::class)
class ThorgKernelCloseIntegTest :
  AsgardDescribeSpec(
    {
      val out = outFactory.getOutForClass(ThorgKernelCloseIntegTest::class)

      afterSpec {
        if (::kernel.isInitialized) {
          kernel.close()
        }
      }

      describe(ThorgKernelCloseIntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

        describe("WHEN we close the kernel") {

          val initialThreadCount = getActiveNonDaemonThreadCount()

          kernel =
            ThorgKernelTestSetup.createBrandNewWorkspaceStartKernel(
              listOf(WorkspaceStateMarker.SearchIsReady),
              uuidFactory().randomUUID(),
              thorgTestContext = ThorgTestContext.empty(),
            )

          val directoryWorkspace = kernel.workspace().directoryWorkspace

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // close the kernel, this is expected to trigger CLOSE visit event.
          kernel.close()

          it("THEN we are able to Restart the kernel") {
            withTimeout(10.seconds) {
              // Restart the kernel
              kernel =
                ThorgKernelTestSetup.startKernelWaitFor(
                  directoryWorkspace,
                  listOf(WorkspaceStateMarker.SearchIsReady),
                  thorgTestContext = ThorgTestContext.empty(),
                )
            }
          }

          it("THEN count of active non-daemon threads should not increase") {
            val finalThreadCount = getActiveNonDaemonThreadCount()
            val threadIncrease = finalThreadCount - initialThreadCount

            if (threadIncrease > 0) {
              val suspiciousThreads = getSuspiciousThreads()

              throw AssertionError(
                "Thread count increased by $threadIncrease (tolerance: 2). " +
                  "Suspicious threads: $suspiciousThreads",
              )
            }
          }
        }
      }
    },
  ) {
  companion object {
    private fun getActiveNonDaemonThreadCount(): Int = Thread.getAllStackTraces().keys.count { it.isAlive && !it.isDaemon }

    private fun getSuspiciousThreads(): List<String> =
      Thread
        .getAllStackTraces()
        .keys
        .filter { it.isAlive && !it.isDaemon }
        .map { it.name }
        .filter { name ->
          name.contains("pool", ignoreCase = true) ||
            name.contains("executor", ignoreCase = true) ||
            name.contains("worker", ignoreCase = true) ||
            name.contains("thorg", ignoreCase = true)
        }
  }
}

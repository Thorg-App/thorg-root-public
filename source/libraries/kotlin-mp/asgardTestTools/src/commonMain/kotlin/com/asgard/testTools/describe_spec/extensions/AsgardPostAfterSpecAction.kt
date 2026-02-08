package com.asgard.testTools.describe_spec.extensions

import com.asgard.core.file.watcher.impl.ActiveDirectoryWatcherCounter
import com.asgard.core.out.OutFactory
import com.asgard.core.out.impl.for_tests.testout.TestOutManager
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.core.spec.Spec

/**
 * Responsible for holding actions for [[AsgardDescribeSpec]] that will run after
 * all afterSpec methods have completed.
 *
 * This ensures we can run the checks after the 'afterSpec' of child test
 * classes have completed. As if we just override afterSpec in [[AsgardDescribeSpec]],
 * it will run before the child test classes afterSpec.
 */
class AsgardPostAfterSpecAction(
  private val testOutManager: TestOutManager,
  outFactory: OutFactory,
  private val verifyLogErrorsAction: suspend (Spec) -> Unit,
) {
  private val out = outFactory.getOutForClass(AsgardPostAfterSpecAction::class)

  /**
   * Execute the cleanup action for the given spec.
   *
   * @param spec The spec that has completed execution.
   */
  suspend fun execute(spec: Spec) {
    out.info("AsgardPostAfterSpecAction: ${spec::class.simpleName}")

    verifyLogErrorsAction(spec)

    testOutManager.clearAccumulatedLines()

    // If we have overridden the log level provider, we will reset it back to the default
    testOutManager.resetLogLevelProvider()

    if (ActiveDirectoryWatcherCounter.getActiveCount() != 0) {
      throw RuntimeException(
        "AsgardPostAfterSpecAction: ActiveDirectoryWatcherCounter.getActiveCount() != 0, the count is" +
          " [${ActiveDirectoryWatcherCounter.getActiveCount()}] after test=[${spec::class.simpleName}]. " +
          "This is a signal that likely the test did not properly close the directory watcher.",
      )
    }
  }
}

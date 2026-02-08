package com.asgard.benchmark

import com.asgard.testTools.AsgardKoTestRunner
import com.asgard.testTools.TestEnvVarUtil
import com.asgard.testTools.benchmarker.BenchMarkerJVM
import io.kotest.core.spec.style.DescribeSpec

fun main(args: Array<String>) {
  ExecuteBenchmarkTest.shouldExecuteTest = true
  AsgardKoTestRunner.run(ExecuteBenchmarkTest::class)
  ExecuteBenchmarkTest.shouldExecuteTest = false
}

/**
 * Usage:
 * 1. Create a runnable class that implements BenchMarkerJVM.MyRunnable
 * 2. Assign an instance of that MyRunnable to myRunnable of this class below
 * 3. Set numIterations of this class below to the desired value (recommended to leave at 1), see
 *      thorg://notes/nb7aqcndhxdrxodkdewnj5q/
 * 4. If multiple benchmark executions are desired, consider running
 *      ```sh
 *      thorg.kotlin.run_test_on_this_lib <numIterations>
 *      ```
 * 5. BenchmarkResults will be output to output/benchmark/<MyRunnableClassName>BenchmarkResults.txt
 */
class ExecuteBenchmarkTest :
  DescribeSpec({

    val myRunnable: () -> Unit = {}
    val numIterations = 10

    fun appendResultToFile(
      result: String,
      filepath: String,
    ) {
      val file = java.io.File(filepath)
      file.appendText(result)
    }

    describe("benchmark") {
      it("should execute configurable runnable for number of operations").config(
        enabled = shouldExecuteTest,
        invocations = numIterations,
        threads = 1,
      ) {

        val result = BenchMarkerJVM.benchMark(1, runnable = myRunnable)
        val runnableClassName = myRunnable::class.simpleName

        val thorgRoot = TestEnvVarUtil.getThorgRootDirectoryOrThrow()
        val filePath =
          "$thorgRoot/source/libraries/kotlin-mp/thorgSandbox/" +
            "output/benchmark/${runnableClassName}BenchmarkResults.txt"
        appendResultToFile("$result\n", filePath)

        println("Wrote results to $filePath")
      }
    }
  }) {
  companion object {
    /**
     * Set to false by default so that the benchmark test does not run as part of the normal unit test suite
     * for Thorg. Running the main() function in this file will temporarily set this to true and run the
     * benchmark test.
     */
    var shouldExecuteTest = false
  }
}

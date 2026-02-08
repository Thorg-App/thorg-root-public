package com.asgard

import com.asgard.sandbox.BenchmarkAttemptOfFileParsingToUncacheFiles
import com.asgard.sandbox.SandboxTestEnvHelper
import io.kotest.core.spec.style.DescribeSpec

class BenchmarkAttemptOfFileParsingToUncacheFilesTest :
  DescribeSpec({
    /** I would like to just have this be a main function but running into some
     *  issues running the main() within intellij under libraries.
     *  Hence, since there is a workaround just using the tests to run the benchmarking.*/
    if (SandboxTestEnvHelper.areLongRunningSandboxTestsAllowed()) {
      describe("GIVEN a benchmark test") {
        it("THEN it should run") {
          BenchmarkAttemptOfFileParsingToUncacheFiles.go()
        }
      }
    } else {
      describe("Long tests are not allowed") {
        it("Long tests are not allowed") {
          println("Not running benchmark test")
        }
      }
    }
  })

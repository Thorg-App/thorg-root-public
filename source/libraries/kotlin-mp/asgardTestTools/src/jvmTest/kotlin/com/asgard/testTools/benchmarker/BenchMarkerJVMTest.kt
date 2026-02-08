package com.asgard.testTools.benchmarker

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

class BenchMarkerJVMTest :
  DescribeSpec({
    describe("When Benchmarking") {
      val result =
        BenchMarkerJVM.benchMark(300) {
        }

      it("THEN benchmarking should run") {
        result.shouldBeInstanceOf<BenchmarkResult>()
      }

      it("THEN toString of result should be a single line (to view from Android logs)") {
        val toString = result.toString()
        println(toString)
        toString.split("\n").size shouldBe 1
      }
    }
  })

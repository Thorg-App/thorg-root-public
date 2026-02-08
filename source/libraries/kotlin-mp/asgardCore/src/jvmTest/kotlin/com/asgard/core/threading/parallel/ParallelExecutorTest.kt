package com.asgard.core.threading.parallel

import com.asgard.core.threading.collections.MutableSynchronizedList
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe
import kotlin.time.Duration.Companion.seconds

class ParallelExecutorTest : AsgardDescribeSpec({

  describe("mapInParallelUnorderedCatching") {
    it("WHEN called on items THEN process all items in parallel") {
      val input = (1..100).toList()

      val expected = input.map { it * 2 }

      val actual = input.mapInParallelUnorderedCatching(1.seconds) { item ->
        item * 2
      }.successful.map { it.output }.sortedBy { it }

      actual shouldBe expected
    }
  }

  describe("forEachInParallelUnorderedCatching") {
    it("WHEN called on items THEN process all items in parallel") {
      val input = (1..100).toList()

      val actualResults = MutableSynchronizedList<Int>()

      input.forEachInParallelUnorderedCatching(1.seconds) { item ->
        val result = item * 3

        actualResults.add(result)
      }

      val expected = input.map { it * 3 }.sortedBy { it }
      val actual = actualResults.toList().sortedBy { it }

      actual shouldBe expected
    }

    it("WHEN EVEN numbers fail THEN collect them as failures") {
      val input = (1..10).toList()

      val actual = input.forEachInParallelUnorderedCatching(1.seconds) { item ->
        if (item % 2 == 0) {
          throw IllegalArgumentException("Even number failure: [$item]")
        }
      }

      val expectedSuccessful = input.filter { it % 2 != 0 }
      val expectedFailures = input.filter { it % 2 == 0 }

      actual.successful.size shouldBe expectedSuccessful.size
      actual.unsuccessful.size shouldBe expectedFailures.size

      val failedInputs = actual.unsuccessful.map { it.input }.sortedBy { it }
      failedInputs shouldBe expectedFailures
    }
  }
})



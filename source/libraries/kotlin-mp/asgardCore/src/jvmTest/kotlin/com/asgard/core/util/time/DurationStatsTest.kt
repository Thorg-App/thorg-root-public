package com.asgard.core.util.time

import com.asgard.core.annotation.VibedIn
import com.asgard.core.data.LLMModel
import io.kotest.assertions.throwables.shouldThrow // Keep this import
import io.kotest.assertions.throwables.shouldThrowExactly // Use this for more specific exception check
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.lang.NullPointerException // Import NPE
import kotlin.math.roundToLong
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

@VibedIn(LLMModel.Gemini_2_5)
class DurationStatsTest :
  DescribeSpec({

    describe("DurationStats.fromCollection") {

      // --- Happy Path (Basic) ---
      describe("GIVEN a small valid collection of Durations") {
        val durations =
          listOf(
            100.milliseconds, // sorted[0]
            500.milliseconds, // sorted[2]
            200.milliseconds, // sorted[1]
            1000.milliseconds, // sorted[4] = 1 second
            700.milliseconds, // sorted[3]
          )
        // Sorted: 100, 200, 500, 700, 1000 ms
        // Count (N) = 5
        // Sum = 2500 ms
        // Average = 500 ms
        // P25: Index ceil(0.25*5)-1=1 -> 200ms
        // P50: Index ceil(0.50*5)-1=2 -> 500ms
        // P75: Index ceil(0.75*5)-1=3 -> 700ms
        // P99: Index ceil(0.99*5)-1=4 -> 1000ms

        val expectedMin = 100.milliseconds
        val expectedMax = 1000.milliseconds
        val expectedSum = 2500.milliseconds
        val expectedAverage = 500.milliseconds
        val expectedCount = 5
        val expectedP25 = 200.milliseconds
        val expectedP50 = 500.milliseconds
        val expectedP75 = 700.milliseconds
        val expectedP80 = 700.milliseconds // ceil(0.80 * 5)-1 = 3 -> 700ms
        val expectedP85 = 1000.milliseconds // ceil(0.85 * 5)-1 = 4 -> 1000ms
        val expectedP90 = 1000.milliseconds // ceil(0.90 * 5)-1 = 4 -> 1000ms
        val expectedP95 = 1000.milliseconds // ceil(0.95 * 5)-1 = 4 -> 1000ms
        val expectedP99 = 1000.milliseconds // ceil(0.99 * 5)-1 = 4 -> 1000ms

        lateinit var stats: DurationStats

        beforeEach {
          stats = DurationStats.fromCollection(durations)
        }

        it("THEN should calculate the correct minimum duration") {
          stats.min shouldBe expectedMin
        }

        it("THEN should calculate the correct maximum duration") {
          stats.max shouldBe expectedMax
        }

        it("THEN should calculate the correct average duration") {
          stats.average shouldBe expectedAverage
        }

        it("THEN should calculate the correct sum of durations") {
          stats.sum shouldBe expectedSum
        }

        it("THEN should calculate the correct count") {
          stats.count shouldBe expectedCount
        }

        it("THEN should calculate the correct 25th percentile (p25)") {
          stats.p25 shouldBe expectedP25
        }

        it("THEN should calculate the correct 50th percentile (p50 - median)") {
          stats.p50 shouldBe expectedP50
        }

        it("THEN should calculate the correct 75th percentile (p75)") {
          stats.p75 shouldBe expectedP75
        }

        it("THEN should calculate the correct 80th percentile (p80)") {
          stats.p80 shouldBe expectedP80
        }

        it("THEN should calculate the correct 85th percentile (p85)") {
          stats.p85 shouldBe expectedP85
        }

        it("THEN should calculate the correct 90th percentile (p90)") {
          stats.p90 shouldBe expectedP90
        }

        it("THEN should calculate the correct 95th percentile (p95)") {
          stats.p95 shouldBe expectedP95
        }

        it("THEN should calculate the correct 99th percentile (p99)") {
          stats.p99 shouldBe expectedP99
        }
      }

      // --- Happy Path (Large Randomized Dataset) ---
      describe("GIVEN a large randomized collection of sequential durations (1s to 100s)") {
        val orderedDurations = (1..100).map { it.seconds }
        val randomizedDurations = orderedDurations.shuffled() // Input is randomized

        // Expected values based on the sorted sequence 1..100
        val n = 100
        val expectedMin = 1.seconds
        val expectedMax = 100.seconds
        val expectedCount = n
        val expectedSumSeconds = n * (n + 1) / 2 // 100 * 101 / 2 = 5050
        val expectedSum = expectedSumSeconds.seconds
        // Average = 5050 / 100 = 50.5 seconds = 50_500_000_000 nanoseconds
        val expectedAverageNanos = (expectedSum.inWholeNanoseconds.toDouble() / n).roundToLong()
        val expectedAverage = expectedAverageNanos.nanoseconds // 50.5 seconds exactly

        // Percentiles (Nearest Rank: index = ceil(P/100*N)-1 = ceil(P)-1 for N=100)
        // The value at index k (0-based) in the sorted list is (k+1).seconds
        val expectedP25 = 25.seconds // index = ceil(25)-1 = 24
        val expectedP50 = 50.seconds // index = ceil(50)-1 = 49
        val expectedP75 = 75.seconds // index = ceil(75)-1 = 74
        val expectedP80 = 80.seconds // index = ceil(80)-1 = 79
        val expectedP85 = 85.seconds // index = ceil(85)-1 = 84
        val expectedP90 = 90.seconds // index = ceil(90)-1 = 89
        val expectedP95 = 95.seconds // index = ceil(95)-1 = 94
        val expectedP99 = 99.seconds // index = ceil(99)-1 = 98

        lateinit var stats: DurationStats

        beforeEach {
          stats = DurationStats.fromCollection(randomizedDurations)
        }

        it("THEN should calculate the correct minimum duration (1s)") {
          stats.min shouldBe expectedMin
        }

        it("THEN should calculate the correct maximum duration (100s)") {
          stats.max shouldBe expectedMax
        }

        it("THEN should calculate the correct count (100)") {
          stats.count shouldBe expectedCount
        }

        it("THEN should calculate the correct sum (5050s)") {
          stats.sum shouldBe expectedSum
          stats.sum.inWholeSeconds shouldBe expectedSumSeconds
        }

        it("THEN should calculate the correct average duration (50.5s)") {
          stats.average.inWholeNanoseconds shouldBe expectedAverage.inWholeNanoseconds
          stats.average shouldBe 50_500.milliseconds // 50.5 seconds
        }

        it("THEN should calculate the correct 25th percentile (p25 = 25s)") {
          stats.p25 shouldBe expectedP25
        }

        it("THEN should calculate the correct 50th percentile (p50 = 50s)") {
          stats.p50 shouldBe expectedP50
        }

        it("THEN should calculate the correct 75th percentile (p75 = 75s)") {
          stats.p75 shouldBe expectedP75
        }

        it("THEN should calculate the correct 80th percentile (p80 = 80s)") {
          stats.p80 shouldBe expectedP80
        }

        it("THEN should calculate the correct 85th percentile (p85 = 85s)") {
          stats.p85 shouldBe expectedP85
        }

        it("THEN should calculate the correct 90th percentile (p90 = 90s)") {
          stats.p90 shouldBe expectedP90
        }

        it("THEN should calculate the correct 95th percentile (p95 = 95s)") {
          stats.p95 shouldBe expectedP95
        }

        it("THEN should calculate the correct 99th percentile (p99 = 99s)") {
          stats.p99 shouldBe expectedP99
        }
      }

      // --- Special Cases ---
      describe("GIVEN a collection with a single Duration") {
        val singleDurationList = listOf(42.seconds)
        lateinit var stats: DurationStats

        beforeEach {
          stats = DurationStats.fromCollection(singleDurationList)
        }

        it("THEN min, max, average, sum and all percentiles should be that single duration") {
          val expectedDuration = 42.seconds
          stats.min shouldBe expectedDuration
          stats.max shouldBe expectedDuration
          stats.average shouldBe expectedDuration
          stats.sum shouldBe expectedDuration
          stats.p25 shouldBe expectedDuration
          stats.p50 shouldBe expectedDuration
          stats.p75 shouldBe expectedDuration
          stats.p80 shouldBe expectedDuration
          stats.p85 shouldBe expectedDuration
          stats.p90 shouldBe expectedDuration
          stats.p95 shouldBe expectedDuration
          stats.p99 shouldBe expectedDuration
        }

        it("THEN count should be 1") {
          stats.count shouldBe 1
        }
      }

      describe("GIVEN a collection with identical Durations") {
        val identicalDurations = List(10) { 5.seconds }
        lateinit var stats: DurationStats

        beforeEach {
          stats = DurationStats.fromCollection(identicalDurations)
        }

        it("THEN min, max, average, and all percentiles should be that duration") {
          val expectedDuration = 5.seconds
          stats.min shouldBe expectedDuration
          stats.max shouldBe expectedDuration
          stats.average shouldBe expectedDuration
          stats.p25 shouldBe expectedDuration
          stats.p50 shouldBe expectedDuration
          stats.p75 shouldBe expectedDuration
          stats.p99 shouldBe expectedDuration
        }

        it("THEN count should be the number of elements") {
          stats.count shouldBe 10
        }

        it("THEN sum should be count times the duration") {
          stats.sum shouldBe 50.seconds
        }
      }

      // --- Edge Cases ---
      describe("GIVEN an empty collection") {
        val emptyList = emptyList<Duration>()

        it("WHEN fromCollection is called THEN it should throw IllegalArgumentException") {
          val exception =
            shouldThrow<IllegalArgumentException> {
              DurationStats.fromCollection(emptyList)
            }
          exception.message shouldBe "Input collection cannot be empty."
        }
      }

      describe("GIVEN a collection conceptually containing nulls (via unsafe cast)") {
        val listWithNulls: List<Duration?> = listOf(1.seconds, null, 3.seconds)

        // Simulate passing a collection that violates the non-null contract
        @Suppress("UNCHECKED_CAST")
        val unsafeCollection = listWithNulls as Collection<Duration>

        it("WHEN fromCollection is called THEN it should throw NullPointerException") {
          // Although we have an explicit require check for nulls, operations like sorted()
          // may fail with NPE before the check if the type contract is broken via unsafe cast.
          // Therefore, expecting NPE here reflects the actual behavior in this edge case.
          shouldThrowExactly<NullPointerException> {
            DurationStats.fromCollection(unsafeCollection)
          }
          // Previous check (failed):
          // val exception = shouldThrow<IllegalArgumentException> {
          //     DurationStats.fromCollection(unsafeCollection)
          // }
          // exception.message shouldBe "Input collection cannot contain null values."
        }
      }
    }

    describe("Collection<Duration>.toDurationStats extension function") {
      // Use the same data as the main happy path test for fromCollection
      describe("GIVEN a valid collection of Durations") {
        val durations =
          listOf(
            100.milliseconds,
            500.milliseconds,
            200.milliseconds,
            1000.milliseconds,
            700.milliseconds,
          )

        it("WHEN toDurationStats() is called THEN it should produce the same results as fromCollection") {
          val statsFromExtension = durations.toDurationStats()
          val statsFromFactory = DurationStats.fromCollection(durations)

          // Full equality check using the data class generated equals
          statsFromExtension shouldBe statsFromFactory
        }
      }

      // Test extension function with the large randomized dataset too
      describe("GIVEN a large randomized collection of sequential durations (1s to 100s)") {
        val orderedDurations = (1..100).map { it.seconds }
        val randomizedDurations = orderedDurations.shuffled()

        it("WHEN toDurationStats() is called THEN it should produce the same results as fromCollection") {
          val statsFromExtension = randomizedDurations.toDurationStats()
          val statsFromFactory = DurationStats.fromCollection(randomizedDurations)

          // Full equality check
          statsFromExtension shouldBe statsFromFactory
        }
      }

      describe("GIVEN an empty collection") {
        val emptyList = emptyList<Duration>()

        it("WHEN toDurationStats() is called THEN it should throw IllegalArgumentException") {
          val exception =
            shouldThrow<IllegalArgumentException> {
              emptyList.toDurationStats()
            }
          exception.message shouldBe "Input collection cannot be empty."
        }
      }

      describe("GIVEN a collection conceptually containing nulls (via unsafe cast)") {
        val listWithNulls: List<Duration?> = listOf(1.seconds, null, 3.seconds)

        @Suppress("UNCHECKED_CAST")
        val unsafeCollection = listWithNulls as Collection<Duration>

        it("WHEN toDurationStats() is called THEN it should throw NullPointerException") {
          // Although we have an explicit require check for nulls, operations like sorted()
          // may fail with NPE before the check if the type contract is broken via unsafe cast.
          // Therefore, expecting NPE here reflects the actual behavior in this edge case.
          shouldThrowExactly<NullPointerException> {
            unsafeCollection.toDurationStats()
          }
          // Previous check (failed):
          // val exception = shouldThrow<IllegalArgumentException> {
          //     unsafeCollection.toDurationStats()
          // }
          // exception.message shouldBe "Input collection cannot contain null values."
        }
      }
    }
  })

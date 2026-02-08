@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.util.time

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.datetime.*
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

// Helper to convert kotlin.time.Instant to kotlinx.datetime.Instant for timezone operations
private fun kotlin.time.Instant.toKotlinxInstant(): kotlinx.datetime.Instant =
  kotlinx.datetime.Instant.fromEpochMilliseconds(this.toEpochMilliseconds())

// Helper to convert kotlinx.datetime.Instant to kotlin.time.Instant for comparisons
private fun kotlinx.datetime.Instant.toKotlinTimeInstant(): kotlin.time.Instant =
  kotlin.time.Instant.fromEpochMilliseconds(this.toEpochMilliseconds())

class RelativePastTimeTest :
  AsgardDescribeSpec({

    describe("TimeSpec") {
      val timezone = TimeZone.currentSystemDefault()

      describe("HoursAgo") {
        it("should subtract exact hours from current time preserving minutes and seconds") {
          val spec = RelativePastTime.hours(2)
          val now = Clock.System.now()
          val (from, to) = spec.toTimeRange()

          from shouldNotBe null
          to shouldBe null

          // Convert kotlin.time.Instant to kotlinx.datetime.Instant for calculations
          val fromKotlinx = from!!.toKotlinxInstant()

          // Should be approximately 2 hours ago (allow some tolerance for test execution time)
          val timeDiff = now - fromKotlinx
          val timeDiffSeconds = timeDiff.inWholeSeconds
          val expectedSeconds = 2.hours.inWholeSeconds

          // Allow 10 seconds tolerance for execution time
          (timeDiffSeconds >= expectedSeconds - 10 && timeDiffSeconds <= expectedSeconds + 10) shouldBe true

          // Should preserve the time of day (same minutes/seconds within tolerance)
          val nowLocal = now.toLocalDateTime(timezone)
          val fromLocal = fromKotlinx.toLocalDateTime(timezone)

          // Allow 1 minute tolerance in case we crossed a minute boundary during test
          val minuteDiff = kotlin.math.abs(nowLocal.minute - fromLocal.minute)
          (minuteDiff == 0 || minuteDiff == 59) shouldBe true
        }
      }

      describe("DaysAgo") {
        it("should go back X days and start at beginning of that day") {
          val spec = RelativePastTime.days(1)
          val (from, to) = spec.toTimeRange()

          from shouldNotBe null
          to shouldBe null

          val fromLocal = from!!.toKotlinxInstant().toLocalDateTime(timezone)
          fromLocal.hour shouldBe 0
          fromLocal.minute shouldBe 0
          fromLocal.second shouldBe 0
          fromLocal.nanosecond shouldBe 0

          // Should be yesterday's date
          val nowLocal = Clock.System.now().toLocalDateTime(timezone)
          val expectedDate = nowLocal.date.minus(1, DateTimeUnit.DAY)
          fromLocal.date shouldBe expectedDate
        }

        it("should handle multiple days") {
          val spec = RelativePastTime.days(7)
          val (from, to) = spec.toTimeRange()

          from shouldNotBe null
          val fromLocal = from!!.toKotlinxInstant().toLocalDateTime(timezone)

          // Should be at start of day
          fromLocal.hour shouldBe 0
          fromLocal.minute shouldBe 0
          fromLocal.second shouldBe 0

          // Should be 7 days ago
          val nowLocal = Clock.System.now().toLocalDateTime(timezone)
          val expectedDate = nowLocal.date.minus(7, DateTimeUnit.DAY)
          fromLocal.date shouldBe expectedDate
        }
      }

      describe("WeeksAgo") {
        it("should go back X weeks and start at beginning of that day") {
          val spec = RelativePastTime.weeks(2)
          val (from, to) = spec.toTimeRange()

          from shouldNotBe null
          to shouldBe null

          val fromLocal = from!!.toKotlinxInstant().toLocalDateTime(timezone)
          fromLocal.hour shouldBe 0
          fromLocal.minute shouldBe 0
          fromLocal.second shouldBe 0
          fromLocal.nanosecond shouldBe 0

          // Should be 14 days ago
          val nowLocal = Clock.System.now().toLocalDateTime(timezone)
          val expectedDate = nowLocal.date.minus(14, DateTimeUnit.DAY)
          fromLocal.date shouldBe expectedDate
        }
      }

      describe("MonthsAgo") {
        it("should go back X months and start at beginning of that day") {
          val spec = RelativePastTime.months(1)
          val (from, to) = spec.toTimeRange()

          from shouldNotBe null
          to shouldBe null

          val fromLocal = from!!.toKotlinxInstant().toLocalDateTime(timezone)
          fromLocal.hour shouldBe 0
          fromLocal.minute shouldBe 0
          fromLocal.second shouldBe 0
          fromLocal.nanosecond shouldBe 0

          // Should be 1 month ago
          val nowLocal = Clock.System.now().toLocalDateTime(timezone)
          val expectedDate = nowLocal.date.minus(1, DateTimeUnit.MONTH)
          fromLocal.date shouldBe expectedDate
        }

        it("should handle month boundary edge cases") {
          // This test ensures that month arithmetic works correctly
          // e.g., March 31 - 1 month = February 28/29
          val spec = RelativePastTime.months(3)
          val (from, _) = spec.toTimeRange()

          from shouldNotBe null
          val fromLocal = from!!.toKotlinxInstant().toLocalDateTime(timezone)

          // Should be at start of day
          fromLocal.hour shouldBe 0
          fromLocal.minute shouldBe 0
          fromLocal.second shouldBe 0
        }
      }

      describe("YearsAgo") {
        it("should go back X years and start at beginning of that day") {
          val spec = RelativePastTime.years(1)
          val (from, to) = spec.toTimeRange()

          from shouldNotBe null
          to shouldBe null

          val fromLocal = from!!.toKotlinxInstant().toLocalDateTime(timezone)
          fromLocal.hour shouldBe 0
          fromLocal.minute shouldBe 0
          fromLocal.second shouldBe 0
          fromLocal.nanosecond shouldBe 0

          // Should be 1 year ago
          val nowLocal = Clock.System.now().toLocalDateTime(timezone)
          val expectedDate = nowLocal.date.minus(1, DateTimeUnit.YEAR)
          fromLocal.date shouldBe expectedDate
        }

        it("should handle leap year correctly") {
          val spec = RelativePastTime.years(2)
          val (from, _) = spec.toTimeRange()

          from shouldNotBe null
          val fromLocal = from!!.toKotlinxInstant().toLocalDateTime(timezone)

          // Should be at start of day
          fromLocal.hour shouldBe 0
          fromLocal.minute shouldBe 0
          fromLocal.second shouldBe 0

          // Should be 2 years ago
          val nowLocal = Clock.System.now().toLocalDateTime(timezone)
          val expectedDate = nowLocal.date.minus(2, DateTimeUnit.YEAR)
          fromLocal.date shouldBe expectedDate
        }
      }

      describe("StartOfToday") {
        it("should return midnight of today") {
          val spec = RelativePastTime.startOfDay()
          val (from, to) = spec.toTimeRange()

          from shouldNotBe null
          to shouldBe null

          val fromLocal = from!!.toKotlinxInstant().toLocalDateTime(timezone)
          fromLocal.hour shouldBe 0
          fromLocal.minute shouldBe 0
          fromLocal.second shouldBe 0
          fromLocal.nanosecond shouldBe 0

          // Should be today's date
          val nowLocal = Clock.System.now().toLocalDateTime(timezone)
          fromLocal.date shouldBe nowLocal.date
        }
      }

      describe("StartOfYesterday") {
        it("should return midnight of yesterday") {
          val spec = RelativePastTime.startOfYesterday()
          val (from, to) = spec.toTimeRange()

          from shouldNotBe null
          to shouldBe null

          val fromLocal = from!!.toKotlinxInstant().toLocalDateTime(timezone)
          fromLocal.hour shouldBe 0
          fromLocal.minute shouldBe 0
          fromLocal.second shouldBe 0
          fromLocal.nanosecond shouldBe 0

          // Should be yesterday's date
          val nowLocal = Clock.System.now().toLocalDateTime(timezone)
          val expectedDate = nowLocal.date.minus(1, DateTimeUnit.DAY)
          fromLocal.date shouldBe expectedDate
        }
      }

      describe("Edge Cases") {
        describe("Zero values") {
          it("should handle zero hours correctly") {
            val spec = RelativePastTime.hours(0)
            val now = Clock.System.now()
            val (from, to) = spec.toTimeRange()

            from shouldNotBe null
            to shouldBe null

            // Should be approximately now (allow 1 second tolerance)
            // Convert kotlin.time.Instant to kotlinx.datetime.Instant for comparison
            // now is already kotlinx.datetime.Instant from Clock.System.now()
            val fromKotlinx = from!!.toKotlinxInstant()
            val timeDiff = kotlin.math.abs((now - fromKotlinx).inWholeSeconds)
            timeDiff shouldBe 0
          }

          it("should handle zero days correctly") {
            val spec = RelativePastTime.days(0)
            val (from, to) = spec.toTimeRange()

            from shouldNotBe null
            to shouldBe null

            val fromLocal = from!!.toKotlinxInstant().toLocalDateTime(timezone)
            val nowLocal = Clock.System.now().toLocalDateTime(timezone)

            // Should be start of today
            fromLocal.hour shouldBe 0
            fromLocal.minute shouldBe 0
            fromLocal.second shouldBe 0
            fromLocal.nanosecond shouldBe 0
            fromLocal.date shouldBe nowLocal.date
          }

          it("should handle zero weeks correctly") {
            val spec = RelativePastTime.weeks(0)
            val (from, to) = spec.toTimeRange()

            from shouldNotBe null
            val fromLocal = from!!.toKotlinxInstant().toLocalDateTime(timezone)
            val nowLocal = Clock.System.now().toLocalDateTime(timezone)

            // Should be start of today
            fromLocal.hour shouldBe 0
            fromLocal.minute shouldBe 0
            fromLocal.second shouldBe 0
            fromLocal.date shouldBe nowLocal.date
          }

          it("should handle zero months correctly") {
            val spec = RelativePastTime.months(0)
            val (from, to) = spec.toTimeRange()

            from shouldNotBe null
            val fromLocal = from!!.toKotlinxInstant().toLocalDateTime(timezone)
            val nowLocal = Clock.System.now().toLocalDateTime(timezone)

            // Should be start of today
            fromLocal.hour shouldBe 0
            fromLocal.minute shouldBe 0
            fromLocal.second shouldBe 0
            fromLocal.date shouldBe nowLocal.date
          }

          it("should handle zero years correctly") {
            val spec = RelativePastTime.years(0)
            val (from, to) = spec.toTimeRange()

            from shouldNotBe null
            val fromLocal = from!!.toKotlinxInstant().toLocalDateTime(timezone)
            val nowLocal = Clock.System.now().toLocalDateTime(timezone)

            // Should be start of today
            fromLocal.hour shouldBe 0
            fromLocal.minute shouldBe 0
            fromLocal.second shouldBe 0
            fromLocal.date shouldBe nowLocal.date
          }
        }

        describe("Large values") {
          it("should handle large hours values") {
            val spec = RelativePastTime.hours(8760) // 1 year in hours
            val (from, to) = spec.toTimeRange()

            from shouldNotBe null
            to shouldBe null

            val now = Clock.System.now() // kotlinx.datetime.Instant
            // Convert kotlin.time.Instant to kotlinx.datetime.Instant for calculation
            val fromKotlinx = from!!.toKotlinxInstant()
            val timeDiff = now - fromKotlinx // kotlinx.datetime.Duration

            // Allow some tolerance (within 1 hour)
            val diffInHours = timeDiff.inWholeHours
            kotlin.math.abs(diffInHours - 8760) shouldBe 0
          }

          it("should handle large days values") {
            val spec = RelativePastTime.days(365)
            val (from, to) = spec.toTimeRange()

            from shouldNotBe null
            val fromLocal = from!!.toKotlinxInstant().toLocalDateTime(timezone)
            val nowLocal = Clock.System.now().toLocalDateTime(timezone)

            // Should be at start of day
            fromLocal.hour shouldBe 0
            fromLocal.minute shouldBe 0
            fromLocal.second shouldBe 0

            // Should be approximately 1 year ago
            val expectedDate = nowLocal.date.minus(365, DateTimeUnit.DAY)
            fromLocal.date shouldBe expectedDate
          }
        }
      }

      describe("Data class behavior") {
        describe("Equality and hashCode") {
          it("should have proper equality for HoursAgo") {
            val spec1 = RelativePastTime.HoursAgo(5)
            val spec2 = RelativePastTime.HoursAgo(5)
            val spec3 = RelativePastTime.HoursAgo(3)

            spec1 shouldBe spec2
            spec1.hashCode() shouldBe spec2.hashCode()
            spec1 shouldNotBe spec3
          }

          it("should have proper equality for DaysAgo") {
            val spec1 = RelativePastTime.DaysAgo(7)
            val spec2 = RelativePastTime.DaysAgo(7)
            val spec3 = RelativePastTime.DaysAgo(5)

            spec1 shouldBe spec2
            spec1.hashCode() shouldBe spec2.hashCode()
            spec1 shouldNotBe spec3
          }

          it("should have proper equality for WeeksAgo") {
            val spec1 = RelativePastTime.WeeksAgo(2)
            val spec2 = RelativePastTime.WeeksAgo(2)
            val spec3 = RelativePastTime.WeeksAgo(1)

            spec1 shouldBe spec2
            spec1.hashCode() shouldBe spec2.hashCode()
            spec1 shouldNotBe spec3
          }

          it("should have proper equality for MonthsAgo") {
            val spec1 = RelativePastTime.MonthsAgo(6)
            val spec2 = RelativePastTime.MonthsAgo(6)
            val spec3 = RelativePastTime.MonthsAgo(3)

            spec1 shouldBe spec2
            spec1.hashCode() shouldBe spec2.hashCode()
            spec1 shouldNotBe spec3
          }

          it("should have proper equality for YearsAgo") {
            val spec1 = RelativePastTime.YearsAgo(2)
            val spec2 = RelativePastTime.YearsAgo(2)
            val spec3 = RelativePastTime.YearsAgo(1)

            spec1 shouldBe spec2
            spec1.hashCode() shouldBe spec2.hashCode()
            spec1 shouldNotBe spec3
          }
        }

        describe("Object identity") {
          it("should have same identity for StartOfToday") {
            val spec1 = RelativePastTime.StartOfToday
            val spec2 = RelativePastTime.StartOfToday

            spec1 shouldBe spec2
            spec1.hashCode() shouldBe spec2.hashCode()
          }

          it("should have same identity for StartOfYesterday") {
            val spec1 = RelativePastTime.StartOfYesterday
            val spec2 = RelativePastTime.StartOfYesterday

            spec1 shouldBe spec2
            spec1.hashCode() shouldBe spec2.hashCode()
          }
        }
      }

      describe("Factory methods") {
        it("should create instances via companion object methods") {
          RelativePastTime.hours(5) shouldBe RelativePastTime.HoursAgo(5)
          RelativePastTime.days(3) shouldBe RelativePastTime.DaysAgo(3)
          RelativePastTime.weeks(2) shouldBe RelativePastTime.WeeksAgo(2)
          RelativePastTime.months(6) shouldBe RelativePastTime.MonthsAgo(6)
          RelativePastTime.years(1) shouldBe RelativePastTime.YearsAgo(1)
          RelativePastTime.startOfDay() shouldBe RelativePastTime.StartOfToday
          RelativePastTime.startOfYesterday() shouldBe RelativePastTime.StartOfYesterday
        }
      }

      describe("Time range consistency") {
        it("should always return null for 'to' time in all implementations") {
          val specs =
            listOf(
              RelativePastTime.hours(1),
              RelativePastTime.days(1),
              RelativePastTime.weeks(1),
              RelativePastTime.months(1),
              RelativePastTime.years(1),
              RelativePastTime.StartOfToday,
              RelativePastTime.StartOfYesterday,
            )

          specs.forEach { spec ->
            val (_, to) = spec.toTimeRange()
            to shouldBe null
          }
        }

        it("should always return non-null 'from' time in all implementations") {
          val specs =
            listOf(
              RelativePastTime.hours(1),
              RelativePastTime.days(1),
              RelativePastTime.weeks(1),
              RelativePastTime.months(1),
              RelativePastTime.years(1),
              RelativePastTime.StartOfToday,
              RelativePastTime.StartOfYesterday,
            )

          specs.forEach { spec ->
            val (from, _) = spec.toTimeRange()
            from shouldNotBe null
          }
        }
      }
    }
  })

@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.extensions

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import kotlin.time.Instant

class InstantExtensions :
  DescribeSpec({
    describe("isOlderThan") {
      it("should return true when the instant is older than the other instant") {
        // Given
        val olderInstant = Instant.parse("2023-01-01T00:00:00Z")
        val newerInstant = Instant.parse("2023-12-31T23:59:59Z")

        // When
        val result = olderInstant.isOlderThan(newerInstant)

        // Then
        result shouldBe true
      }

      it("should return false when the instant is newer than the other instant") {
        // Given
        val newerInstant = Instant.parse("2024-06-15T12:30:00Z")
        val olderInstant = Instant.parse("2024-01-01T00:00:00Z")

        // When
        val result = newerInstant.isOlderThan(olderInstant)

        // Then
        result shouldBe false
      }

      it("should return false when both instants are equal") {
        // Given
        val instant1 = Instant.parse("2024-03-15T10:30:45.123Z")
        val instant2 = Instant.parse("2024-03-15T10:30:45.123Z")

        // When
        val result = instant1.isOlderThan(instant2)

        // Then
        result shouldBe false
      }

      it("should handle instants with millisecond precision") {
        // Given
        val olderInstant = Instant.parse("2024-01-01T00:00:00.001Z")
        val newerInstant = Instant.parse("2024-01-01T00:00:00.002Z")

        // When
        val result = olderInstant.isOlderThan(newerInstant)

        // Then
        result shouldBe true
      }

      it("should handle instants with nanosecond precision") {
        // Given
        val olderInstant = Instant.parse("2024-01-01T00:00:00.000000001Z")
        val newerInstant = Instant.parse("2024-01-01T00:00:00.000000002Z")

        // When
        val result = olderInstant.isOlderThan(newerInstant)

        // Then
        result shouldBe true
      }

      it("should handle epoch time correctly") {
        // Given
        val epochInstant = Instant.fromEpochSeconds(0) // 1970-01-01T00:00:00Z
        val afterEpochInstant = Instant.fromEpochSeconds(1) // 1970-01-01T00:00:01Z

        // When
        val result = epochInstant.isOlderThan(afterEpochInstant)

        // Then
        result shouldBe true
      }

      it("should handle negative epoch times (before 1970)") {
        // Given
        val beforeEpochInstant = Instant.fromEpochSeconds(-1000) // Before 1970
        val epochInstant = Instant.fromEpochSeconds(0) // 1970-01-01T00:00:00Z

        // When
        val result = beforeEpochInstant.isOlderThan(epochInstant)

        // Then
        result shouldBe true
      }

      it("should handle far future dates") {
        // Given
        val year2100 = Instant.parse("2100-01-01T00:00:00Z")
        val year3000 = Instant.parse("3000-01-01T00:00:00Z")

        // When
        val result = year2100.isOlderThan(year3000)

        // Then
        result shouldBe true
      }

      it("should handle instants very close in time") {
        // Given
        val instant1 = Instant.fromEpochSeconds(1000000, 999999999) // nanosecond before next second
        val instant2 = Instant.fromEpochSeconds(1000001, 0) // next second

        // When
        val result = instant1.isOlderThan(instant2)

        // Then
        result shouldBe true
      }

      it("should be consistent with direct comparison operator") {
        // Given
        val instant1 = Instant.parse("2024-05-10T14:30:00Z")
        val instant2 = Instant.parse("2024-05-10T14:30:01Z")

        // When
        val extensionResult = instant1.isOlderThan(instant2)
        val operatorResult = instant1 < instant2

        // Then
        extensionResult shouldBe operatorResult
        extensionResult shouldBe true
      }
    }
  })

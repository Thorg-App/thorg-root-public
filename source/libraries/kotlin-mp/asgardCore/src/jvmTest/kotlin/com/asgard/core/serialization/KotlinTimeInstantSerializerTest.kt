@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.serialization

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.time.Instant

class KotlinTimeInstantSerializerTest :
  AsgardDescribeSpec({

    @Serializable
    data class TestData(
      @Serializable(with = KotlinTimeInstantSerializer::class)
      val timestamp: Instant,
    )

    describe("serialization") {
      it("serializes epoch instant to ISO-8601 string") {
        val instant = Instant.fromEpochSeconds(0)
        val testData = TestData(instant)
        val json = Json.encodeToString(testData)

        json shouldBe """{"timestamp":"1970-01-01T00:00:00Z"}"""
      }

      it("serializes instant with positive offset to ISO-8601 string") {
        val instant = Instant.fromEpochSeconds(720) // 12 minutes after epoch
        val testData = TestData(instant)
        val json = Json.encodeToString(testData)

        json shouldBe """{"timestamp":"1970-01-01T00:12:00Z"}"""
      }

      it("serializes instant with nanoseconds") {
        val instant = Instant.fromEpochSeconds(1, 123456789)
        val testData = TestData(instant)
        val json = Json.encodeToString(testData)

        json shouldBe """{"timestamp":"1970-01-01T00:00:01.123456789Z"}"""
      }

      it("serializes recent timestamp") {
        val instant = Instant.fromEpochSeconds(1700000000) // Nov 2023
        val testData = TestData(instant)
        val json = Json.encodeToString(testData)

        json shouldBe """{"timestamp":"2023-11-14T22:13:20Z"}"""
      }
    }

    describe("deserialization") {
      it("deserializes epoch ISO-8601 string to instant") {
        val json = """{"timestamp":"1970-01-01T00:00:00Z"}"""
        val testData = Json.decodeFromString<TestData>(json)

        testData.timestamp shouldBe Instant.fromEpochSeconds(0)
      }

      it("deserializes ISO-8601 string with positive offset to instant") {
        val json = """{"timestamp":"1970-01-01T00:12:00Z"}"""
        val testData = Json.decodeFromString<TestData>(json)

        testData.timestamp shouldBe Instant.fromEpochSeconds(720)
      }

      it("deserializes ISO-8601 string with nanoseconds") {
        val json = """{"timestamp":"1970-01-01T00:00:01.123456789Z"}"""
        val testData = Json.decodeFromString<TestData>(json)

        testData.timestamp shouldBe Instant.fromEpochSeconds(1, 123456789)
      }

      it("deserializes recent timestamp") {
        val json = """{"timestamp":"2023-11-14T22:13:20Z"}"""
        val testData = Json.decodeFromString<TestData>(json)

        testData.timestamp shouldBe Instant.fromEpochSeconds(1700000000)
      }
    }

    describe("round-trip serialization") {
      it("preserves instant through serialization and deserialization") {
        val original = Instant.fromEpochSeconds(1234567890, 987654321)
        val testData = TestData(original)

        val json = Json.encodeToString(testData)
        val deserialized = Json.decodeFromString<TestData>(json)

        deserialized.timestamp shouldBe original
      }

      it("preserves epoch instant through round-trip") {
        val original = Instant.fromEpochSeconds(0)
        val testData = TestData(original)

        val json = Json.encodeToString(testData)
        val deserialized = Json.decodeFromString<TestData>(json)

        deserialized.timestamp shouldBe original
      }
    }
  })

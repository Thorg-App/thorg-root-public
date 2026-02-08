package com.asgardjvm.core

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import java.time.Instant

data class ClassWithInstant(
  val instant: Instant,
)

data class ClassWithString(
  val string: String,
)

class AsgardJsonTest :
  DescribeSpec({
    describe("toJson") {
      it("WHEN string should return a json string") {
        AsgardJson.toJson("hello") shouldBe "\"hello\""
      }

      it("WHEN class with string should return a json string, and able to deserialize") {
        val original = ClassWithString("hello")
        val toJson = AsgardJson.toJson(original)
        toJson shouldBe "{\"string\":\"hello\"}"

        val fromJson = AsgardJson.fromJson(toJson, ClassWithString::class.java)
        fromJson shouldBe original
      }

      it("WHEN has instant then use ISO8601 format") {
        AsgardJson.toJson(Instant.parse("2021-10-10T10:10:10Z")) shouldBe "\"2021-10-10T10:10:10Z\""
      }

      it("WHEN class has instance able to serialize and deserialize") {
        val classWithInstant = ClassWithInstant(Instant.parse("2021-10-10T10:10:10Z"))
        val json = AsgardJson.toJson(classWithInstant)
        json shouldBe "{\"instant\":\"2021-10-10T10:10:10Z\"}"
        val deserialized = AsgardJson.fromJson(json, ClassWithInstant::class.java)
        deserialized shouldBe classWithInstant
      }

      it("WHEN extra field in JSON then throw") {
        val json = "{\"instant\":\"2021-10-10T10:10:10Z\", \"extraField\": \"extra\"}"
        val exception =
          shouldThrow<Exception> {
            AsgardJson.fromJson(json, ClassWithInstant::class.java)
          }
        exception.message shouldContain "Unrecognized field \"extraField\""
      }
    }

    describe("toPrettyJson") {
      it("WHEN simple object node THEN returns formatted JSON with proper indentation") {
        val jsonStr = "{\"name\":\"test\",\"value\":123}"
        val objectNode = AsgardJson.readAsJsonObjectNode(jsonStr)

        val prettyJson = AsgardJson.toPrettyJson(objectNode)

        val expected = """{
  "name": "test",
  "value": 123
}"""
        prettyJson shouldBe expected
      }

      it("WHEN nested object node THEN returns properly indented JSON with nested structure") {
        val jsonStr = "{\"person\":{\"name\":\"John\",\"age\":30},\"address\":{\"city\":\"New York\",\"zip\":\"10001\"}}"
        val objectNode = AsgardJson.readAsJsonObjectNode(jsonStr)

        val prettyJson = AsgardJson.toPrettyJson(objectNode)

        val expected = """{
  "person": {
    "name": "John",
    "age": 30
  },
  "address": {
    "city": "New York",
    "zip": "10001"
  }
}"""
        prettyJson shouldBe expected
      }

      it("WHEN object with array THEN formats array with proper indentation") {
        val jsonStr = "{\"name\":\"test\",\"values\":[1,2,3,4]}"
        val objectNode = AsgardJson.readAsJsonObjectNode(jsonStr)

        val prettyJson = AsgardJson.toPrettyJson(objectNode)

        val expected = """{
  "name": "test",
  "values": [
    1,
    2,
    3,
    4
  ]
}"""
        prettyJson shouldBe expected
      }
    }
  })

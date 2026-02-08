package com.thorg.core.data.core

import com.asgard.core.serialization.yaml.InternalYamlList
import com.asgard.core.serialization.yaml.InternalYamlLiteral
import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.core.serialization.yaml.InternalYamlNull
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.Json

class FrontMatterSerializerTest :
  AsgardDescribeSpec({

    val json = Json

    describe("FrontMatter serialization") {

      describe("GIVEN empty FrontMatter") {
        it("THEN serializes to empty JSON object") {
          val frontMatter = FrontMatter.empty()

          json.encodeToString(FrontMatterSerializer, frontMatter) shouldBe "{}"
        }
      }

      describe("GIVEN FrontMatter with simple key-value pairs") {
        it("THEN serializes to natural JSON object") {
          val frontMatter = FrontMatter(
            InternalYamlMap(
              mapOf(
                InternalYamlLiteral("title") to InternalYamlLiteral("My Note"),
                InternalYamlLiteral("id") to InternalYamlLiteral("abc123"),
              )
            )
          )

          json.encodeToString(FrontMatterSerializer, frontMatter) shouldBe
            """{"title":"My Note","id":"abc123"}"""
        }
      }

      describe("GIVEN FrontMatter with typed values") {
        it("THEN serializes numbers and booleans as native JSON types") {
          val frontMatter = FrontMatter(
            InternalYamlMap(
              mapOf(
                InternalYamlLiteral("created") to InternalYamlLiteral("1700000000"),
                InternalYamlLiteral("draft") to InternalYamlLiteral("false"),
                InternalYamlLiteral("rating") to InternalYamlLiteral("4.5"),
                InternalYamlLiteral("description") to InternalYamlNull,
              )
            )
          )

          json.encodeToString(FrontMatterSerializer, frontMatter) shouldBe
            """{"created":1700000000,"draft":false,"rating":4.5,"description":null}"""
        }
      }

      describe("GIVEN FrontMatter with nested structures") {
        it("THEN serializes nested maps and lists") {
          val frontMatter = FrontMatter(
            InternalYamlMap(
              mapOf(
                InternalYamlLiteral("tags") to InternalYamlList(
                  listOf(InternalYamlLiteral("kotlin"), InternalYamlLiteral("yaml"))
                ),
                InternalYamlLiteral("metadata") to InternalYamlMap(
                  mapOf(
                    InternalYamlLiteral("author") to InternalYamlLiteral("Alice"),
                  )
                ),
              )
            )
          )

          json.encodeToString(FrontMatterSerializer, frontMatter) shouldBe
            """{"tags":["kotlin","yaml"],"metadata":{"author":"Alice"}}"""
        }
      }
    }

    describe("FrontMatter deserialization") {

      describe("GIVEN empty JSON object") {
        it("THEN deserializes to empty FrontMatter") {
          val result = json.decodeFromString(FrontMatterSerializer, "{}")

          result shouldBe FrontMatter.empty()
        }
      }

      describe("GIVEN JSON object with typed values") {
        it("THEN deserializes to FrontMatter with InternalYamlLiteral values") {
          val jsonStr = """{"title":"My Note","count":42,"enabled":true}"""
          val result = json.decodeFromString(FrontMatterSerializer, jsonStr)

          result shouldBe FrontMatter(
            InternalYamlMap(
              mapOf(
                InternalYamlLiteral("title") to InternalYamlLiteral("My Note"),
                InternalYamlLiteral("count") to InternalYamlLiteral("42"),
                InternalYamlLiteral("enabled") to InternalYamlLiteral("true"),
              )
            )
          )
        }
      }
    }

    describe("FrontMatter round-trip") {

      describe("GIVEN FrontMatter with representative note content") {
        it("THEN serialization followed by deserialization preserves the structure") {
          val original = FrontMatter(
            InternalYamlMap(
              mapOf(
                InternalYamlLiteral("id") to InternalYamlLiteral("note-123"),
                InternalYamlLiteral("title") to InternalYamlLiteral("Architecture Decision"),
                InternalYamlLiteral("created") to InternalYamlLiteral("1700000000"),
                InternalYamlLiteral("updated") to InternalYamlLiteral("1700100000"),
                InternalYamlLiteral("tags") to InternalYamlList(
                  listOf(
                    InternalYamlLiteral("architecture"),
                    InternalYamlLiteral("decision"),
                  )
                ),
                InternalYamlLiteral("draft") to InternalYamlLiteral("false"),
                InternalYamlLiteral("ap") to InternalYamlNull,
              )
            )
          )

          val serialized = json.encodeToString(FrontMatterSerializer, original)
          val deserialized = json.decodeFromString(FrontMatterSerializer, serialized)

          deserialized shouldBe original
        }
      }
    }
  })

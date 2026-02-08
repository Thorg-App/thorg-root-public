package com.thorg.core.data.core

import com.asgard.core.serialization.yaml.InternalYamlLiteral
import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

/**
 * Tests for [FrontMatter.parseFromJson].
 */
class FrontMatterParseFromJsonTest :
  AsgardDescribeSpec({

    describe("FrontMatter.parseFromJson") {

      describe("GIVEN valid JSON object") {
        it("THEN parses to FrontMatter with correct data") {
          val jsonString = """{"title":"Test Note","id":"abc123"}"""

          val result = FrontMatter.parseFromJson(jsonString)

          result shouldBe FrontMatter(
            InternalYamlMap(
              mapOf(
                InternalYamlLiteral("title") to InternalYamlLiteral("Test Note"),
                InternalYamlLiteral("id") to InternalYamlLiteral("abc123"),
              )
            )
          )
        }
      }

      describe("GIVEN empty JSON object") {
        it("THEN parses to empty FrontMatter") {
          val jsonString = "{}"

          val result = FrontMatter.parseFromJson(jsonString)

          result shouldBe FrontMatter.empty()
        }
      }

      describe("GIVEN JSON array instead of object") {
        it("THEN throws IllegalArgumentException") {
          val jsonString = """["item1", "item2"]"""

          val exception = shouldThrow<IllegalArgumentException> {
            FrontMatter.parseFromJson(jsonString)
          }

          exception.message shouldContain "Frontmatter JSON must be an object"
          exception.message shouldContain "JsonArray"
        }
      }

      describe("GIVEN JSON primitive instead of object") {
        it("THEN throws IllegalArgumentException") {
          val jsonString = """"just a string""""

          val exception = shouldThrow<IllegalArgumentException> {
            FrontMatter.parseFromJson(jsonString)
          }

          exception.message shouldContain "Frontmatter JSON must be an object"
          exception.message shouldContain "JsonLiteral"
        }
      }
    }
  })

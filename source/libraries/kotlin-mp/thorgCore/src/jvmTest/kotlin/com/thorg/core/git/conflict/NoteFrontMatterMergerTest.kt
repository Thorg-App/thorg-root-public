package com.thorg.core.git.conflict

import com.asgard.core.serialization.yaml.InternalYamlElement
import com.asgard.core.serialization.yaml.InternalYamlLiteral
import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.git.exception.AsgardGitCouldNotResolveConflictsException
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe

class NoteFrontMatterMergerTest :
  AsgardDescribeSpec({

    fun yamlMap(vararg entries: Pair<String, String>): InternalYamlMap =
      InternalYamlMap(
        entries.associate { (k, v) ->
          InternalYamlLiteral(k) as InternalYamlElement to InternalYamlLiteral(v) as InternalYamlElement
        },
      )

    fun combinedKeysOf(vararg keys: String): Set<InternalYamlElement> =
      keys.map { InternalYamlLiteral(it) as InternalYamlElement }.toSet()

    describe("GIVEN identical ours and theirs") {
      val ours = yamlMap("id" to "abc123", "title" to "Test")
      val theirs = yamlMap("id" to "abc123", "title" to "Test")
      val keys = combinedKeysOf("id", "title")

      describe("WHEN combine") {
        val result = NoteFrontMatterMerger(ours, theirs, keys).combine()

        it("THEN returns same map values") {
          result.value shouldBe ours.value
        }
      }
    }

    describe("GIVEN key only in ours") {
      val ours = yamlMap("id" to "abc123", "extra" to "only-ours")
      val theirs = yamlMap("id" to "abc123")
      val keys = combinedKeysOf("id", "extra")

      describe("WHEN combine") {
        val result = NoteFrontMatterMerger(ours, theirs, keys).combine()

        it("THEN uses ours value for the unique key") {
          result.value[InternalYamlLiteral("extra")] shouldBe InternalYamlLiteral("only-ours")
        }
      }
    }

    describe("GIVEN key only in theirs") {
      val ours = yamlMap("id" to "abc123")
      val theirs = yamlMap("id" to "abc123", "extra" to "only-theirs")
      val keys = combinedKeysOf("id", "extra")

      describe("WHEN combine") {
        val result = NoteFrontMatterMerger(ours, theirs, keys).combine()

        it("THEN uses theirs value for the unique key") {
          result.value[InternalYamlLiteral("extra")] shouldBe InternalYamlLiteral("only-theirs")
        }
      }
    }

    describe("GIVEN conflicting non-updated key") {
      val ours = yamlMap("title" to "Ours Title")
      val theirs = yamlMap("title" to "Theirs Title")
      val keys = combinedKeysOf("title")

      describe("WHEN combine") {
        it("THEN throws AsgardGitCouldNotResolveConflictsException") {
          shouldThrow<AsgardGitCouldNotResolveConflictsException> {
            NoteFrontMatterMerger(ours, theirs, keys).combine()
          }
        }
      }
    }

    describe("GIVEN conflicting updated key with ours > theirs") {
      val ours = yamlMap("updated" to "200")
      val theirs = yamlMap("updated" to "100")
      val keys = combinedKeysOf("updated")

      describe("WHEN combine") {
        val result = NoteFrontMatterMerger(ours, theirs, keys).combine()

        it("THEN uses ours value (larger timestamp)") {
          result.value[InternalYamlLiteral("updated")] shouldBe InternalYamlLiteral("200")
        }
      }
    }

    describe("GIVEN conflicting updated key with theirs > ours") {
      val ours = yamlMap("updated" to "100")
      val theirs = yamlMap("updated" to "200")
      val keys = combinedKeysOf("updated")

      describe("WHEN combine") {
        val result = NoteFrontMatterMerger(ours, theirs, keys).combine()

        it("THEN uses theirs value (larger timestamp)") {
          result.value[InternalYamlLiteral("updated")] shouldBe InternalYamlLiteral("200")
        }
      }
    }

    describe("GIVEN conflicting updated key with non-numeric values") {
      val ours = yamlMap("updated" to "not-a-number")
      val theirs = yamlMap("updated" to "also-not-a-number")
      val keys = combinedKeysOf("updated")

      describe("WHEN combine") {
        it("THEN throws AsgardGitCouldNotResolveConflictsException") {
          shouldThrow<AsgardGitCouldNotResolveConflictsException> {
            NoteFrontMatterMerger(ours, theirs, keys).combine()
          }
        }
      }
    }

    describe("GIVEN conflicting updated key with equal numeric values") {
      val ours = yamlMap("updated" to "150")
      val theirs = yamlMap("updated" to "150")
      val keys = combinedKeysOf("updated")

      describe("WHEN combine") {
        val result = NoteFrontMatterMerger(ours, theirs, keys).combine()

        it("THEN uses either value (both are equivalent)") {
          result.value[InternalYamlLiteral("updated")] shouldBe InternalYamlLiteral("150")
        }
      }
    }
  })

package com.thorg.core.data.core.vault.registration

import com.asgard.core.testTools.tmpNewDirInKotlinOutDir
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.testsetup.UnitTestFactory
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

/**
 * Unit tests for [VaultRegistrationValidator].
 *
 * Tests validation scenarios for vault registration:
 * - Directory without root.md
 * - Directory with valid root.md (contains id field)
 * - Directory with malformed root.md (missing or blank id)
 */
class VaultRegistrationValidatorTest : AsgardDescribeSpec({

  val yamlMapper = UnitTestFactory.yamlMapper()
  val validator = VaultRegistrationValidator(yamlMapper)

  describe("VaultRegistrationValidator.validate") {

    describe("GIVEN directory without root.md") {

      it("THEN returns NoRootMd") {
        // GIVEN
        val directory = tmpNewDirInKotlinOutDir("validator-no-root-md")

        // WHEN
        val result = validator.validate(directory)

        // THEN
        result shouldBe RootMdValidationResult.NoRootMd
      }
    }

    describe("GIVEN directory with root.md containing valid id") {

      it("THEN returns ValidRootMd") {
        // GIVEN
        val directory = tmpNewDirInKotlinOutDir("validator-valid-root-md")
        val rootMdFile = directory.resolve("root.md")
        rootMdFile.writeText(
          """
          ---
          id: test-valid-id-12345
          title: root
          ---

          """.trimIndent(),
        )

        // WHEN
        val result = validator.validate(directory)

        // THEN
        result shouldBe RootMdValidationResult.ValidRootMd
      }
    }

    describe("GIVEN directory with root.md missing id field") {

      it("THEN returns MalformedRootMd with missingField=id") {
        // GIVEN
        val directory = tmpNewDirInKotlinOutDir("validator-missing-id")
        val rootMdFile = directory.resolve("root.md")
        rootMdFile.writeText(
          """
          ---
          title: root
          created: 1234567890
          ---

          """.trimIndent(),
        )

        // WHEN
        val result = validator.validate(directory)

        // THEN
        result.shouldBeInstanceOf<RootMdValidationResult.MalformedRootMd>()
        (result as RootMdValidationResult.MalformedRootMd).missingField shouldBe "id"
      }
    }

    describe("GIVEN directory with root.md having blank id") {

      it("THEN returns MalformedRootMd with missingField=id") {
        // GIVEN
        val directory = tmpNewDirInKotlinOutDir("validator-blank-id")
        val rootMdFile = directory.resolve("root.md")
        rootMdFile.writeText(
          """
          ---
          id: ""
          title: root
          ---

          """.trimIndent(),
        )

        // WHEN
        val result = validator.validate(directory)

        // THEN
        result.shouldBeInstanceOf<RootMdValidationResult.MalformedRootMd>()
        (result as RootMdValidationResult.MalformedRootMd).missingField shouldBe "id"
      }
    }

    describe("GIVEN directory with root.md having whitespace-only id") {

      it("THEN returns MalformedRootMd with missingField=id") {
        // GIVEN
        val directory = tmpNewDirInKotlinOutDir("validator-whitespace-id")
        val rootMdFile = directory.resolve("root.md")
        rootMdFile.writeText(
          """
          ---
          id: "   "
          title: root
          ---

          """.trimIndent(),
        )

        // WHEN
        val result = validator.validate(directory)

        // THEN
        result.shouldBeInstanceOf<RootMdValidationResult.MalformedRootMd>()
        (result as RootMdValidationResult.MalformedRootMd).missingField shouldBe "id"
      }
    }

    describe("GIVEN directory with root.md having malformed frontmatter") {

      it("THEN returns MalformedRootMd with missingField=frontmatter") {
        // GIVEN
        val directory = tmpNewDirInKotlinOutDir("validator-malformed-frontmatter")
        val rootMdFile = directory.resolve("root.md")
        rootMdFile.writeText(
          """
          ---
          this is not: valid: yaml: syntax
          ---

          """.trimIndent(),
        )

        // WHEN
        val result = validator.validate(directory)

        // THEN
        result.shouldBeInstanceOf<RootMdValidationResult.MalformedRootMd>()
        (result as RootMdValidationResult.MalformedRootMd).missingField shouldBe "frontmatter"
      }
    }
  }
})

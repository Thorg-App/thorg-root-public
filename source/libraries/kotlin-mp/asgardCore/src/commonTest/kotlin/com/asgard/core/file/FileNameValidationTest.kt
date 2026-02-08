package com.asgard.core.file

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

class FileNameValidationTest :
  DescribeSpec({

    describe("validateFileName") {

      describe("GIVEN valid names") {
        listOf(
          "my-note",
          "my.note.name",
          "note with spaces",
          "note123",
          "a",
          "MixedCase",
          "note_underscore",
        ).forEach { validName ->
          it("WHEN validateFileName called with [$validName] THEN returns Valid") {
            FileNameValidation.validateFileName(validName) shouldBe FileNameValidationResult.Valid
          }
        }
      }

      describe("GIVEN names with forbidden characters") {
        listOf(
          "note<bad" to listOf('<'),
          "note>bad" to listOf('>'),
          "note:bad" to listOf(':'),
          "note\"bad" to listOf('"'),
          "note/bad" to listOf('/'),
          "note\\bad" to listOf('\\'),
          "note|bad" to listOf('|'),
          "note?bad" to listOf('?'),
          "note*bad" to listOf('*'),
          // Regex metacharacters - forbidden to support Lucene search (^ for start-of-line matching)
          "note^bad" to listOf('^'),
          "note\$bad" to listOf('$'),
        ).forEach { (invalidName, expectedChars) ->
          it("WHEN validateFileName called with forbidden char [${expectedChars.first()}] THEN returns ContainsForbiddenCharacters with that char") {
            val result = FileNameValidation.validateFileName(invalidName)

            result.shouldBeInstanceOf<FileNameValidationResult.ContainsForbiddenCharacters>()
            result.forbiddenCharsFound shouldBe expectedChars
          }
        }
      }

      describe("GIVEN name with multiple forbidden characters") {
        it("WHEN validateFileName called THEN returns all forbidden chars found") {
          val result = FileNameValidation.validateFileName("note<with>multiple:issues")

          result.shouldBeInstanceOf<FileNameValidationResult.ContainsForbiddenCharacters>()
          result.forbiddenCharsFound shouldBe listOf('<', '>', ':')
        }

        it("WHEN formatForDisplay called THEN formats chars with brackets") {
          val result = FileNameValidation.validateFileName("note<with>multiple:issues")

          result.shouldBeInstanceOf<FileNameValidationResult.ContainsForbiddenCharacters>()
          result.formatForDisplay() shouldBe "[<], [>], [:]"
        }
      }

      describe("GIVEN names with control characters") {
        listOf(
          "note\ttab" to "tab (0x09)",
          "note\nnewline" to "newline (0x0A)",
          "note\u0000null" to "null (0x00)",
          "note\u001Fcontrol" to "unit separator (0x1F)",
          "note\rcarriage" to "carriage return (0x0D)",
          "\u0001start" to "start of heading (0x01)",
        ).forEach { (invalidName, description) ->
          it("WHEN validateFileName called with control char [$description] THEN returns ContainsControlCharacters") {
            val result = FileNameValidation.validateFileName(invalidName)

            result shouldBe FileNameValidationResult.ContainsControlCharacters
          }
        }
      }

      describe("GIVEN names ending with period") {
        listOf(
          "note.",
          "note.name.",
          "a.",
        ).forEach { invalidName ->
          it("WHEN validateFileName called with [$invalidName] THEN returns EndsWithForbiddenSuffix with period") {
            val result = FileNameValidation.validateFileName(invalidName)

            result.shouldBeInstanceOf<FileNameValidationResult.EndsWithForbiddenSuffix>()
            result.suffix shouldBe '.'
          }
        }
      }

      describe("GIVEN names ending with space") {
        listOf(
          "note ",
          "note name ",
          "a ",
        ).forEach { invalidName ->
          it("WHEN validateFileName called with [$invalidName] THEN returns EndsWithForbiddenSuffix with space") {
            val result = FileNameValidation.validateFileName(invalidName)

            result.shouldBeInstanceOf<FileNameValidationResult.EndsWithForbiddenSuffix>()
            result.suffix shouldBe ' '
          }
        }
      }

      describe("GIVEN edge cases") {
        it("WHEN validateFileName called with empty string THEN returns NameIsBlank") {
          FileNameValidation.validateFileName("") shouldBe FileNameValidationResult.NameIsBlank
        }

        it("WHEN validateFileName called with whitespace only THEN returns NameIsBlank") {
          FileNameValidation.validateFileName("   ") shouldBe FileNameValidationResult.NameIsBlank
        }

        it("WHEN validateFileName called with single space THEN returns NameIsBlank") {
          FileNameValidation.validateFileName(" ") shouldBe FileNameValidationResult.NameIsBlank
        }
      }
    }

    describe("isFileFriendlyName") {

      describe("GIVEN valid names") {
        listOf(
          "my-note",
          "my.note.name",
          "note with spaces",
          "note123",
          "a",
          "MixedCase",
          "note_underscore",
        ).forEach { validName ->
          it("WHEN isFileFriendlyName called with [$validName] THEN returns true") {
            FileNameValidation.isFileFriendlyName(validName) shouldBe true
          }
        }
      }

      describe("GIVEN names with forbidden characters") {
        listOf(
          "note<bad" to '<',
          "note>bad" to '>',
          "note:bad" to ':',
          "note\"bad" to '"',
          "note/bad" to '/',
          "note\\bad" to '\\',
          "note|bad" to '|',
          "note?bad" to '?',
          "note*bad" to '*',
          // Regex metacharacters - forbidden to support Lucene search (^ for start-of-line matching)
          "note^bad" to '^',
          "note\$bad" to '$',
        ).forEach { (invalidName, forbiddenChar) ->
          it("WHEN isFileFriendlyName called with forbidden char [$forbiddenChar] THEN returns false") {
            FileNameValidation.isFileFriendlyName(invalidName) shouldBe false
          }
        }
      }

      describe("GIVEN names with control characters") {
        listOf(
          "note\ttab" to "tab (0x09)",
          "note\nnewline" to "newline (0x0A)",
          "note\u0000null" to "null (0x00)",
          "note\u001Fcontrol" to "unit separator (0x1F)",
          "note\rcarriage" to "carriage return (0x0D)",
          "\u0001start" to "start of heading (0x01)",
        ).forEach { (invalidName, description) ->
          it("WHEN isFileFriendlyName called with control char [$description] THEN returns false") {
            FileNameValidation.isFileFriendlyName(invalidName) shouldBe false
          }
        }
      }

      describe("GIVEN names ending with period") {
        listOf(
          "note.",
          "note.name.",
          "a.",
        ).forEach { invalidName ->
          it("WHEN isFileFriendlyName called with [$invalidName] THEN returns false") {
            FileNameValidation.isFileFriendlyName(invalidName) shouldBe false
          }
        }
      }

      describe("GIVEN names ending with space") {
        listOf(
          "note ",
          "note name ",
          "a ",
        ).forEach { invalidName ->
          it("WHEN isFileFriendlyName called with [$invalidName] THEN returns false") {
            FileNameValidation.isFileFriendlyName(invalidName) shouldBe false
          }
        }
      }

      describe("GIVEN edge cases") {
        it("WHEN isFileFriendlyName called with empty string THEN returns false") {
          FileNameValidation.isFileFriendlyName("") shouldBe false
        }

        it("WHEN isFileFriendlyName called with whitespace only THEN returns false") {
          FileNameValidation.isFileFriendlyName("   ") shouldBe false
        }

        it("WHEN isFileFriendlyName called with single space THEN returns false") {
          FileNameValidation.isFileFriendlyName(" ") shouldBe false
        }
      }

      describe("GIVEN names with multiple issues") {
        it("WHEN isFileFriendlyName called with name having multiple forbidden chars THEN returns false") {
          FileNameValidation.isFileFriendlyName("note<with>multiple:issues") shouldBe false
        }

        it("WHEN isFileFriendlyName called with name having forbidden char and trailing period THEN returns false") {
          FileNameValidation.isFileFriendlyName("note:bad.") shouldBe false
        }
      }
    }
  })

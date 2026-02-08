package com.thorg.core.noteName.truncation.impl

import com.asgard.core.text.parse.wordsplitter.WordSplitter
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.noteName.truncation.NoteNameTruncator
import com.thorg.core.noteName.truncation.impl.WordAwareNoteNameTruncator
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe

class WordAwareNoteNameTruncatorTest :
  AsgardDescribeSpec({

    describe("GIVEN a DefaultNoteNameTruncator") {
      val wordSplitter = WordSplitter.standard()
      val truncator = NoteNameTruncator.standard()

      describe("WHEN input is within size limit") {
        it("THEN should return original string unchanged") {
          truncator.truncate("short", 20) shouldBe "short"
        }

        it("THEN should return string when exactly at maxSize") {
          truncator.truncate("exactly19characters", 19) shouldBe "exactly19characters"
        }
      }

      describe("WHEN input needs truncation") {
        it("THEN should truncate with word boundaries preserving start and end") {
          val input = "this is a very long note name that needs truncation"
          val result = truncator.truncate(input, 30)

          result.contains("...") shouldBe true
          result.startsWith("this") shouldBe true
          result.endsWith("truncation") shouldBe true
        }

        it("THEN should handle very long first word") {
          val input = "supercalifragilisticexpialidocious short end"
          val result = truncator.truncate(input, 25)

          result.contains("...") shouldBe true
          result.startsWith("super") shouldBe true
          result.endsWith("end") shouldBe true
        }

        it("THEN should handle very long last word") {
          val input = "short start supercalifragilisticexpialidocious"
          val result = truncator.truncate(input, 25)

          result.contains("...") shouldBe true
          result.startsWith("short") shouldBe true
          result.endsWith("cious") shouldBe true
        }
      }

      describe("WHEN testing ellipsis edge cases") {
        it("THEN should avoid duplicate dots when left part ends with dots") {
          val input = "test.file.name...more.content.here"
          val result = truncator.truncate(input, 25)

          result.contains("...") shouldBe true
          result.contains("....") shouldBe false
        }

        it("THEN should avoid duplicate dots when right part starts with dots") {
          val input = "start.content...more.file.extension"
          val result = truncator.truncate(input, 25)

          result.contains("...") shouldBe true
          result.contains("....") shouldBe false
        }
      }

      describe("WHEN testing edge cases") {
        it("THEN should handle single very long word") {
          val input = "supercalifragilisticexpialidocious"
          val result = truncator.truncate(input, 30)

          withClue("result was $result") {
            result.contains("...") shouldBe true
            result.startsWith("super") shouldBe true
            result.endsWith("cious") shouldBe true
          }
        }
      }

      describe("WHEN testing realistic note names") {
        it("THEN should handle hierarchical note names") {
          val input = "project.meetings.2024.january.weekly-standup.notes"
          val result = truncator.truncate(input, 35)

          result.contains("...") shouldBe true
          result.startsWith("project") shouldBe true
          result.endsWith("notes") shouldBe true
        }

        it("THEN should handle camelCase note names") {
          val input = "getUserProfileDataFromDatabase"
          val result = truncator.truncate(input, 25)

          result.contains("...") shouldBe true
          result.startsWith("get") shouldBe true
          result.endsWith("Database") shouldBe true
        }

        it("THEN should handle note names with numbers") {
          val input = "user123data456file789end"
          val result = truncator.truncate(input, 20)

          result.contains("...") shouldBe true
          result.startsWith("user") shouldBe true
          result.endsWith("789end") shouldBe true
        }

        it("THEN should handle complex mixed format") {
          val input = "t.person.Tom.some-very-long-note-name-with.multiple.parts"
          val result = truncator.truncate(input, 40)

          result.contains("...") shouldBe true
          result.startsWith("t") shouldBe true
          result.endsWith("parts") shouldBe true
        }
      }

      describe("WHEN testing validation edge cases") {
        it("THEN should reject maxSize below minimum") {
          shouldThrow<IllegalArgumentException> {
            truncator.truncate("test", NoteNameTruncator.MIN_ALLOWS_MAX_SIZE - 1)
          }
        }

        it("THEN should reject empty string") {
          shouldThrow<IllegalArgumentException> {
            truncator.truncate("", 20)
          }
        }
      }
    }
  })

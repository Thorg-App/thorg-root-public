package com.thorg.devCli.shellWrapped.vault.prepareExternalHierarchyForPublish

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.Json
import io.kotest.matchers.string.shouldContain as shouldContainString

class ValidationReportTest :
  AsgardDescribeSpec({
    val simpleName = ValidationReportTest::class.simpleName.toString()

    describe(simpleName) {
      describe("toJson") {
        it("SHOULD serialize empty report correctly") {
          // Arrange
          val report = ValidationReport.empty()

          // Act
          val json = report.toJson()

          // Assert
          json shouldContainString "\"totalNotesValidated\": 0"
          json shouldContainString "\"issues\": []"
          // hasErrors is computed property, not serialized
        }

        it("SHOULD serialize report with issues correctly") {
          // Arrange
          val issues =
            listOf(
              ValidationIssue(
                noteId = "note-123",
                noteName = "foo.bar",
                issueType = ValidationIssue.IssueType.FORBIDDEN_WORD,
                details = "Contains forbidden word: 'TODO'",
              ),
              ValidationIssue(
                noteId = "note-456",
                noteName = "baz.qux",
                issueType = ValidationIssue.IssueType.EMPTY_NOTE,
                details = "Note content is empty or blank",
              ),
            )
          val report = ValidationReport(totalNotesValidated = 10, issues = issues)

          // Act
          val json = report.toJson()

          // Assert
          json shouldContainString "\"totalNotesValidated\": 10"
          json shouldContainString "\"noteId\": \"note-123\""
          json shouldContainString "\"noteName\": \"foo.bar\""
          json shouldContainString "FORBIDDEN_WORD"
          json shouldContainString "\"noteId\": \"note-456\""
          json shouldContainString "EMPTY_NOTE"
          // hasErrors is computed property, not serialized
        }

        it("SHOULD be parseable JSON") {
          // Arrange
          val report = ValidationReport(totalNotesValidated = 5, issues = emptyList())

          // Act
          val json = report.toJson()

          // Assert - should not throw exception when parsing
          val parsed = Json.parseToJsonElement(json)
          parsed.toString() shouldContainString "totalNotesValidated"
        }

        it("SHOULD set hasErrors to true when issues exist") {
          // Arrange
          val issues =
            listOf(
              ValidationIssue(
                noteId = "note-1",
                noteName = "test",
                issueType = ValidationIssue.IssueType.STUB_NOTE,
                details = "Stub note",
              ),
            )
          val report = ValidationReport(totalNotesValidated = 1, issues = issues)

          // Act
          val hasErrors = report.hasErrors

          // Assert
          hasErrors shouldBe true
        }

        it("SHOULD set hasErrors to false when no issues exist") {
          // Arrange
          val report = ValidationReport(totalNotesValidated = 10, issues = emptyList())

          // Act
          val hasErrors = report.hasErrors

          // Assert
          hasErrors shouldBe false
        }
      }

      describe("ValidationIssue.IssueType") {
        it("SHOULD have all expected issue types") {
          // Arrange & Act
          val types = ValidationIssue.IssueType.entries

          // Assert
          types.size shouldBe 5
          types shouldContain ValidationIssue.IssueType.UNRESOLVED_LINK
          types shouldContain ValidationIssue.IssueType.FORBIDDEN_WORD
          types shouldContain ValidationIssue.IssueType.EMPTY_NOTE
          types shouldContain ValidationIssue.IssueType.STUB_NOTE
          types shouldContain ValidationIssue.IssueType.MISSING_DOC_NOTE
        }
      }
    }
  })

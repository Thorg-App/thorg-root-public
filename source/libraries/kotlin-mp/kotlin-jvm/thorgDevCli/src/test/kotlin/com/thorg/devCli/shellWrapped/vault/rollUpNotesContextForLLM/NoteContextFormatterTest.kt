package com.thorg.devCli.shellWrapped.vault.rollUpNotesContextForLLM

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.core.Note
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.mockk.every
import io.mockk.mockk

class NoteContextFormatterTest :
  AsgardDescribeSpec({

    describe("NoteContextFormatter") {

      describe("formatSingle") {
        it("SHOULD format note with XML structure") {
          // Arrange
          val formatter = NoteContextFormatter()
          val note =
            mockNote(
              name = "test.note",
              title = "Test Note",
              content = "This is the content.",
            )

          // Act
          val result = formatter.formatSingle(note)

          // Assert
          result shouldContain "<note name=\"test.note\" title=\"Test Note\">"
          result shouldContain "\tThis is the content."
          result shouldContain "</note>"
        }

        it("SHOULD indent each line of content with a tab") {
          // Arrange
          val formatter = NoteContextFormatter()
          val note =
            mockNote(
              name = "test",
              title = "Test",
              content = "line 1\nline 2\nline 3",
            )

          // Act
          val result = formatter.formatSingle(note)

          // Assert
          val expected = """<note name="test" title="Test">
	line 1
	line 2
	line 3
</note>"""
          result shouldBe expected
        }

        it("SHOULD indent single line content") {
          // Arrange
          val formatter = NoteContextFormatter()
          val note =
            mockNote(
              name = "test",
              title = "Test",
              content = "single line",
            )

          // Act
          val result = formatter.formatSingle(note)

          // Assert
          val expected = """<note name="test" title="Test">
	single line
</note>"""
          result shouldBe expected
        }

        it("SHOULD indent empty string as a tab") {
          // Arrange
          val formatter = NoteContextFormatter()
          val note =
            mockNote(
              name = "test",
              title = "Test",
              content = "",
            )

          // Act
          val result = formatter.formatSingle(note)

          // Assert
          // Empty string split by lines() returns a single element [""],
          // which becomes ["\t"] after indentation
          val expected = "<note name=\"test\" title=\"Test\">\n\t\n</note>"
          result shouldBe expected
        }

        it("SHOULD pass through special characters in name and title without escaping") {
          // Arrange
          val formatter = NoteContextFormatter()
          val note =
            mockNote(
              name = "test&note",
              title = "Test \"Note\" & More",
              content = "Content",
            )

          // Act
          val result = formatter.formatSingle(note)

          // Assert - no escaping, raw values preserved
          result shouldContain "<note name=\"test&note\" title=\"Test \"Note\" & More\">"
          result shouldContain "\tContent"
          result shouldContain "</note>"
        }

        it("SHOULD preserve content as-is without any modification except indentation") {
          // Arrange
          val formatter = NoteContextFormatter()
          val note =
            mockNote(
              name = "test",
              title = "Test",
              content = "Content with <html> & \"quotes\" and 'apostrophes'",
            )

          // Act
          val result = formatter.formatSingle(note)

          // Assert
          result shouldContain "\tContent with <html> & \"quotes\" and 'apostrophes'"
        }
      }

      describe("formatAll") {
        it("SHOULD include header with description") {
          // Arrange
          val formatter = NoteContextFormatter()
          val notes =
            listOf(
              mockNote("note1", "Note 1", "content1"),
            )

          // Act
          val result = formatter.formatAll(notes)

          // Assert
          result shouldContain "## Description"
          result shouldContain "Note content from https://notes.thorg.app"
          result shouldContain "### Notes"
        }

        it("SHOULD sort notes alphabetically case-insensitive") {
          // Arrange
          val formatter = NoteContextFormatter()
          val notes =
            listOf(
              mockNote("Zebra", "Z", "z content"),
              mockNote("apple", "A", "a content"),
              mockNote("Banana", "B", "b content"),
            )

          // Act
          val result = formatter.formatAll(notes)

          // Assert
          val appleIndex = result.indexOf("<note name=\"apple\"")
          val bananaIndex = result.indexOf("<note name=\"Banana\"")
          val zebraIndex = result.indexOf("<note name=\"Zebra\"")

          // Verify order: apple < Banana < Zebra
          (appleIndex < bananaIndex) shouldBe true
          (bananaIndex < zebraIndex) shouldBe true
        }

        it("SHOULD format multiple notes with proper structure") {
          // Arrange
          val formatter = NoteContextFormatter()
          val notes =
            listOf(
              mockNote("note1", "Title 1", "content1"),
              mockNote("note2", "Title 2", "content2"),
            )

          // Act
          val result = formatter.formatAll(notes)

          // Assert
          result shouldContain "<note name=\"note1\" title=\"Title 1\">"
          result shouldContain "\tcontent1"
          result shouldContain "<note name=\"note2\" title=\"Title 2\">"
          result shouldContain "\tcontent2"
        }

        it("SHOULD handle empty notes list") {
          // Arrange
          val formatter = NoteContextFormatter()
          val notes = emptyList<Note>()

          // Act
          val result = formatter.formatAll(notes)

          // Assert
          result shouldContain "### Notes"
          // Should only have header, no actual note XML elements
          val afterHeader = result.substringAfter("### Notes\n")
          afterHeader.trim().isEmpty() shouldBe true
        }

        it("SHOULD handle notes with hierarchical names") {
          // Arrange
          val formatter = NoteContextFormatter()
          val notes =
            listOf(
              mockNote("parent.child.grandchild", "Grandchild", "gc content"),
              mockNote("parent", "Parent", "p content"),
              mockNote("parent.child", "Child", "c content"),
            )

          // Act
          val result = formatter.formatAll(notes)

          // Assert - should be sorted alphabetically
          val parentIndex = result.indexOf("<note name=\"parent\" title=\"Parent\">")
          val childIndex = result.indexOf("<note name=\"parent.child\" title=\"Child\">")
          val grandchildIndex = result.indexOf("<note name=\"parent.child.grandchild\" title=\"Grandchild\">")

          (parentIndex < childIndex) shouldBe true
          (childIndex < grandchildIndex) shouldBe true
        }

        it("SHOULD filter out stub notes") {
          // Arrange
          val formatter = NoteContextFormatter()
          val stubNote = mockNote("stub.note", "Stub", "stub content", isStub = true)
          val realNote = mockNote("real.note", "Real", "real content", isStub = false)
          val notes = listOf(stubNote, realNote)

          // Act
          val result = formatter.formatAll(notes)

          // Assert
          result shouldContain "<note name=\"real.note\""
          result.contains("<note name=\"stub.note\"") shouldBe false
        }

        it("SHOULD filter out notes with empty content") {
          // Arrange
          val formatter = NoteContextFormatter()
          val emptyNote = mockNote("empty.note", "Empty", "")
          val validNote = mockNote("valid.note", "Valid", "valid content")
          val notes = listOf(emptyNote, validNote)

          // Act
          val result = formatter.formatAll(notes)

          // Assert
          result shouldContain "<note name=\"valid.note\""
          result.contains("<note name=\"empty.note\"") shouldBe false
        }

        it("SHOULD filter out notes with whitespace-only content") {
          // Arrange
          val formatter = NoteContextFormatter()
          val whitespaceNote = mockNote("whitespace.note", "Whitespace", "   \n  \n   ")
          val validNote = mockNote("valid.note", "Valid", "valid content")
          val notes = listOf(whitespaceNote, validNote)

          // Act
          val result = formatter.formatAll(notes)

          // Assert
          result shouldContain "<note name=\"valid.note\""
          result.contains("<note name=\"whitespace.note\"") shouldBe false
        }

        it("SHOULD filter out notes with only newlines") {
          // Arrange
          val formatter = NoteContextFormatter()
          val newlineOnlyNote = mockNote("newline.note", "Newlines", "\n\n\n")
          val validNote = mockNote("valid.note", "Valid", "valid content")
          val notes = listOf(newlineOnlyNote, validNote)

          // Act
          val result = formatter.formatAll(notes)

          // Assert
          result shouldContain "<note name=\"valid.note\""
          result.contains("<note name=\"newline.note\"") shouldBe false
        }

        it("SHOULD include notes with content that appears after filtering") {
          // Arrange
          val formatter = NoteContextFormatter()
          val notes =
            listOf(
              mockNote("empty1", "Empty 1", ""),
              mockNote("valid1", "Valid 1", "content 1"),
              mockNote("whitespace", "Whitespace", "  \n  "),
              mockNote("valid2", "Valid 2", "content 2"),
              mockNote("stub", "Stub", "stub content", isStub = true),
            )

          // Act
          val result = formatter.formatAll(notes)

          // Assert
          result shouldContain "<note name=\"valid1\""
          result shouldContain "<note name=\"valid2\""
          result.contains("<note name=\"empty1\"") shouldBe false
          result.contains("<note name=\"whitespace\"") shouldBe false
          result.contains("<note name=\"stub\"") shouldBe false
        }
      }
    }
  }) {
  companion object {
    /**
     * Creates a mock Note for testing.
     */
    fun mockNote(
      name: String,
      title: String,
      content: String,
      isStub: Boolean = false,
    ): Note =
      mockk {
        every { noteNameOriginalCase } returns name
        every { this@mockk.title } returns title
        every { markdownContentRaw() } returns content
        every { this@mockk.isStub } returns isStub
      }
  }
}

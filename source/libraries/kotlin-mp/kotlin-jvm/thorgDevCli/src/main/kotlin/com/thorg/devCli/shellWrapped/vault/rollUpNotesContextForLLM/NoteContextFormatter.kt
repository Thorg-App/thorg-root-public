package com.thorg.devCli.shellWrapped.vault.rollUpNotesContextForLLM

import com.thorg.core.data.core.Note

/**
 * Formats notes into LLM-friendly context with XML-wrapped content.
 *
 * Responsible only for formatting - does not handle I/O or note retrieval.
 */
class NoteContextFormatter {
  /**
   * Formats all notes into a single markdown document with XML-wrapped content.
   *
   * Notes are sorted alphabetically by name (case-insensitive) and wrapped
   * in XML tags. Notes with empty or whitespace-only content are excluded.
   *
   * @param notes List of notes to format
   * @return Formatted markdown content with header and XML-wrapped notes
   */
  fun formatAll(notes: List<Note>): String {
    val sortedNotes =
      notes
        .filter { !it.isStub }
        .filter { !it.markdownContentRaw().isBlank() }
        .sortedBy { it.noteNameOriginalCase.lowercase() }

    val notesContent = sortedNotes.joinToString("\n") { formatSingle(it) }

    return HEADER + notesContent
  }

  /**
   * Formats a single note with XML wrapping.
   *
   * No escaping is performed - content is passed through as-is.
   * Each line of content is indented with a tab character for readability.
   *
   * @param note Note to format
   * @return XML-wrapped note content with indented lines
   */
  internal fun formatSingle(note: Note): String {
    val name = note.noteNameOriginalCase
    val title = note.title
    val content = note.markdownContentRaw()
    val indentedContent = content.lines().joinToString("\n") { "\t$it" }

    return """<note name="$name" title="$title">
$indentedContent
</note>"""
  }

  companion object {
    private const val HEADER = """## Description
Note content from https://notes.thorg.app in Markdown format with note content wrapped in XML tags.

Note links are in the format of wiki links `[[<note_name>]]`
Transcluded note links are in the format of `![[<transcluded_note_name>]]`

Each note content will start with XML tag <note name="<note_name>" title="<note_title>"> and end with </note>

Notes are hierarchical by name using '.' as separator.
Example [[grandparent.parent.child]] is a child of [[grandparent.parent]] which is a child of [[grandparent]].

### Notes
"""
  }
}

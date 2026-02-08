package com.thorg.core.markdown.shallowParse.impl

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.File
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.thorg.core.exception.MissingFrontmatterException

data class MarkdownFrontmatter(
  val frontmatterRaw: String,
  /** Without frontmatter. */
  val markdownRaw: String,
)

/**
 * Result of parsing a native document for frontmatter presence.
 *
 * Used by [MarkdownUtil.trySplit] to handle documents that may or may not have frontmatter.
 */
sealed class ParsedNativeDocument {
  /**
   * Document has frontmatter delimited by `---`.
   *
   * @property frontmatterRaw The raw YAML frontmatter content (without delimiters).
   * @property markdownRaw The markdown body content (without frontmatter).
   */
  data class WithFrontmatter(
    val frontmatterRaw: String,
    val markdownRaw: String,
  ) : ParsedNativeDocument()

  /**
   * Document has no frontmatter - entire content is markdown.
   *
   * @property markdownRaw The complete document content (same as input).
   */
  data class MarkdownOnly(
    val markdownRaw: String,
  ) : ParsedNativeDocument()
}

object MarkdownUtil {
  fun rejoin(
    frontmatterRaw: String,
    markdownContent: String,
  ): String {
    val builder = StringBuilder()
    builder.appendLine(TokenConstants.FRONT_MATTER_SEPARATOR)
    builder.appendLine(frontmatterRaw)
    builder.appendLine(TokenConstants.FRONT_MATTER_SEPARATOR)
    builder.appendLine(markdownContent)
    return builder.toString()
  }

  /**
   * Attempts to split a document into frontmatter and markdown body.
   *
   * Unlike [split], this method does NOT throw an exception if frontmatter is missing.
   * Instead, it returns a sealed class indicating whether frontmatter was found.
   *
   * @param noteEntireContentRaw The complete document content.
   * @return [ParsedNativeDocument.WithFrontmatter] if document has frontmatter,
   *         [ParsedNativeDocument.MarkdownOnly] if no frontmatter found.
   */
  fun trySplit(noteEntireContentRaw: String): ParsedNativeDocument {
    val parts = noteEntireContentRaw.split(
      TokenConstants.FRONT_MATTER_SEPARATOR,
      limit = 3,
    )

    if (parts.size < 3) {
      // No frontmatter found - entire content is markdown
      return ParsedNativeDocument.MarkdownOnly(noteEntireContentRaw)
    }

    return ParsedNativeDocument.WithFrontmatter(
      frontmatterRaw = cleanFromExtraNewLineAtStart(parts[1]),
      markdownRaw = cleanFromExtraNewLineAtStart(parts[2]),
    )
  }

  fun split(markdownFile: File): MarkdownFrontmatter =
    split(
      markdownFile.readText(),
      markdownFile,
    )

  fun split(
    noteEntireContentRaw: String,
    fileForLoggingPurposes: File,
  ): MarkdownFrontmatter {
    // Split the note into parts using the delimiter.
    val parts =
      noteEntireContentRaw.split(
        TokenConstants.FRONT_MATTER_SEPARATOR,
        limit = 3,
      )

    // Check if the split resulted in at least three parts
    // (front matter start, front matter content, markdown content).
    // If not, it means the note does not contain front matter or
    // is not properly formatted, so return the whole note.
    if (parts.size < 3) {
      throw MissingFrontmatterException(
        "Could not parse frontmatter did not find 3 parts after splitting based on [---]",
        Val(noteEntireContentRaw, ValType.NOTE_CONTENT_RAW),
        Val(fileForLoggingPurposes, ValType.FILE),
        Val(ThorgDocNoteId.NoteMustHaveFrontMatter, ValType.SERVER_DOC_NOTE_ID),
      )
    }

    val frontMatterRaw = parts[1]
    // Check if the markdown content starts with a newline and remove it
    val markdownContent = parts[2]
    return MarkdownFrontmatter(
      cleanFromExtraNewLineAtStart(frontMatterRaw),
      cleanFromExtraNewLineAtStart(markdownContent),
    )
  }

  private fun cleanFromExtraNewLineAtStart(content: String): String =
    when {
      content.startsWith("\r\n") -> content.substring(2)
      content.startsWith("\n") -> content.substring(1)
      else -> content
    }
}

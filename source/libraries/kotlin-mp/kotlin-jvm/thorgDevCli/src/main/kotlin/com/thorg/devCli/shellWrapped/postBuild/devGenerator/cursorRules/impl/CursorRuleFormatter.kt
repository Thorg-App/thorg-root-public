package com.thorg.devCli.shellWrapped.postBuild.devGenerator.cursorRules.impl

import com.thorg.thorg.serverInterface.data.reply.NoteApiReply

/** Class responsible for formatting the cursor rules. */
class CursorRuleFormatter {
  fun formatRule(
    frontmatterRaw: String,
    notesSorted: List<NoteApiReply>,
  ): String {
    val builder = StringBuilder()

    builder.append(formatFrontmatter(frontmatterRaw))
    builder.append(formatContent(notesSorted))

    return builder.toString()
  }

  private fun formatContent(notesSorted: List<NoteApiReply>): StringBuilder {
    val builder = StringBuilder()

    // Add updated content.
    notesSorted.forEach {
      builder.appendLine(
        "### ${it.title}",
      )

      builder.appendLine(
        it.md,
      )

      builder.appendLine()
      builder.appendLine("---")
      builder.appendLine()
    }

    return builder
  }

  private fun formatFrontmatter(frontmatterRaw: String): String {
    val builder = StringBuilder()

    // Add frontmatter
    builder.appendLine("---")
    builder.append(frontmatterRaw)
    builder.appendLine("---")
    return builder.toString()
  }
}

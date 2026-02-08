package com.thorg.core.git.conflict

import com.asgard.core.extensions.joinLines
import com.asgard.git.data.GitConflictSegment
import com.asgard.git.data.GitConflictingFile
import com.thorg.core.Constants

private data class LineContext(
  private val frontMatterSeparatorCount: Int,
) {
  fun evaluate(line: String): LineContext {
    var stagingFrontMatterSeparatorCount = frontMatterSeparatorCount

    if (isFrontMatterSeparator(line)) {
      stagingFrontMatterSeparatorCount++
    }

    return LineContext(stagingFrontMatterSeparatorCount)
  }

  private fun isFrontMatterSeparator(line: String): Boolean = line.trim() == Constants.FRONT_MATTER_SEPARATOR

  fun isInMarkdownSection(): Boolean = frontMatterSeparatorCount >= 2

  fun copy(): LineContext = LineContext(frontMatterSeparatorCount)

  override fun toString(): String =
    "LineContext(isInMarkdownSection=${isInMarkdownSection()}, frontMatterSeparatorCount=$frontMatterSeparatorCount)"

  companion object {
    fun join(
      ourContext: LineContext,
      theirContext: LineContext,
    ): LineContext =
      LineContext(
        frontMatterSeparatorCount =
          maxOf(
            ourContext.frontMatterSeparatorCount,
            theirContext.frontMatterSeparatorCount,
          ),
      )
  }
}

private data class MarkdownLinesWithContext(
  val lines: List<String>,
  val context: LineContext,
)

class GitConflictingFileUtil {
  /**
   * Returns the markdown part of conflicting file. This is used in cases where we want
   * to have a strategy to merge the front matter while leaving the markdown alone
   * with GIT conflict markers within the markdown. */
  fun getMarkdownPartOfConflict(gitConflictingFile: GitConflictingFile): String {
    val markdownCollector = mutableListOf<String>()
    var context = LineContext(0)

    for (segment in gitConflictingFile.segments) {
      if (segment.isThereConflict()) {
        // There is a conflict, we will need to figure out which parts make it into
        // the markdownCollector and which parts are FrontMatter. While we are doing
        // that we need to account that conflict segments could have both markdown
        // and FrontMatter within the same conflict segment.
        val ours = getMarkdownLines(context.copy(), segment.ours())
        val theirs = getMarkdownLines(context.copy(), segment.theirs())

        markdownCollector.addAll(reconstructConflictForGivenLines(ours, theirs, segment))

        // We have gone through the two sides of the conflict segment, now as we get out of
        // this conflict we need to have our overall context take into account both contexts.
        // For the next segment to have an idea of where we are in the file.
        context = LineContext.join(ours.context, theirs.context)
      } else {
        // No conflict let's walk through the lines and update the
        // context as we go, and collect the lines.
        // We first need to update the line context prior to knowing what
        // to do with the line.
        val (markdownLines, newContext) = getMarkdownLines(context.copy(), segment.common())

        markdownCollector.addAll(markdownLines)
        context = newContext
      }
    }

    return markdownCollector.joinLines()
  }
}

private fun reconstructConflictForGivenLines(
  ours: MarkdownLinesWithContext,
  theirs: MarkdownLinesWithContext,
  segment: GitConflictSegment,
): Collection<String> {
  // When there is no conflict we don't want to add any markers.
  if (ours.lines.isEmpty() && theirs.lines.isEmpty()) {
    return emptyList()
  }

  // There is some conflict:
  val reconstructed = mutableListOf<String>()
  reconstructed.add(segment.oursStartMarker())
  reconstructed.addAll(ours.lines)
  reconstructed.add(segment.conflictTransitionMarker())
  reconstructed.addAll(theirs.lines)
  reconstructed.add(segment.theirsEndMarker())

  return reconstructed
}

private fun getMarkdownLines(
  valInputContext: LineContext,
  lines: List<String>,
): MarkdownLinesWithContext {
  val markdownCollector = mutableListOf<String>()
  var context = valInputContext

  for (line in lines) {
    // We first want to use the state of the previous context to determine
    // whether we are in a markdown section or not. And then modify the context
    // Such that when we are in the file
    //
    // ---
    //
    // ---  <-- This is the second one if we were to first evaluate context
    //          the closing brace of front matter would be deemed as markdown.
    if (context.isInMarkdownSection()) {
      markdownCollector.add(line)
    }

    context = context.evaluate(line)
  }

  return MarkdownLinesWithContext(markdownCollector, context)
}

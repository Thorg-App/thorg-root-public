package com.asgard.git.data.diff

import com.asgard.core.annotation.VibedIn
import com.asgard.core.data.LLMModel
import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import kotlinx.serialization.Serializable

/**
 * Represents changes to a specific file in a git diff operation.
 */
@VibedIn(LLMModel.Claude_3_7)
@Serializable
data class FileDiff(
  /**
   * The type of change that occurred to this file
   */
  val changeType: ChangeType,
  /**
   * The path of the file in the old revision.
   * For ADDED files, this will be null.
   */
  val oldPath: String?,
  /**
   * The path of the file in the new revision.
   * For DELETED files, this will be null.
   */
  val newPath: String?,
  /**
   * List of hunks (sections of changes) within the file
   */
  val hunks: List<DiffHunk>,
  /**
   * Binary indicates if the file is treated as binary by Git rather than text
   */
  val isBinary: Boolean,
  /**
   * For RENAMED and COPIED files, represents how similar the old and new files are (0-100)
   */
  val similarityIndex: Int? = null,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  /**
   * Returns the total number of lines added across all hunks
   */
  fun totalLinesAdded(): Int =
    hunks.sumOf { hunk ->
      countLinesWithPrefix(hunk.rawContent, '+')
    }

  /**
   * Returns the total number of lines deleted across all hunks
   */
  fun totalLinesDeleted(): Int =
    hunks.sumOf { hunk ->
      countLinesWithPrefix(hunk.rawContent, '-')
    }

  /**
   * Helper method to count lines in raw hunk content with a specific prefix
   */
  private fun countLinesWithPrefix(
    content: String,
    prefix: Char,
  ): Int = content.lines().count { line -> line.startsWith(prefix) }

  /**
   * Checks if this file diff represents a binary file change
   */
  fun isBinaryChange(): Boolean = isBinary

  /**
   * Returns whether this diff has actual content changes (has hunks)
   */
  fun hasContentChanges(): Boolean = hunks.isNotEmpty()
}

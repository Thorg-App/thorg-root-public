package com.asgard.git.data.diff

import com.asgard.core.annotation.VibedIn
import com.asgard.core.data.LLMModel
import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import kotlinx.serialization.Serializable

/**
 * Represents a section of changes (hunk) within a file diff.
 * A hunk is a continuous section of changes in a file.
 */
@VibedIn(LLMModel.Claude_3_7)
@Serializable
data class DiffHunk(
  /**
   * The starting line in the old version of the file
   */
  val oldStartLine: Int,
  /**
   * The number of lines in the old version of the file that this hunk spans
   */
  val oldLineCount: Int,
  /**
   * The starting line in the new version of the file
   */
  val newStartLine: Int,
  /**
   * The number of lines in the new version of the file that this hunk spans
   */
  val newLineCount: Int,
  /**
   * The raw content of this hunk
   */
  val rawContent: String,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)
}

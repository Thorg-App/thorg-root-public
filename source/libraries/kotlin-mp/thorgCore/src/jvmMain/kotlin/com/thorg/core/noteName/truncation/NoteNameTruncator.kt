package com.thorg.core.noteName.truncation

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.text.parse.wordsplitter.WordSplitter
import com.thorg.core.noteName.truncation.impl.DefaultNoteNameTruncator

/**
 * Configuration for the NoteNameTruncator.
 *
 * @property beginningPercentage The percentage of the available character budget allocated to the beginning portion.
 * @property endPercentage The percentage of the available character budget allocated to the end portion.
 */
data class TruncationConfig(
  val beginningPercentage: Int = 25,
  val endPercentage: Int = 75,
) {
  init {
    require(beginningPercentage in 0..100) { "beginningPercentage must be between 0 and 100." }
    require(endPercentage in 0..100) { "endPercentage must be between 0 and 100." }
    require(beginningPercentage + endPercentage == 100) { "The sum of beginningPercentage and endPercentage must be 100." }
  }
}

/**
 * [NoteNameTruncator](thorg://notes/216vfxnxp73kqsiyi273qie)
 */
@AnchorPoint("anchor_point.92FT2VrHQFmhqp8Muid8GHqH")
interface NoteNameTruncator {
  /**
   * Truncates the given input string if its length exceeds maxSize.
   *
   * @param input The string to truncate.
   * @param maxSize The maximum allowed length of the output string.
   * @return The truncated string, or the original string if it's within the size limit.
   */
  fun truncate(
    input: String,
    maxSize: Int,
  ): String

  companion object {
    /** '...' how many dots  */
    const val ELLIPSES_COUNT = 3
    const val MIN_ALLOWS_MAX_SIZE = 16

    /**
     * Provides a standard instance of the NoteNameTruncator with default configuration.
     */
    fun standard(): NoteNameTruncator =
      DefaultNoteNameTruncator(
        config = TruncationConfig(),
        wordSplitter = WordSplitter.standard(),
      )
  }
}

package com.thorg.core.noteName.truncation.impl

import com.asgard.core.text.parse.wordsplitter.WordSplitter
import com.thorg.core.noteName.truncation.NoteNameTruncator
import com.thorg.core.noteName.truncation.TruncationConfig
import kotlinx.coroutines.CancellationException

/**
 * Default implementation of NoteNameTruncator that provides fallback behavior.
 *
 * This implementation attempts to use WordAwareNoteNameTruncator for intelligent
 * word-boundary-preserving truncation, but falls back to SimpleNoteNameTruncator
 * if any exception occurs during processing.
 *
 * Note [[WordAwareNoteNameTruncator]] expects this class to perfrom the fallback,
 * if any changes to this class are made, then make sure you update the documentation
 * of [[WordAwareNoteNameTruncator]] accordingly.
 */
internal class DefaultNoteNameTruncator(
  private val config: TruncationConfig,
  private val wordSplitter: WordSplitter,
) : NoteNameTruncator {
  private val primaryTruncator = WordAwareNoteNameTruncator(config, wordSplitter)
  private val fallbackTruncator = SimpleNoteNameTruncator(config)

  override fun truncate(
    input: String,
    maxSize: Int,
  ): String =
    try {
      primaryTruncator.truncate(input, maxSize)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      fallbackTruncator.truncate(input, maxSize)
    }
}

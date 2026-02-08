package com.asgard.git.data.diff

import com.asgard.core.annotation.VibedIn
import com.asgard.core.data.LLMModel
import kotlinx.serialization.Serializable

/**
 * Represents the type of change that occurred to a file in a git diff.
 */
@VibedIn(LLMModel.Claude_3_7)
@Serializable
enum class ChangeType {
  /**
   * File was added in the new revision
   */
  ADDED,

  /**
   * File was modified between revisions
   */
  MODIFIED,

  /**
   * File was deleted in the new revision
   */
  DELETED,

  /**
   * File was renamed between revisions
   */
  RENAMED,

  /**
   * File was copied in the new revision
   */
  COPIED,
}

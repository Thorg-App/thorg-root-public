package com.asgard.git.data.diff

import com.asgard.core.annotation.VibedIn
import com.asgard.core.data.LLMModel
import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import kotlinx.serialization.Serializable

/**
 * Represents the result of a git diff operation between two revisions.
 * This provides a structured representation of file changes.
 */
@VibedIn(LLMModel.Claude_3_7)
@Serializable
data class DiffResult(
  /**
   * The old revision used in the diff (e.g., commit hash, branch name, or ref like HEAD~1)
   */
  val oldRevision: String,
  /**
   * The new revision used in the diff (e.g., commit hash, branch name, or ref like HEAD)
   */
  val newRevision: String,
  /**
   * List of all file changes detected between the old and new revisions
   */
  val fileChanges: List<FileDiff>,
  /**
   * Path filter that was applied to the diff, if any
   */
  val pathFilter: String?,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  /**
   * Returns only the files that were added in this diff
   */
  fun addedFiles(): List<FileDiff> = fileChanges.filter { it.changeType == ChangeType.ADDED }

  /**
   * Returns only the files that were modified in this diff
   */
  fun modifiedFiles(): List<FileDiff> = fileChanges.filter { it.changeType == ChangeType.MODIFIED }

  /**
   * Returns only the files that were deleted in this diff
   */
  fun deletedFiles(): List<FileDiff> = fileChanges.filter { it.changeType == ChangeType.DELETED }

  /**
   * Returns only the files that were renamed in this diff
   */
  fun renamedFiles(): List<FileDiff> = fileChanges.filter { it.changeType == ChangeType.RENAMED }

  /**
   * Returns only the files that were copied in this diff
   */
  fun copiedFiles(): List<FileDiff> = fileChanges.filter { it.changeType == ChangeType.COPIED }

  /**
   * Returns whether the diff contains any changes
   */
  fun hasChanges(): Boolean = fileChanges.isNotEmpty()
}

package com.thorg.core.index

import com.asgard.core.file.FilePath
import com.thorg.core.data.core.Note

/**
 * Result of attempting to get or index a file.
 *
 * Represents all possible outcomes when ensuring a file is processed and potentially indexed.
 */
sealed interface FileIndexingResult {
  /**
   * File was successfully indexed as a markdown note.
   * The note is now available in PathToNoteMap.
   */
  data class Indexed(
    val note: Note,
  ) : FileIndexingResult

  /**
   * File is not a markdown file (no .md extension or markdown content).
   */
  data class NotMarkdown(
    val filePath: FilePath,
  ) : FileIndexingResult

  /**
   * File is not located within any vault boundaries.
   */
  data class NotInVault(
    val filePath: FilePath,
  ) : FileIndexingResult

  /**
   * File is markdown but could not be parsed.
   * Common causes: missing frontmatter, invalid YAML, missing required fields.
   * Check kernel logs for specific parse error details.
   */
  data class ParseFailed(
    val filePath: FilePath,
  ) : FileIndexingResult

  /**
   * File does not exist at the specified path.
   */
  data class FileNotFound(
    val filePath: FilePath,
  ) : FileIndexingResult
}

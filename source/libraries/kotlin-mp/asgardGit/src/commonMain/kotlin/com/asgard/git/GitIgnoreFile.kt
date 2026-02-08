package com.asgard.git

import com.asgard.core.annotation.VibedIn
import com.asgard.core.data.LLMModel
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory

/**
 * Represents and manages a .gitignore file within a specified parent directory.
 * Provides functionality to ensure specific entries exist in the file.
 *
 * @property parentDirectory The directory containing the .gitignore file.
 * @property out The logger instance.
 * @property gitIgnoreFile The File handle for the .gitignore file.
 */
@VibedIn(
  LLMModel.Gemini_2_5,
  "Looked through and performed minor refactoring",
)
class GitIgnoreFile(
  private val parentDirectory: Directory,
  outFactory: OutFactory,
) {
  // Get a logger specific to this class
  private val out: Out = outFactory.getOutForClass(GitIgnoreFile::class)

  // Resolve the .gitignore file within the parent directory
  val gitIgnoreFile: File = parentDirectory.resolve(".gitignore")

  /**
   * Ensures that the specified entry exists in the .gitignore file.
   *
   * If the .gitignore file does not exist, it will be created with the
   * optional comment and the required entry.
   * If the file exists but does not contain the entry, the entry will be
   * appended on a new line.
   * If the file exists and already contains the entry, no changes are made.
   *
   * Note: Git's path matching uses Unix-style forward slashes (/). This
   * method assumes entries are provided in the correct format.
   *
   * @param entry The gitignore pattern to ensure exists (e.g., "logs/", "*.tmp").
   * @param comment An optional comment to add to the entry.
   */
  suspend fun ensureEntryExists(
    entry: String,
    entryType: ValType = ValType.GIT_IGNORE_ENTRY_SYSTEM_CREATED,
    comment: String? = null,
  ) {
    // Check if the .gitignore file exists
    if (!gitIgnoreFile.exists()) {
      ensureEntryExistsFileDidNotExistImpl(entry, entryType, comment)
    } else {
      ensureEntryExistsFileExists(entry, comment)
    }
  }

  private suspend fun ensureEntryExistsFileExists(
    entry: String,
    comment: String?,
  ) {
    // File exists, check if the entry is present
    out.info(
      "Found .gitignore file in directory.",
      Val(parentDirectory, ValType.DIRECTORY),
    )
    val currentContent = gitIgnoreFile.readText()

    // Simple check if the exact entry string exists.
    // More robust checks could involve line-by-line parsing if needed.
    if (!currentContent.contains(entry)) {
      // Entry not found, append it
      out.info(
        "Entry not found in .gitignore. Adding it.",
        Val(entry, ValType.GIT_IGNORE_ENTRY_SYSTEM_CREATED),
        Val(gitIgnoreFile.absoluteNormalizedPathStr, ValType.FILE_PATH_STRING),
      )

      appendFormattedContent(entry, comment)
    } else {
      // Entry already exists
      out.info(
        "Entry already present in .gitignore. No changes needed.",
        Val(entry, ValType.GIT_IGNORE_ENTRY_SYSTEM_CREATED),
        Val(gitIgnoreFile.absoluteNormalizedPathStr, ValType.FILE_PATH_STRING),
      )
    }
  }

  private suspend fun ensureEntryExistsFileDidNotExistImpl(
    entry: String,
    entryType: ValType,
    comment: String?,
  ) {
    // File does not exist, create it
    out.info(
      "Did not find .gitignore file in directory. Creating one.",
      Val(parentDirectory, ValType.DIRECTORY),
    )

    // Write the initial content to the new file
    appendFormattedContent(entry, comment)

    out.info(
      "Created .gitignore and added entry.",
      Val(entry, entryType),
      Val(gitIgnoreFile.absoluteNormalizedPathStr, ValType.FILE_PATH_STRING),
    )
  }

  private fun appendFormattedContent(
    entry: String,
    comment: String?,
  ) {
    gitIgnoreFile.appendText(buildContent(comment, entry))
  }

  private fun buildContent(
    comment: String?,
    entry: String,
  ): String {
    val initialContent =
      buildString {
        // Add comment if provided
        if (comment != null) {
          appendLine(comment)
        }

        // Add the required entry as new line
        appendLine(entry)
      }
    return initialContent
  }
}

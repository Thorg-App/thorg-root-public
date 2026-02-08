package com.asgard.core.file

/**
 * Result of file name validation with specific failure reasons.
 *
 * Uses sealed class for compile-time exhaustiveness checking.
 */
sealed class FileNameValidationResult {

  /** Name is valid for cross-platform file systems. */
  data object Valid : FileNameValidationResult()

  /** Name is blank (empty or whitespace-only). */
  data object NameIsBlank : FileNameValidationResult()

  /**
   * Name contains forbidden characters.
   *
   * @param forbiddenCharsFound The specific forbidden characters found in the name, in order of appearance.
   */
  data class ContainsForbiddenCharacters(val forbiddenCharsFound: List<Char>) : FileNameValidationResult() {
    /**
     * Formats the forbidden characters for user display.
     * Example: "[<], [>], [:]"
     */
    fun formatForDisplay(): String = forbiddenCharsFound.joinToString(", ") { "[$it]" }
  }

  /** Name contains ASCII control characters (0x00-0x1F). */
  data object ContainsControlCharacters : FileNameValidationResult()

  /**
   * Name ends with a forbidden suffix.
   *
   * @param suffix The forbidden suffix: either "." (period) or " " (space).
   */
  data class EndsWithForbiddenSuffix(val suffix: Char) : FileNameValidationResult()
}

/**
 * Cross-platform file name validation utilities.
 *
 * Validates that a name can be used as a file name across
 * Windows, macOS, and Linux file systems.
 */
object FileNameValidation {

  /**
   * Characters forbidden in file names across all platforms.
   *
   * This is the union of forbidden characters from Windows, macOS, and Linux:
   * - Windows: < > : " / \ | ? *
   * - macOS: : /
   * - Linux: /
   *
   * Additionally, regex metacharacters are forbidden to support Lucene search:
   * - ^ $ : Reserved for regex start/end anchors (Lucene uses ^ for start-of-line matching)
   */
  private val FORBIDDEN_CHARS = setOf('<', '>', ':', '"', '/', '\\', '|', '?', '*', '^', '$')

  /**
   * Validates the given name and returns a detailed result.
   *
   * A name is considered valid if it:
   * - Is not blank (empty or whitespace-only)
   * - Does not contain forbidden characters (< > : " / \ | ? * ^ $)
   * - Does not contain ASCII control characters (0x00-0x1F)
   * - Does not end with a period (.)
   * - Does not end with a space
   *
   * @param name The potential file name to validate
   * @return [FileNameValidationResult.Valid] if valid, or a specific failure reason
   */
  fun validateFileName(name: String): FileNameValidationResult {
    if (name.isBlank()) {
      return FileNameValidationResult.NameIsBlank
    }

    val forbiddenCharsFound = findForbiddenCharacters(name)
    if (forbiddenCharsFound.isNotEmpty()) {
      return FileNameValidationResult.ContainsForbiddenCharacters(forbiddenCharsFound)
    }

    if (hasControlCharacters(name)) {
      return FileNameValidationResult.ContainsControlCharacters
    }

    val forbiddenSuffix = getForbiddenSuffix(name)
    if (forbiddenSuffix != null) {
      return FileNameValidationResult.EndsWithForbiddenSuffix(forbiddenSuffix)
    }

    return FileNameValidationResult.Valid
  }

  /**
   * Checks if the given name is valid as a file name across all platforms.
   *
   * A name is considered file-friendly if it:
   * - Is not blank (empty or whitespace-only)
   * - Does not contain forbidden characters (< > : " / \ | ? * ^ $)
   * - Does not contain ASCII control characters (0x00-0x1F)
   * - Does not end with a period (.)
   * - Does not end with a space
   *
   * @param name The potential file name to validate
   * @return true if the name is valid across all platforms, false otherwise
   */
  fun isFileFriendlyName(name: String): Boolean =
    validateFileName(name) is FileNameValidationResult.Valid

  /**
   * Finds all forbidden characters in the name, preserving order of first occurrence.
   */
  private fun findForbiddenCharacters(name: String): List<Char> =
    name.filter { it in FORBIDDEN_CHARS }.toSet().toList()

  private fun hasControlCharacters(name: String): Boolean =
    name.any { it.code < 32 }

  private fun getForbiddenSuffix(name: String): Char? =
    when {
      name.endsWith('.') -> '.'
      name.endsWith(' ') -> ' '
      else -> null
    }
}

package com.thorg.core.exception

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.NonRetryableException

/**
 * Thrown when a note file exists but could not be indexed, typically due to:
 * - Missing frontmatter section
 * - Missing required id field in frontmatter
 * - Invalid YAML in frontmatter
 * - Other parse failures
 *
 * Check kernel logs for specific error details.
 */
class NoteCouldNotBeIndexedException(
  message: String,
  filePath: String,
) : NonRetryableException(message, Val(filePath, ValType.FILE_PATH_STRING))

package com.thorg.core.markdown.shallowParse.data

enum class ShallowParseStatusType {
  SUCCESS_SHALLOW_PARSE,
  MISSING_FILE,

  /**
   * We separate this from missing/deleted file to be nicer to the customer
   * when the file gets malformed after it has been indexed. We cannot process it
   * appropriately but at least we can allow the customer to search for it using
   * its previous state.
   * */
  COULD_NOT_PARSE,
  NOT_MARKDOWN_FILE,
}

sealed class ShallowParseStatus(
  val type: ShallowParseStatusType,
) {
  val isShallowParseSuccess: Boolean
    get() = type == ShallowParseStatusType.SUCCESS_SHALLOW_PARSE

  object ShallowParseSuccess : ShallowParseStatus(ShallowParseStatusType.SUCCESS_SHALLOW_PARSE)

  /**
   * A required frontmatter field is missing or empty.
   *
   * Example: `id` or `updated` field not present or blank.
   */
  data class MissingRequiredField(
    val fieldName: String,
  ) : ShallowParseStatus(
      ShallowParseStatusType.COULD_NOT_PARSE,
    )

  /**
   * A frontmatter field has an invalid value.
   *
   * Examples:
   * - `id` field contains spaces
   * - `updated` field is not a valid number
   * - Date field is in wrong format (ISO8601 instead of millis since epoch)
   */
  data class InvalidFrontmatterField(
    val fieldName: String,
    val details: String,
  ) : ShallowParseStatus(ShallowParseStatusType.COULD_NOT_PARSE)

  /**
   * The entire frontmatter section is missing from the note.
   *
   * Note should start with `---` delimiter.
   */
  object MissingFrontmatterSection : ShallowParseStatus(ShallowParseStatusType.COULD_NOT_PARSE)

  /**
   * File was deleted/moved between receiving event and attempting to parse.
   *
   * Edge case: rapid file creation and deletion.
   */
  object FileMissing : ShallowParseStatus(ShallowParseStatusType.MISSING_FILE)

  object NotMarkdownFile : ShallowParseStatus(ShallowParseStatusType.NOT_MARKDOWN_FILE)

  /**
   * Generate log-friendly message describing the failure.
   *
   * Used for structured logging with specific field names for searchability.
   */
  fun toLogMessage(): String =
    when (this) {
      is MissingRequiredField -> "missing_required_field=[$fieldName]"
      is InvalidFrontmatterField -> "invalid_frontmatter_field=[$fieldName] details=[$details]"
      is MissingFrontmatterSection -> "missing_frontmatter_section"
      is NotMarkdownFile -> "file_not_markdown"
      is FileMissing -> "file_is_missing_before_parse"
      is ShallowParseSuccess -> "shallow_parse_success"
    }

  /**
   * Generate user-friendly message describing the failure.
   *
   * Used in exception messages shown to end users.
   */
  fun toUserMessage(): String =
    when (this) {
      is MissingRequiredField -> "Missing required field '$fieldName' in frontmatter"
      is InvalidFrontmatterField -> "Invalid frontmatter field '$fieldName': $details"
      is MissingFrontmatterSection -> "Note is missing frontmatter section (should start with ---)"
      is NotMarkdownFile -> "File is not a markdown file"
      is FileMissing -> "File was deleted during processing"
      is ShallowParseSuccess -> "Shallow parse succeeded"
    }
}

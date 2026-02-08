package com.asgard.core.config.docVal

/**
 * Represents a value paired with its documentation.
 *
 * The DocVal pattern allows JSON files to be self-documenting by pairing
 * each value with a corresponding `__thorg_doc_do_not_edit` field.
 *
 * Convention:
 * - `fieldName__thorg_doc_do_not_edit` - documentation for a field
 * - `_doc_format__thorg_doc_do_not_edit` - top-level format explanation
 * - `_top_level__thorg_doc_do_not_edit` - top-level document description
 *
 * Example:
 * ```kotlin
 * DocVal(
 *   value = mapOf("key" to someValue),
 *   doc = "Description of this configuration..."
 * )
 * ```
 */
data class DocVal<T>(
  val value: T,
  val doc: String
)

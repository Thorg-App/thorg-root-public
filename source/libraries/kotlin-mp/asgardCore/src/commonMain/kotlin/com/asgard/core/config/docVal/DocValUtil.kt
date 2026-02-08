package com.asgard.core.config.docVal

/**
 * Utilities for working with DocVal pattern in JSON structures.
 *
 * The DocVal pattern allows JSON files to be self-documenting by pairing
 * each value with a corresponding `__thorg_doc_do_not_edit` field.
 */
object DocValUtil {
  /**
   * Suffix used for documentation fields in the DocVal pattern.
   *
   * Fields with this suffix contain documentation that is auto-generated
   * and should not be manually edited.
   */
  const val DOC_SUFFIX = "__thorg_doc_do_not_edit"

  /**
   * Field name for top-level document description.
   */
  const val TOP_LEVEL_DOC_FIELD = "_top_level$DOC_SUFFIX"

  /**
   * Field name for document format explanation.
   */
  const val DOC_FORMAT_FIELD = "_doc_format$DOC_SUFFIX"

  /**
   * Returns the documentation field name for a given field.
   *
   * @param fieldName The base field name (without doc suffix)
   * @return The corresponding documentation field name
   *
   * Example:
   * ```kotlin
   * DocValUtil.docFieldName("vaults") // Returns "vaults__thorg_doc_do_not_edit"
   * ```
   */
  fun docFieldName(fieldName: String): String = "$fieldName$DOC_SUFFIX"

  /**
   * Extracts a DocVal from a JSON object map.
   *
   * Looks for a field and its corresponding doc field in the object.
   *
   * @param obj The object containing the field and its doc
   * @param fieldName The name of the field (without doc suffix)
   * @return DocVal with the value and documentation
   * @throws IllegalArgumentException if either the field or its doc are missing or invalid
   *
   * Example:
   * ```kotlin
   * val obj = mapOf("settings" to mapOf(...), "settings__thorg_doc_do_not_edit" to "Description")
   * val docVal = DocValUtil.extract<Map<String, Any?>>(obj, "settings")
   * // Returns: DocVal(value = {...}, doc = "Description")
   * ```
   */
  @Suppress("UNCHECKED_CAST")
  fun <T> extract(obj: Map<String, Any?>, fieldName: String): DocVal<T> {
    val docFieldName = docFieldName(fieldName)

    if (!obj.containsKey(fieldName)) {
      throw IllegalArgumentException("Missing required field [$fieldName] in JSON object.")
    }

    if (!obj.containsKey(docFieldName)) {
      throw IllegalArgumentException("Missing required documentation field [$docFieldName] in JSON object.")
    }

    val value = obj[fieldName] as? T
      ?: throw IllegalArgumentException("Field [$fieldName] has unexpected type.")

    val doc = obj[docFieldName] as? String
      ?: throw IllegalArgumentException("Documentation field [$docFieldName] must be a string, but got [${obj[docFieldName]?.let { it::class.simpleName }}].")

    return DocVal(value, doc)
  }

  /**
   * Converts a DocVal into a plain map with field and its doc field.
   *
   * @param fieldName The name of the field (without doc suffix)
   * @param docVal The DocVal to convert
   * @return Map with both the value field and its doc field
   *
   * Example:
   * ```kotlin
   * val docVal = DocVal(value = mapOf(...), doc = "Description")
   * val obj = DocValUtil.toMap("settings", docVal)
   * // Returns: mapOf("settings" to mapOf(...), "settings__thorg_doc_do_not_edit" to "Description")
   * ```
   */
  fun <T> toMap(fieldName: String, docVal: DocVal<T>): Map<String, Any?> {
    return mapOf(
      fieldName to docVal.value,
      docFieldName(fieldName) to docVal.doc
    )
  }
}

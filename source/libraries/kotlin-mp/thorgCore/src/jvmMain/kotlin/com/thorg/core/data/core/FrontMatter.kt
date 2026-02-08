package com.thorg.core.data.core

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValDoc
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardIllegalStateException
import com.asgard.core.serialization.yaml.InternalYamlElement
import com.asgard.core.serialization.yaml.InternalYamlLiteral
import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.core.serialization.yaml.fromJsonElement
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/** Represents parsed YAML front matter from a Markdown note. */
@Serializable(with = FrontMatterSerializer::class)
data class FrontMatter(
  val data: InternalYamlMap,
) {

  /** Checks if the front matter map contains the given string key. */
  fun hasKey(key: String): Boolean = data.value.containsKey(InternalYamlLiteral(key))

  /** Gets the value associated with the given string key, if present. */
  fun get(key: String): InternalYamlElement? = data.value[InternalYamlLiteral(key)]

  companion object {
    /** Provides an empty FrontMatter instance. */
    fun empty(): FrontMatter = FrontMatter(InternalYamlMap(emptyMap()))

    /**
     * Parses frontmatter from JSON string.
     *
     * Frontmatter is sent as JSON over the wire for simplicity,
     * but stored as YAML in markdown files.
     *
     * @throws IllegalArgumentException if the JSON is not a valid object
     */
    fun parseFromJson(jsonString: String): FrontMatter {
      val jsonElement = JSON.parseToJsonElement(jsonString)
      require(jsonElement is JsonObject) {
        "Frontmatter JSON must be an object, got: [${jsonElement::class.simpleName}]"
      }
      return FrontMatter(fromJsonElement(jsonElement) as InternalYamlMap)
    }

    private val JSON = Json { ignoreUnknownKeys = true }
  }
}

/**
 * When anchor point is string returns that string.
 * When anchor point is a map returns a single value from map based on the
 * alphabetically sorted key name.
 *
 * When anchor point is not present returns null.
 * */
fun FrontMatter.getSingleAnchorPointOrNull(): String? {
  val anchorPoint = get("ap")

  if (anchorPoint == null) {
    return null
  }

  if (anchorPoint is InternalYamlLiteral) {
    return anchorPoint.value
  }

  if (anchorPoint is InternalYamlMap) {
    // Return the value of the first key in alphabetical order
    val firstKey =
      anchorPoint.value.keys.minOfOrNull { key ->
        if (key !is InternalYamlLiteral) {
          throw AsgardIllegalStateException(
            "Anchor point MAP should contain only string literal keys",
            Val(key, ValType.KEY_IN_ANCHOR_POINT_MAP),
            Val(anchorPoint, ValType.ANCHOR_POINT_IN_FRONTMATTER),
            ValDoc(ThorgDocNoteId.AnchorPointFrontmatterFormat),
          )
        }

        key.value
      }

    if (firstKey != null) {
      val value = anchorPoint.value[InternalYamlLiteral(firstKey)]

      if (value !is InternalYamlLiteral) {
        throw AsgardIllegalStateException(
          "Anchor point MAP should contain only string literal values",
          Val(value, ValType.VALUE_IN_ANCHOR_POINT_MAP),
          Val(anchorPoint, ValType.ANCHOR_POINT_IN_FRONTMATTER),
          ValDoc(ThorgDocNoteId.AnchorPointFrontmatterFormat),
        )
      }

      return value.value
    }

    throw AsgardIllegalStateException(
      "Anchor Point in FrontMatter must be either a string literal or a MAP with at least one key-value pair",
      Val(anchorPoint, ValType.ANCHOR_POINT_IN_FRONTMATTER),
      ValDoc(ThorgDocNoteId.AnchorPointFrontmatterFormat),
    )
  }

  throw IllegalStateException(
    "Anchor point in front matter (if it is added) should be a string literal or MAP, but got: [$anchorPoint]",
  )
}

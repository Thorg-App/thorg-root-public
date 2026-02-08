package com.thorg.core.data.config.workspaceJsonConfig

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.config.docVal.DocVal
import com.asgard.core.config.docVal.DocValUtil
import com.asgard.core.file.FilePath
import com.asgard.core.file.file
import com.asgard.core.serialization.AsgardJsonElementSerializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * [$THORG_WORKSPACE/.thorg/data/workspace_config.json](thorg://notes/owzao3g9z470tvkvcr2aj02)
 *
 * Handles reading and writing of workspace_config.json files.
 *
 * The workspace_config.json file follows a DocVal pattern where each field
 * has a corresponding `__thorg_doc_do_not_edit` field that describes it. The top level also
 * includes a `_doc_format__thorg_doc_do_not_edit` field explaining this convention.
 *
 * Unknown fields are preserved during read/write cycles to support forward
 * compatibility with future config versions.
 *
 * Example file structure:
 * ```json
 * {
 *   "_doc_format__thorg_doc_do_not_edit": "Keys ending in __thorg_doc_do_not_edit describe their sibling key...",
 *   "_top_level__thorg_doc_do_not_edit": "Configuration of Thorg Workspace...",
 *   "vaults": {
 *     "notes": {},
 *     "projects/work": {}
 *   },
 *   "vaults__thorg_doc_do_not_edit": "Defines vaults used by thorg workspace..."
 * }
 * ```
 */
@AnchorPoint("anchor_point.3VpZ6vcBAKDqfeDMZtxIiMm5.E")
class WorkspaceConfigJson(
  private val configFilePath: FilePath
) {
  /**
   * Cached raw JSON from the last read operation.
   * Used to preserve unknown fields during write operations.
   */
  private var cachedRawJsonObject: JsonObject? = null

  /**
   * Returns the path to the workspace_config.json file.
   */
  val path: FilePath
    get() = configFilePath

  /**
   * Reads and parses the workspace_config.json file.
   *
   * Validates that all required data fields are present. Doc fields
   * (ending in `__thorg_doc_do_not_edit`) are optional during read and
   * will be regenerated on write.
   *
   * @return The parsed workspace configuration data
   * @throws WorkspaceConfigException if the file is missing required data fields or is malformed
   *
   * Example:
   * ```kotlin
   * val configFile = WorkspaceConfigJson(filePath("/workspace/.thorg/data/workspace_config.json"))
   * val config = configFile.read()
   * println(config.vaults) // mapOf("notes" to VaultConfig(), ...)
   * ```
   */
  suspend fun read(): WorkspaceConfigData {
    val jsonText: String
    try {
      jsonText = file(configFilePath).readText()
    } catch (e: Exception) {
      throw WorkspaceConfigException(
        "Failed to read workspace_config.json file.",
        configFilePath,
        e
      )
    }

    val rawJsonElement: JsonElement
    try {
      rawJsonElement = json.parseToJsonElement(jsonText)
    } catch (e: Exception) {
      throw WorkspaceConfigException(
        "Failed to parse workspace_config.json file as JSON.",
        configFilePath,
        e
      )
    }

    if (rawJsonElement !is JsonObject) {
      throw WorkspaceConfigException(
        "workspace_config.json must contain a JSON object.",
        configFilePath
      )
    }

    val result = parseAndValidate(rawJsonElement)

    // Cache raw JSON to preserve unknown fields during write
    cachedRawJsonObject = rawJsonElement

    return result
  }

  /**
   * Writes workspace configuration data to the workspace_config.json file.
   *
   * Automatically adds all required documentation fields (using DocValUtil constants).
   * The file is formatted with 2-space indentation.
   *
   * Unknown fields from a previous `read()` operation are preserved to support
   * forward compatibility with future config versions.
   *
   * @param config The workspace configuration data to write
   * @throws WorkspaceConfigException if writing fails
   *
   * Example:
   * ```kotlin
   * val configFile = WorkspaceConfigJson(filePath("/workspace/.thorg/data/workspace_config.json"))
   * configFile.write(WorkspaceConfigData(
   *   vaults = mapOf(
   *     "notes" to VaultConfig(),
   *     "projects/work" to VaultConfig()
   *   )
   * ))
   * ```
   */
  suspend fun write(config: WorkspaceConfigData) {
    val vaultsMap = DocValUtil.toMap(
      "vaults",
      DocVal(config.vaults, WorkspaceConfigConstants.VAULTS_DOC_VALUE)
    )

    val knownFields = mutableMapOf<String, Any?>(
      DocValUtil.DOC_FORMAT_FIELD to WorkspaceConfigConstants.DOC_FORMAT_VALUE,
      DocValUtil.TOP_LEVEL_DOC_FIELD to WorkspaceConfigConstants.ROOT_DOC_VALUE
    )
    knownFields.putAll(vaultsMap)

    // Merge with cached JSON to preserve unknown fields
    val jsonStructure = if (cachedRawJsonObject != null) {
      // Convert cached JsonObject to mutable map
      val cachedMap = jsonObjectToMap(cachedRawJsonObject!!)
      // Known fields take precedence
      cachedMap.toMutableMap().apply { putAll(knownFields) }
    } else {
      knownFields
    }

    // Convert map to JsonObject for serialization
    val jsonElement = mapToJsonElement(jsonStructure)
    val jsonText = json.encodeToString(JsonElement.serializer(), jsonElement)

    try {
      file(configFilePath).writeText(jsonText)
    } catch (e: Exception) {
      throw WorkspaceConfigException(
        "Failed to write workspace_config.json file.",
        configFilePath,
        e
      )
    }
  }

  /**
   * Parses and validates the raw JSON structure.
   *
   * Doc fields (`*__thorg_doc_do_not_edit`) are not validated during read - they
   * are auto-generated documentation that will be regenerated on write.
   */
  private fun parseAndValidate(rawJsonObject: JsonObject): WorkspaceConfigData {
    val objMap = jsonObjectToMap(rawJsonObject)

    // Extract and validate vaults (only data field, doc field is optional)
    val vaults = extractVaults(objMap)

    return WorkspaceConfigData(vaults = vaults)
  }

  /**
   * Extracts the vaults data field (ignores doc field).
   *
   * Doc fields are optional during read - they are regenerated on write.
   */
  private fun extractVaults(obj: Map<String, Any?>): Vaults {
    if (!obj.containsKey("vaults")) {
      throw WorkspaceConfigException(
        "Missing required field [vaults] in workspace_config.json.",
        configFilePath
      )
    }

    @Suppress("UNCHECKED_CAST")
    val vaultsMap = obj["vaults"] as? Map<String, Any?>
      ?: throw WorkspaceConfigException(
        "Field [vaults] has unexpected type in workspace_config.json.",
        configFilePath
      )

    // Convert the vaults map to proper Vaults type
    // Note: VaultConfig is currently empty, so we discard any vault-specific
    // content from the JSON and create fresh VaultConfig instances. When
    // VaultConfig gains fields in the future, this will need to parse them.
    return vaultsMap.mapValues { VaultConfig() }
  }

  /**
   * Converts a JsonObject to a Map<String, Any?>.
   * JsonObject values are recursively converted to native Kotlin types.
   */
  private fun jsonObjectToMap(jsonObject: JsonObject): Map<String, Any?> {
    return jsonObject.mapValues { (_, value) ->
      jsonElementToAny(value)
    }
  }

  /**
   * Converts a JsonElement to a native Kotlin type (String, Number, Boolean, Map, List, null).
   */
  private fun jsonElementToAny(element: JsonElement): Any? {
    return when (element) {
      is JsonNull -> null
      is JsonObject -> jsonObjectToMap(element)
      is JsonArray -> element.map { jsonElementToAny(it) }
      is JsonPrimitive -> {
        when {
          element.isString -> element.content
          element.content == "true" -> true
          element.content == "false" -> false
          else -> {
            // Try to parse as number to preserve numeric types
            element.content.toLongOrNull()
              ?: element.content.toDoubleOrNull()
              ?: element.content
          }
        }
      }
    }
  }

  /**
   * Converts a Map to a JsonElement for serialization.
   */
  private fun mapToJsonElement(map: Map<String, Any?>): JsonElement {
    val content = map.mapValues { (_, value) ->
      anyToJsonElement(value)
    }
    return JsonObject(content)
  }

  /**
   * Converts a Kotlin value to a JsonElement.
   */
  @Suppress("UNCHECKED_CAST")
  private fun anyToJsonElement(value: Any?): JsonElement {
    return when (value) {
      null -> JsonNull
      is String -> JsonPrimitive(value)
      is Number -> JsonPrimitive(value)
      is Boolean -> JsonPrimitive(value)
      is Map<*, *> -> mapToJsonElement(value as Map<String, Any?>)
      is List<*> -> JsonArray(value.map { anyToJsonElement(it) })
      is AsgardJsonElementSerializable -> value.toJsonElement()
      else -> throw IllegalArgumentException(
        "Cannot serialize value of type [${value::class.simpleName}] to JsonElement. " +
          "Consider implementing AsgardJsonElementSerializable."
      )
    }
  }

  companion object {
    private val json = Json {
      prettyPrint = true
      prettyPrintIndent = "  "
    }
  }
}

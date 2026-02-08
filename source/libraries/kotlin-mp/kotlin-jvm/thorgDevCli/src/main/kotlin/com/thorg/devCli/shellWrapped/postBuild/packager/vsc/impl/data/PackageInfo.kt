package com.thorg.devCli.shellWrapped.postBuild.packager.vsc.impl.data

import com.asgard.core.annotation.LLMAssisted
import com.asgard.core.data.LLMModel
import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

/**
 * Represents the high-level structure of a package manifest file (like package.json).
 * Designed to be resilient to new fields being added to the JSON structure,
 * primarily focusing on extracting the 'version'.
 *
 * Use with Jackson ObjectMapper.
 */
@JsonIgnoreProperties(ignoreUnknown = true) // Key annotation to ignore fields not defined here
data class PackageInfo(
  // The field we care most about, marked as non-nullable assuming it's essential
  @JsonProperty("version")
  val version: String,
  // Other high-level fields you might want access to (optional)
  // Made nullable to handle cases where they might be missing in some JSONs
  @JsonProperty("name")
  val name: String? = null,
  @JsonProperty("displayName")
  val displayName: String? = null,
  @JsonProperty("description")
  val description: String? = null,
  @JsonProperty("publisher")
  val publisher: String? = null,
  // Representing nested objects as Maps. Use Map<String, Any> for more complex/mixed values.
  @JsonProperty("engines")
  val engines: Map<String, String>? = null,
  @JsonProperty("scripts")
  val scripts: Map<String, String>? = null,
  @JsonProperty("devDependencies")
  val devDependencies: Map<String, String>? = null,
  @JsonProperty("dependencies")
  val dependencies: Map<String, String>? = null,
  // Representing arrays
  @JsonProperty("categories")
  val categories: List<String>? = null,
  // Example of a more complex field represented generically
  @JsonProperty("contributes")
  val contributes: Map<String, Any>? = null,
  // Other known fields you might want (add as needed)
  @JsonProperty("readme")
  val readme: String? = null,
  @JsonProperty("main")
  val main: String? = null,
  @JsonProperty("activationEvents")
  val activationEvents: List<Any>? = null,
) {
  @LLMAssisted([LLMModel.Claude_3_7])
  fun getParsedVersion(): ParsedVersion {
    // Parse the version string according to semver (major.minor.patch-buildMetadata)
    val versionString = this.version

    // Split by hyphen to separate build metadata (if present)
    val parts = versionString.split(ParsedVersion.BUILD_NUMBER_DELIMITER, limit = 2)
    val versionCore = parts[0]
    val buildMetadata = if (parts.size > 1) parts[1] else null

    // Split the core version into major.minor.patch components
    val versionComponents = versionCore.split(".")
    require(versionComponents.size >= 3) { "Version string must have at least major.minor.patch components" }

    val major =
      versionComponents[0].toIntOrNull()
        ?: throw IllegalArgumentException("Invalid major version: ${versionComponents[0]}")
    val minor =
      versionComponents[1].toIntOrNull()
        ?: throw IllegalArgumentException("Invalid minor version: ${versionComponents[1]}")
    val patch =
      versionComponents[2].toIntOrNull()
        ?: throw IllegalArgumentException("Invalid patch version: ${versionComponents[2]}")

    return ParsedVersion(
      major = major,
      minor = minor,
      patch = patch,
      buildMetadata = buildMetadata,
    )
  }
}

data class ParsedVersion(
  val major: Int,
  val minor: Int,
  val patch: Int,
  val buildMetadata: String? = null,
) {
  companion object {
    const val BUILD_NUMBER_DELIMITER = "-"
  }

  fun toVersionString(): String {
    val baseVersion = "$major.$minor.$patch"

    return if (buildMetadata != null) "$baseVersion-$buildMetadata" else baseVersion
  }

  fun revPatch(buildMetadata: String? = null): ParsedVersion =
    ParsedVersion(
      major = this.major,
      minor = this.minor,
      patch = this.patch + 1,
      buildMetadata = buildMetadata,
    )
}

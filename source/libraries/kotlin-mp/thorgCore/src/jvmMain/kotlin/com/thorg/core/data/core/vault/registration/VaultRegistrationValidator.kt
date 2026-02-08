package com.thorg.core.data.core.vault.registration

import com.asgard.core.exception.surface.DeserializationException
import com.asgard.core.file.Directory
import com.asgard.core.serialization.yaml.InternalYamlLiteral
import com.asgard.core.serialization.yaml.YamlMapper
import com.thorg.core.data.core.FrontMatter
import com.thorg.core.markdown.shallowParse.impl.MarkdownUtil

/**
 * Validates a directory for vault registration by checking the state of root.md.
 */
class VaultRegistrationValidator(
  private val yamlMapper: YamlMapper,
) {
  /**
   * Validates the directory for vault registration.
   *
   * @param directory The directory to validate
   * @return The validation result indicating the state of root.md
   */
  fun validate(directory: Directory): RootMdValidationResult {
    val rootMdFile = directory.resolve("root.md")

    if (!rootMdFile.exists()) {
      return RootMdValidationResult.NoRootMd
    }

    val noteContent = rootMdFile.readText()

    // Parse frontmatter
    val frontMatter = try {
      val (frontMatterRaw, _) = MarkdownUtil.split(noteContent, rootMdFile)
      val frontMatterMap = yamlMapper.fromYamlString(frontMatterRaw)
      FrontMatter(frontMatterMap)
    } catch (e: DeserializationException) {
      return RootMdValidationResult.MalformedRootMd(
        missingField = "frontmatter",
        details = "Could not parse frontmatter: ${e.message}",
      )
    }

    // Check for 'id' field
    val idElement = frontMatter.get("id")
    val idValue = (idElement as? InternalYamlLiteral)?.value

    if (idValue.isNullOrBlank()) {
      return RootMdValidationResult.MalformedRootMd(
        missingField = "id",
        details = "root.md frontmatter must contain a non-blank 'id' field",
      )
    }

    return RootMdValidationResult.ValidRootMd
  }
}

/**
 * Result of validating a directory's root.md for vault registration.
 */
sealed class RootMdValidationResult {
  /** root.md does not exist in the directory */
  data object NoRootMd : RootMdValidationResult()

  /** root.md exists and has valid required fields */
  data object ValidRootMd : RootMdValidationResult()

  /**
   * root.md exists but is missing required fields or cannot be parsed
   *
   * @property missingField The name of the missing or invalid field
   * @property details Human-readable description of the issue
   */
  data class MalformedRootMd(
    val missingField: String,
    val details: String,
  ) : RootMdValidationResult()
}

package com.thorg.core.markdown.shallowParse

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.File
import com.asgard.core.serialization.yaml.InternalYamlLiteral
import com.asgard.core.serialization.yaml.YamlMapper
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.thorg.core.data.core.FrontMatter
import com.thorg.core.exception.InvalidFrontMatterValueException
import com.thorg.core.exception.MissingFrontMatterRequiredValueException
import com.thorg.core.markdown.shallowParse.data.ShallowParsedData
import com.thorg.core.markdown.shallowParse.impl.FrontMatterProcessor
import com.thorg.core.noteName.NoteNameUtil.Companion.generateParentNoteName

/**
 * ## Initialization
 * Use [[NoteShallowParserL1Factory]] to get an instance of [[NoteShallowParserL1].
 *
 * ## About
 * This interface represents a quick & shallow parser.
 *
 * It will focus on parsing the file name and the YAML FrontMatter.
 *
 * ## Main Use Case
 * It's main use case is to be used during initial startup of the application
 * where we want the users to be able to get to use the application ASAP without
 * having to wait for a full parse of the notes.
 *
 * ## Yaml FrontMatter usage
 * Since we will be parsing the YAML FrontMatter as part of initial startup
 * we should be careful what sort of data we put in FrontMatter. For example, we should not
 * put information such as access times within the YAML FrontMatter.
 * Not only such information would slow down our initial start up, but also would make
 * the note content look hefty if opened within a different tool (Eg. Dendron, IntelliJ) .
 *  */
interface NoteShallowParserL1 {
  fun shallowParse(file: File): ShallowParsedData

  companion object
}

fun NoteShallowParserL1.Companion.standard(yamlMapper: YamlMapper): NoteShallowParserL1 = NoteShallowParserL1Impl(yamlMapper)

class NoteShallowParserL1Impl(
  private val frontMatterProcessor: FrontMatterProcessor,
) : NoteShallowParserL1 {
  constructor(yamlMapper: YamlMapper) : this(
    FrontMatterProcessor(yamlMapper),
  )

  override fun shallowParse(file: File): ShallowParsedData {
    val separated = frontMatterProcessor.splitParseFrontMatter(file)

    // Wrap the InternalYamlMap in our FrontMatter class
    val frontMatter = FrontMatter(separated.frontMatterMap)

    // #tag.optimization-candidate: We are doing parsing without lazy evaluation.
    // Will hold off on optimizing for this until this is measured to be a bottleneck.
    //
    // One of the benefits of not doing lazy evaluation is that we can show the errors
    // that exist with the workspace right away. (It is also simpler to implement without
    // lazy evaluation).

    val fileNameWithoutExtension = file.name.substringBeforeLast(".")
    val fileNameWithoutExtensionLowercase = fileNameWithoutExtension.lowercase()

    // Get OS file modification time
    val osUpdatedMillis = file.lastModifiedEpochMillis()

    return ShallowParsedData(
      fileNameWithoutExtension = fileNameWithoutExtension,
      fileNameWithExtension = file.name,
      fullFilePath = file.absoluteNormalizedPathStr,
      frontMatterRaw = separated.frontMatterRaw,
      frontMatterMap = frontMatter.data, // Store the InternalYamlMap
      fmTitle = extractTitle(frontMatter),
      fmDesc = extractStringOrNull("desc", frontMatter),
      fmId = extractId(file, frontMatter),
      osUpdatedMillis = osUpdatedMillis,
      fileNameWithoutExtensionLowercase = fileNameWithoutExtensionLowercase,
      parentNoteNameLowercase = generateParentNoteName(fileNameWithoutExtensionLowercase),
      noteEntireTextRaw = separated.entireTextRaw,
      markdownContentRaw = separated.markdownRawWithoutFrontMatter,
    )
  }

  private fun extractId(
    file: File,
    frontMatter: FrontMatter,
  ): String {
    val idElement = frontMatter.get("id")
    val id = (idElement as? InternalYamlLiteral)?.value ?: ""
    if (id.isBlank()) {
      throw MissingFrontMatterRequiredValueException(
        "Front matter does not contain 'id' field value.",
        fieldName = "id",
        Val(ThorgDocNoteId.NoteFrontMatterMustHaveValidId, ValType.SERVER_DOC_NOTE_ID),
        Val(file, ValType.FILE),
      )
    }

    if (id.contains(" ")) {
      throw InvalidFrontMatterValueException(
        "Front matter 'id' field value cannot contain spaces.",
        fieldName = "id",
        details = "cannot contain spaces",
        Val(file, ValType.FILE),
        Val(ThorgDocNoteId.NoteFrontMatterMustHaveValidId, ValType.SERVER_DOC_NOTE_ID),
      )
    }
    return id
  }

  private fun extractTitle(frontMatter: FrontMatter): String? = extractStringOrNull("title", frontMatter)

  /** Helper to extract an optional string value from FrontMatter. */
  private fun extractStringOrNull(
    fieldName: String,
    frontMatter: FrontMatter,
  ): String? {
    val yamlElement = frontMatter.get(fieldName)

    if (yamlElement == null) {
      return null
    }
    // Ensure it's a string before returning its value
    return (yamlElement as? InternalYamlLiteral)?.value
  }
}

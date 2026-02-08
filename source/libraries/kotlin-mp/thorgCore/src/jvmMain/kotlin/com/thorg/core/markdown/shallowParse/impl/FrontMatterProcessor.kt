package com.thorg.core.markdown.shallowParse.impl

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.DeserializationException
import com.asgard.core.extensions.joinLines
import com.asgard.core.file.File
import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.core.serialization.yaml.YamlMapper
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.thorg.core.exception.CouldNotParseFrontMatterException
import com.thorg.core.extensions.isMarkdownExtension

data class FrontMatterAndMarkdown(
  val frontMatterRaw: String,
  val frontMatterMap: InternalYamlMap,
  val markdownRawWithoutFrontMatter: String,
  val entireTextRaw: String,
)

class FrontMatterProcessor(
  private val yamlMapper: YamlMapper,
) {
  fun splitParseFrontMatter(file: File): FrontMatterAndMarkdown {
    validateExtensionIsMarkdown(file)

    val noteEntireContentRaw = file.readText()

    return splitParseFrontMatter(noteEntireContentRaw, file)
  }

  /**
   * In the case of a Git merge conflict, we have access to a single conflict file
   * containing Git conflict markers. However, we currently parse that file into two
   * valid notes: the version which takes "their" changes, and the version which takes
   * "our" changes (See thorg://notes/a1gdyeu6loa6valatlg28zt/ on "ours"
   * vs "theirs").
   *
   * We expect to call the below `separate` function on these two note versions separately.
   * For each, we'd like to provide file information for logging purposes. But, there is
   * no file which actually represents "ours" or "theirs" versions, only the conflict file.
   *
   * So, the best we can do is supply the conflict file. To allow this, we expose
   * a `fileForLoggingPurposes` argument. This file should not be read for any purpose
   * other than logging.
   * */
  fun splitParseFrontMatter(
    noteEntireContentRaw: String,
    fileForLoggingPurposes: File,
  ): FrontMatterAndMarkdown {
    val (frontMatterRaw, extractMarkdownRaw) = MarkdownUtil.split(noteEntireContentRaw, fileForLoggingPurposes)

    val frontMatterMap = toFrontMatterMap(frontMatterRaw, fileForLoggingPurposes)

    return FrontMatterAndMarkdown(
      frontMatterRaw = frontMatterRaw,
      frontMatterMap = frontMatterMap,
      markdownRawWithoutFrontMatter = extractMarkdownRaw,
      entireTextRaw = noteEntireContentRaw,
    )
  }

  private fun toFrontMatterMap(
    frontMatterRaw: String,
    fileForLoggingPurposes: File,
  ): InternalYamlMap {
    val frontMatterMap =
      try {
        yamlMapper.fromYamlString(frontMatterRaw)
      } catch (exc: DeserializationException) {
        throw CouldNotParseFrontMatterException(
          "Could not parse FrontMatter",
          exc,
          Val(fileForLoggingPurposes, ValType.FILE),
          Val(ThorgDocNoteId.NoteMustHaveFrontMatter, ValType.SERVER_DOC_NOTE_ID),
        )
      }
    return frontMatterMap
  }

  fun rejoin(
    frontMatter: InternalYamlMap,
    markdownWithoutFrontMatter: String,
  ): String =
    listOf(
      TokenConstants.FRONT_MATTER_SEPARATOR,
      yamlMapper.toYamlString(frontMatter),
      TokenConstants.FRONT_MATTER_SEPARATOR,
      markdownWithoutFrontMatter,
    ).joinLines()

  private fun validateExtensionIsMarkdown(file: File) {
    if (!file.isMarkdownExtension()) {
      throw CouldNotParseFrontMatterException(
        "File extension is not '.md'",
        Val(file, ValType.FILE),
        Val(ThorgDocNoteId.NoteNameMustHaveMarkdownExtension, ValType.SERVER_DOC_NOTE_ID),
      )
    }
  }
}

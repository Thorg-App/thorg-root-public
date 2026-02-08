package com.thorg.testsetup

import com.asgard.core.serialization.yaml.InternalYamlMap
import com.thorg.core.markdown.shallowParse.data.ShallowParsedData

class TestShallowParsedDataFactory {
  companion object {
    fun create(fileNameWithoutExtension: String = "fileNameWithoutExtension"): ShallowParsedData =
      ShallowParsedData(
        fileNameWithoutExtension = fileNameWithoutExtension,
        fileNameWithExtension = "fileNameWithExtension",
        fullFilePath = "fullFilePath",
        frontMatterRaw = "frontMatterRaw",
        frontMatterMap = InternalYamlMap(emptyMap()),
        fmTitle = "fmTitle",
        fmDesc = "fmDesc",
        fmId = "fmId",
        osUpdatedMillis = 0,
        fileNameWithoutExtensionLowercase = "fileNameWithoutExtensionLowercase",
        parentNoteNameLowercase = "parentNoteNameLowercase",
        noteEntireTextRaw = "noteEntireTextRaw",
        markdownContentRaw = "markdownContentRaw",
      )
  }
}

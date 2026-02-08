package com.thorg.testsetup

import com.asgard.core.serialization.yaml.YamlMapper
import com.asgard.core.serialization.yaml.yamlMapper
import com.thorg.core.markdown.shallowParse.NoteShallowParserL1Impl

/** Test factory in common code. */
object CommonTF {
  val yamlMapper: YamlMapper = yamlMapper()

  val shallowNoteParser = NoteShallowParserL1Impl(yamlMapper)
}

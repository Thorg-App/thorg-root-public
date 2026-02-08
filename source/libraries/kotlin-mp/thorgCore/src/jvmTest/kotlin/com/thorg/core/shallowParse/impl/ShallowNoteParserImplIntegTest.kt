package com.thorg.core.shallowParse.impl

import com.asgard.core.file.impl.filePath
import com.asgard.core.serialization.yaml.yamlMapper
import com.asgard.core.util.env
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.markdown.shallowParse.NoteShallowParserL1Impl
import io.kotest.common.ExperimentalKotest

@OptIn(ExperimentalKotest::class)
class ShallowNoteParserImplIntegTest :
  AsgardDescribeSpec({
    val classSimpleName = ShallowNoteParserImplIntegTest::class.java.simpleName

    describe(classSimpleName).config(isIntegTestEnabled()) {
      it("Problematic notes this could very well be quite temporary test.") {
        // /usr/local/workplace/thorg-root/submodules/markdown-files-for-tests/notes/welcome.gridiron-tailed.lizard.md
        val path =
          filePath(
            env("THORG_ROOT"),
            "submodules/markdown-files-for-tests/notes/welcome.gridiron-tailed.lizard.md",
          )
        val shallowNoteParser = NoteShallowParserL1Impl(yamlMapper())

        shallowNoteParser.shallowParse(path.toFile())
      }
    }
  })

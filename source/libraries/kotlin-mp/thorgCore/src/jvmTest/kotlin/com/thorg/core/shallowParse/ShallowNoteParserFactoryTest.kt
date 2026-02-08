package com.thorg.core.shallowParse

import com.asgard.core.serialization.yaml.yamlMapper
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.markdown.shallowParse.NoteShallowParserL1
import com.thorg.core.markdown.shallowParse.NoteShallowParserL1Impl
import com.thorg.core.markdown.shallowParse.standard
import com.thorg.testsetup.CommonTF
import io.kotest.matchers.shouldBe

class ShallowNoteParserFactoryTest :
  AsgardDescribeSpec({
    describe("getShallowNoteParser") {
      it("should return a ShallowNoteParserImpl") {
        val parser = NoteShallowParserL1.standard(CommonTF.yamlMapper)

        parser::class shouldBe NoteShallowParserL1Impl::class
      }
    }
  })

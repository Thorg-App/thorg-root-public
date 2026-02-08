package com.asgard.core.thorgSpecific.data

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.string.shouldContain

// TODO: add integration test that will make sure that external documentation contains the note ids in question
class ThorgDocNoteIdTest :
  AsgardDescribeSpec({
    describe("Shallow tests") {

      it("check that to string contains note enum name") {
        ThorgDocNoteId.NoteName.toString() shouldContain "NoteName"
      }

      it("check that to string contains note id") {
        ThorgDocNoteId.NoteName.toString() shouldContain "0j9jbeegeekkgh3facwp5tq"
      }

      it("formatAsMarkdownLink") {
        val expectedLink = "[Note Name](https://notes.thorg.app/notes/0j9jbeegeekkgh3facwp5tq)"

        val actual = ThorgDocNoteId.NoteName.formatAsMarkdownLink()

        actual shouldContain expectedLink
        require(expectedLink == actual)
      }
    }
  })

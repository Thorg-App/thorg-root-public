package com.thorg.core.data.core.impl

import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.core.testTools.tmpMarkdownFile
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.core.NoteSupportProviders
import com.thorg.core.markdown.shallowParse.data.ShallowParsedData
import com.thorg.testsetup.CommonTF
import com.thorg.testsetup.extensions.mock
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

class NoteImplTest :
  AsgardDescribeSpec({

    describe("NoteImpl tests") {

      val note =
        NoteImpl.create(
          CommonTF.shallowNoteParser.shallowParse(
            tmpMarkdownFile().writeText(
              """
              ---
              id: 3q5tk9jh8wd57urxcwodigg
              title: SimpleVault1-top with spaces
              desc: ''
              updated: 1688620116019
              created: 1688620116019
              ---
              """.trimIndent(),
            ),
          ),
          mockk(),
          NoteSupportProviders.mock(true),
        )

      it("docId()") {
        note.docId shouldBe ThorgDocNoteId.NoteDoc
      }

      it("noteId()") {
        note.id shouldBe "3q5tk9jh8wd57urxcwodigg"
      }

      it("title()") {
        note.title shouldBe "SimpleVault1-top with spaces"
      }

      it("noteNameLowercase() ") {
        val mockShallowParsedData =
          mockk<ShallowParsedData> {
            every { fileNameWithoutExtensionLowercase } returns "hi-world"
            every { frontMatterMap } returns InternalYamlMap(emptyMap())
          }

        NoteImpl
          .create(
            mockShallowParsedData,
            mockk(),
            NoteSupportProviders.mock(true),
          ).noteNameLowercase shouldBe "hi-world"
      }

      it("parentNoteNameLowercase()") {
        val mockShallowParsedData =
          mockk<ShallowParsedData> {
            every { parentNoteNameLowercase } returns "hi-parent"
            every { frontMatterMap } returns InternalYamlMap(emptyMap())
          }

        NoteImpl
          .create(mockShallowParsedData, mockk(), NoteSupportProviders.mock(true))
          .parentNoteNameLowercase shouldBe "hi-parent"
      }
    }
  })

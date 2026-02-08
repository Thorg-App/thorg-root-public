package com.thorg.core.shallowParse.impl

import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.file.File
import com.asgard.core.serialization.yaml.yamlMapper
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.extensionMethods.getSingleValByTypeOrThrow
import com.asgard.testTools.extensionMethods.shouldHaveFileWithName
import com.asgard.testTools.extensionMethods.shouldHaveThorgDocId
import com.thorg.core.TODO
import com.thorg.core.exception.InvalidFrontMatterValueException
import com.thorg.core.exception.MissingFrontmatterException
import com.thorg.core.markdown.shallowParse.NoteShallowParserL1Impl
import com.thorg.test.integsetup.ThorgCoreTestFileProviderV1JVM
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain

class ShallowNoteParserImplTest :
  AsgardDescribeSpec({

    val shallowNoteParser = NoteShallowParserL1Impl(yamlMapper())

    describe("WHEN parsing a valid note") {
      val data = shallowNoteParser.shallowParse(getTestFile("h1.H2.h3.md"))

      it("THEN should return a note with correct title") {
        data.fmTitle shouldBe "Title Val 1"
      }

      it("THEN should return a note with correct desc") {
        data.fmDesc shouldBe "Desc Val 1"
      }

      it("THEN should return a note with correct id") {
        data.fmId shouldBe "idVal1"
      }

      it("THEN should have correct file name") {
        data.fileNameWithExtension shouldBe "h1.H2.h3.md"
      }

      it("THEN should have correct file name without extension") {
        data.fileNameWithoutExtension shouldBe "h1.H2.h3"
      }

      it("THEN should have correct file name without extension lowercase") {
        data.fileNameWithoutExtensionLowercase shouldBe "h1.h2.h3"
      }

      it("THEN should have correct parent note name lowercase") {
        data.parentNoteNameLowercase shouldBe "h1.h2"
      }

      it("noteEntireTextRaw should contain YAML and note content") {
        data.noteEntireTextRaw shouldContain "---"
        data.noteEntireTextRaw shouldContain "id: idVal1"
        data.noteEntireTextRaw shouldContain "title: Title Val 1"
        data.noteEntireTextRaw shouldContain "desc: 'Desc Val 1'"

        data.noteEntireTextRaw shouldContain "note content line 1"
        data.noteEntireTextRaw shouldContain "note content line 2"
      }

      it("markdownContentRaw should contain note content") {
        data.markdownContentRaw shouldContain "note content line 1"
        data.markdownContentRaw shouldContain "note content line 2"
      }

      it("markdownContentRaw should not contain YAML data") {
        data.markdownContentRaw shouldNotContain "---"
        data.markdownContentRaw shouldNotContain "id: idVal1"
        data.markdownContentRaw shouldNotContain "title: Title Val 1"
        data.markdownContentRaw shouldNotContain "desc: Desc Val 1"
      }
    }

    describe("WHEN note does not have parent") {
      val data = shallowNoteParser.shallowParse(getTestFile("validNote.md"))

      it("THEN parent note name should be null") {
        data.parentNoteNameLowercase shouldBe null
      }
    }

    describe("GIVEN different types of titles") {
      it("WHEN title is in double quotes") {
        val data = shallowNoteParser.shallowParse(getTestFile("validNote_titleInDoubleQuotes.md"))
        data.fmTitle shouldBe "title in double quotes"
      }

      it("WHEN title is in single quotes") {
        val data = shallowNoteParser.shallowParse(getTestFile("validNote_titleInSingleQuotes.md"))
        data.fmTitle shouldBe "title in single quotes"
      }

      it("WHEN title is empty single quotes") {
        val data = shallowNoteParser.shallowParse(getTestFile("validNote_titleEmptySingleQuotes.md"))
        data.fmTitle shouldBe ""
      }

      it("WHEN title is empty double quotes") {
        val data = shallowNoteParser.shallowParse(getTestFile("validNote_titleEmptyInDoubleQuotes.md"))
        data.fmTitle shouldBe ""
      }
    }

    describe("WHEN parsing a note with no YAML front matter") {
      describe("THEN throw exception") {
        val exception =
          shouldThrow<MissingFrontmatterException> {
            shallowNoteParser.shallowParse(getTestFile("noteWithNoYamlFrontMatter.md"))
          }

        it("WITH correct message") {
          exception.message shouldContain "Could not parse frontmatter did not find 3 parts after splitting based on [---]"
        }

        it("WITH file that has expected file name") {
          (exception.getSingleValByTypeOrThrow(ValType.FILE).value as File).name shouldBe "noteWithNoYamlFrontMatter.md"
        }

        it("WITH expected doc note id") {
          exception.shouldHaveThorgDocId(ThorgDocNoteId.NoteMustHaveFrontMatter)
        }
      }
    }

    describe("WHEN parsing a note with incorrect extension") {
      describe("THEN throw exception") {
        val exception =
          shouldThrow<AsgardBaseException> {
            shallowNoteParser.shallowParse(getTestFile("noteWithIncorrectExtension.txt"))
          }

        it("WITH correct message") {
          exception.message shouldContain "File extension is not"
        }

        describe("We want to allow empty title to allow to even just account for when user deletes the title content") {
          it("WITH file that has expected file name") {
            (exception.getSingleValByTypeOrThrow(ValType.FILE).value as File).name shouldBe "noteWithIncorrectExtension.txt"
          }

          it("WITH expected doc note id") {
            exception.shouldHaveThorgDocId(ThorgDocNoteId.NoteNameMustHaveMarkdownExtension)
          }
        }
      }
    }

    describe("WHEN parsing a note that has YAML front matter") {
      describe("BUT is missing a title field") {
        it("THEN should should leave title as null") {

          val shallowParse = shallowNoteParser.shallowParse(getTestFile("noteWithNoTitleField.md"))

          shallowParse.fmTitle shouldBe null
          shallowParse.fmId shouldBe "idVal1"
        }
      }

      describe("BUT has empty title field").config(enabled = TODO.IS_EMPTY_TITLE_TEST_ENABLED) {
        it("THEN should should leave title as null") {

          val shallowParse = shallowNoteParser.shallowParse(getTestFile("noteWithEmptyTitleField.md"))

          shallowParse.fmTitle shouldBe null
          shallowParse.fmId shouldBe "idVal1"
          shallowParse.fmDesc shouldBe "Desc Val 1"
        }
      }

      describe("BUT is missing a desc (description), which is not required for now.") {
        it("parse the note leaving description null") {
          val data = shallowNoteParser.shallowParse(getTestFile("validNote_withoutDescriptionField.md"))
          data.fmDesc shouldBe null
        }
      }

      describe("Invalid ID test cases") {
        it("note_invalidId_hasSpaces.md") {
          val exception =
            shouldThrow<AsgardBaseException> {
              shallowNoteParser.shallowParse(getTestFile("note_invalidId_hasSpaces.md"))
            }
          exception.message shouldContain "Front matter 'id' field value cannot contain spaces."
          exception.shouldHaveFileWithName("note_invalidId_hasSpaces.md")
          exception.shouldHaveThorgDocId(ThorgDocNoteId.NoteFrontMatterMustHaveValidId)
        }

        it("note_invalidId_isEmpty.md") {
          val exception =
            shouldThrow<AsgardBaseException> {
              shallowNoteParser.shallowParse(getTestFile("note_invalidId_isEmpty.md"))
            }
          exception.message shouldContain "Front matter does not contain 'id' field value."
          exception.shouldHaveFileWithName("note_invalidId_isEmpty.md")
          exception.shouldHaveThorgDocId(ThorgDocNoteId.NoteFrontMatterMustHaveValidId)
        }
      }

    }
  })

val testFileProvider = ThorgCoreTestFileProviderV1JVM.instance()

fun getTestFile(s: String): File = testFileProvider.getTestFile("basicNoteParsing", s)

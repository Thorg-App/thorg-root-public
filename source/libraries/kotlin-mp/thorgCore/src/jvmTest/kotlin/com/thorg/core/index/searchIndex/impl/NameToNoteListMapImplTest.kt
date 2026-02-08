package com.thorg.core.index.searchIndex.impl

import com.asgard.core.file.directory
import com.asgard.core.file.impl.filePath
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.core.NoteSupportProviders
import com.thorg.core.data.core.impl.NoteImpl
import com.thorg.core.index.nameIndex.impl.NameToNoteListMapImpl
import com.thorg.core.testutil.TF
import com.thorg.testsetup.NoteMocker
import com.thorg.testsetup.TestShallowParsedDataFactory
import com.thorg.testsetup.extensions.mock
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain

class NameToNoteListMapImplTest :
  AsgardDescribeSpec({
    describe("NameToNoteListMapImpl") {
      it("should put and get notes by lowercase keys") {
        val map = NameToNoteListMapImpl()
        val notes = NoteMocker.mockNotes("NOTE1", "Note1")
        map.put("note1", notes.toMutableList())
        map.get("note1") shouldBe notes.toMutableList()
      }

      it("should get note name keys in lowercase") {
        val map = NameToNoteListMapImpl()
        val notes = NoteMocker.mockNotes("NOTE1", "Note1")
        map.put("note1", notes.toMutableList())
        map.getNoteNameKeys() shouldBe setOf("note1") // Keys are stored in lowercase
      }

      it("should remove notes by lowercase keys") {
        val map = NameToNoteListMapImpl()
        val notes = NoteMocker.mockNotes("NOTE1", "Note1")
        map.put("note1", notes.toMutableList())
        map.remove("note1")
        map.get("note1") shouldBe null
      }

      it("should be serializable") {
        val map = NameToNoteListMapImpl()

        val vault =
          TF.createVaultForTest(
            directory(filePath("tmp", "NameToNoteListMapImplTestVault").absoluteNormalizedPathStr),
            outFactory,
          )

        val notes =
          listOf(
            NoteImpl.create(
              TestShallowParsedDataFactory.create("note1_file_name"),
              vault,
              NoteSupportProviders.mock(true),
            ),
          )

        map.put("note1", notes.toMutableList())

        val json = map.toJson()

        // Sanity check JSON
        json shouldNotBe null
        json shouldContain "note1"
        json shouldContain "note1_file_name"
      }
    }
  })

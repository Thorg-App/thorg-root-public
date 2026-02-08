package com.thorg.core.util

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.util.impl.NoteIDGeneratorImpl
import io.kotest.matchers.shouldNotBe

class NoteIDGeneratorImplTest :
  AsgardDescribeSpec({

    describe("NoteIDGeneratorImplTest") {
      val generator: NoteIdGenerator = NoteIDGeneratorImpl()

      it("Generating back to back ids should not return the same id") {

        val id1 = generator.generateUniqueNoteId()
        val id2 = generator.generateUniqueNoteId()

        id1 shouldNotBe id2
      }

      it("The first ID of brand new generator should be different then first id of another generator") {
        NoteIDGeneratorImpl().generateUniqueNoteId() shouldNotBe
          NoteIDGeneratorImpl().generateUniqueNoteId()
      }
    }
  })

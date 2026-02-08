package com.asgard.core.thorgSpecific.data

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.serialization.json.Json

class ThorgDocNoteIdSerializationTest :
  AsgardDescribeSpec({
    describe("ThorgDocNoteId JSON serialization") {
      /**
       * THIS is AN IMPORTANT TEST!
       *
       * As the client is going to expect conciseTitle and noteId to be present
       * for this value type. DO not MODIFY this test without EXPLICIT HUMAN APPROVAL.
       *
       * [SERVER_DOC_NOTE_ID (ValType)](thorg://notes/2eezkrybzpjize3tij0uf5s)
       *  */
      describe("should serialize to JSON with conciseTitle and noteId fields") {
        it("should have correct conciseTitle value in JSON") {
          val json = ThorgDocNoteId.NoteName.toJson()

          json shouldContain "\"conciseTitle\":\"Note Name\""
        }

        it("should have correct noteId value in JSON") {
          val json = ThorgDocNoteId.NoteName.toJson()

          json shouldContain "\"noteId\":\"0j9jbeegeekkgh3facwp5tq\""
        }

        it("should serialize complete JSON with both fields for NoteName") {
          val json = ThorgDocNoteId.NoteName.toJson()
          val parsed = Json.parseToJsonElement(json)

          // Verify JSON is well-formed and can be parsed
          val expectedSubstring = "\"conciseTitle\":\"Note Name\",\"noteId\":\"0j9jbeegeekkgh3facwp5tq\""
          json shouldContain expectedSubstring
        }
      }
    }
  })

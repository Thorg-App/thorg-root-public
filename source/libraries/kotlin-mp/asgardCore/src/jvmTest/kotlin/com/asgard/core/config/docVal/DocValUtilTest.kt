package com.asgard.core.config.docVal

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class DocValUtilTest : AsgardDescribeSpec({

  describe("DocValUtil") {

    describe("constants") {

      it("should have correct DOC_SUFFIX value") {
        DocValUtil.DOC_SUFFIX shouldBe "__thorg_doc_do_not_edit"
      }

      it("should have correct TOP_LEVEL_DOC_FIELD value") {
        DocValUtil.TOP_LEVEL_DOC_FIELD shouldBe "_top_level__thorg_doc_do_not_edit"
      }

      it("should have correct DOC_FORMAT_FIELD value") {
        DocValUtil.DOC_FORMAT_FIELD shouldBe "_doc_format__thorg_doc_do_not_edit"
      }
    }

    describe("docFieldName") {

      it("should append doc suffix to field name") {
        DocValUtil.docFieldName("vaults") shouldBe "vaults__thorg_doc_do_not_edit"
      }

      it("should work with empty string") {
        DocValUtil.docFieldName("") shouldBe "__thorg_doc_do_not_edit"
      }
    }

    describe("extract") {

      it("should extract a valid DocVal from a map") {
        // GIVEN a map with field and doc field
        val map = mapOf(
          "settings" to mapOf("key" to "value"),
          "settings__thorg_doc_do_not_edit" to "Documentation for settings"
        )

        // WHEN extracting the DocVal
        val docVal = DocValUtil.extract<Map<String, String>>(map, "settings")

        // THEN it should contain correct values
        docVal.value shouldBe mapOf("key" to "value")
        docVal.doc shouldBe "Documentation for settings"
      }

      it("should throw exception when field is missing") {
        // GIVEN a map without the field
        val map = mapOf(
          "settings__thorg_doc_do_not_edit" to "Documentation"
        )

        // WHEN extracting the DocVal
        // THEN it should throw IllegalArgumentException
        val exception = shouldThrow<IllegalArgumentException> {
          DocValUtil.extract<Any>(map, "settings")
        }
        exception.message shouldContain "Missing required field [settings]"
      }

      it("should throw exception when doc field is missing") {
        // GIVEN a map without the doc field
        val map = mapOf(
          "settings" to mapOf("key" to "value")
        )

        // WHEN extracting the DocVal
        // THEN it should throw IllegalArgumentException
        val exception = shouldThrow<IllegalArgumentException> {
          DocValUtil.extract<Any>(map, "settings")
        }
        exception.message shouldContain "Missing required documentation field [settings__thorg_doc_do_not_edit]"
      }

      it("should throw exception when doc field is not a string") {
        // GIVEN a map with non-string doc field
        val map = mapOf(
          "settings" to mapOf("key" to "value"),
          "settings__thorg_doc_do_not_edit" to 123
        )

        // WHEN extracting the DocVal
        // THEN it should throw IllegalArgumentException
        val exception = shouldThrow<IllegalArgumentException> {
          DocValUtil.extract<Any>(map, "settings")
        }
        exception.message shouldContain "must be a string"
      }
    }

    describe("toMap") {

      it("should convert DocVal to map with field and doc field") {
        // GIVEN a DocVal
        val docVal = DocVal(
          value = mapOf("key" to "value"),
          doc = "Documentation for settings"
        )

        // WHEN converting to map
        val map = DocValUtil.toMap("settings", docVal)

        // THEN it should contain field and doc field
        map["settings"] shouldBe mapOf("key" to "value")
        map["settings__thorg_doc_do_not_edit"] shouldBe "Documentation for settings"
        map.size shouldBe 2
      }

      it("should handle empty value") {
        // GIVEN a DocVal with empty map
        val docVal = DocVal(
          value = emptyMap<String, String>(),
          doc = "Empty settings"
        )

        // WHEN converting to map
        val map = DocValUtil.toMap("settings", docVal)

        // THEN it should contain empty map
        map["settings"] shouldBe emptyMap<String, String>()
        map["settings__thorg_doc_do_not_edit"] shouldBe "Empty settings"
      }
    }

    describe("round-trip") {

      it("should maintain data through toMap-extract cycle") {
        // GIVEN a DocVal
        val originalValue = mapOf(
          "key1" to "value1",
          "key2" to "value2"
        )
        val originalDoc = "Original documentation"
        val docVal = DocVal(originalValue, originalDoc)

        // WHEN going through toMap-extract cycle
        val map = DocValUtil.toMap("settings", docVal)
        val extractedDocVal = DocValUtil.extract<Map<String, String>>(map, "settings")

        // THEN the data should be preserved
        extractedDocVal.value shouldBe originalValue
        extractedDocVal.doc shouldBe originalDoc
      }
    }
  }
})

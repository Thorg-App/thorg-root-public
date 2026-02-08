package com.thorg.core.markdown.shallowParse.data

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe

class ParseFailReasonTest :
  AsgardDescribeSpec({

    describe("ParseFailReason.MissingRequiredField") {
      val reason = ShallowParseStatus.MissingRequiredField("id")

      it("SHOULD generate correct log message") {
        reason.toLogMessage() shouldBe "missing_required_field=[id]"
      }

      it("SHOULD generate correct user message") {
        reason.toUserMessage() shouldBe "Missing required field 'id' in frontmatter"
      }
    }

    describe("ParseFailReason.InvalidFrontmatterField") {
      val reason = ShallowParseStatus.InvalidFrontmatterField("id", "cannot contain spaces")

      it("SHOULD generate correct log message") {
        reason.toLogMessage() shouldBe "invalid_frontmatter_field=[id] details=[cannot contain spaces]"
      }

      it("SHOULD generate correct user message") {
        reason.toUserMessage() shouldBe "Invalid frontmatter field 'id': cannot contain spaces"
      }
    }

    describe("ParseFailReason.MissingFrontmatterSection") {
      val reason = ShallowParseStatus.MissingFrontmatterSection

      it("SHOULD generate correct log message") {
        reason.toLogMessage() shouldBe "missing_frontmatter_section"
      }

      it("SHOULD generate correct user message") {
        reason.toUserMessage() shouldBe "Note is missing frontmatter section (should start with ---)"
      }
    }

    describe("ParseFailReason.FileDeleted") {
      val reason = ShallowParseStatus.FileMissing

      it("SHOULD generate correct log message") {
        reason.toLogMessage() shouldBe "file_is_missing_before_parse"
      }

      it("SHOULD generate correct user message") {
        reason.toUserMessage() shouldBe "File was deleted during processing"
      }
    }
  })

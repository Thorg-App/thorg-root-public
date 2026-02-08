package com.thorg.core.markdown.parse.impl

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.markdown.parse.data.PointsToAnchorlessLowercase
import io.kotest.matchers.shouldBe

class PointsToAnchorlessLowercaseTest :
  AsgardDescribeSpec({
    describe("extractVaultName") {
      it("should extract vault name from vault path style links") {
        val link = PointsToAnchorlessLowercase("vault-1/path/some-note")
        val result = link.vaultName()
        result shouldBe "vault-1"
      }

      it("should extract vault name from dendron style links") {
        val link = PointsToAnchorlessLowercase("vault-1/note.name")
        val result = link.vaultName()
        result shouldBe "vault-1"
      }

      it("should return null for links without vault specification") {
        val link = PointsToAnchorlessLowercase("link-1")
        val result = link.vaultName()
        result shouldBe null
      }
    }

    describe("extractNoteName") {
      it("should extract note name from vault path style links") {
        val link = PointsToAnchorlessLowercase("vault-1/path/some-note")
        val result = link.noteName()
        result shouldBe "path/some-note"
      }

      it("should extract note name from dendron style links") {
        val link = PointsToAnchorlessLowercase("vault-1/note.name")
        val result = link.noteName()
        result shouldBe "note.name"
      }

      it("should keep .md when it has it in the link") {
        // Assuming PointsToAnchorlessLowercase is expected to handle ".md" extension
        // as part of the note name if the input implies it.
        // The current implementation of noteName() in PointsToAnchorlessLowercase
        // does not specifically remove ".md", so this behavior is maintained.
        val link = PointsToAnchorlessLowercase("note.name.md")
        val result = link.noteName()
        result shouldBe "note.name.md"
      }

      it("should extract note name from wiki style links") {
        val link = PointsToAnchorlessLowercase("link-1")
        val result = link.noteName()
        result shouldBe "link-1"
      }
    }
  })

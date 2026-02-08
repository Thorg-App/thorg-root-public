package com.thorg.core.markdown.shallowParse.impl

import com.asgard.core.file.file
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.exception.MissingFrontmatterException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe

class MarkdownUtilTest :
  AsgardDescribeSpec({
    val dummyFile = file("./.tmp/markdown-util-test-dummy.md")

    describe("GIVEN valid markdown with frontmatter") {
      val markdown = "---\nid: abc123\ntitle: Test Note\n---\nSome content here"

      describe("WHEN split") {
        val result = MarkdownUtil.split(markdown, dummyFile)

        it("THEN frontmatter contains the YAML fields") {
          result.frontmatterRaw shouldBe "id: abc123\ntitle: Test Note\n"
        }

        it("THEN markdownRaw contains the content after frontmatter") {
          result.markdownRaw shouldBe "Some content here"
        }
      }
    }

    describe("GIVEN markdown without frontmatter") {
      val markdown = "Just some content without frontmatter"

      describe("WHEN split") {
        it("THEN throws MissingFrontmatterException") {
          shouldThrow<MissingFrontmatterException> {
            MarkdownUtil.split(markdown, dummyFile)
          }
        }
      }
    }

    describe("GIVEN markdown with only one separator") {
      val markdown =
        """
        ---
        Some content without closing separator
        """.trimIndent()

      describe("WHEN split") {
        it("THEN throws MissingFrontmatterException") {
          shouldThrow<MissingFrontmatterException> {
            MarkdownUtil.split(markdown, dummyFile)
          }
        }
      }
    }

    describe("GIVEN markdown with CRLF after separator") {
      val markdown = "---\r\nid: abc123\r\n---\r\nContent after CRLF"

      describe("WHEN split") {
        val result = MarkdownUtil.split(markdown, dummyFile)

        it("THEN frontmatter has CRLF newline stripped from start") {
          result.frontmatterRaw shouldBe "id: abc123\r\n"
        }

        it("THEN content has CRLF newline stripped from start") {
          result.markdownRaw shouldBe "Content after CRLF"
        }
      }
    }

    describe("GIVEN markdown with LF after separator") {
      val markdown = "---\nid: abc123\n---\nContent after LF"

      describe("WHEN split") {
        val result = MarkdownUtil.split(markdown, dummyFile)

        it("THEN frontmatter has LF newline stripped from start") {
          result.frontmatterRaw shouldBe "id: abc123\n"
        }

        it("THEN content has LF newline stripped from start") {
          result.markdownRaw shouldBe "Content after LF"
        }
      }
    }

    describe("GIVEN markdown with empty frontmatter section") {
      val markdown = "---\n---\nContent only"

      describe("WHEN split") {
        val result = MarkdownUtil.split(markdown, dummyFile)

        it("THEN frontmatter is empty string") {
          result.frontmatterRaw shouldBe ""
        }

        it("THEN content is returned correctly") {
          result.markdownRaw shouldBe "Content only"
        }
      }
    }

    describe("GIVEN content with no leading newline after separator") {
      val markdown = "---\nid: test\n---immediate content"

      describe("WHEN split") {
        val result = MarkdownUtil.split(markdown, dummyFile)

        it("THEN content is returned as-is without newline stripping") {
          result.markdownRaw shouldBe "immediate content"
        }
      }
    }

    describe("GIVEN frontmatter and content") {
      val frontmatter = "id: abc123\ntitle: Test"
      val content = "Some markdown content"

      describe("WHEN rejoin") {
        val rejoined = MarkdownUtil.rejoin(frontmatter, content)

        it("THEN produces valid markdown with separators and content") {
          rejoined shouldBe "---\n${frontmatter}\n---\n${content}\n"
        }
      }
    }

    describe("GIVEN valid markdown - round trip") {
      // rejoin uses appendLine which adds \n after each piece.
      // So split(rejoin(fm, content)) yields frontmatter with trailing \n
      // and content with trailing \n. We verify the round-trip is consistent.
      val originalFrontmatter = "id: abc123\ntitle: Test"
      val originalContent = "Some markdown content"

      describe("WHEN rejoin then split") {
        val rejoined = MarkdownUtil.rejoin(originalFrontmatter, originalContent)
        val splitResult = MarkdownUtil.split(rejoined, dummyFile)

        it("THEN frontmatter round-trips with trailing newline from appendLine") {
          splitResult.frontmatterRaw shouldBe "$originalFrontmatter\n"
        }

        it("THEN content round-trips with trailing newline from appendLine") {
          splitResult.markdownRaw shouldBe "$originalContent\n"
        }
      }
    }
  })

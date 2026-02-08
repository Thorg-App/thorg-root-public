package com.thorg.devCli.shellWrapped.vault.prepareExternalHierarchyForPublish

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.data.forAll
import io.kotest.data.row
import io.kotest.matchers.shouldBe

class FileSystemCopierTest :
  AsgardDescribeSpec({
    val simpleName = FileSystemCopierTest::class.simpleName.toString()

    // Test constants matching production defaults
    val allowedExactMatches = setOf("t")
    val allowedHierarchyPrefixes = listOf("t.ext", "rel")

    describe(simpleName) {
      describe("shouldCopyNote") {
        describe("exact matches") {
          it("SHOULD copy note 't'") {
            // Arrange & Act
            val result = shouldCopyNote("t", allowedExactMatches, allowedHierarchyPrefixes)

            // Assert
            result shouldBe true
          }

          it("SHOULD NOT copy note 't.doc.internal' (not exact match)") {
            // Arrange & Act
            val result = shouldCopyNote("t.doc.internal", allowedExactMatches, allowedHierarchyPrefixes)

            // Assert
            result shouldBe false
          }
        }

        describe("hierarchy matches - t.ext") {
          it("SHOULD copy note 't.ext' (hierarchy root)") {
            // Arrange & Act
            val result = shouldCopyNote("t.ext", allowedExactMatches, allowedHierarchyPrefixes)

            // Assert
            result shouldBe true
          }

          it("SHOULD copy note 't.ext.foo' (child)") {
            // Arrange & Act
            val result = shouldCopyNote("t.ext.foo", allowedExactMatches, allowedHierarchyPrefixes)

            // Assert
            result shouldBe true
          }

          it("SHOULD copy note 't.ext.foo.bar.baz' (deep child)") {
            // Arrange & Act
            val result = shouldCopyNote("t.ext.foo.bar.baz", allowedExactMatches, allowedHierarchyPrefixes)

            // Assert
            result shouldBe true
          }

          it("SHOULD NOT copy note 't.extfoo' (no dot separator)") {
            // Arrange & Act
            val result = shouldCopyNote("t.extfoo", allowedExactMatches, allowedHierarchyPrefixes)

            // Assert
            result shouldBe false
          }
        }

        describe("hierarchy matches - rel") {
          it("SHOULD copy note 'rel' (hierarchy root)") {
            // Arrange & Act
            val result = shouldCopyNote("rel", allowedExactMatches, allowedHierarchyPrefixes)

            // Assert
            result shouldBe true
          }

          it("SHOULD copy note 'rel.foo' (child)") {
            // Arrange & Act
            val result = shouldCopyNote("rel.foo", allowedExactMatches, allowedHierarchyPrefixes)

            // Assert
            result shouldBe true
          }

          it("SHOULD copy note 'rel.foo.bar' (deep child)") {
            // Arrange & Act
            val result = shouldCopyNote("rel.foo.bar", allowedExactMatches, allowedHierarchyPrefixes)

            // Assert
            result shouldBe true
          }

          it("SHOULD NOT copy note 'release' (no dot separator)") {
            // Arrange & Act
            val result = shouldCopyNote("release", allowedExactMatches, allowedHierarchyPrefixes)

            // Assert
            result shouldBe false
          }

          it("SHOULD NOT copy note 'relevant' (no dot separator)") {
            // Arrange & Act
            val result = shouldCopyNote("relevant", allowedExactMatches, allowedHierarchyPrefixes)

            // Assert
            result shouldBe false
          }
        }

        describe("notes that should NOT be copied") {
          context("parametrized negative test cases") {
            forAll(
              // Random notes
              row("foo"),
              row("bar.baz"),
              row("t.internal"),
              row("t.doc.internal"),
              row("t.doc.private"),
              // Similar but not matching
              row("tt"),
              row("t.documentation"),
              row("rel2"),
              row("release"),
              // Empty or special cases
              row(""),
              row("t.ext-suffix"),
              row("prefix.t.ext"),
            ) { noteName ->
              val result = shouldCopyNote(noteName, allowedExactMatches, allowedHierarchyPrefixes)
              result shouldBe false
            }
          }
        }

        describe("parametrized positive test cases") {
          context("all notes that should be copied") {
            forAll(
              // Exact matches
              row("t"),
              // t.ext hierarchy
              row("t.ext"),
              row("t.ext.api"),
              row("t.ext.guide"),
              row("t.ext.guide.getting-started"),
              // rel hierarchy
              row("rel"),
              row("rel.issue.123"),
              row("rel.pr.456"),
              row("rel.discussion.789"),
            ) { noteName ->
              val result = shouldCopyNote(noteName, allowedExactMatches, allowedHierarchyPrefixes)
              result shouldBe true
            }
          }
        }
      }

      // Note: copyAdditionalFiles() integration tests are performed manually
      // or via the full PrepareExternalHierarchyForPublish integration test.
      // The method logic is straightforward (file copy with existence check)
      // and is covered by the actual usage in the CLI tool.
    }
  })

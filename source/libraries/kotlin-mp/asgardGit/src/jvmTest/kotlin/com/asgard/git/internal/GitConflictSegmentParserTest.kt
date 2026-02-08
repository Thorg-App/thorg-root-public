package com.asgard.git.internal

import com.asgard.core.extensions.joinLines
import com.asgard.git.testsetup.readGitRelatedTestFile
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class GitConflictSegmentParserTest :
  DescribeSpec({

    describe("GIVEN GitConflictSegmentParser") {
      val parser = GitConflictingFileParser()

      describe("WHEN parsing file with conflict") {
        val content = readGitRelatedTestFile("file_with_conflict.txt")

        val segments = parser.parseAsSegments(content)

        it("contain expected number of segments") {
          segments.size shouldBe 3
        }

        it("first segment non contentious") {
          segments[0].common() shouldBe listOf("non-conflict-start")
          segments[0].ours() shouldBe emptyList()
          segments[0].theirs() shouldBe emptyList()
        }

        describe("second segment contentious") {
          it("no common") {
            segments[1].common() shouldBe emptyList()
          }

          it("ours") {
            segments[1].ours() shouldBe listOf("our-value")
          }

          it("theirs") {
            segments[1].theirs() shouldBe listOf("their-value")
          }

          it("should be be able to reconstruct") {
            segments[1].reconstructOriginal().joinLines() shouldBe
              """
              <<<<<<< HEAD
              our-value
              =======
              their-value
              >>>>>>> 37ecfc7e562b3229f2219155bfae6a926834ed8d
              """.trimIndent()
          }
        }

        it("third segment non contentious") {
          segments[2].common() shouldBe listOf("non-conflict-end", "")
          segments[2].ours() shouldBe emptyList()
          segments[2].theirs() shouldBe emptyList()
        }
      }
    }
  })

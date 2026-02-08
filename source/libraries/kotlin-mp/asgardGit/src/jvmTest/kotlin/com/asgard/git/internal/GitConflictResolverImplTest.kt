package com.asgard.git.internal

import com.asgard.git.GitConflictResolverFactory
import com.asgard.git.testsetup.getGitRelatedTestFile
import com.asgard.git.testsetup.readGitRelatedTestFile
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class GitConflictResolverImplTest :
  DescribeSpec({

    describe("resolveConflicts()") {

      describe("sanity checking of resolution") {
        val file = getGitRelatedTestFile("file_with_conflict.txt")

        describe("WHEN our segment resolution is used") {
          val ourResolver =
            GitConflictResolverFactory().create(
              conflictResolutionStrategy(
                { conflictingFile ->
                  conflictingFile.oursContent()
                },
              ),
            )

          it("THEN get ours") {
            ourResolver.resolveConflicts(file) shouldBe readGitRelatedTestFile("file_with_conflict_resolved_to_ours.txt")
          }
        }

        describe("WHEN their segment resolution is used") {
          val theirResolver =
            GitConflictResolverFactory().create(
              conflictResolutionStrategy(
                { conflictingFile ->
                  conflictingFile.theirsContent()
                },
              ),
            )

          it("THEN get theirs") {
            theirResolver.resolveConflicts(file) shouldBe readGitRelatedTestFile("file_with_conflict_resolved_to_theirs.txt")
          }
        }
      }
    }
  })

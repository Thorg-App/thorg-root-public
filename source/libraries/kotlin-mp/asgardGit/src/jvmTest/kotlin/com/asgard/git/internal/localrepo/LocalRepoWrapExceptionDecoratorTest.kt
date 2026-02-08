package com.asgard.git.internal.localrepo

import com.asgard.git.exception.AsgardGitException
import com.asgard.git.internal.LocalRepoJGitSync
import com.asgard.git.internal.LocalRepoWrapExceptionDecorator
import io.kotest.core.spec.style.DescribeSpec
import io.mockk.coEvery
import io.mockk.mockk
import org.eclipse.jgit.api.errors.GitAPIException
import kotlin.test.assertFailsWith

class MyGitException : GitAPIException("Test Exception")

class LocalRepoWrapExceptionDecoratorTest :
  DescribeSpec({

    describe("GIVEN A decorator around a mocked LocalRepo") {
      val mockLocalRepo = mockk<LocalRepoJGitSync>()
      coEvery { mockLocalRepo.absolutePathToRepoRoot() } returns "mock-test-path-to-repo"

      val localRepo = LocalRepoWrapExceptionDecorator(mockLocalRepo)

      describe("GIVEN mockLocalRepo.createAndCheckoutNewBranch throws GitAPIException") {
        coEvery { mockLocalRepo.createAndCheckoutNewBranch(any()) } throws MyGitException()

        it("WHEN calling createAndCheckoutNewBranch THEN ThorgGitException is thrown") {
          assertFailsWith<AsgardGitException> {
            localRepo.createAndCheckoutNewBranch("test-branch")
          }
        }
      }

      describe("GIVEN mockLocalRepo.checkoutBranch throws GitAPIException") {
        coEvery { mockLocalRepo.checkoutBranchThatExists(any()) } throws MyGitException()

        it("WHEN calling checkoutBranch THEN ThorgGitException is thrown") {
          assertFailsWith<AsgardGitException> {
            localRepo.checkoutBranchThatExists("test-branch")
          }
        }
      }

      describe("GIVEN mockLocalRepo.currentBranchName throws GitAPIException") {
        coEvery { mockLocalRepo.currentBranchName() } throws MyGitException()

        it("WHEN calling currentBranchName THEN ThorgGitException is thrown") {
          assertFailsWith<AsgardGitException> {
            localRepo.currentBranchName()
          }
        }
      }

      describe("GIVEN mockLocalRepo.filePath throws GitAPIException") {
        coEvery { mockLocalRepo.absolutePathToRepoRoot() } throws MyGitException()

        it("WHEN calling filePath THEN ThorgGitException is thrown") {
          assertFailsWith<AsgardGitException> {
            localRepo.absolutePathToRepoRoot()
          }
        }
      }

      describe("GIVEN mockLocalRepo.addAllToStaging throws GitAPIException") {
        coEvery { mockLocalRepo.addAllToStaging() } throws MyGitException()

        it("WHEN calling addAllToStaging THEN ThorgGitException is thrown") {
          assertFailsWith<AsgardGitException> {
            localRepo.addAllToStaging()
          }
        }
      }

      describe("GIVEN mockLocalRepo.deleteBranchAtOrigin throws GitAPIException") {
        coEvery { mockLocalRepo.deleteBranchAtOrigin(any()) } throws MyGitException()

        it("WHEN calling deleteBranchAtOrigin THEN ThorgGitException is thrown") {
          assertFailsWith<AsgardGitException> {
            localRepo.deleteBranchAtOrigin("test-branch")
          }
        }
      }

      describe("GIVEN mockLocalRepo.pushCurrentBranchToOriginRemote throws GitAPIException") {
        coEvery { mockLocalRepo.pushCurrentBranchToOriginRemote() } throws MyGitException()

        it("WHEN calling pushCurrentBranchToOriginRemote THEN ThorgGitException is thrown") {
          assertFailsWith<AsgardGitException> {
            localRepo.pushCurrentBranchToOriginRemote()
          }
        }
      }

      describe("GIVEN mockLocalRepo.currentCommitHash throws GitAPIException") {
        coEvery { mockLocalRepo.currentCommitHash() } throws MyGitException()

        it("WHEN calling currentCommitHash THEN ThorgGitException is thrown") {
          assertFailsWith<AsgardGitException> {
            localRepo.currentCommitHash()
          }
        }
      }

      describe("GIVEN mockLocalRepo.commitChanges throws GitAPIException") {
        coEvery { mockLocalRepo.commitChanges(any()) } throws MyGitException()

        it("WHEN calling commitChanges THEN ThorgGitException is thrown") {
          assertFailsWith<AsgardGitException> {
            localRepo.commitChanges("test-commit-msg")
          }
        }
      }

      describe("GIVEN mockLocalRepo.toString() throws GitAPIException") {
        coEvery { mockLocalRepo.toString() } throws MyGitException()

        it("WHEN calling toString() THEN ThorgGitException is thrown") {
          // Test that GitAPIException is thrown when toString() is called
          assertFailsWith<AsgardGitException> {
            localRepo.toString()
          }
        }
      }
    }
  })

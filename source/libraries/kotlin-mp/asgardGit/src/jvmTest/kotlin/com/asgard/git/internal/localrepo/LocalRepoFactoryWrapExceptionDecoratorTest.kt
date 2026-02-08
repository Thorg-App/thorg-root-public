package com.asgard.git.internal.localrepo

import com.asgard.git.LocalRepoFactory
import com.asgard.git.exception.AsgardGitException
import com.asgard.git.internal.LocalRepoFactoryWrapExceptionDecorator
import io.kotest.core.spec.style.DescribeSpec
import io.mockk.mockk
import kotlin.test.assertFailsWith

class LocalRepoFactoryWrapExceptionDecoratorTest :
  DescribeSpec({
    describe("GIVEN mock that throws JGit exceptions") {
      val mockLocalRepoFactory = mockk<LocalRepoFactory>()
      val localRepoFactory = LocalRepoFactoryWrapExceptionDecorator(mockLocalRepoFactory)

      describe("GIVEN mockLocalRepoFactory.cloneRepo throws GitAPIException") {
        it("WHEN calling cloneRepo THEN ThorgGitException is thrown") {
          assertFailsWith<AsgardGitException> {
            localRepoFactory.cloneRepo("test-ssh-url", "test-path")
          }
        }
      }

      describe("GIVEN mockLocalRepoFactory.openLocalRepo throws GitAPIException") {
        it("WHEN calling openLocalRepo THEN ThorgGitException is thrown") {
          assertFailsWith<AsgardGitException> {
            localRepoFactory.openLocalRepo("test-path")
          }
        }
      }
    }
  })

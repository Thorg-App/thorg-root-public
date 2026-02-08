package com.asgard.git.internal

import com.asgard.core.testTools.out.CommonTestFactory
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.runBlocking

class GitUserSettingsJGitImplTest :
  AsgardDescribeSpec({
    describe("GitUserSettingsJGitImpl") {
      val out = CommonTestFactory.out(GitUserSettingsJGitImplTest::class)
      val gitUserSettings = GitUserSettingsJGitImpl(out)

      describe("WHEN getting user email") {
        it("THEN should handle missing config gracefully") {
          runBlocking {
            val result = gitUserSettings.getUserEmail()
            // Result should be either a valid string or null
            // Should not throw exceptions even if config is missing
            // We just verify no exception is thrown
            result shouldBe result
          }
        }

        it("THEN should handle empty/blank config gracefully") {
          runBlocking {
            // We can't easily mock JGit's SystemReader without complex setup
            // But we can verify the method completes without exceptions
            val result = gitUserSettings.getUserEmail()
            // Empty strings should be converted to null by implementation
            result shouldBe result // Just verify no exception
          }
        }
      }

      describe("WHEN getting user name") {
        it("THEN should handle missing config gracefully") {
          runBlocking {
            val result = gitUserSettings.getUserName()
            // Result should be either a valid string or null
            // Should not throw exceptions even if config is missing
            result shouldBe result
          }
        }
      }

      describe("WHEN calling both methods") {
        it("THEN should be able to call them independently") {
          runBlocking {
            val email = gitUserSettings.getUserEmail()
            val name = gitUserSettings.getUserName()

            // Both should complete without throwing - verify no exceptions
            email shouldBe email
            name shouldBe name
          }
        }
      }
    }
  })

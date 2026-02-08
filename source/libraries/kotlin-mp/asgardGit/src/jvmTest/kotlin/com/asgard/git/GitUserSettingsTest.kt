package com.asgard.git

import com.asgard.core.testTools.out.CommonTestFactory
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.runBlocking

class GitUserSettingsTest :
  AsgardDescribeSpec({
    describe("GitUserSettings") {
      val outFactory = CommonTestFactory.outFactory()
      val gitUserSettings = createGitUserSettings(outFactory)

      describe("WHEN getting user email") {
        it("THEN should return a string or null without throwing") {
          runBlocking {
            val result = gitUserSettings.getUserEmail()
            // Result can be either a valid email string or null
            // We can't assert specific values since they depend on system config
            // but we can ensure no exceptions are thrown
            result shouldNotBe "" // Empty string should be converted to null
          }
        }
      }

      describe("WHEN getting user name") {
        it("THEN should return a string or null without throwing") {
          runBlocking {
            val result = gitUserSettings.getUserName()
            // Result can be either a valid name string or null
            // We can't assert specific values since they depend on system config
            // but we can ensure no exceptions are thrown
            result shouldNotBe "" // Empty string should be converted to null
          }
        }
      }

      describe("WHEN calling multiple times") {
        it("THEN should return consistent results") {
          runBlocking {
            val email1 = gitUserSettings.getUserEmail()
            val email2 = gitUserSettings.getUserEmail()
            val name1 = gitUserSettings.getUserName()
            val name2 = gitUserSettings.getUserName()

            email1 shouldBe email2
            name1 shouldBe name2
          }
        }
      }
    }
  })

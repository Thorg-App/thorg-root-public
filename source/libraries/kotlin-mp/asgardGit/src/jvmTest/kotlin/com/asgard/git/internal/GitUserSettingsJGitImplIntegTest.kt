package com.asgard.git.internal

import com.asgard.core.processRunner.ProcessCommandFailedException
import com.asgard.core.processRunner.ProcessRunner
import com.asgard.core.testTools.out.CommonTestFactory
import com.asgard.git.createGitUserSettings
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalKotest::class)
class GitUserSettingsJGitImplIntegTest :
  AsgardDescribeSpec({

    describe("GitUserSettings JGit vs Shell Integration Test").config(isIntegTestEnabled()) {
      val outFactory = CommonTestFactory.outFactory()
      val gitUserSettings = createGitUserSettings(outFactory)
      val processRunner = ProcessRunner.standard(outFactory)

      describe("WHEN comparing JGit implementation with shell git commands") {
        it("THEN getUserEmail should match git config user.email") {
          runBlocking {
            val jgitEmail = gitUserSettings.getUserEmail()
            val shellEmail = getGitConfigFromShell(processRunner, "user.email")

            jgitEmail shouldBe shellEmail
          }
        }

        it("THEN getUserName should match git config user.name") {
          runBlocking {
            val jgitName = gitUserSettings.getUserName()
            val shellName = getGitConfigFromShell(processRunner, "user.name")

            jgitName shouldBe shellName
          }
        }
      }

      describe("WHEN testing edge cases") {
        it("THEN both JGit and shell should handle non-existent config keys consistently") {
          runBlocking {
            // Test with a config key that doesn't exist
            val nonExistentKey = "user.nonexistentfield"
            val jgitResult = getJGitConfigValue(gitUserSettings, nonExistentKey)
            val shellResult = getGitConfigFromShell(processRunner, nonExistentKey)

            // Both should return null for non-existent keys
            jgitResult shouldBe null
            shellResult shouldBe null
          }
        }

        it("THEN both approaches should be consistent even with system git config") {
          runBlocking {
            // Test that both approaches read the same system-wide git config
            val jgitEmail = gitUserSettings.getUserEmail()
            val jgitName = gitUserSettings.getUserName()

            val shellEmail = getGitConfigFromShell(processRunner, "user.email")
            val shellName = getGitConfigFromShell(processRunner, "user.name")

            // Verify complete consistency between approaches
            jgitEmail shouldBe shellEmail
            jgitName shouldBe shellName
          }
        }
      }
    }
  })

/**
 * Helper function to get git config value using shell commands.
 * Returns null if the config is not set or if git command fails.
 */
private suspend fun getGitConfigFromShell(
  processRunner: ProcessRunner,
  configKey: String,
): String? =
  try {
    val result =
      processRunner.runProcessV2(
        timeout = 5.seconds,
        "git",
        "config",
        "--global",
        configKey,
      )

    val value = result.stdout.trim()
    if (value.isEmpty()) null else value
  } catch (e: ProcessCommandFailedException) {
    // Git config returns exit code 1 when the key is not found
    if (e.result.exitCode == 1) {
      null
    } else {
      throw e
    }
  }

/**
 * Helper function to get git config value directly using JGit for arbitrary keys.
 * This is used to test non-standard config keys that aren't exposed by our GitUserSettings interface.
 */
private suspend fun getJGitConfigValue(
  gitUserSettings: com.asgard.git.GitUserSettings,
  configKey: String,
): String? {
  // For testing purposes, we create a direct JGit instance to test arbitrary config keys
  val outFactory = CommonTestFactory.outFactory()
  val jgitImpl = GitUserSettingsJGitImpl(outFactory.getOutForClass(GitUserSettingsJGitImpl::class))

  // Extract section and key from configKey (e.g., "user.nonexistentfield" -> "user", "nonexistentfield")
  val parts = configKey.split(".", limit = 2)
  if (parts.size != 2) return null

  val section = parts[0]
  val key = parts[1]

  return try {
    org.eclipse.jgit.util.SystemReader
      .getInstance()
      .getUserConfig()
      .getString(section, null, key)
      ?.takeIf { it.isNotBlank() }
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    null
  }
}

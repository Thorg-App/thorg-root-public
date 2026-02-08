package com.asgard.git.internal

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.Out
import com.asgard.git.GitUserSettings
import kotlinx.coroutines.CancellationException
import org.eclipse.jgit.util.SystemReader

/**
 * JVM implementation of GitUserSettings using JGit's SystemReader
 * to access global git configuration.
 */
class GitUserSettingsJGitImpl(
  private val out: Out,
) : GitUserSettings {
  override suspend fun getUserEmail(): String? = getConfigValue("user", "email")

  override suspend fun getUserName(): String? = getConfigValue("user", "name")

  private suspend fun getConfigValue(
    section: String,
    key: String,
  ): String? {
    val valSectionKey = Val("$section.$key", ValType.GIT_GLOBAL_CONFIG_KEY)

    return try {
      val config = SystemReader.getInstance().getUserConfig()
      val value = config.getString(section, null, key)

      if (value.isNullOrBlank()) {
        out.debug("Git config value not set or empty") {
          listOf(valSectionKey)
        }
        null
      } else {
        out.debug("Retrieved git config value") {
          listOf(
            valSectionKey,
            Val(value, ValType.GIT_GLOBAL_CONFIG_VALUE),
          )
        }
        value
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      out.warn(
        "Failed to read git config value",
        valSectionKey,
        Val(e),
      )

      null
    }
  }
}

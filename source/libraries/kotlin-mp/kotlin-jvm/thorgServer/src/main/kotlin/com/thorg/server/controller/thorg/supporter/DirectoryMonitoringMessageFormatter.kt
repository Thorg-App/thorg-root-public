package com.thorg.server.controller.thorg.supporter

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.file
import com.asgard.core.out.OutFactory
import com.asgard.core.platform.AppRuntime
import com.asgard.core.platform.OperatingSystem
import com.asgard.core.platform.getOperatingSystem
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.thorg.core.health.DirectoryMonitoringHealthResult
import com.thorg.serverInterface.data.response.health.DirectoryMonitoringHealthResponse
import jakarta.inject.Singleton

/**
 * Formats user-facing messages for directory monitoring health check results.
 *
 * Message content varies by operating system and result status:
 * - Linux: Includes inotify limit information
 * - Other OS: Generic guidance with issue reporting link
 */
@Singleton
class DirectoryMonitoringMessageFormatter(
  private val appRuntime: AppRuntime,
  outFactory: OutFactory,
) {
  private val out = outFactory.getOutForClass(DirectoryMonitoringMessageFormatter::class)

  /**
   * Formats health check result into user-facing response.
   */
  suspend fun formatResponse(result: DirectoryMonitoringHealthResult): DirectoryMonitoringHealthResponse {
    val os = getOperatingSystem(appRuntime)

    val message =
      if (result.success) {
        formatSuccessMessage(result, os)
      } else {
        formatFailureMessage(result, os)
      }

    return DirectoryMonitoringHealthResponse(
      passed = result.success,
      message = message,
    )
  }

  private suspend fun formatSuccessMessage(
    result: DirectoryMonitoringHealthResult,
    os: OperatingSystem,
  ): String {
    val baseMessage =
      "✅ Directory monitoring is working correctly.\n\n" +
        "File watcher detected file changes within ${result.durationMs}ms."

    return if (os.isLinux()) {
      val inotifyInfo = readLinuxInotifyLimit()
      "$baseMessage\n\n$inotifyInfo"
    } else {
      baseMessage
    }
  }

  private suspend fun formatFailureMessage(
    result: DirectoryMonitoringHealthResult,
    os: OperatingSystem,
  ): String {
    val osName =
      when {
        os.isLinux() -> "Linux"
        os.isMac() -> "macOS"
        os.isWindows() -> "Windows"
        else -> "your operating system"
      }

    val baseMessage =
      "❌ Directory monitoring is not working correctly" +
        (if (os != OperatingSystem.UNKNOWN) " on $osName" else "") + ".\n\n" +
        (result.errorMessage ?: "File watcher failed to detect file changes.")

    return when {
      os.isLinux() -> {
        val increaseLink = ThorgDocNoteId.IncreaseInotifyLimitOnLinux.formatAsMarkdownLink()
        "$baseMessage\n\nYou may need to $increaseLink."
      }

      else -> {
        val issueLink = ThorgDocNoteId.SubmitAnIssue.formatAsMarkdownLink()
        "$baseMessage\n\nPlease $issueLink with details about your system."
      }
    }
  }

  /**
   * Attempts to read Linux inotify limit from procfs.
   *
   * Returns formatted message with limit value or warning if unreadable.
   * This is informational only - health check success is based on actual
   * file watcher functionality, not this value.
   */
  private suspend fun readLinuxInotifyLimit(): String {
    val inotifyPath = "/proc/sys/fs/inotify/max_user_watches"

    return try {
      val limitFile = file(inotifyPath)
      if (limitFile.exists()) {
        val limit = limitFile.readText().trim()
        "**Linux inotify limit**: $limit max user watches"
      } else {
        "⚠️ Could not read inotify limit from `$inotifyPath` (file not found)."
      }
    } catch (e: Exception) {
      out.warn(
        "failed_to_read_inotify_limit",
        Val(inotifyPath, ValType.FILE_PATH_STRING),
        Val(e.message ?: "unknown", ValType.STRING_USER_AGNOSTIC),
      )
      "⚠️ Could not read inotify limit from `$inotifyPath`."
    }
  }
}

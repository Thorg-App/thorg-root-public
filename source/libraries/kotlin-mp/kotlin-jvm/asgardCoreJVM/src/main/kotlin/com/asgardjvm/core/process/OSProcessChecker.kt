package com.asgardjvm.core.process

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.exception.surface.ProcessRetrievePermissionDeniedException
import com.asgardjvm.core.AsgardJson
import java.lang.ProcessHandle
import java.lang.SecurityException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.jvm.optionals.getOrNull

/**
 * Holds details about a process queried by the OSProcessChecker.
 *
 * @property pid The Process ID.
 * @property commandName The command or executable path associated with the process.
 * This can be null if the command information is unavailable
 * even if the process exists (ProcessHandle.Info.command() can return empty Optional).
 */
data class RunningProcessDetails(
  val pid: Long,
  val commandName: String?,
  val arguments: List<String>,
) {
  fun doArgumentsContain(string: String): Boolean = arguments.any { it.contains(string) }
}

/**
 * Represents the result of checking a process PID.
 */
sealed interface ProcessLookupResult {
  /**
   * Indicates the process was found and information could be retrieved.
   * @property details Information about the found process.
   */
  data class Found(
    val details: RunningProcessDetails,
  ) : ProcessLookupResult

  /**
   * Indicates that no running process corresponding to the given PID was found
   * at the time of the check. This typically means the process never existed
   * or had already terminated.
   */
  object NotFound : ProcessLookupResult
}

/**
 * Interface for checking the status and details of OS processes.
 */
interface OSProcessChecker {
  /**
   * Retrieves the current process ID (PID) of the running application.
   *
   * @return The PID of the current process as a Long.
   */
  fun getCurrentPid(): Long

  /**
   * Checks the status of the process with the given PID.
   *
   * @param pid The Process ID to check.
   * @return A [ProcessLookupResult] indicating whether the process was found (`Found`)
   * or not (`NotFound`).
   * @throws ProcessRetrievePermissionDeniedException if access to process information is denied by the OS.
   * @throws com.asgard.core.exception.AsgardBaseException for other unexpected errors during the query.
   */
  fun checkProcess(pid: Long): ProcessLookupResult

  companion object {
    fun standard(): OSProcessChecker = OSProcessCheckerImpl()
  }
}

/**
 * JVM implementation of OSProcessChecker using the Java ProcessHandle API.
 */
private class OSProcessCheckerImpl : OSProcessChecker {
  override fun getCurrentPid(): Long {
    val currentPid =
      try {
        ProcessHandle.current().pid()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        throw AsgardBaseException("Failed to obtain current process PID", e)
      }

    return currentPid
  }

  /**
   * Checks the status of the process with the given PID using Java's ProcessHandle API.
   *
   * @param pid The Process ID to check.
   * @return [ProcessLookupResult.Found] if the process exists and info is accessible,
   * [ProcessLookupResult.NotFound] if the process doesn't exist or is not alive.
   * @throws ProcessRetrievePermissionDeniedException if a [SecurityException] occurs when accessing process info.
   * @throws com.asgard.core.exception.AsgardBaseException wraps other unexpected Exceptions during info retrieval.
   */
  override fun checkProcess(pid: Long): ProcessLookupResult {
    try {
      val processHandleOptional = ProcessHandle.of(pid)

      // If Optional is empty, the PID doesn't map to a current process handle
      if (processHandleOptional.isEmpty) {
        return ProcessLookupResult.NotFound
      }

      val handle = processHandleOptional.get()

      // Double-check if the process is still alive
      if (!handle.isAlive) {
        return ProcessLookupResult.NotFound
      }

      // Attempt to get process info - this is where SecurityException typically occurs
      // if it occurs (such as getting the process from another user on the system)
      val info = handle.info()

      return ProcessLookupResult.Found(
        // Format the process details in kotlin styleFor You
        RunningProcessDetails(
          pid = pid,
          commandName = info.command().getOrNull(),
          arguments =
            if (info.arguments().isEmpty) {
              emptyList()
            } else {
              info.arguments().get().toList()
            },
        ),
      )
    } catch (exc: SecurityException) {
      // Catch permission errors specifically and throw our custom exception
      throw ProcessRetrievePermissionDeniedException(pid, exc)
    } catch (exc: CancellationException) {
      throw exc
    } catch (exc: Exception) {
      // Catch any other unexpected exception during info/command retrieval
      // Wrap in a base exception to signal an unexpected failure
      throw AsgardBaseException(
        message = "Unexpected error retrieving info for PID",
        cause = exc,
        Val(pid, ValType.PID_PROCESS_ID),
      )
    }
  }
}

private class OSProcessCheckerMain {
  companion object {
    @JvmStatic
    fun main(args: Array<String>) {
      // Use command like the following to get running thorg server PID
      // process.list_as_jsonl.py | grep ThorgServer | grep -v grep | jq .pid -r

      val pidToCheck = 24056L

      val processChecker = OSProcessChecker.standard()

      val result = processChecker.checkProcess(pidToCheck)

      when (result) {
        is ProcessLookupResult.Found -> {
          println(AsgardJson.toJson(result))

          if (result.details.doArgumentsContain("ThorgServer")) {
            println("Found ThorgServer process with PID ${result.details.pid}")
          } else {
            println("Found process with PID ${result.details.pid} but it is not ThorgServer")
          }
        }

        ProcessLookupResult.NotFound -> {
          println("No process found with PID $pidToCheck")
        }
      }
    }
  }
}

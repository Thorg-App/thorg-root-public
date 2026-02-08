package com.asgard.sandbox.demo

import com.asgard.core.annotation.VibedIn
import com.asgard.testTools.benchmarker.BenchMarkerJVM
import kotlinx.coroutines.CancellationException
import java.lang.ProcessHandle // Import the Java ProcessHandle API

/**
 * Demonstrates and benchmarks accessing information about running processes
 * using the Java ProcessHandle API from Kotlin/JVM.
 */
@VibedIn
class GetListAccessRunningProcessDemoMain {
  companion object {
    @JvmStatic
    suspend fun main(args: Array<String>) {
      println("Starting benchmark for accessing running processes...")

      // Define the operation to benchmark: listing all process PIDs.
      // We use ProcessHandle.allProcesses() which returns a Stream<ProcessHandle>.
      // We collect the stream to a list and map to PIDs to ensure the work is actually done,
      // as streams are often lazy.
      val listProcessesRunnable = {
        val processHandles = ProcessHandle.allProcesses()
        // Collect PIDs into a list to force evaluation of the stream
        val pids = processHandles.map { it.pid() }.toList()
        // The benchmark measures the time taken to get this list.
        // We don't need to use the 'pids' list further within the runnable.
      }

      // Run the benchmark using the provided BenchMarkerJVM tool
      val result =
        BenchMarkerJVM.benchMark(
          warmupIterations = 0,
          logProgress = true, // Dont give warm up time.
          description = "Accessing running processes", // Show start/end messages for phases
          runnable = listProcessesRunnable,
        )
      result.printFormattedTable()

      // --- Optional: Demonstrate accessing more process info (outside benchmark) ---
      println("\nFetching details for a few sample processes (not part of benchmark):")
      try {
        // Get a limited number of process handles to display details
        val sampleProcesses = ProcessHandle.allProcesses().limit(10).toList()

        if (sampleProcesses.isEmpty()) {
          println("No running processes found or access denied.")
        } else {
          sampleProcesses.forEach { handle ->
            // ProcessHandle.Info provides details, but accessing them might fail
            // (e.g., due to permissions or the process ending). Use orElse for safety.
            val info: ProcessHandle.Info = handle.info()
            val pid = handle.pid()
            val command = info.command().orElse("N/A")
            val user = info.user().orElse("N/A")
            val startTime = info.startInstant().map { it.toString() }.orElse("N/A")

            println(
              "  PID: ${
                pid.toString().padEnd(8)
              } User: ${user.padEnd(15)} Start: ${startTime.padEnd(30)} Cmd: $command isAlive: ${handle.isAlive}",
            )
          }
        }
      } catch (e: SecurityException) {
        println("  Error: Could not access process information due to security restrictions.")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        // Catch other potential exceptions during info retrieval
        println("  Error fetching sample process details: ${e.javaClass.simpleName} - ${e.message}")
      }

      println("\nProcess benchmarking demo finished.")
    }
  }
}

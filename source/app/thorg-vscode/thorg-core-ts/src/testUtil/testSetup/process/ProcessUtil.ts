import find from 'find-process';

/**
 * Test utility for working with process IDs (PIDs).
 * Provides cross-platform methods to find PIDs on ports and check if PIDs exist.
 *
 * Uses the `find-process` library for reliable cross-platform process management.
 */
export class ProcessUtil {
  /**
   * Attempts to find the PID of the process listening on the given localhost port.
   * This is a single-shot check with no retry logic.
   *
   * Use this method when polling in a loop to verify a process has stopped
   * (e.g., waiting for a server to fully shut down and release the port).
   *
   * @param port - The port number to check
   * @returns The PID if found, or null if no process is listening on that port
   */
  static async tryFindPidOnPort(port: number): Promise<number | null> {
    try {
      const processes = await find('port', port);

      if (processes.length === 0) {
        return null;
      }

      // Return the first process PID found on this port
      return processes[0].pid;
    } catch (error) {
      // If the library fails to find processes, return null
      return null;
    }
  }

  /**
   * Checks if a process with the given PID exists and is running.
   *
   * @param pid - The process ID to check
   * @returns true if the process exists, false otherwise
   */
  static async isPidRunning(pid: number): Promise<boolean> {
      const processes = await find('pid', pid);

      return processes.length > 0;
  }
}

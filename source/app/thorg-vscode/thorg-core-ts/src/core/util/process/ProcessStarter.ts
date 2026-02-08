import { Process } from './Process';
import { ProcessStarterOptions } from './ProcessStarterOptions';

/**
 * Interface for starting and managing external processes.
 */
export interface ProcessStarter {
  /**
   * Starts a new external process based on the provided options.
   *
   * We EXPECT processes that are started with this mechanism to respect
   * and handle SIGTERM to gracefully shutdown.
   *
   * @param options - Configuration for starting the process.
   * @returns A Promise that resolves with a {@link Process} object representing
   *          the started process, or rejects with a {@link ProcessError} if
   *          the process cannot be started (e.g., immediate spawn failure not
   *          covered by `Process.completion` rejection like permission issues
   *          before `execa` even tries to run).
   * @throws {ProcessError} if there's an immediate issue preventing process spawning
   *         that `execa` itself doesn't handle by rejecting its promise (rare).
   */
  start(options: ProcessStarterOptions): Promise<Process>;
}

import { ShellResult } from './ShellResult';

/**
 * Interface for running shell commands.
 */
export interface ShellRunner {
  /**
   * Runs a simple shell command and waits for completion.
   *
   * @param command - The command to execute
   * @param args - Command arguments
   * @returns Promise that resolves with shell execution result
   */
  runSimple(command: string, args: string[]): Promise<ShellResult>;
}

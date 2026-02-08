/**
 * Result of executing a shell command.
 */
export class ShellResult {
  readonly returnCode: number;
  readonly stdout: string;
  readonly stderr: string;

  constructor(returnCode: number, stdout: string, stderr: string) {
    this.returnCode = returnCode;
    this.stdout = stdout;
    this.stderr = stderr;
  }
}

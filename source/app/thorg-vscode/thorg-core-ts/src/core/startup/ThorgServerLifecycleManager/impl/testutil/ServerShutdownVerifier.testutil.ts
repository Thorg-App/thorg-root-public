import pWaitFor from 'p-wait-for';
import { expect } from 'vitest';
import { ProcessUtil } from '../../../../../testUtil';
import { NetworkUtil } from '../../../../../asgard/network/NetworkUtil';

/**
 * Configuration options for server shutdown verification.
 */
export interface ServerShutdownVerificationOptions {
  /**
   * Maximum time to wait for shutdown to complete (milliseconds).
   * @default 5000
   */
  readonly timeoutMs?: number;

  /**
   * Interval between polling checks (milliseconds).
   * @default 50
   */
  readonly intervalMs?: number;
}

/**
 * Utility class for verifying that a server has fully shut down.
 *
 * Verifies both:
 * - Process termination (PID no longer running)
 * - Network cleanup (port no longer listening)
 *
 * Single Responsibility: Encapsulate server shutdown verification logic
 * to ensure consistent testing across different test scenarios.
 *
 * @example
 * ```typescript
 * const verifier = new ServerShutdownVerifier(serverPort, serverPid);
 * await verifier.assertServerShutdown();
 * ```
 */
export class ServerShutdownVerifier {
  private readonly port: number;
  private readonly pid: number;
  private readonly timeoutMs: number;
  private readonly intervalMs: number;

  constructor(
    port: number,
    pid: number,
    options: ServerShutdownVerificationOptions = {}
  ) {
    this.port = port;
    this.pid = pid;
    this.timeoutMs = options.timeoutMs ?? 10000;
    this.intervalMs = options.intervalMs ?? 100;
  }

  /**
   * Asserts that the server has fully shut down by verifying:
   * 1. The port is no longer reachable
   * 2. The process (PID) is no longer running
   *
   * Uses polling with pWaitFor to wait for both conditions to become true,
   * then performs final assertions to ensure the shutdown was successful.
   *
   * @throws {Error} If timeout is reached before shutdown completes
   */
  async assertServerShutdown(): Promise<void> {
    // Wait for port to become unreachable
    await pWaitFor(
      async () => {
        const isReachable = await NetworkUtil.isLocalhostPortReachable(this.port);
        return !isReachable;
      },
      {
        interval: this.intervalMs,
        timeout: this.timeoutMs,
      }
    );

    // Final assertion: port should not be reachable
    const isPortReachable = await NetworkUtil.isLocalhostPortReachable(this.port);
    expect(isPortReachable).toBe(false);

    // Wait for both: process gone from port AND specific PID stopped
    await pWaitFor(
      async () => {
        const pidOnPort = await ProcessUtil.tryFindPidOnPort(this.port);
        const isPidRunning = await ProcessUtil.isPidRunning(this.pid);
        return pidOnPort === null && !isPidRunning;
      },
      {
        interval: this.intervalMs,
        timeout: this.timeoutMs,
      }
    );

    // Final assertions
    const finalPidCheck = await ProcessUtil.tryFindPidOnPort(this.port);
    expect(finalPidCheck).toBe(null);

    const isPidStillRunning = await ProcessUtil.isPidRunning(this.pid);
    expect(isPidStillRunning).toBe(false);
  }
}
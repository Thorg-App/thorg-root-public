import { Out, Val, ValType } from '@thorg/core-shared';
import { ThorgClientFactory } from '@thorg/core-shared';
import pWaitFor from 'p-wait-for';
import { ThorgServerDetector } from './ThorgServerDetector';
import { NetworkUtil } from '../../../asgard/network/NetworkUtil';
import { EnvUtil } from '../../util/env/EnvUtil';
import { ThorgCoreConstants } from '../../ThorgCoreConstants';

/**
 * Manages shutdown of Thorg servers on specific ports.
 *
 * Handles the shutdown decision tree:
 * 1. If port NOT reachable → No shutdown needed (server already dead)
 * 2. If port reachable BUT not a Thorg server → Return 'not_thorg_server' (can't shut down unknown process)
 * 3. If port reachable AND is Thorg server → Shut it down via HTTP shutdown endpoint
 *
 * Respects [THORG_DEV_DONT_STOP_SERVER_ON_STARTUP](thorg://notes/j3bt8e3ugj579zhhvvq5c8h)
 *
 * @AnchorPoint("anchor_point.thorg_shutdown_manager_v1")
 */
export class ThorgShutdownManager {
  constructor(
    private readonly out: Out,
    private readonly thorgServerDetector: ThorgServerDetector,
    private readonly thorgClientFactory: ThorgClientFactory
  ) {}

  /**
   * Attempts to shut down any Thorg server running on the given port.
   *
   * With dynamic port assignment, if a non-Thorg process is found on the port,
   * this indicates a stale port file and we return 'not_thorg_server' rather than throwing.
   *
   * @param port - The port to check and potentially shut down
   * @returns ShutdownResult indicating what action was taken
   */
  async ifThorgServerShutdownServerOnPort(port: number): Promise<ShutdownResult> {
    this.out.infoNoWaiting('attempting_to_shutdown_server_on_port', new Val(port, ValType.PORT, 'port'));

    // Step 1: Check if THORG_DEV_DONT_STOP_SERVER_ON_STARTUP is set
    const shouldSkipShutdown = EnvUtil.shouldSkipServerShutdownOnStartup();
    if (shouldSkipShutdown) {
      this.out.infoNoWaiting('dev_mode_enabled_skipping_shutdown', new Val(port, ValType.PORT, 'port'));
      return { action: 'skipped_dev_mode' };
    }

    // Step 2: Check if port is reachable via NetworkUtil.isLocalhostPortReachable
    const isPortReachable = await NetworkUtil.isLocalhostPortReachable(port);
    if (!isPortReachable) {
      this.out.infoNoWaiting('port_not_reachable_no_shutdown_needed', new Val(port, ValType.PORT, 'port'));
      return { action: 'not_needed', reason: 'port_not_reachable' };
    }

    this.out.infoNoWaiting('port_is_reachable_checking_if_thorg_server', new Val(port, ValType.PORT, 'port'));

    // Step 3: Check if it's a Thorg server via ThorgServerDetector.isThorgServer
    const isThorgServer = await this.thorgServerDetector.isThorgServer(port);
    if (!isThorgServer) {
      this.out.warnNoWaiting(
        'port_occupied_by_non_thorg_process_cannot_shutdown',
        new Val(port, ValType.PORT, 'port')
      );
      return { action: 'not_thorg_server' };
    }

    return await this.shutdownGivenThorgServerAtPort(port);
  }

  public async shutdownGivenThorgServerAtPort(port: number): Promise<ShutdownResult> {
    // Step 4: Shut down the Thorg server via HTTP endpoint
    this.out.infoNoWaiting('shutting_down_thorg_server_on_port', new Val(port, ValType.PORT, 'port'));

    const client = this.thorgClientFactory.createClientForLocal(port);
    try {
      await client.shutdownServer();
      this.out.infoNoWaiting('shutdown_request_sent_successfully', new Val(port, ValType.PORT, 'port'));

      // Wait for port to become unreachable (server fully shut down)
      await pWaitFor(async () => !(await NetworkUtil.isLocalhostPortReachable(port)), {
        timeout: ThorgCoreConstants.Server.Shutdown.TIMEOUT_MILLIS,
        interval: 25, // poll every 25ms
      });

      this.out.infoNoWaiting('shutdown_completed', new Val(port, ValType.PORT, 'port'));
      return { action: 'shutdown_completed' };
    } catch (error) {
      this.out.warnNoWaiting(
        'failed_to_shutdown_thorg_server_but_will_continue',
        new Val(port, ValType.PORT, 'port')
      );
      // Return shutdown_completed anyway since we tried
      return { action: 'shutdown_completed' };
    }
  }
}

export interface ShutdownResult {
  action: 'not_needed' | 'shutdown_completed' | 'skipped_dev_mode' | 'not_thorg_server';
  reason?: string;
}

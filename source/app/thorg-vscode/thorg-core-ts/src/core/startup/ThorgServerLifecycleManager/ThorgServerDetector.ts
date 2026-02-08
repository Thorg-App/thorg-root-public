import { Out, ValError } from '@thorg/core-shared';
import { ThorgClientFactory } from '@thorg/core-shared';

/**
 * Detects whether a process running on a given port is a Thorg server.
 *
 * Expects the port to already be reachable (use NetworkUtil.isLocalhostPortReachable first).
 *
 * @AnchorPoint("anchor_point.thorg_server_detector_v1")
 */
export class ThorgServerDetector {
  constructor(
    private readonly out: Out,
    private readonly thorgClientFactory: ThorgClientFactory
  ) {}

  /**
   * Checks if the process on the given port is a Thorg server by calling ping endpoint.
   *
   * @param port - The port to check (must already be reachable)
   * @returns true if it's a Thorg server (ping succeeds), false otherwise
   */
  async isThorgServer(port: number): Promise<boolean> {
    this.out.infoNoWaiting('checking_if_port_has_thorg_server');

    const client = this.thorgClientFactory.createClientForLocal(port);

    try {
      await client.ping();
      this.out.infoNoWaiting('ping_successful_port_has_thorg_server');
      return true;
    } catch (error) {
      // Ping failed - either connection refused or invalid response
      this.out.debugNoWaiting(
        'ping_failed_port_does_not_have_thorg_server',
        new ValError(error)
      );
      return false;
    }
  }
}

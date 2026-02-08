import { ThorgServerClient } from '@thorg/core-shared';
import { expect } from 'vitest';
import { IntegFactory } from '../../../testUtil';

export class ThorgClientTestAsserter {
  async expectPingNotReachable(totalTimeoutMillisToBecomeNonReachable: number = 0) {
    await IntegFactory.asserter.retryAssert(
      async () => {
        const pingResponse = await this.serverClient.ping();

        if (pingResponse.isReachable) {
          throw new ServerStillReachable(
            `Server is still reachable after shutdown: ${JSON.stringify(pingResponse)}`
          );
        }
      },
      [ServerStillReachable],
      totalTimeoutMillisToBecomeNonReachable,
      500,
      `Server should not be reachable."`
    );
  }

  async expectPingHealthyAndReadyForVSCode() {
    const pingResponse = await this.serverClient.ping();

    if (pingResponse === null || pingResponse === undefined) {
      throw new Error('Ping response is null/undefined');
    }

    expect(pingResponse.isReachable, `Ping response is not reachable: ${JSON.stringify(pingResponse)}`).toBe(true);

    expect(pingResponse.status, `Ping response was not healthy: ${JSON.stringify(pingResponse)}`).toBe('healthy');

    // Is ready for visual studio code plugin.
    expect(
      pingResponse.isReadyForVSC,
      `Ping response was not ready for VSC plugin: ${JSON.stringify(pingResponse)}`
    ).toBe(true);
  }

  constructor(private readonly serverClient: ThorgServerClient) {}
}

export class ServerStillReachable extends Error {
  constructor(message: string) {
    super(message);
    this.name = 'ServerStillReachable';
  }
}

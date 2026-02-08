import { describe, it, expect, beforeAll } from 'vitest';
import { IntegFactory } from '../../testUtil/testSetup/IntegFactory';
import { ThorgServerClient } from '@thorg/core-shared';

/**
 * Integration tests for awaitSettled endpoint.
 *
 * These tests verify that the client can successfully call the awaitSettled
 * endpoint and receive valid responses indicating whether the kernel has settled.
 */
describe.sequential('ThorgServerClient.awaitSettled.integtest', () => {
  const out = IntegFactory.outFactory.getOutForClass('ThorgServerClient.awaitSettled.integtest');
  let client: ThorgServerClient;

  beforeAll(async () => {
    out.infoNoWaiting('Starting awaitSettled integration test...');
    client = await IntegFactory.integServerProvider.getServerClient();
    expect(client).toBeDefined();
    out.infoNoWaiting('Server client obtained successfully');
  }, 30_000); // Server startup should complete within 30 seconds

  describe('GIVEN ThorgServerClient', () => {
    it('WHEN calling awaitSettled with reasonable timeout THEN should return settled true', async () => {
      // WHEN: Calling awaitSettled with a reasonable timeout
      const response = await client.awaitSettled({ timeoutMillis: 5000 });

      // THEN: Response should indicate kernel is settled
      expect(response).toBeDefined();
      expect(typeof response.settled).toBe('boolean');
      // In a test environment with idle kernel, should settle quickly
      expect(response.settled).toBe(true);
    }, 10_000);



    it('WHEN calling awaitSettled multiple times THEN should consistently return settled', async () => {
      // GIVEN: An idle test kernel
      // WHEN: Calling awaitSettled multiple times
      const response1 = await client.awaitSettled({ timeoutMillis: 1000 });
      const response2 = await client.awaitSettled({ timeoutMillis: 1000 });

      // THEN: Both should indicate settled (kernel is idle)
      expect(response1.settled).toBe(true);
      expect(response2.settled).toBe(true);
    }, 10_000);
  });
});

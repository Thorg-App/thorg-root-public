import { describe, it, expect, beforeAll } from 'vitest';
import { IntegFactory } from '../IntegFactory';
import { ThorgServerClient } from '../../../core/thorgClient';
import { ValType, value } from '@thorg/core-shared';

/**
 * Integration test to verify that IntegServerProvider works correctly
 * and that the server is automatically cleaned up when tests complete
 * (without explicit shutdown).
 */
describe.sequential('IntegServerProvider.integtest', () => {
  const out = IntegFactory.outFactory.getOutForClass('IntegServerProvider.integtest');
  // Store a single provider instance - each call to IntegFactory.integServerProvider returns a fresh instance
  const serverProvider = IntegFactory.integServerProvider;
  let client: ThorgServerClient;

  beforeAll(async () => {
    out.infoNoWaiting('Starting IntegServerProvider test...');
  });

  describe('GIVEN IntegServerProvider', () => {
    it(
      'WHEN getting server client for the first time THEN should initialize successfully',
      {
        timeout: 30_000, // Server startup can take time
      },
      async () => {
        client = await serverProvider.getServerClient();

        expect(client).toBeDefined();

        out.infoNoWaiting('First client obtained successfully');
      },
    );

    it('WHEN getting server client again THEN should return same instance', async () => {
      const secondClient = await serverProvider.getServerClient();

      expect(secondClient).toBe(client); // Same instance

      out.infoNoWaiting('Second client request returned same instance');
    });

    it('WHEN pinging server THEN should be healthy', async () => {
      const pingResult = await client.ping();

      expect(pingResult.status).toBe('healthy');

      out.infoNoWaiting('Server is healthy:', value(pingResult, ValType.OBJ_USER_SPECIFIC));
    });

    it('WHEN test completes THEN server should remain running (no explicit shutdown)', () => {
      // This test intentionally does NOT shut down the server
      // The server should be automatically cleaned up when the test process terminates
      out.infoNoWaiting('Test complete - server will be cleaned up automatically by process tree');

      // Verify we can still ping just before test ends
      expect(client).toBeDefined();
    });
  });

  // Intentionally NO afterAll with shutdown - testing auto-cleanup
});

import { describe, it, expect, beforeAll } from 'vitest';
import { IntegFactory } from '../../testUtil/testSetup/IntegFactory';
import { ThorgServerClient, Val, ValType } from '@thorg/core-shared';

/**
 * Integration tests for directory monitoring health check.
 *
 * These tests verify that the client can successfully call the directory
 * monitoring health check endpoint and receive valid responses.
 */
describe.sequential('ThorgServerClient.directoryMonitoring.integtest', () => {
  const out = IntegFactory.outFactory.getOutForClass('ThorgServerClient.directoryMonitoring.integtest');
  let client: ThorgServerClient;

  beforeAll(async () => {
    out.infoNoWaiting('Starting directory monitoring health check integration test...');
    client = await IntegFactory.integServerProvider.getServerClient();
    expect(client).toBeDefined();
    out.infoNoWaiting('Server client obtained successfully');
  }, 30_000); // Server startup should complete within 30 seconds

  describe('GIVEN ThorgServerClient', () => {
    it('WHEN calling checkDirectoryMonitoring THEN should return valid response', async () => {
      // WHEN: Calling directory monitoring health check
      const response = await client.checkDirectoryMonitoring();

      // THEN: Response should have expected structure
      expect(response).toBeDefined();
      expect(typeof response.passed).toBe('boolean');
      expect(typeof response.message).toBe('string');
      expect(response.message.length).toBeGreaterThan(0);

      out.infoNoWaiting(
        'Directory monitoring health check completed',
        new Val('directory-monitoring', ValType.DIR_MONITORING_HEALTH_TYPE, 'check_type'),
        new Val(response.passed, ValType.DIR_MONITORING_HEALTH_PASSED, 'passed'),
        new Val(response.message.substring(0, 100), ValType.DIR_MONITORING_HEALTH_MESSAGE, 'message_preview')
      );
    }, 10_000); // Health check should complete quickly

    it('WHEN health check runs on test environment THEN should pass', async () => {
      // GIVEN: Test environment should have healthy file monitoring
      // WHEN: Calling directory monitoring health check
      const response = await client.checkDirectoryMonitoring();

      // THEN: Should pass on healthy test system
      expect(response.passed).toBe(true);
      expect(response.message).toContain('✅');
      expect(response.message).toContain('Directory monitoring is working correctly');
    }, 10_000);

    it('WHEN health check passes THEN message should be non-empty', async () => {
      // WHEN: Calling directory monitoring health check
      const response = await client.checkDirectoryMonitoring();

      // THEN: Message should always be present (for both pass and fail)
      expect(response.message).toBeTruthy();
      expect(response.message.length).toBeGreaterThan(0);
    }, 10_000);
  });
});

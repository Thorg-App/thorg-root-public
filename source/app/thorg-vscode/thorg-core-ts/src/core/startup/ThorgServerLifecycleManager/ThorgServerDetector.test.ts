import { describe, it, expect, beforeEach, vi } from 'vitest';
import { ThorgServerDetector } from './ThorgServerDetector';
import { Out } from '@thorg/core-shared';
import { ThorgClientFactory, ThorgServerClient } from '@thorg/core-shared';

describe('ThorgServerDetector', () => {
  let detector: ThorgServerDetector;
  let mockOut: Out;
  let mockThorgClientFactory: ThorgClientFactory;
  let mockClient: ThorgServerClient;

  beforeEach(() => {
    // Create mock Out
    mockOut = {
      infoNoWaiting: vi.fn(),
      debugNoWaiting: vi.fn(),
      warnNoWaiting: vi.fn(),
      errorNoWaiting: vi.fn(),
    } as unknown as Out;

    // Create mock client
    mockClient = {
      ping: vi.fn(),
    } as unknown as ThorgServerClient;

    // Create mock factory
    mockThorgClientFactory = {
      createClientForLocal: vi.fn().mockReturnValue(mockClient),
    } as unknown as ThorgClientFactory;

    detector = new ThorgServerDetector(mockOut, mockThorgClientFactory);
  });

  describe('isThorgServer', () => {
    it('GIVEN port with successful ping WHEN isThorgServer THEN should return true', async () => {
      // GIVEN: Mock successful ping
      vi.mocked(mockClient.ping).mockResolvedValue({
        status: 'healthy',
        isReadyForVSC: true,
        achievedStates: [],
        workspacePath: '/test/workspace',
        isReachable: true, serverVersion: "test-version", pid: 12345,
      });

      // WHEN: Check if port has Thorg server
      const result = await detector.isThorgServer(8080);

      // THEN: Should return true
      expect(result).toBe(true);
      expect(mockThorgClientFactory.createClientForLocal).toHaveBeenCalledWith(8080);
      expect(mockClient.ping).toHaveBeenCalled();
      expect(mockOut.infoNoWaiting).toHaveBeenCalledWith('checking_if_port_has_thorg_server');
      expect(mockOut.infoNoWaiting).toHaveBeenCalledWith('ping_successful_port_has_thorg_server');
    });

    it('GIVEN port with failed ping WHEN isThorgServer THEN should return false', async () => {
      // GIVEN: Mock failed ping
      vi.mocked(mockClient.ping).mockRejectedValue(new Error('Connection refused'));

      // WHEN: Check if port has Thorg server
      const result = await detector.isThorgServer(8080);

      // THEN: Should return false
      expect(result).toBe(false);
      expect(mockThorgClientFactory.createClientForLocal).toHaveBeenCalledWith(8080);
      expect(mockClient.ping).toHaveBeenCalled();
      expect(mockOut.debugNoWaiting).toHaveBeenCalledWith(
        'ping_failed_port_does_not_have_thorg_server',
        expect.anything()
      );
    });

    it('GIVEN port with network error WHEN isThorgServer THEN should return false', async () => {
      // GIVEN: Mock network error
      const networkError = new Error('ECONNREFUSED');
      vi.mocked(mockClient.ping).mockRejectedValue(networkError);

      // WHEN: Check if port has Thorg server
      const result = await detector.isThorgServer(9090);

      // THEN: Should return false
      expect(result).toBe(false);
      expect(mockOut.debugNoWaiting).toHaveBeenCalledWith(
        'ping_failed_port_does_not_have_thorg_server',
        expect.anything()
      );
    });

    it('GIVEN port with invalid response WHEN isThorgServer THEN should return false', async () => {
      // GIVEN: Mock invalid response (ping throws)
      vi.mocked(mockClient.ping).mockRejectedValue(new Error('Invalid JSON response'));

      // WHEN: Check if port has Thorg server
      const result = await detector.isThorgServer(7070);

      // THEN: Should return false
      expect(result).toBe(false);
    });
  });
});

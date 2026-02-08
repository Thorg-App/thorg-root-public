import { describe, it, expect, beforeEach, vi, afterEach } from 'vitest';
import { ThorgShutdownManager } from './ThorgShutdownManager';
import { ThorgServerDetector } from './ThorgServerDetector';
import { Out } from '@thorg/core-shared';
import { ThorgClientFactory, ThorgServerClient } from '@thorg/core-shared';
import { NetworkUtil } from '../../../asgard/network/NetworkUtil';
import { EnvUtil } from '../../util/env/EnvUtil';

// Mock the modules
vi.mock('../../../asgard/network/NetworkUtil');
vi.mock('../../util/env/EnvUtil');

describe('ThorgShutdownManager', () => {
  let shutdownManager: ThorgShutdownManager;
  let mockOut: Out;
  let mockThorgServerDetector: ThorgServerDetector;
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
      shutdownServer: vi.fn(),
    } as unknown as ThorgServerClient;

    // Create mock factory
    mockThorgClientFactory = {
      createClientForLocal: vi.fn().mockReturnValue(mockClient),
    } as unknown as ThorgClientFactory;

    // Create mock detector
    mockThorgServerDetector = {
      isThorgServer: vi.fn(),
    } as unknown as ThorgServerDetector;

    shutdownManager = new ThorgShutdownManager(
      mockOut,
      mockThorgServerDetector,
      mockThorgClientFactory
    );

    // Reset mocks
    vi.mocked(EnvUtil.shouldSkipServerShutdownOnStartup).mockReturnValue(false);
  });

  afterEach(() => {
    vi.clearAllMocks();
  });

  describe('ifThorgServerShutdownServerOnPort', () => {
    it('GIVEN dev mode enabled WHEN ifThorgServerShutdownServerOnPort THEN should skip shutdown', async () => {
      // GIVEN: Dev mode is enabled
      vi.mocked(EnvUtil.shouldSkipServerShutdownOnStartup).mockReturnValue(true);

      // WHEN: Attempt to shutdown server
      const result = await shutdownManager.ifThorgServerShutdownServerOnPort(8080);

      // THEN: Should skip shutdown
      expect(result).toEqual({ action: 'skipped_dev_mode' });
      expect(mockOut.infoNoWaiting).toHaveBeenCalledWith('dev_mode_enabled_skipping_shutdown', expect.anything());
      expect(NetworkUtil.isLocalhostPortReachable).not.toHaveBeenCalled();
    });

    it('GIVEN port not reachable WHEN ifThorgServerShutdownServerOnPort THEN should return not_needed', async () => {
      // GIVEN: Port is not reachable
      vi.mocked(NetworkUtil.isLocalhostPortReachable).mockResolvedValue(false);

      // WHEN: Attempt to shutdown server
      const result = await shutdownManager.ifThorgServerShutdownServerOnPort(8080);

      // THEN: Should return not_needed
      expect(result).toEqual({ action: 'not_needed', reason: 'port_not_reachable' });
      expect(NetworkUtil.isLocalhostPortReachable).toHaveBeenCalledWith(8080);
      expect(mockThorgServerDetector.isThorgServer).not.toHaveBeenCalled();
      expect(mockOut.infoNoWaiting).toHaveBeenCalledWith('port_not_reachable_no_shutdown_needed', expect.anything());
    });

    it('GIVEN port reachable but not Thorg server WHEN ifThorgServerShutdownServerOnPort THEN should return not_thorg_server', async () => {
      // GIVEN: Port is reachable but not a Thorg server (stale port file scenario)
      vi.mocked(NetworkUtil.isLocalhostPortReachable).mockResolvedValue(true);
      vi.mocked(mockThorgServerDetector.isThorgServer).mockResolvedValue(false);

      // WHEN: Attempt to shutdown server
      const result = await shutdownManager.ifThorgServerShutdownServerOnPort(8080);

      // THEN: Should return not_thorg_server
      expect(result).toEqual({ action: 'not_thorg_server' });
      expect(NetworkUtil.isLocalhostPortReachable).toHaveBeenCalledWith(8080);
      expect(mockThorgServerDetector.isThorgServer).toHaveBeenCalledWith(8080);
      expect(mockOut.warnNoWaiting).toHaveBeenCalledWith('port_occupied_by_non_thorg_process_cannot_shutdown', expect.anything());
    });

    it('GIVEN port reachable and is Thorg server WHEN ifThorgServerShutdownServerOnPort THEN should shutdown successfully', async () => {
      // GIVEN: Port is reachable initially, becomes unreachable after shutdown
      vi.mocked(NetworkUtil.isLocalhostPortReachable)
        .mockResolvedValueOnce(true) // Initial reachability check
        .mockResolvedValue(false); // After shutdown, port becomes unreachable
      vi.mocked(mockThorgServerDetector.isThorgServer).mockResolvedValue(true);
      vi.mocked(mockClient.shutdownServer).mockResolvedValue(undefined);

      // WHEN: Attempt to shutdown server
      const result = await shutdownManager.ifThorgServerShutdownServerOnPort(8080);

      // THEN: Should shutdown successfully
      expect(result).toEqual({ action: 'shutdown_completed' });
      expect(NetworkUtil.isLocalhostPortReachable).toHaveBeenCalledWith(8080);
      expect(mockThorgServerDetector.isThorgServer).toHaveBeenCalledWith(8080);
      expect(mockThorgClientFactory.createClientForLocal).toHaveBeenCalledWith(8080);
      expect(mockClient.shutdownServer).toHaveBeenCalled();
      expect(mockOut.infoNoWaiting).toHaveBeenCalledWith('shutdown_completed', expect.anything());
    });

    it('GIVEN shutdown request fails WHEN ifThorgServerShutdownServerOnPort THEN should still return shutdown_completed', async () => {
      // GIVEN: Port is reachable and is a Thorg server, but shutdown fails
      vi.mocked(NetworkUtil.isLocalhostPortReachable).mockResolvedValue(true);
      vi.mocked(mockThorgServerDetector.isThorgServer).mockResolvedValue(true);
      vi.mocked(mockClient.shutdownServer).mockRejectedValue(new Error('Shutdown failed'));

      // WHEN: Attempt to shutdown server
      const result = await shutdownManager.ifThorgServerShutdownServerOnPort(8080);

      // THEN: Should return shutdown_completed (we tried)
      expect(result).toEqual({ action: 'shutdown_completed' });
      expect(mockOut.warnNoWaiting).toHaveBeenCalledWith(
        'failed_to_shutdown_thorg_server_but_will_continue',
        expect.anything()
      );
    });

    it('GIVEN different port numbers WHEN ifThorgServerShutdownServerOnPort THEN should handle each correctly', async () => {
      // Test with multiple different port numbers
      const ports = [8080, 9090, 7070];

      for (const port of ports) {
        vi.clearAllMocks();
        vi.mocked(NetworkUtil.isLocalhostPortReachable).mockResolvedValue(false);

        const result = await shutdownManager.ifThorgServerShutdownServerOnPort(port);

        expect(result).toEqual({ action: 'not_needed', reason: 'port_not_reachable' });
        expect(NetworkUtil.isLocalhostPortReachable).toHaveBeenCalledWith(port);
      }
    });
  });
});

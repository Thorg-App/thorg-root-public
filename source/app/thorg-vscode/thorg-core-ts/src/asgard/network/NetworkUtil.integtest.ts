import { describe, it, expect } from 'vitest';
import { NetworkUtil } from './NetworkUtil';

describe('NetworkUtil.integtest', () => {
  describe('isLocalhostPortReachable', () => {
    it('GIVEN unreachable port WHEN isLocalhostPortReachable() THEN should return false', async () => {
      // GIVEN: A port that has no server listening
      const unreachablePort = 12345;

      // WHEN: Check if port is reachable
      const isReachable = await NetworkUtil.isLocalhostPortReachable(unreachablePort);

      // THEN: Should return false
      expect(isReachable).toBe(false);
    });

    it('GIVEN port 0 WHEN isLocalhostPortReachable() THEN should return false', async () => {
      // GIVEN: Invalid port 0
      const invalidPort = 0;

      // WHEN: Check if port is reachable
      const isReachable = await NetworkUtil.isLocalhostPortReachable(invalidPort);

      // THEN: Should return false
      expect(isReachable).toBe(false);
    });
  });
});

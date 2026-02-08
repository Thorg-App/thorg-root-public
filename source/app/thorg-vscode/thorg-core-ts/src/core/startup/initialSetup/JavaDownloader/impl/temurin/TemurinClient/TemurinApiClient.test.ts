import { describe, it, expect } from 'vitest';
import { TemurinApiClient } from './TemurinApiClient';
import { TemurinPlatformInfo, TemurinOs, TemurinArch } from '../TemurinPlatformDetector';
import { NoOpOutFactory } from '@thorg/core-shared';

describe('TemurinApiClient', () => {
  describe('filename extraction', () => {
    it('should extract filename from GitHub URL parameters', () => {
      const client = new TemurinApiClient(new NoOpOutFactory());
      const platformInfo = new TemurinPlatformInfo(TemurinOs.LINUX, TemurinArch.X64);

      // Test URL from the actual GitHub response
      const testUrl =
        'https://release-assets.githubusercontent.com/github-production-release-asset/372925194/fb8f7936-8df1-48ce-9960-5a59865f507d?sp=r&sv=2018-11-09&sr=b&spr=https&se=2025-09-09T16%3A42%3A20Z&rscd=attachment%3B+filename%3DOpenJDK17U-jre_x64_linux_hotspot_17.0.16_8.tar.gz&rsct=application%2Foctet-stream';
      const headers = {};

      // Use reflection to call the private method
      const filename = (client as any).extractFilenameFromHeaders(headers, testUrl, platformInfo, 'jre', '17');

      expect(filename).toBe('OpenJDK17U-jre_x64_linux_hotspot_17.0.16_8.tar.gz');
    });

    it('should generate fallback filename when URL parsing fails', () => {
      const client = new TemurinApiClient(new NoOpOutFactory());
      const platformInfo = new TemurinPlatformInfo(TemurinOs.WINDOWS, TemurinArch.X64);

      const filename = (client as any).extractFilenameFromHeaders({}, 'invalid-url', platformInfo, 'jre', '17');

      expect(filename).toBe('OpenJDK17U-jre_x64_windows_hotspot_17.0.16_8.zip');
    });

    it('should handle mac platform correctly in fallback', () => {
      const client = new TemurinApiClient(new NoOpOutFactory());
      const platformInfo = new TemurinPlatformInfo(TemurinOs.MAC, TemurinArch.AARCH64);

      const filename = (client as any).extractFilenameFromHeaders({}, 'invalid-url', platformInfo, 'jre', '17');

      expect(filename).toBe('OpenJDK17U-jre_aarch64_mac_hotspot_17.0.16_8.tar.gz');
    });
  });
});

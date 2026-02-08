import { describe, it, expect, beforeEach, afterEach } from 'vitest';
import { TemurinPlatformDetector } from './TemurinPlatformDetector';
import { TemurinArch, TemurinOs } from './TemurinPlatformInfo';

describe('TemurinPlatformDetector', () => {
  let originalPlatform: string;
  let originalArch: string;

  beforeEach(() => {
    originalPlatform = process.platform;
    originalArch = process.arch;
  });

  afterEach(() => {
    // Restore original values
    Object.defineProperty(process, 'platform', { value: originalPlatform });
    Object.defineProperty(process, 'arch', { value: originalArch });
  });

  describe('detect', () => {
    it('should detect Windows x64 correctly', () => {
      Object.defineProperty(process, 'platform', { value: 'win32' });
      Object.defineProperty(process, 'arch', { value: 'x64' });

      const result = TemurinPlatformDetector.getPlatformInfo();

      expect(result.os).toBe(TemurinOs.WINDOWS);
      expect(result.arch).toBe(TemurinArch.X64);
      expect(result.toString()).toBe('windows/x64');
    });

    it('should detect Linux aarch64 correctly', () => {
      Object.defineProperty(process, 'platform', { value: 'linux' });
      Object.defineProperty(process, 'arch', { value: 'arm64' });

      const result = TemurinPlatformDetector.getPlatformInfo();

      expect(result.os).toBe(TemurinOs.LINUX);
      expect(result.arch).toBe(TemurinArch.AARCH64);
      expect(result.toString()).toBe('linux/aarch64');
    });

    it('should detect macOS x64 correctly', () => {
      Object.defineProperty(process, 'platform', { value: 'darwin' });
      Object.defineProperty(process, 'arch', { value: 'x64' });

      const result = TemurinPlatformDetector.getPlatformInfo();

      expect(result.os).toBe(TemurinOs.MAC);
      expect(result.arch).toBe(TemurinArch.X64);
      expect(result.toString()).toBe('mac/x64');
    });

    it('should map ia32 to x86 architecture', () => {
      Object.defineProperty(process, 'platform', { value: 'linux' });
      Object.defineProperty(process, 'arch', { value: 'ia32' });

      const result = TemurinPlatformDetector.getPlatformInfo();

      expect(result.arch).toBe(TemurinArch.X86);
    });

    it('should throw error for unsupported platform', () => {
      Object.defineProperty(process, 'platform', { value: 'unknown' });
      Object.defineProperty(process, 'arch', { value: 'x64' });

      expect(() => TemurinPlatformDetector.getPlatformInfo()).toThrow('Unsupported platform: unknown');
    });

    it('should throw error for unsupported architecture', () => {
      Object.defineProperty(process, 'platform', { value: 'linux' });
      Object.defineProperty(process, 'arch', { value: 'unknown' });

      expect(() => TemurinPlatformDetector.getPlatformInfo()).toThrow('Unsupported architecture: unknown');
    });
  });

  describe('convenience methods', () => {
    it('isWindows should return true for win32', () => {
      Object.defineProperty(process, 'platform', { value: 'win32' });
      expect(TemurinPlatformDetector.isWindows()).toBe(true);
    });

    it('isWindows should return false for linux', () => {
      Object.defineProperty(process, 'platform', { value: 'linux' });
      expect(TemurinPlatformDetector.isWindows()).toBe(false);
    });

    it('isMac should return true for darwin', () => {
      Object.defineProperty(process, 'platform', { value: 'darwin' });
      expect(TemurinPlatformDetector.isMac()).toBe(true);
    });

    it('isLinux should return true for linux', () => {
      Object.defineProperty(process, 'platform', { value: 'linux' });
      expect(TemurinPlatformDetector.isLinux()).toBe(true);
    });
  });
});

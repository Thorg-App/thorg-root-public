import { describe, it, expect, beforeEach, afterEach } from 'vitest';
import { JavaExecutableName } from './JavaExecutableName';
import { PlatformDetector } from './PlatformDetector';

describe('JavaExecutableName', () => {
  let originalPlatform: string;

  beforeEach(() => {
    originalPlatform = process.platform;
    PlatformDetector._resetCacheForTesting();
  });

  afterEach(() => {
    Object.defineProperty(process, 'platform', { value: originalPlatform });
    PlatformDetector._resetCacheForTesting();
  });

  describe('get', () => {
    describe('GIVEN process.platform is win32 (Windows)', () => {
      beforeEach(() => {
        Object.defineProperty(process, 'platform', { value: 'win32' });
      });

      it('THEN returns java.exe', () => {
        // WHEN
        const result = JavaExecutableName.get();

        // THEN
        expect(result).toBe('java.exe');
      });
    });

    describe('GIVEN process.platform is linux', () => {
      beforeEach(() => {
        Object.defineProperty(process, 'platform', { value: 'linux' });
      });

      it('THEN returns java (without extension)', () => {
        // WHEN
        const result = JavaExecutableName.get();

        // THEN
        expect(result).toBe('java');
      });
    });

    describe('GIVEN process.platform is darwin (macOS)', () => {
      beforeEach(() => {
        Object.defineProperty(process, 'platform', { value: 'darwin' });
      });

      it('THEN returns java (without extension)', () => {
        // WHEN
        const result = JavaExecutableName.get();

        // THEN
        expect(result).toBe('java');
      });
    });
  });
});

import { describe, it, expect, beforeEach, afterEach } from 'vitest';
import { PlatformDetector } from './PlatformDetector';
import { PlatformType } from './PlatformType';

describe('PlatformDetector', () => {
  let originalPlatform: string;

  beforeEach(() => {
    originalPlatform = process.platform;
    PlatformDetector._resetCacheForTesting();
  });

  afterEach(() => {
    Object.defineProperty(process, 'platform', { value: originalPlatform });
    PlatformDetector._resetCacheForTesting();
  });

  describe('getPlatformType', () => {
    describe('GIVEN process.platform is win32', () => {
      beforeEach(() => {
        Object.defineProperty(process, 'platform', { value: 'win32' });
      });

      it('THEN returns PlatformType.WINDOWS', () => {
        // WHEN
        const result = PlatformDetector.getPlatformType();

        // THEN
        expect(result).toBe(PlatformType.WINDOWS);
      });
    });

    describe('GIVEN process.platform is linux', () => {
      beforeEach(() => {
        Object.defineProperty(process, 'platform', { value: 'linux' });
      });

      it('THEN returns PlatformType.UNIX_LIKE', () => {
        // WHEN
        const result = PlatformDetector.getPlatformType();

        // THEN
        expect(result).toBe(PlatformType.UNIX_LIKE);
      });
    });

    describe('GIVEN process.platform is darwin (macOS)', () => {
      beforeEach(() => {
        Object.defineProperty(process, 'platform', { value: 'darwin' });
      });

      it('THEN returns PlatformType.UNIX_LIKE', () => {
        // WHEN
        const result = PlatformDetector.getPlatformType();

        // THEN
        expect(result).toBe(PlatformType.UNIX_LIKE);
      });
    });
  });

  describe('isWindows', () => {
    describe('GIVEN process.platform is win32', () => {
      beforeEach(() => {
        Object.defineProperty(process, 'platform', { value: 'win32' });
      });

      it('THEN returns true', () => {
        expect(PlatformDetector.isWindows()).toBe(true);
      });
    });

    describe('GIVEN process.platform is linux', () => {
      beforeEach(() => {
        Object.defineProperty(process, 'platform', { value: 'linux' });
      });

      it('THEN returns false', () => {
        expect(PlatformDetector.isWindows()).toBe(false);
      });
    });
  });

  describe('isUnixy', () => {
    describe('GIVEN process.platform is linux', () => {
      beforeEach(() => {
        Object.defineProperty(process, 'platform', { value: 'linux' });
      });

      it('THEN returns true', () => {
        expect(PlatformDetector.isUnixy()).toBe(true);
      });
    });

    describe('GIVEN process.platform is darwin', () => {
      beforeEach(() => {
        Object.defineProperty(process, 'platform', { value: 'darwin' });
      });

      it('THEN returns true', () => {
        expect(PlatformDetector.isUnixy()).toBe(true);
      });
    });

    describe('GIVEN process.platform is win32', () => {
      beforeEach(() => {
        Object.defineProperty(process, 'platform', { value: 'win32' });
      });

      it('THEN returns false', () => {
        expect(PlatformDetector.isUnixy()).toBe(false);
      });
    });
  });

  describe('FILE_SEPARATOR', () => {
    describe('GIVEN process.platform is win32', () => {
      beforeEach(() => {
        Object.defineProperty(process, 'platform', { value: 'win32' });
      });

      it('THEN returns backslash', () => {
        expect(PlatformDetector.FILE_SEPARATOR).toBe('\\');
      });
    });

    describe('GIVEN process.platform is linux', () => {
      beforeEach(() => {
        Object.defineProperty(process, 'platform', { value: 'linux' });
      });

      it('THEN returns forward slash', () => {
        expect(PlatformDetector.FILE_SEPARATOR).toBe('/');
      });
    });

    describe('GIVEN process.platform is darwin', () => {
      beforeEach(() => {
        Object.defineProperty(process, 'platform', { value: 'darwin' });
      });

      it('THEN returns forward slash', () => {
        expect(PlatformDetector.FILE_SEPARATOR).toBe('/');
      });
    });
  });

  describe('caching behavior', () => {
    it('caches platform type after first call', () => {
      // GIVEN - platform is initially linux
      Object.defineProperty(process, 'platform', { value: 'linux' });

      // WHEN - get platform type first time
      const firstResult = PlatformDetector.getPlatformType();

      // AND - change the platform
      Object.defineProperty(process, 'platform', { value: 'win32' });

      // AND - get platform type again
      const secondResult = PlatformDetector.getPlatformType();

      // THEN - cached value is returned (still UNIX_LIKE)
      expect(firstResult).toBe(PlatformType.UNIX_LIKE);
      expect(secondResult).toBe(PlatformType.UNIX_LIKE);
    });

    it('_resetCacheForTesting clears cached values', () => {
      // GIVEN - platform is initially linux and cached
      Object.defineProperty(process, 'platform', { value: 'linux' });
      const firstResult = PlatformDetector.getPlatformType();

      // WHEN - reset cache and change platform
      PlatformDetector._resetCacheForTesting();
      Object.defineProperty(process, 'platform', { value: 'win32' });

      // AND - get platform type again
      const secondResult = PlatformDetector.getPlatformType();

      // THEN - new value is detected
      expect(firstResult).toBe(PlatformType.UNIX_LIKE);
      expect(secondResult).toBe(PlatformType.WINDOWS);
    });
  });
});

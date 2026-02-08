import { describe, it, expect } from 'vitest';
import { TestPaths } from './TestPaths';
import { PlatformDetector } from '../../core/util/platform';

describe('TestPaths', () => {
  const isWindows = PlatformDetector.isWindows();
  const isUnixLike = PlatformDetector.isUnixy();

  describe('Platform Agnostic', () => {
    describe('workspace', () => {
      it('returns non-empty string', () => {
        expect(TestPaths.workspace()).toBeTruthy();
        expect(TestPaths.workspace().length).toBeGreaterThan(0);
      });

      it('contains workspace in path', () => {
        expect(TestPaths.workspace().toLowerCase()).toContain('workspace');
      });
    });

    describe('home', () => {
      it('returns non-empty string', () => {
        expect(TestPaths.home()).toBeTruthy();
        expect(TestPaths.home().length).toBeGreaterThan(0);
      });

      it('contains user indicator in path', () => {
        const homePath = TestPaths.home().toLowerCase();
        expect(homePath.includes('user') || homePath.includes('home')).toBe(true);
      });
    });

    describe('root', () => {
      it('returns non-empty string', () => {
        expect(TestPaths.root()).toBeTruthy();
        expect(TestPaths.root().length).toBeGreaterThan(0);
      });
    });

    describe('javaExecutable', () => {
      it('returns non-empty string', () => {
        expect(TestPaths.javaExecutable()).toBeTruthy();
        expect(TestPaths.javaExecutable().length).toBeGreaterThan(0);
      });

      it('contains java in path', () => {
        expect(TestPaths.javaExecutable().toLowerCase()).toContain('java');
      });
    });

    describe('vaultPath', () => {
      it('returns non-empty string', () => {
        expect(TestPaths.vaultPath('my-vault')).toBeTruthy();
        expect(TestPaths.vaultPath('my-vault').length).toBeGreaterThan(0);
      });

      it('includes vault name in path', () => {
        const vaultName = 'test-vault-123';
        expect(TestPaths.vaultPath(vaultName)).toContain(vaultName);
      });
    });

    describe('logFile', () => {
      it('returns non-empty string', () => {
        expect(TestPaths.logFile('app.log')).toBeTruthy();
        expect(TestPaths.logFile('app.log').length).toBeGreaterThan(0);
      });

      it('includes file name in path', () => {
        const fileName = 'my-log.log';
        expect(TestPaths.logFile(fileName)).toContain(fileName);
      });

      it('includes test directory', () => {
        expect(TestPaths.logFile('file.log')).toContain('test');
      });
    });

    describe('thorgDir', () => {
      it('returns non-empty string', () => {
        expect(TestPaths.thorgDir()).toBeTruthy();
        expect(TestPaths.thorgDir().length).toBeGreaterThan(0);
      });

      it('includes .thorg in path', () => {
        expect(TestPaths.thorgDir()).toContain('.thorg');
      });

      it('is under home directory', () => {
        expect(TestPaths.thorgDir()).toContain(TestPaths.home());
      });
    });

    describe('jarPath', () => {
      it('returns non-empty string', () => {
        expect(TestPaths.jarPath('app.jar')).toBeTruthy();
        expect(TestPaths.jarPath('app.jar').length).toBeGreaterThan(0);
      });

      it('includes jar name in path', () => {
        const jarName = 'thorgDevCli-1.0.0-uberJar.jar';
        expect(TestPaths.jarPath(jarName)).toContain(jarName);
      });
    });

    describe('join', () => {
      it('produces valid path with segments', () => {
        const result = TestPaths.join(TestPaths.workspace(), 'subdir', 'file.txt');
        expect(result).toContain('subdir');
        expect(result).toContain('file.txt');
      });

      it('handles single segment', () => {
        const result = TestPaths.join('single');
        expect(result).toBe('single');
      });

      it('handles empty array', () => {
        const result = TestPaths.join();
        expect(result).toBe('.');
      });
    });

    describe('custom', () => {
      it('produces valid path from segments', () => {
        const result = TestPaths.custom('dir1', 'dir2', 'file.txt');
        expect(result).toContain('dir1');
        expect(result).toContain('dir2');
        expect(result).toContain('file.txt');
      });

      it('starts with root', () => {
        const result = TestPaths.custom('some', 'path');
        expect(result.startsWith(TestPaths.root())).toBe(true);
      });
    });

    describe('consistency', () => {
      it('returns same value on repeated calls', () => {
        expect(TestPaths.workspace()).toBe(TestPaths.workspace());
        expect(TestPaths.home()).toBe(TestPaths.home());
        expect(TestPaths.root()).toBe(TestPaths.root());
        expect(TestPaths.javaExecutable()).toBe(TestPaths.javaExecutable());
      });
    });
  });

  describe.skipIf(!isUnixLike)('Unix Specific', () => {
    it('workspace returns Unix path', () => {
      expect(TestPaths.workspace()).toBe('/workspace');
    });

    it('home returns Unix path', () => {
      expect(TestPaths.home()).toBe('/home/user');
    });

    it('root returns Unix root', () => {
      expect(TestPaths.root()).toBe('/');
    });

    it('javaExecutable returns Unix path', () => {
      expect(TestPaths.javaExecutable()).toBe('/usr/bin/java');
    });

    it('vaultPath returns Unix path format', () => {
      expect(TestPaths.vaultPath('my-vault')).toBe('/path/to/my-vault');
    });

    it('logFile returns Unix path format', () => {
      expect(TestPaths.logFile('app.log')).toBe('/test/app.log');
    });

    it('thorgDir returns Unix path format', () => {
      expect(TestPaths.thorgDir()).toBe('/home/user/.thorg');
    });

    it('jarPath returns Unix path format', () => {
      expect(TestPaths.jarPath('app.jar')).toBe('/path/to/app.jar');
    });

    it('custom builds Unix path', () => {
      expect(TestPaths.custom('a', 'b', 'c')).toBe('/a/b/c');
    });

    it('join uses forward slashes', () => {
      const result = TestPaths.join('/base', 'sub', 'file.txt');
      expect(result).toBe('/base/sub/file.txt');
    });
  });

  describe.skipIf(!isWindows)('Windows Specific', () => {
    it('workspace returns Windows path', () => {
      expect(TestPaths.workspace()).toBe('C:\\workspace');
    });

    it('home returns Windows path', () => {
      expect(TestPaths.home()).toBe('C:\\Users\\TestUser');
    });

    it('root returns Windows root', () => {
      expect(TestPaths.root()).toBe('C:\\');
    });

    it('javaExecutable returns Windows path', () => {
      expect(TestPaths.javaExecutable()).toBe('C:\\Program Files\\Java\\bin\\java.exe');
    });

    it('vaultPath returns Windows path format', () => {
      expect(TestPaths.vaultPath('my-vault')).toBe('C:\\vaults\\my-vault');
    });

    it('logFile returns Windows path format', () => {
      expect(TestPaths.logFile('app.log')).toBe('C:\\test\\app.log');
    });

    it('thorgDir returns Windows path format', () => {
      expect(TestPaths.thorgDir()).toBe('C:\\Users\\TestUser\\.thorg');
    });

    it('jarPath returns Windows path format', () => {
      expect(TestPaths.jarPath('app.jar')).toBe('C:\\path\\to\\app.jar');
    });

    it('custom builds Windows path', () => {
      expect(TestPaths.custom('a', 'b', 'c')).toBe('C:\\a\\b\\c');
    });

    it('join uses backslashes', () => {
      const result = TestPaths.join('C:\\base', 'sub', 'file.txt');
      expect(result).toBe('C:\\base\\sub\\file.txt');
    });
  });
});

import { describe, it, expect } from 'vitest';
import * as nodePath from 'path';
import { RelativeFilePath } from './RelativeFilePath';
import { AbsoluteFilePath } from './AbsoluteFilePath';
import { Directory } from '../directory/Directory';
import { ValType } from '@thorg/core-shared';
import { PlatformDetector, PlatformType } from '../../util/platform';

describe('RelativeFilePath', () => {
  // Detect the platform once for the entire test suite
  const currentPlatform = PlatformDetector.getPlatformType();
  const isWindows = currentPlatform === PlatformType.WINDOWS;
  const isUnixLike = currentPlatform === PlatformType.UNIX_LIKE;

  describe('Platform Agnostic Tests', () => {
    describe('constructor validation', () => {
      it('should accept relative paths', () => {
        const relativePath = new RelativeFilePath('src/main.ts');
        expect(relativePath.path).toBe('src/main.ts');
      });

      it('should accept dot (current directory)', () => {
        const relativePath = new RelativeFilePath('.');
        expect(relativePath.path).toBe('.');
      });

      it('should accept dotdot (parent directory)', () => {
        const relativePath = new RelativeFilePath('..');
        expect(relativePath.path).toBe('..');
      });

      it('should accept empty string as relative', () => {
        const relativePath = new RelativeFilePath('');
        expect(relativePath.path).toBe('');
      });

      it('should accept nested relative paths', () => {
        const relativePath = new RelativeFilePath('a/b/c/d.txt');
        expect(relativePath.path).toBe('a/b/c/d.txt');
      });

      it('should accept relative paths with parent navigation', () => {
        const relativePath = new RelativeFilePath('../config/settings.json');
        expect(relativePath.path).toBe('../config/settings.json');
      });
    });

    describe('path getter', () => {
      it('should return the stored relative path', () => {
        const pathStr = 'config/app.json';
        const relativePath = new RelativeFilePath(pathStr);
        expect(relativePath.path).toBe(pathStr);
      });
    });

    describe('name()', () => {
      it('should return basename for simple file', () => {
        const relativePath = new RelativeFilePath('file.txt');
        expect(relativePath.name()).toBe('file.txt');
      });

      it('should return basename for nested file', () => {
        const relativePath = new RelativeFilePath('dir/subdir/file.txt');
        expect(relativePath.name()).toBe('file.txt');
      });

      it('should return basename for directory', () => {
        const relativePath = new RelativeFilePath('dir/subdir');
        expect(relativePath.name()).toBe('subdir');
      });

      it('should handle dot (current directory)', () => {
        const relativePath = new RelativeFilePath('.');
        expect(relativePath.name()).toBe(nodePath.basename('.'));
      });

      it('should handle dotdot (parent directory)', () => {
        const relativePath = new RelativeFilePath('..');
        expect(relativePath.name()).toBe(nodePath.basename('..'));
      });

      it('should handle empty string', () => {
        const relativePath = new RelativeFilePath('');
        expect(relativePath.name()).toBe(nodePath.basename(''));
      });

      it('should cache the result on subsequent calls', () => {
        const relativePath = new RelativeFilePath('src/main.ts');
        const firstName = relativePath.name();
        const secondName = relativePath.name();

        expect(firstName).toBe('main.ts');
        expect(secondName).toBe('main.ts');
        expect(firstName).toBe(secondName);
      });

      it('should handle file with multiple dots', () => {
        const relativePath = new RelativeFilePath('archive.tar.gz');
        expect(relativePath.name()).toBe('archive.tar.gz');
      });
    });

    describe('toAbsoluteFilePath()', () => {
      it('should resolve against a Directory', () => {
        const baseDir = new Directory(new AbsoluteFilePath(process.cwd()));
        const relativePath = new RelativeFilePath('src/main.ts');
        const absolutePath = relativePath.toAbsoluteFilePath(baseDir);

        expect(absolutePath).toBeInstanceOf(AbsoluteFilePath);
        expect(absolutePath.path).toBe(nodePath.resolve(process.cwd(), 'src/main.ts'));
      });

      it('should handle parent navigation', () => {
        const baseDir = new Directory(new AbsoluteFilePath(process.cwd()));
        const relativePath = new RelativeFilePath('../config.json');
        const absolutePath = relativePath.toAbsoluteFilePath(baseDir);

        expect(absolutePath).toBeInstanceOf(AbsoluteFilePath);
        expect(absolutePath.path).toBe(nodePath.resolve(process.cwd(), '../config.json'));
      });

      it('should handle empty string', () => {
        const baseDir = new Directory(new AbsoluteFilePath(process.cwd()));
        const relativePath = new RelativeFilePath('');
        const absolutePath = relativePath.toAbsoluteFilePath(baseDir);

        expect(absolutePath).toBeInstanceOf(AbsoluteFilePath);
        expect(absolutePath.path).toBe(process.cwd());
      });

      it('should handle dot (current directory)', () => {
        const baseDir = new Directory(new AbsoluteFilePath(process.cwd()));
        const relativePath = new RelativeFilePath('.');
        const absolutePath = relativePath.toAbsoluteFilePath(baseDir);

        expect(absolutePath).toBeInstanceOf(AbsoluteFilePath);
        expect(absolutePath.path).toBe(process.cwd());
      });
    });

    describe('toString()', () => {
      it('should return the path string', () => {
        const pathStr = 'src/main.ts';
        const relativePath = new RelativeFilePath(pathStr);
        expect(relativePath.toString()).toBe(pathStr);
      });
    });

    describe('toVal()', () => {
      it('should create Val with default description', () => {
        const pathStr = 'src/main.ts';
        const relativePath = new RelativeFilePath(pathStr);
        const val = relativePath.toVal();

        expect(val.value).toBe(pathStr);
        expect(val.valType).toBe(ValType.PATH_STR);
        expect(val.description).toBe('relative path');
      });

      it('should create Val with custom description', () => {
        const pathStr = 'config/app.json';
        const relativePath = new RelativeFilePath(pathStr);
        const val = relativePath.toVal('configuration file');

        expect(val.value).toBe(pathStr);
        expect(val.valType).toBe(ValType.PATH_STR);
        expect(val.description).toBe('configuration file');
      });
    });
  });

  describe.skipIf(!isUnixLike)('Unix-Like Specific Tests', () => {
    describe('constructor validation (Unix)', () => {
      it('should throw for absolute Unix path', () => {
        expect(() => new RelativeFilePath('/usr/local/bin')).toThrow(
          'Path is absolute, expected relative: path=[/usr/local/bin]'
        );
      });

      it('should throw for absolute Unix path with file', () => {
        expect(() => new RelativeFilePath('/home/user/file.txt')).toThrow(
          'Path is absolute, expected relative'
        );
      });

      it('should accept Unix relative path', () => {
        const relativePath = new RelativeFilePath('usr/local/bin');
        expect(relativePath.path).toBe('usr/local/bin');
      });
    });

    describe('name() - Unix paths', () => {
      it('should handle Unix-style relative path', () => {
        const relativePath = new RelativeFilePath('usr/local/bin/script.sh');
        expect(relativePath.name()).toBe('script.sh');
      });

      it('should handle hidden files (Unix)', () => {
        const relativePath = new RelativeFilePath('.bashrc');
        expect(relativePath.name()).toBe('.bashrc');
      });

      it('should handle path with trailing slash', () => {
        const relativePath = new RelativeFilePath('dir/subdir/');
        expect(relativePath.name()).toBe('subdir');
      });
    });

    describe('toAbsoluteFilePath() - Unix paths', () => {
      it('should resolve Unix-style relative path', () => {
        const baseDir = new Directory(new AbsoluteFilePath('/home/user/project'));
        const relativePath = new RelativeFilePath('src/main.ts');
        const absolutePath = relativePath.toAbsoluteFilePath(baseDir);

        expect(absolutePath.path).toBe('/home/user/project/src/main.ts');
      });

      it('should resolve with parent navigation (Unix)', () => {
        const baseDir = new Directory(new AbsoluteFilePath('/home/user/project/src'));
        const relativePath = new RelativeFilePath('../config/app.json');
        const absolutePath = relativePath.toAbsoluteFilePath(baseDir);

        expect(absolutePath.path).toBe('/home/user/project/config/app.json');
      });
    });
  });

  describe.skipIf(!isWindows)('Windows Specific Tests', () => {
    describe('constructor validation (Windows)', () => {
      it('should throw for absolute Windows path', () => {
        expect(() => new RelativeFilePath('C:\\Users\\Default')).toThrow(
          'Path is absolute, expected relative'
        );
      });

      it('should throw for absolute Windows path with file', () => {
        expect(() => new RelativeFilePath('C:\\Users\\Default\\file.txt')).toThrow(
          'Path is absolute, expected relative'
        );
      });

      it('should throw for UNC path', () => {
        expect(() => new RelativeFilePath('\\\\server\\share')).toThrow(
          'Path is absolute, expected relative'
        );
      });

      it('should accept Windows relative path', () => {
        const relativePath = new RelativeFilePath('Users\\Default');
        expect(relativePath.path).toBe('Users\\Default');
      });
    });

    describe('name() - Windows paths', () => {
      it('should handle Windows-style relative path', () => {
        const relativePath = new RelativeFilePath('Users\\Default\\Documents\\file.txt');
        expect(relativePath.name()).toBe('file.txt');
      });

      it('should handle path with trailing backslash', () => {
        const relativePath = new RelativeFilePath('dir\\subdir\\');
        expect(relativePath.name()).toBe('subdir');
      });
    });

    describe('toAbsoluteFilePath() - Windows paths', () => {
      it('should resolve Windows-style relative path', () => {
        const baseDir = new Directory(new AbsoluteFilePath('C:\\Users\\Default\\project'));
        const relativePath = new RelativeFilePath('src\\main.ts');
        const absolutePath = relativePath.toAbsoluteFilePath(baseDir);

        expect(absolutePath.path).toBe('C:\\Users\\Default\\project\\src\\main.ts');
      });

      it('should resolve with parent navigation (Windows)', () => {
        const baseDir = new Directory(new AbsoluteFilePath('C:\\Users\\Default\\project\\src'));
        const relativePath = new RelativeFilePath('..\\config\\app.json');
        const absolutePath = relativePath.toAbsoluteFilePath(baseDir);

        expect(absolutePath.path).toBe('C:\\Users\\Default\\project\\config\\app.json');
      });
    });
  });
});

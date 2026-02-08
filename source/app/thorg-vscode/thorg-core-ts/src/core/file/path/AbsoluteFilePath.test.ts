import { describe, it, expect, beforeEach, vi } from 'vitest';
import { promises as fsAsync } from 'fs';
import * as path from 'path';
import { AbsoluteFilePath } from './AbsoluteFilePath';
import { FileError } from '../exception/FileError';
import { ValType } from '@thorg/core-shared';
import { PlatformDetector, PlatformType } from '../../util/platform';

// Mock the 'fs' module. This is hoisted.
vi.mock('fs');

describe('AbsoluteFilePath', () => {
  // fs is already the mocked version here due to vi.mock hoisting.
  // We can get a typed version for convenience.
  const mockedFsAsync = vi.mocked(fsAsync);

  // Detect the platform once for the entire test suite
  const currentPlatform = PlatformDetector.getPlatformType();
  const isWindows = currentPlatform === PlatformType.WINDOWS;
  const isUnixLike = currentPlatform === PlatformType.UNIX_LIKE;

  beforeEach(() => {
    // Reset mocks before each test to clear call counts, mock implementations, etc.
    vi.resetAllMocks();
  });

  describe('Platform Agnostic Tests', () => {
    // These tests use platform-agnostic paths (empty string, dot) or test generic file system interactions
    // whose behavior is expected to be consistent regardless of path style.

    describe('resolve (agnostic subPath handling)', () => {
      it('should resolve an empty subPath to the base path itself', () => {
        // Use process.cwd() to get a truly platform-appropriate absolute path
        const basePath = process.cwd();
        const base = new AbsoluteFilePath(basePath);
        const resolved = base.resolve('');
        // path.resolve(cwd, '') -> cwd
        expect(resolved.path).toBe(path.resolve(basePath, ''));
        expect(resolved.path).toBe(basePath);
      });

      it('should resolve a subPath of "." to the base path itself', () => {
        // Use process.cwd() to get a truly platform-appropriate absolute path
        const basePath = process.cwd();
        const base = new AbsoluteFilePath(basePath);
        const resolved = base.resolve('.');
        // path.resolve(cwd, '.') -> cwd
        expect(resolved.path).toBe(path.resolve(basePath, '.'));
        expect(resolved.path).toBe(basePath);
      });
    });

    describe('parent (agnostic behavior)', () => {
      it('should return a new FilePath instance for the parent directory', () => {
        const originalPath = '/any/base/path/file.txt';
        const filePath = new AbsoluteFilePath(originalPath);
        const parent = filePath.parent();

        expect(parent).toBeInstanceOf(AbsoluteFilePath);
        expect(parent).not.toBe(filePath); // Should be a new instance
        expect(parent!.path).toBe(path.dirname(originalPath));
      });

      it('should return null for root directory', () => {
        // Test behavior with root-like paths
        const rootPath = path.parse(process.cwd()).root; // Get platform-appropriate root
        const filePath = new AbsoluteFilePath(rootPath);
        const parent = filePath.parent();

        expect(parent).toBeNull();
      });

      it('should handle current directory path', () => {
        // '.' resolves relative to something, so dirname('.') is '..'
        // which is different from '.', so it should return a FilePath
        const currentDir = '.';
        const filePath = new AbsoluteFilePath(currentDir);
        const parent = filePath.parent();

        // path.dirname('.') returns '..' which is different from '.', so parent is not null
        const expectedParent = path.dirname(currentDir);
        if (expectedParent === currentDir) {
          expect(parent).toBeNull();
        } else {
          expect(parent).not.toBeNull();
          expect(parent!.path).toBe(expectedParent);
        }
      });

      it('should handle empty string path', () => {
        // path.dirname('') returns '.' which is different from '', so parent is not null
        const emptyPath = '';
        const filePath = new AbsoluteFilePath(emptyPath);
        const parent = filePath.parent();

        const expectedParent = path.dirname(emptyPath);
        if (expectedParent === emptyPath) {
          expect(parent).toBeNull();
        } else {
          expect(parent).not.toBeNull();
          expect(parent!.path).toBe(expectedParent);
        }
      });
    });

    describe('name (agnostic behavior)', () => {
      it('should return the basename for a simple file path', () => {
        const filePath = new AbsoluteFilePath('/any/path/to/file.txt');
        expect(filePath.name()).toBe('file.txt');
      });

      it('should return the basename for a directory path', () => {
        const filePath = new AbsoluteFilePath('/any/path/to/directory');
        expect(filePath.name()).toBe('directory');
      });

      it('should cache the result on subsequent calls', () => {
        const filePath = new AbsoluteFilePath('/any/path/to/file.txt');
        const firstName = filePath.name();
        const secondName = filePath.name();

        expect(firstName).toBe('file.txt');
        expect(secondName).toBe('file.txt');
        expect(firstName).toBe(secondName); // Should be the exact same cached value
      });

      it('should handle path with current directory (.)', () => {
        const filePath = new AbsoluteFilePath('.');
        expect(filePath.name()).toBe(path.basename('.'));
      });

      it('should handle empty string path', () => {
        const filePath = new AbsoluteFilePath('');
        expect(filePath.name()).toBe(path.basename(''));
      });
    });

    describe('existsAsync', () => {
      it('should return true if fs.promises.access succeeds', async () => {
        const p = '/path/to/existing/file.txt'; // Path format is an example, not platform-exclusive behavior
        mockedFsAsync.access.mockResolvedValue(undefined);
        const filePath = new AbsoluteFilePath(p);
        const result = await filePath.existsAsync();
        expect(result).toBe(true);
        expect(mockedFsAsync.access).toHaveBeenCalledWith(p);
      });

      it('should return false if fs.promises.access rejects', async () => {
        const p = '/path/to/nonexisting/file.txt'; // Path format is an example, not platform-exclusive behavior
        mockedFsAsync.access.mockRejectedValue(new Error('ENOENT'));
        const filePath = new AbsoluteFilePath(p);
        const result = await filePath.existsAsync();
        expect(result).toBe(false);
        expect(mockedFsAsync.access).toHaveBeenCalledWith(p);
      });
    });

    describe('verifyExistsAsync', () => {
      it('should not throw if file exists', async () => {
        const p = '/path/to/existing/file.txt'; // Path format is an example, not platform-exclusive behavior
        mockedFsAsync.access.mockResolvedValue(undefined);
        const filePath = new AbsoluteFilePath(p);
        await expect(filePath.verifyExistsAsync()).resolves.not.toThrow();
        expect(mockedFsAsync.access).toHaveBeenCalledWith(p);
      });

      it('should throw FileError if file does not exist', async () => {
        const p = '/path/to/nonexisting/file.txt'; // Path format is an example, not platform-exclusive behavior
        mockedFsAsync.access.mockRejectedValue(new Error('ENOENT'));
        const filePath = new AbsoluteFilePath(p);
        await expect(filePath.verifyExistsAsync()).rejects.toThrow(FileError);
        expect(mockedFsAsync.access).toHaveBeenCalledWith(p);
      });

      it('should throw FileError with correct details when file does not exist', async () => {
        const p = '/path/to/nonexisting/file.txt'; // Path format is an example, not platform-exclusive behavior
        mockedFsAsync.access.mockRejectedValue(new Error('ENOENT'));
        const filePathInstance = new AbsoluteFilePath(p);
        let errorThrown = false;

        try {
          await filePathInstance.verifyExistsAsync();
        } catch (e) {
          errorThrown = true;
          expect(e).toBeInstanceOf(FileError);
          const fileError = e as FileError;
          expect(fileError.message).toContain('File or directory does not exist');
          expect(fileError.filePath).toBe(p); // FileError stores the string path from FilePath.path
          expect(fileError.values).toBeDefined();
          expect(fileError.values?.length).toBe(1); // Only the FILE_PATH Val
          const filePathVal = fileError.values?.find((val) => val.valType === ValType.FILE_PATH);
          expect(filePathVal).toBeDefined();
          expect(filePathVal?.value).toBe(p);
        }
        expect(errorThrown).toBe(true); // Ensures the catch block was executed
        expect(mockedFsAsync.access).toHaveBeenCalledWith(p);
      });

      it('should throw FileError with correct details when path is empty string and does not exist', async () => {
        const p = ''; // Path format is an example, not platform-exclusive behavior
        // fs.promises.access('') behavior can vary. For testing, assume it rejects.
        mockedFsAsync.access.mockRejectedValue(new Error('ENOENT'));
        const filePathInstance = new AbsoluteFilePath(p);
        let errorThrown = false;

        try {
          await filePathInstance.verifyExistsAsync();
        } catch (e) {
          errorThrown = true;
          expect(e).toBeInstanceOf(FileError);
          const fileError = e as FileError;
          expect(fileError.message).toBe('File or directory does not exist');
          // As per FileError logic, filePath property will be undefined if original path string was empty
          expect(fileError.filePath).toBeUndefined();
        }
        expect(errorThrown).toBe(true); // Ensures the catch block was executed
        expect(mockedFsAsync.access).toHaveBeenCalledWith(p);
      });
    });

    describe('verifyIsDirectory', () => {
      it('should not throw if path exists and is a directory', async () => {
        const p = '/path/to/existing/directory';
        mockedFsAsync.access.mockResolvedValue(undefined);
        mockedFsAsync.stat.mockResolvedValue({
          isDirectory: () => true,
          isFile: () => false,
        } as any);

        const filePath = new AbsoluteFilePath(p);
        // Call the method directly and await it
        await filePath.verifyIsDirectoryAsync();
        // Check that both calls were made
        expect(mockedFsAsync.access).toHaveBeenCalledWith(p);
        expect(mockedFsAsync.stat).toHaveBeenCalledWith(p);
      });

      it('should throw FileError if path does not exist', async () => {
        const p = '/path/to/nonexisting/directory';
        mockedFsAsync.access.mockRejectedValue(new Error('ENOENT'));

        const filePath = new AbsoluteFilePath(p);
        await expect(async () => await filePath.verifyIsDirectoryAsync()).rejects.toThrow(FileError);
        expect(mockedFsAsync.access).toHaveBeenCalledWith(p);
        // stat should not be called if path doesn't exist
        expect(mockedFsAsync.stat).not.toHaveBeenCalled();
      });

      it('should throw FileError if path exists but is not a directory', async () => {
        const p = '/path/to/existing/file.txt';
        mockedFsAsync.access.mockResolvedValue(undefined);
        mockedFsAsync.stat.mockResolvedValue({
          isDirectory: () => false,
          isFile: () => true,
        } as any);

        const filePath = new AbsoluteFilePath(p);
        await expect(async () => await filePath.verifyIsDirectoryAsync()).rejects.toThrow(FileError);
        expect(mockedFsAsync.access).toHaveBeenCalledWith(p);
        expect(mockedFsAsync.stat).toHaveBeenCalledWith(p);
      });

      it('should throw FileError with correct details when path exists but is not a directory', async () => {
        const p = '/path/to/existing/file.txt';
        mockedFsAsync.access.mockResolvedValue(undefined);
        mockedFsAsync.stat.mockResolvedValue({
          isDirectory: () => false,
          isFile: () => true,
        } as any);

        const filePathInstance = new AbsoluteFilePath(p);
        let errorThrown = false;

        try {
          await filePathInstance.verifyIsDirectoryAsync();
        } catch (e) {
          errorThrown = true;
          expect(e).toBeInstanceOf(FileError);
          const fileError = e as FileError;
          expect(fileError.message).toContain('Path exists but is not a directory');
          expect(fileError.filePath).toBe(p);
          expect(fileError.values).toBeDefined();
          expect(fileError.values?.length).toBe(1);
          const filePathVal = fileError.values?.find((val) => val.valType === ValType.FILE_PATH);
          expect(filePathVal).toBeDefined();
          expect(filePathVal?.value).toBe(p);
        }
        expect(errorThrown).toBe(true);
        expect(mockedFsAsync.access).toHaveBeenCalledWith(p);
        expect(mockedFsAsync.stat).toHaveBeenCalledWith(p);
      });

      it('should throw FileError with correct details when path is empty string and does not exist', async () => {
        const p = '';
        mockedFsAsync.access.mockRejectedValue(new Error('ENOENT'));

        const filePathInstance = new AbsoluteFilePath(p);
        let errorThrown = false;

        try {
          await filePathInstance.verifyIsDirectoryAsync();
        } catch (e) {
          errorThrown = true;
          expect(e).toBeInstanceOf(FileError);
          const fileError = e as FileError;
          expect(fileError.message).toBe('File or directory does not exist');
          // As per FileError logic, filePath property will be undefined if original path string was empty
          expect(fileError.filePath).toBeUndefined();
        }
        expect(errorThrown).toBe(true);
        expect(mockedFsAsync.access).toHaveBeenCalledWith(p);
        expect(mockedFsAsync.stat).not.toHaveBeenCalled();
      });
    });
  });

  // These tests specifically define and expect POSIX-style path behavior
  describe.skipIf(!isUnixLike)('Unix-Like Specific Tests', () => {
    describe('constructor and path getter (POSIX)', () => {
      it('should store and return the absolute path (POSIX)', () => {
        const absPath = '/usr/local/bin/file.txt';
        const filePath = new AbsoluteFilePath(absPath);
        expect(filePath.path).toBe(absPath);
      });
    });

    describe('resolve (POSIX style input)', () => {
      it('should resolve a relative sub-path (POSIX style input)', () => {
        const base = new AbsoluteFilePath('/usr/local');
        const resolved = base.resolve('bin/script.sh');
        expect(resolved.path).toBe(path.resolve('/usr/local', 'bin/script.sh'));
      });

      it('should resolve a sub-path with parent directory navigation (..) (POSIX style input)', () => {
        const base = new AbsoluteFilePath('/usr/local/bin');
        const resolved = base.resolve('../share/doc');
        expect(resolved.path).toBe(path.resolve('/usr/local/bin', '../share/doc'));
      });

      it('should return a new FilePath with the subPath if subPath is absolute (POSIX)', () => {
        const base = new AbsoluteFilePath('/usr/local');
        const absoluteSubPathInput = '/etc/hosts';
        const resolved = base.resolve(absoluteSubPathInput);
        // path.resolve handles absolute paths by returning them (after normalization)
        expect(resolved.path).toBe(path.resolve(base.path, absoluteSubPathInput));
        expect(resolved.path).toBe(absoluteSubPathInput);
      });

      it('should return a new FilePath with the subPath if subPath is absolute and needs normalization (POSIX)', () => {
        const base = new AbsoluteFilePath('/usr/local');
        const absoluteSubPathInput = '/etc/../var/log/sys.log';
        const expectedNormalizedPath = path.normalize(absoluteSubPathInput); // Should be /var/log/sys.log
        const resolved = base.resolve(absoluteSubPathInput);
        expect(resolved.path).toBe(path.resolve(base.path, absoluteSubPathInput));
        expect(resolved.path).toBe(expectedNormalizedPath);
      });
    });

    describe('parent (POSIX style paths)', () => {
      it('should return parent directory for nested path (POSIX)', () => {
        const filePath = new AbsoluteFilePath('/usr/local/bin/script.sh');
        const parent = filePath.parent();
        expect(parent).not.toBeNull();
        expect(parent!.path).toBe('/usr/local/bin');
      });

      it('should return parent directory for directory path (POSIX)', () => {
        const filePath = new AbsoluteFilePath('/usr/local/bin');
        const parent = filePath.parent();
        expect(parent).not.toBeNull();
        expect(parent!.path).toBe('/usr/local');
      });

      it('should return null for root directory (POSIX)', () => {
        const filePath = new AbsoluteFilePath('/');
        const parent = filePath.parent();
        expect(parent).toBeNull();
      });

      it('should handle deeply nested path (POSIX)', () => {
        const filePath = new AbsoluteFilePath('/home/user/documents/projects/myapp/src/main.ts');
        const parent = filePath.parent();
        expect(parent).not.toBeNull();
        expect(parent!.path).toBe('/home/user/documents/projects/myapp/src');
      });

      it('should handle path with trailing slash (POSIX)', () => {
        const filePath = new AbsoluteFilePath('/usr/local/bin/');
        const parent = filePath.parent();
        expect(parent).not.toBeNull();
        expect(parent!.path).toBe('/usr/local');
      });
    });

    describe('name (POSIX style paths)', () => {
      it('should return filename from absolute path', () => {
        const filePath = new AbsoluteFilePath('/usr/local/bin/script.sh');
        expect(filePath.name()).toBe('script.sh');
      });

      it('should return directory name from directory path', () => {
        const filePath = new AbsoluteFilePath('/usr/local/bin');
        expect(filePath.name()).toBe('bin');
      });

      it('should handle path with trailing slash', () => {
        const filePath = new AbsoluteFilePath('/usr/local/bin/');
        // path.basename handles trailing slashes correctly
        expect(filePath.name()).toBe('bin');
      });

      it('should handle root path', () => {
        const filePath = new AbsoluteFilePath('/');
        expect(filePath.name()).toBe(path.basename('/'));
      });

      it('should handle filename with multiple dots', () => {
        const filePath = new AbsoluteFilePath('/home/user/archive.tar.gz');
        expect(filePath.name()).toBe('archive.tar.gz');
      });

      it('should handle hidden files', () => {
        const filePath = new AbsoluteFilePath('/home/user/.bashrc');
        expect(filePath.name()).toBe('.bashrc');
      });

      it('should handle deeply nested paths', () => {
        const filePath = new AbsoluteFilePath('/home/user/documents/projects/myapp/src/main.ts');
        expect(filePath.name()).toBe('main.ts');
      });
    });
  });

  // These tests specifically define and expect Windows-style path behavior
  describe.skipIf(!isWindows)('Windows Specific Tests', () => {
    describe('constructor and path getter (Windows)', () => {
      it('should store and return the absolute path (Windows)', () => {
        const absPath = 'C:\\Users\\Default\\file.txt';
        const filePath = new AbsoluteFilePath(absPath);
        expect(filePath.path).toBe(absPath);
      });
    });

    describe('resolve (Windows style input)', () => {
      it('should resolve a relative sub-path (Windows style input)', () => {
        const base = new AbsoluteFilePath('C:\\Users\\Default');
        const resolved = base.resolve('Documents\\report.docx');
        expect(resolved.path).toBe('C:\\Users\\Default\\Documents\\report.docx');
      });

      it('should resolve a sub-path with parent directory navigation (..) (Windows style input)', () => {
        const base = new AbsoluteFilePath('C:\\Users\\Default\\Documents');
        const resolved = base.resolve('..\\Downloads\\archive.zip');
        expect(resolved.path).toBe(path.resolve('C:\\Users\\Default\\Documents', '..\\Downloads\\archive.zip'));
      });

      it('should return a new FilePath with the subPath if subPath is absolute (Windows)', () => {
        const base = new AbsoluteFilePath('C:\\Users\\Default');
        const absoluteSubPathInput = 'D:\\Data\\file.dat';
        const resolved = base.resolve(absoluteSubPathInput);
        // path.resolve handles absolute paths by returning them (after normalization)
        expect(resolved.path).toBe(path.resolve(base.path, absoluteSubPathInput));
        expect(resolved.path).toBe(absoluteSubPathInput);
      });

      it('should return a new FilePath with the subPath if subPath is absolute and needs normalization (Windows)', () => {
        const base = new AbsoluteFilePath('C:\\Users\\Default');
        const absoluteSubPathInput = 'D:\\Data\\..\\Temp\\file.tmp';
        const expectedNormalizedPath = path.normalize(absoluteSubPathInput); // Should be D:\Temp\file.tmp
        const resolved = base.resolve(absoluteSubPathInput);
        expect(resolved.path).toBe(path.resolve(base.path, absoluteSubPathInput));
        expect(resolved.path).toBe(expectedNormalizedPath);
      });
    });

    describe('parent (Windows style paths)', () => {
      it('should return parent directory for nested path (Windows)', () => {
        const filePath = new AbsoluteFilePath('C:\\Users\\Default\\Documents\\report.docx');
        const parent = filePath.parent();
        expect(parent).not.toBeNull();
        expect(parent!.path).toBe('C:\\Users\\Default\\Documents');
      });

      it('should return parent directory for directory path (Windows)', () => {
        const filePath = new AbsoluteFilePath('C:\\Users\\Default\\Documents');
        const parent = filePath.parent();
        expect(parent).not.toBeNull();
        expect(parent!.path).toBe('C:\\Users\\Default');
      });

      it('should return null for drive root directory (Windows)', () => {
        const filePath = new AbsoluteFilePath('C:\\');
        const parent = filePath.parent();
        expect(parent).toBeNull();
      });

      it('should handle deeply nested path (Windows)', () => {
        const filePath = new AbsoluteFilePath('C:\\Users\\Default\\AppData\\Local\\Programs\\MyApp\\bin\\app.exe');
        const parent = filePath.parent();
        expect(parent).not.toBeNull();
        expect(parent!.path).toBe('C:\\Users\\Default\\AppData\\Local\\Programs\\MyApp\\bin');
      });

      it('should handle path with trailing backslash (Windows)', () => {
        const filePath = new AbsoluteFilePath('C:\\Users\\Default\\Documents\\');
        const parent = filePath.parent();
        expect(parent).not.toBeNull();
        expect(parent!.path).toBe('C:\\Users\\Default');
      });

      it('should handle UNC path (Windows)', () => {
        const filePath = new AbsoluteFilePath('\\\\server\\share\\folder\\file.txt');
        const parent = filePath.parent();
        expect(parent).not.toBeNull();
        expect(parent!.path).toBe('\\\\server\\share\\folder');
      });

      it('should return null for UNC root (Windows)', () => {
        const filePath = new AbsoluteFilePath('\\\\server\\share');
        const parent = filePath.parent();
        expect(parent).toBeNull();
      });
    });

    describe('name (Windows style paths)', () => {
      it('should return filename from absolute path', () => {
        const filePath = new AbsoluteFilePath('C:\\Users\\Default\\Documents\\report.docx');
        expect(filePath.name()).toBe('report.docx');
      });

      it('should return directory name from directory path', () => {
        const filePath = new AbsoluteFilePath('C:\\Users\\Default\\Documents');
        expect(filePath.name()).toBe('Documents');
      });

      it('should handle path with trailing backslash', () => {
        const filePath = new AbsoluteFilePath('C:\\Users\\Default\\Documents\\');
        expect(filePath.name()).toBe('Documents');
      });

      it('should handle drive root path', () => {
        const filePath = new AbsoluteFilePath('C:\\');
        expect(filePath.name()).toBe(path.basename('C:\\'));
      });

      it('should handle filename with multiple dots', () => {
        const filePath = new AbsoluteFilePath('C:\\Users\\Default\\archive.tar.gz');
        expect(filePath.name()).toBe('archive.tar.gz');
      });

      it('should handle UNC path', () => {
        const filePath = new AbsoluteFilePath('\\\\server\\share\\folder\\file.txt');
        expect(filePath.name()).toBe('file.txt');
      });

      it('should handle UNC directory', () => {
        const filePath = new AbsoluteFilePath('\\\\server\\share\\folder');
        expect(filePath.name()).toBe('folder');
      });

      it('should handle deeply nested paths', () => {
        const filePath = new AbsoluteFilePath('C:\\Users\\Default\\AppData\\Local\\Programs\\MyApp\\bin\\app.exe');
        expect(filePath.name()).toBe('app.exe');
      });
    });
  });
});

import { describe, it, expect, beforeAll, afterAll, beforeEach, afterEach } from 'vitest';
import { AbsoluteFilePath } from './AbsoluteFilePath';
import * as fs from 'fs/promises';
import * as path from 'path';
import * as os from 'os';

describe('AbsoluteFilePath Integration Tests', () => {
  let baseTestTmpDir: string;
  let currentTestTmpDir: string;

  beforeAll(async () => {
    baseTestTmpDir = path.join(
      os.tmpdir(),
      `thorg-filepath-tests-${Date.now()}-${Math.random().toString(36).substring(2, 9)}`
    );
    await fs.mkdir(baseTestTmpDir, { recursive: true });
  });

  afterAll(async () => {
    if (baseTestTmpDir) {
      await fs.rm(baseTestTmpDir, { recursive: true, force: true });
    }
  });

  beforeEach(async () => {
    const testId = `test-${Date.now()}-${Math.random().toString(36).substring(2, 9)}`;
    currentTestTmpDir = path.join(baseTestTmpDir, testId);
    await fs.mkdir(currentTestTmpDir, { recursive: true });
  });

  afterEach(async () => {
    if (currentTestTmpDir) {
      await fs.rm(currentTestTmpDir, { recursive: true, force: true });
    }
  });

  describe('deleteIfExists', () => {
    describe('GIVEN a file exists', () => {
      describe('WHEN deleteIfExists is called', () => {
        it('THEN should delete the file successfully', async () => {
          // GIVEN
          const testFilePath = path.join(currentTestTmpDir, 'test-file.txt');
          const testContent = 'This is a test file content';
          await fs.writeFile(testFilePath, testContent);

          const filePath = new AbsoluteFilePath(testFilePath);

          // Verify file exists before deletion
          expect(await filePath.existsAsync()).toBe(true);

          // WHEN
          await filePath.deleteIfExists();

          // THEN
          expect(await filePath.existsAsync()).toBe(false);
        });
      });
    });

    describe('GIVEN an empty directory exists', () => {
      describe('WHEN deleteIfExists is called', () => {
        it('THEN should delete the directory successfully', async () => {
          // GIVEN
          const testDirPath = path.join(currentTestTmpDir, 'empty-directory');
          await fs.mkdir(testDirPath);

          const filePath = new AbsoluteFilePath(testDirPath);

          // Verify directory exists before deletion
          expect(await filePath.existsAsync()).toBe(true);

          // WHEN
          await filePath.deleteIfExists();

          // THEN
          expect(await filePath.existsAsync()).toBe(false);
        });
      });
    });

    describe('GIVEN a directory with files exists', () => {
      describe('WHEN deleteIfExists is called', () => {
        it('THEN should recursively delete the directory and all contents', async () => {
          // GIVEN
          const testDirPath = path.join(currentTestTmpDir, 'directory-with-files');
          const subDirPath = path.join(testDirPath, 'subdirectory');
          const file1Path = path.join(testDirPath, 'file1.txt');
          const file2Path = path.join(subDirPath, 'file2.txt');

          await fs.mkdir(testDirPath);
          await fs.mkdir(subDirPath);
          await fs.writeFile(file1Path, 'Content of file 1');
          await fs.writeFile(file2Path, 'Content of file 2');

          const filePath = new AbsoluteFilePath(testDirPath);

          // Verify directory and contents exist before deletion
          expect(await filePath.existsAsync()).toBe(true);
          expect(
            await fs
              .access(file1Path)
              .then(() => true)
              .catch(() => false)
          ).toBe(true);
          expect(
            await fs
              .access(file2Path)
              .then(() => true)
              .catch(() => false)
          ).toBe(true);

          // WHEN
          await filePath.deleteIfExists();

          // THEN
          expect(await filePath.existsAsync()).toBe(false);
          expect(
            await fs
              .access(file1Path)
              .then(() => true)
              .catch(() => false)
          ).toBe(false);
          expect(
            await fs
              .access(file2Path)
              .then(() => true)
              .catch(() => false)
          ).toBe(false);
        });
      });
    });

    describe('GIVEN a deeply nested directory structure exists', () => {
      describe('WHEN deleteIfExists is called', () => {
        it('THEN should recursively delete all nested contents', async () => {
          // GIVEN
          const testDirPath = path.join(currentTestTmpDir, 'deep-nested');
          const level1Path = path.join(testDirPath, 'level1');
          const level2Path = path.join(level1Path, 'level2');
          const level3Path = path.join(level2Path, 'level3');
          const deepFilePath = path.join(level3Path, 'deep-file.txt');

          await fs.mkdir(testDirPath);
          await fs.mkdir(level1Path);
          await fs.mkdir(level2Path);
          await fs.mkdir(level3Path);
          await fs.writeFile(deepFilePath, 'Deep nested file content');

          const filePath = new AbsoluteFilePath(testDirPath);

          // Verify structure exists before deletion
          expect(await filePath.existsAsync()).toBe(true);
          expect(
            await fs
              .access(deepFilePath)
              .then(() => true)
              .catch(() => false)
          ).toBe(true);

          // WHEN
          await filePath.deleteIfExists();

          // THEN
          expect(await filePath.existsAsync()).toBe(false);
          expect(
            await fs
              .access(deepFilePath)
              .then(() => true)
              .catch(() => false)
          ).toBe(false);
        });
      });
    });

    describe('GIVEN a file with special characters in name exists', () => {
      describe('WHEN deleteIfExists is called', () => {
        it('THEN should delete the file with special characters successfully', async () => {
          // GIVEN
          const specialFileName = 'test-file with spaces & special chars!@#$.txt';
          const testFilePath = path.join(currentTestTmpDir, specialFileName);
          await fs.writeFile(testFilePath, 'Content with special file name');

          const filePath = new AbsoluteFilePath(testFilePath);

          // Verify file exists before deletion
          expect(await filePath.existsAsync()).toBe(true);

          // WHEN
          await filePath.deleteIfExists();

          // THEN
          expect(await filePath.existsAsync()).toBe(false);
        });
      });
    });

    describe('GIVEN a large file exists', () => {
      describe('WHEN deleteIfExists is called', () => {
        it('THEN should delete the large file successfully', async () => {
          // GIVEN
          const testFilePath = path.join(currentTestTmpDir, 'large-file.txt');
          const largeContent = 'A'.repeat(1024 * 1024); // 1MB of 'A' characters
          await fs.writeFile(testFilePath, largeContent);

          const filePath = new AbsoluteFilePath(testFilePath);

          // Verify file exists before deletion
          expect(await filePath.existsAsync()).toBe(true);

          // WHEN
          await filePath.deleteIfExists();

          // THEN
          expect(await filePath.existsAsync()).toBe(false);
        });
      });
    });

    describe('GIVEN path does not exist', () => {
      describe('WHEN deleteIfExists is called', () => {
        it('THEN should complete successfully without throwing error', async () => {
          // GIVEN
          const nonExistentPath = path.join(currentTestTmpDir, 'does-not-exist.txt');
          const filePath = new AbsoluteFilePath(nonExistentPath);

          // Verify path does not exist
          expect(await filePath.existsAsync()).toBe(false);

          // WHEN & THEN - Should not throw
          await expect(filePath.deleteIfExists()).resolves.toBeUndefined();

          // Still should not exist after the call
          expect(await filePath.existsAsync()).toBe(false);
        });
      });
    });

    describe('GIVEN non-existent nested path', () => {
      describe('WHEN deleteIfExists is called', () => {
        it('THEN should complete successfully without throwing error', async () => {
          // GIVEN
          const nonExistentPath = path.join(currentTestTmpDir, 'non-existent-dir', 'non-existent-file.txt');
          const filePath = new AbsoluteFilePath(nonExistentPath);

          // Verify path does not exist
          expect(await filePath.existsAsync()).toBe(false);

          // WHEN & THEN - Should not throw
          await expect(filePath.deleteIfExists()).resolves.toBeUndefined();

          // Still should not exist after the call
          expect(await filePath.existsAsync()).toBe(false);
        });
      });
    });

    describe('GIVEN directory with mixed content types', () => {
      describe('WHEN deleteIfExists is called', () => {
        it('THEN should delete directory with files, subdirectories, and symlinks', async () => {
          // GIVEN
          const testDirPath = path.join(currentTestTmpDir, 'mixed-content');
          const filePath = path.join(testDirPath, 'regular-file.txt');
          const subDirPath = path.join(testDirPath, 'subdirectory');
          const subFilePath = path.join(subDirPath, 'sub-file.txt');
          const symlinkPath = path.join(testDirPath, 'symlink.txt');

          await fs.mkdir(testDirPath);
          await fs.mkdir(subDirPath);
          await fs.writeFile(filePath, 'Regular file content');
          await fs.writeFile(subFilePath, 'Sub file content');

          // Create symlink (skip if not supported on current platform)
          try {
            await fs.symlink(filePath, symlinkPath);
          } catch (error) {
            // Symlinks might not be supported on all platforms/configurations
            console.warn('Symlink creation failed, skipping symlink test part');
          }

          const directoryPath = new AbsoluteFilePath(testDirPath);

          // Verify directory and contents exist before deletion
          expect(await directoryPath.existsAsync()).toBe(true);

          // WHEN
          await directoryPath.deleteIfExists();

          // THEN
          expect(await directoryPath.existsAsync()).toBe(false);
        });
      });
    });

    describe('GIVEN readonly file exists', () => {
      describe('WHEN deleteIfExists is called', () => {
        it('THEN should delete readonly file successfully', async () => {
          // GIVEN
          const testFilePath = path.join(currentTestTmpDir, 'readonly-file.txt');
          await fs.writeFile(testFilePath, 'Readonly content');

          // Make file readonly
          await fs.chmod(testFilePath, 0o444);

          const filePath = new AbsoluteFilePath(testFilePath);

          // Verify file exists before deletion
          expect(await filePath.existsAsync()).toBe(true);

          // WHEN
          await filePath.deleteIfExists();

          // THEN
          expect(await filePath.existsAsync()).toBe(false);
        });
      });
    });
  });
});

import { describe, it, expect, beforeAll, afterAll, beforeEach, afterEach } from 'vitest';
import { FileFinderNodeFs } from './FileFinderNodeFs';
import { AbsoluteFilePath } from '../../path/AbsoluteFilePath';
import { RelativeFilePath } from '../../path/RelativeFilePath';
import { NoOpOutFactory } from '@thorg/core-shared';
import * as fs from 'fs/promises';
import * as path from 'path';
import * as os from 'os';

describe('FileFinderNodeFs (Integration Tests)', () => {
  let fileFinder: FileFinderNodeFs;
  let baseTestTmpDir: string;
  let currentTestTmpDir: string;

  beforeAll(async () => {
    baseTestTmpDir = path.join(
      os.tmpdir(),
      `thorg-file-finder-tests-${Date.now()}-${Math.random().toString(36).substring(2, 9)}`
    );
    await fs.mkdir(baseTestTmpDir, { recursive: true });
    fileFinder = new FileFinderNodeFs(new NoOpOutFactory());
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

  /**
   * Helper function to create a file/directory structure for a test.
   */
  async function setupTestEnvironment(
    basePath: string,
    fileStructure: Record<string, 'dir' | 'file'>
  ): Promise<void> {
    for (const [relativePath, type] of Object.entries(fileStructure)) {
      const absolutePath = path.join(basePath, relativePath);
      const parentDir = path.dirname(absolutePath);

      if (type !== 'dir') {
        await fs.mkdir(parentDir, { recursive: true });
      }

      if (type === 'dir') {
        await fs.mkdir(absolutePath, { recursive: true });
      } else if (type === 'file') {
        await fs.writeFile(absolutePath, 'test content');
      }
    }
  }

  describe('Direct child search (simple filename)', () => {
    it('should find file in the starting directory', async () => {
      // GIVEN
      await setupTestEnvironment(currentTestTmpDir, {
        'project/workspace/config.yml': 'file',
      });

      const startDir = new AbsoluteFilePath(path.join(currentTestTmpDir, 'project/workspace'));
      const searchPattern = new RelativeFilePath('config.yml');

      // WHEN
      const result = await fileFinder.findFileUpHierarchy(startDir, searchPattern);

      // THEN
      expect(result).not.toBeNull();
      if (result !== null) {
        expect(result.foundFilePath.path).toBe(
          path.resolve(path.join(currentTestTmpDir, 'project/workspace/config.yml'))
        );
        expect(result.ancestorDirectory.path).toBe(
          path.resolve(path.join(currentTestTmpDir, 'project/workspace'))
        );
      }
    });

    it('should find file in parent directory', async () => {
      // GIVEN
      await setupTestEnvironment(currentTestTmpDir, {
        'project/config.yml': 'file',
        'project/workspace/somedir': 'dir',
      });

      const startDir = new AbsoluteFilePath(
        path.join(currentTestTmpDir, 'project/workspace/somedir')
      );
      const searchPattern = new RelativeFilePath('config.yml');

      // WHEN
      const result = await fileFinder.findFileUpHierarchy(startDir, searchPattern);

      // THEN
      expect(result).not.toBeNull();
      if (result !== null) {
        expect(result.foundFilePath.path).toBe(
          path.resolve(path.join(currentTestTmpDir, 'project/config.yml'))
        );
        expect(result.ancestorDirectory.path).toBe(
          path.resolve(path.join(currentTestTmpDir, 'project'))
        );
      }
    });

    it('should find file several levels up', async () => {
      // GIVEN
      await setupTestEnvironment(currentTestTmpDir, {
        'root/config.yml': 'file',
        'root/level1/level2/level3': 'dir',
      });

      const startDir = new AbsoluteFilePath(
        path.join(currentTestTmpDir, 'root/level1/level2/level3')
      );
      const searchPattern = new RelativeFilePath('config.yml');

      // WHEN
      const result = await fileFinder.findFileUpHierarchy(startDir, searchPattern);

      // THEN
      expect(result).not.toBeNull();
      if (result !== null) {
        expect(result.foundFilePath.path).toBe(
          path.resolve(path.join(currentTestTmpDir, 'root/config.yml'))
        );
        expect(result.ancestorDirectory.path).toBe(
          path.resolve(path.join(currentTestTmpDir, 'root'))
        );
      }
    });

    it('should return null if file not found', async () => {
      // GIVEN
      await setupTestEnvironment(currentTestTmpDir, {
        'project/workspace/somefile.txt': 'file',
      });

      const startDir = new AbsoluteFilePath(path.join(currentTestTmpDir, 'project/workspace'));
      const searchPattern = new RelativeFilePath('config.yml');

      // WHEN
      const result = await fileFinder.findFileUpHierarchy(startDir, searchPattern);

      // THEN
      expect(result).toBeNull();
    });
  });

  describe('Deep child search (nested relative path)', () => {
    it('should find file at nested path in starting directory', async () => {
      // GIVEN
      await setupTestEnvironment(currentTestTmpDir, {
        'project/.thorg/data/workspace_config.json': 'file',
      });

      const startDir = new AbsoluteFilePath(path.join(currentTestTmpDir, 'project'));
      const searchPattern = new RelativeFilePath('.thorg/data/workspace_config.json');

      // WHEN
      const result = await fileFinder.findFileUpHierarchy(startDir, searchPattern);

      // THEN
      expect(result).not.toBeNull();
      if (result !== null) {
        expect(result.foundFilePath.path).toBe(
          path.resolve(path.join(currentTestTmpDir, 'project/.thorg/data/workspace_config.json'))
        );
        expect(result.ancestorDirectory.path).toBe(
          path.resolve(path.join(currentTestTmpDir, 'project'))
        );
      }
    });

    it('should find nested file in parent directory', async () => {
      // GIVEN
      await setupTestEnvironment(currentTestTmpDir, {
        'workspace/.thorg/data/workspace_config.json': 'file',
        'workspace/projects/some-project': 'dir',
      });

      const startDir = new AbsoluteFilePath(
        path.join(currentTestTmpDir, 'workspace/projects/some-project')
      );
      const searchPattern = new RelativeFilePath('.thorg/data/workspace_config.json');

      // WHEN
      const result = await fileFinder.findFileUpHierarchy(startDir, searchPattern);

      // THEN
      expect(result).not.toBeNull();
      if (result !== null) {
        expect(result.foundFilePath.path).toBe(
          path.resolve(
            path.join(currentTestTmpDir, 'workspace/.thorg/data/workspace_config.json')
          )
        );
        expect(result.ancestorDirectory.path).toBe(
          path.resolve(path.join(currentTestTmpDir, 'workspace'))
        );
      }
    });

    it('should find nested file several levels up', async () => {
      // GIVEN
      await setupTestEnvironment(currentTestTmpDir, {
        'root/.config/app/settings.json': 'file',
        'root/level1/level2/level3': 'dir',
      });

      const startDir = new AbsoluteFilePath(
        path.join(currentTestTmpDir, 'root/level1/level2/level3')
      );
      const searchPattern = new RelativeFilePath('.config/app/settings.json');

      // WHEN
      const result = await fileFinder.findFileUpHierarchy(startDir, searchPattern);

      // THEN
      expect(result).not.toBeNull();
      if (result !== null) {
        expect(result.foundFilePath.path).toBe(
          path.resolve(path.join(currentTestTmpDir, 'root/.config/app/settings.json'))
        );
        expect(result.ancestorDirectory.path).toBe(
          path.resolve(path.join(currentTestTmpDir, 'root'))
        );
      }
    });

    it('should return null if nested file not found', async () => {
      // GIVEN
      await setupTestEnvironment(currentTestTmpDir, {
        'project/somedir': 'dir',
      });

      const startDir = new AbsoluteFilePath(path.join(currentTestTmpDir, 'project/somedir'));
      const searchPattern = new RelativeFilePath('.thorg/data/workspace_config.json');

      // WHEN
      const result = await fileFinder.findFileUpHierarchy(startDir, searchPattern);

      // THEN
      expect(result).toBeNull();
    });
  });

  describe('Edge cases', () => {
    it('should handle search starting from root directory', async () => {
      // GIVEN
      await setupTestEnvironment(currentTestTmpDir, {
        'config.yml': 'file',
      });

      const startDir = new AbsoluteFilePath(currentTestTmpDir);
      const searchPattern = new RelativeFilePath('config.yml');

      // WHEN
      const result = await fileFinder.findFileUpHierarchy(startDir, searchPattern);

      // THEN
      expect(result).not.toBeNull();
      if (result !== null) {
        expect(result.foundFilePath.path).toBe(
          path.resolve(path.join(currentTestTmpDir, 'config.yml'))
        );
        expect(result.ancestorDirectory.path).toBe(path.resolve(currentTestTmpDir));
      }
    });

    it('should stop at filesystem root if file not found', async () => {
      // GIVEN
      await setupTestEnvironment(currentTestTmpDir, {
        'project/somedir': 'dir',
      });

      const startDir = new AbsoluteFilePath(path.join(currentTestTmpDir, 'project/somedir'));
      const searchPattern = new RelativeFilePath('non-existent-file.yml');

      // WHEN
      const result = await fileFinder.findFileUpHierarchy(startDir, searchPattern);

      // THEN
      expect(result).toBeNull();
    });

    it('should prefer closer match when file exists at multiple levels', async () => {
      // GIVEN
      await setupTestEnvironment(currentTestTmpDir, {
        'root/config.yml': 'file',
        'root/level1/config.yml': 'file',
        'root/level1/level2': 'dir',
      });

      const startDir = new AbsoluteFilePath(path.join(currentTestTmpDir, 'root/level1/level2'));
      const searchPattern = new RelativeFilePath('config.yml');

      // WHEN
      const result = await fileFinder.findFileUpHierarchy(startDir, searchPattern);

      // THEN
      expect(result).not.toBeNull();
      if (result !== null) {
        // Should find the closer one at level1, not root
        expect(result.foundFilePath.path).toBe(
          path.resolve(path.join(currentTestTmpDir, 'root/level1/config.yml'))
        );
        expect(result.ancestorDirectory.path).toBe(
          path.resolve(path.join(currentTestTmpDir, 'root/level1'))
        );
      }
    });
  });
});

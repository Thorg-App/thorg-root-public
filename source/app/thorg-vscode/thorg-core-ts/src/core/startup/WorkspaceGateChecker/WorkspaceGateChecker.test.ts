import { describe, it, expect, beforeAll, afterAll, beforeEach, afterEach } from 'vitest';
import { WorkspaceGateChecker } from './WorkspaceGateChecker';
import * as fs from 'fs/promises';
import * as path from 'path';
import * as os from 'os';
import { NoOpOutFactory } from '@thorg/core-shared';

describe('WorkspaceGateChecker', () => {
  let checker: WorkspaceGateChecker;
  let baseTestTmpDir: string;
  let currentTestTmpDir: string;

  beforeAll(async () => {
    baseTestTmpDir = path.join(
      os.tmpdir(),
      `thorg-gate-checker-tests-${Date.now()}-${Math.random().toString(36).substring(2, 9)}`
    );
    await fs.mkdir(baseTestTmpDir, { recursive: true });
    checker = new WorkspaceGateChecker(new NoOpOutFactory());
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

  describe('GIVEN directory with workspace_config.json', () => {
    it('THEN should return passed with workspace_config.json', async () => {
      // GIVEN
      const configDir = path.join(currentTestTmpDir, '.thorg', 'data');
      await fs.mkdir(configDir, { recursive: true });
      await fs.writeFile(
        path.join(configDir, 'workspace_config.json'),
        JSON.stringify({ vaults: {} })
      );

      // WHEN
      const result = await checker.checkDirectory(currentTestTmpDir);

      // THEN
      expect(result.passed).toBe(true);
      if (result.passed) {
        expect(result.foundFile).toBe('workspace_config.json');
      }
    });
  });

  describe('GIVEN directory with dendron.yml', () => {
    it('THEN should return passed with dendron.yml', async () => {
      // GIVEN
      await fs.writeFile(
        path.join(currentTestTmpDir, 'dendron.yml'),
        'version: 5'
      );

      // WHEN
      const result = await checker.checkDirectory(currentTestTmpDir);

      // THEN
      expect(result.passed).toBe(true);
      if (result.passed) {
        expect(result.foundFile).toBe('dendron.yml');
      }
    });
  });

  describe('GIVEN directory with both workspace_config.json and dendron.yml', () => {
    it('THEN should prefer workspace_config.json', async () => {
      // GIVEN
      const configDir = path.join(currentTestTmpDir, '.thorg', 'data');
      await fs.mkdir(configDir, { recursive: true });
      await fs.writeFile(
        path.join(configDir, 'workspace_config.json'),
        JSON.stringify({ vaults: {} })
      );
      await fs.writeFile(
        path.join(currentTestTmpDir, 'dendron.yml'),
        'version: 5'
      );

      // WHEN
      const result = await checker.checkDirectory(currentTestTmpDir);

      // THEN
      expect(result.passed).toBe(true);
      if (result.passed) {
        expect(result.foundFile).toBe('workspace_config.json');
      }
    });
  });

  describe('GIVEN directory without workspace config files', () => {
    it('THEN should return failed with checked directory', async () => {
      // GIVEN - empty directory (already created in beforeEach)

      // WHEN
      const result = await checker.checkDirectory(currentTestTmpDir);

      // THEN
      expect(result.passed).toBe(false);
      if (!result.passed) {
        expect(result.checkedDirectory).toBe(path.resolve(currentTestTmpDir));
      }
    });
  });

  describe('GIVEN workspace_config.json exists in parent directory only', () => {
    it('THEN should return failed (does NOT walk up hierarchy)', async () => {
      // GIVEN - config in parent, checking child
      const configDir = path.join(currentTestTmpDir, '.thorg', 'data');
      await fs.mkdir(configDir, { recursive: true });
      await fs.writeFile(
        path.join(configDir, 'workspace_config.json'),
        JSON.stringify({ vaults: {} })
      );

      // Create child directory to check
      const childDir = path.join(currentTestTmpDir, 'subdir');
      await fs.mkdir(childDir, { recursive: true });

      // WHEN
      const result = await checker.checkDirectory(childDir);

      // THEN - should NOT find it since we only check the exact directory
      expect(result.passed).toBe(false);
      if (!result.passed) {
        expect(result.checkedDirectory).toBe(path.resolve(childDir));
      }
    });
  });

  describe('GIVEN any directory path', () => {
    it('THEN result contains absolute path', async () => {
      // GIVEN - any path
      const inputPath = currentTestTmpDir;

      // WHEN
      const result = await checker.checkDirectory(inputPath);

      // THEN - result always contains absolute path
      expect(result.passed).toBe(false);
      if (!result.passed) {
        expect(path.isAbsolute(result.checkedDirectory)).toBe(true);
      }
    });
  });
});

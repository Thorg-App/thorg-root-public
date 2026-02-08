import { describe, it, expect, beforeAll, afterAll, beforeEach, afterEach } from 'vitest';
import { WorkspaceInitializer } from './WorkspaceInitializer';
import { NoteIdGenerator } from '../util/noteId/NoteIdGenerator';
import { Directory } from '../file/directory/Directory';
import { RootMdAlreadyExistsError } from './error/RootMdAlreadyExistsError';
import * as fs from 'fs/promises';
import * as path from 'path';
import * as os from 'os';

describe('WorkspaceInitializer (Integration Tests)', () => {
  let baseTestTmpDir: string;
  let currentTestTmpDir: string;
  let workspaceInitializer: WorkspaceInitializer;
  let noteIdGenerator: NoteIdGenerator;

  beforeAll(async () => {
    baseTestTmpDir = path.join(
      os.tmpdir(),
      `thorg-workspace-init-tests-${Date.now()}-${Math.random().toString(36).substring(2, 9)}`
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

    noteIdGenerator = new NoteIdGenerator();
    workspaceInitializer = new WorkspaceInitializer(noteIdGenerator);
  });

  afterEach(async () => {
    if (currentTestTmpDir) {
      await fs.rm(currentTestTmpDir, { recursive: true, force: true });
    }
  });

  describe('GIVEN an empty directory', () => {
    describe('WHEN initializing workspace with vault name "notes"', () => {
      it('THEN should create the vault directory', async () => {
        // GIVEN
        const startDirectory = new Directory(currentTestTmpDir);

        // WHEN
        await workspaceInitializer.initialize({
          startDirectory,
          vaultRelativePath: 'notes',
        });

        // THEN
        const vaultPath = path.join(currentTestTmpDir, 'notes');
        const stats = await fs.stat(vaultPath);
        expect(stats.isDirectory()).toBe(true);
      });

      it('THEN should create root.md with correct frontmatter structure', async () => {
        // GIVEN
        const startDirectory = new Directory(currentTestTmpDir);

        // WHEN
        await workspaceInitializer.initialize({
          startDirectory,
          vaultRelativePath: 'notes',
        });

        // THEN
        const rootMdPath = path.join(currentTestTmpDir, 'notes', 'root.md');
        const content = await fs.readFile(rootMdPath, 'utf-8');

        expect(content).toMatch(/^---\n/);
        expect(content).toContain('id: ');
        expect(content).toContain('title: Root');
        expect(content).toContain('created: ');
        expect(content).toContain('updated: ');
        expect(content).toMatch(/---\n$/);
      });

      it('THEN root.md id should match expected format (25 chars, lowercase alphanumeric)', async () => {
        // GIVEN
        const startDirectory = new Directory(currentTestTmpDir);

        // WHEN
        await workspaceInitializer.initialize({
          startDirectory,
          vaultRelativePath: 'notes',
        });

        // THEN
        const rootMdPath = path.join(currentTestTmpDir, 'notes', 'root.md');
        const content = await fs.readFile(rootMdPath, 'utf-8');
        const idMatch = content.match(/id: ([a-z0-9]+)/);
        expect(idMatch).not.toBeNull();
        expect(idMatch![1]).toHaveLength(25);
        expect(idMatch![1]).toMatch(/^[a-z0-9]+$/);
      });

      it('THEN root.md timestamps should be current epoch milliseconds', async () => {
        // GIVEN
        const startDirectory = new Directory(currentTestTmpDir);
        const beforeTime = Date.now();

        // WHEN
        await workspaceInitializer.initialize({
          startDirectory,
          vaultRelativePath: 'notes',
        });

        // THEN
        const afterTime = Date.now();
        const rootMdPath = path.join(currentTestTmpDir, 'notes', 'root.md');
        const content = await fs.readFile(rootMdPath, 'utf-8');

        const createdMatch = content.match(/created: (\d+)/);
        const updatedMatch = content.match(/updated: (\d+)/);

        expect(createdMatch).not.toBeNull();
        expect(updatedMatch).not.toBeNull();

        const created = parseInt(createdMatch![1], 10);
        const updated = parseInt(updatedMatch![1], 10);

        // Timestamps should be within the test execution window
        expect(created).toBeGreaterThanOrEqual(beforeTime);
        expect(created).toBeLessThanOrEqual(afterTime);
        expect(updated).toBeGreaterThanOrEqual(beforeTime);
        expect(updated).toBeLessThanOrEqual(afterTime);
        expect(created).toBe(updated);
      });

      it('THEN should create .thorg/data/ directory structure', async () => {
        // GIVEN
        const startDirectory = new Directory(currentTestTmpDir);

        // WHEN
        await workspaceInitializer.initialize({
          startDirectory,
          vaultRelativePath: 'notes',
        });

        // THEN
        const thorgDataPath = path.join(currentTestTmpDir, '.thorg', 'data');
        const stats = await fs.stat(thorgDataPath);
        expect(stats.isDirectory()).toBe(true);
      });

      it('THEN should create workspace_config.json with vault entry', async () => {
        // GIVEN
        const startDirectory = new Directory(currentTestTmpDir);

        // WHEN
        await workspaceInitializer.initialize({
          startDirectory,
          vaultRelativePath: 'notes',
        });

        // THEN
        const configPath = path.join(currentTestTmpDir, '.thorg', 'data', 'workspace_config.json');
        const content = await fs.readFile(configPath, 'utf-8');
        const config = JSON.parse(content);

        expect(config.vaults).toBeDefined();
        expect(config.vaults['notes']).toBeDefined();
        expect(Object.keys(config.vaults)).toHaveLength(1);
      });

      it('THEN should return success result with vault path', async () => {
        // GIVEN
        const startDirectory = new Directory(currentTestTmpDir);

        // WHEN
        const result = await workspaceInitializer.initialize({
          startDirectory,
          vaultRelativePath: 'notes',
        });

        // THEN
        expect(result.success).toBe(true);
        expect(result.vaultPath).toBe(path.join(currentTestTmpDir, 'notes'));
      });
    });
  });

  describe('GIVEN root.md already exists at vault path', () => {
    describe('WHEN initializing workspace', () => {
      it('THEN should throw RootMdAlreadyExistsError', async () => {
        // GIVEN
        const startDirectory = new Directory(currentTestTmpDir);
        const vaultPath = path.join(currentTestTmpDir, 'notes');
        await fs.mkdir(vaultPath, { recursive: true });
        await fs.writeFile(path.join(vaultPath, 'root.md'), 'existing content');

        // WHEN & THEN
        await expect(
          workspaceInitializer.initialize({
            startDirectory,
            vaultRelativePath: 'notes',
          })
        ).rejects.toThrow(RootMdAlreadyExistsError);
      });

      it('THEN should NOT create .thorg/data/ directory', async () => {
        // GIVEN
        const startDirectory = new Directory(currentTestTmpDir);
        const vaultPath = path.join(currentTestTmpDir, 'notes');
        await fs.mkdir(vaultPath, { recursive: true });
        await fs.writeFile(path.join(vaultPath, 'root.md'), 'existing content');

        // WHEN
        try {
          await workspaceInitializer.initialize({
            startDirectory,
            vaultRelativePath: 'notes',
          });
        } catch {
          // Expected to throw
        }

        // THEN
        const thorgDataPath = path.join(currentTestTmpDir, '.thorg', 'data');
        await expect(fs.access(thorgDataPath)).rejects.toThrow();
      });
    });
  });

  describe('GIVEN a nested vault path', () => {
    describe('WHEN initializing with vault path "my/nested/vault"', () => {
      it('THEN should create all parent directories', async () => {
        // GIVEN
        const startDirectory = new Directory(currentTestTmpDir);

        // WHEN
        await workspaceInitializer.initialize({
          startDirectory,
          vaultRelativePath: 'my/nested/vault',
        });

        // THEN
        const vaultPath = path.join(currentTestTmpDir, 'my', 'nested', 'vault');
        const stats = await fs.stat(vaultPath);
        expect(stats.isDirectory()).toBe(true);
      });

      it('THEN workspace_config.json should contain the nested vault path as key', async () => {
        // GIVEN
        const startDirectory = new Directory(currentTestTmpDir);

        // WHEN
        await workspaceInitializer.initialize({
          startDirectory,
          vaultRelativePath: 'my/nested/vault',
        });

        // THEN
        const configPath = path.join(currentTestTmpDir, '.thorg', 'data', 'workspace_config.json');
        const content = await fs.readFile(configPath, 'utf-8');
        const config = JSON.parse(content);

        expect(config.vaults['my/nested/vault']).toBeDefined();
      });
    });
  });

  describe('GIVEN workspace_config.json already exists with a vault', () => {
    describe('WHEN initializing with a different vault name', () => {
      it('THEN should preserve existing vault entries', async () => {
        // GIVEN - existing workspace_config.json with "existingVault"
        const startDirectory = new Directory(currentTestTmpDir);
        const thorgDataPath = path.join(currentTestTmpDir, '.thorg', 'data');
        await fs.mkdir(thorgDataPath, { recursive: true });
        const configPath = path.join(thorgDataPath, 'workspace_config.json');
        const existingConfig = {
          vaults: { existingVault: {} },
        };
        await fs.writeFile(configPath, JSON.stringify(existingConfig));

        // Also need to create a valid scenario: different vault directory for init
        // (existingVault doesn't need root.md since we're initializing newVault)

        // WHEN - initialize with "newVault"
        await workspaceInitializer.initialize({
          startDirectory,
          vaultRelativePath: 'newVault',
        });

        // THEN - both vaults should be present
        const content = await fs.readFile(configPath, 'utf-8');
        const config = JSON.parse(content);

        expect(Object.keys(config.vaults)).toHaveLength(2);
        expect(config.vaults['existingVault']).toBeDefined();
        expect(config.vaults['newVault']).toBeDefined();
      });

      it('THEN should preserve unknown fields in workspace_config.json', async () => {
        // GIVEN - existing workspace_config.json with extra fields (like doc fields)
        const startDirectory = new Directory(currentTestTmpDir);
        const thorgDataPath = path.join(currentTestTmpDir, '.thorg', 'data');
        await fs.mkdir(thorgDataPath, { recursive: true });
        const configPath = path.join(thorgDataPath, 'workspace_config.json');
        const existingConfig = {
          vaults: { existingVault: {} },
          vaults__thorg_doc_do_not_edit: 'Documentation for vaults field',
          _custom_field: 'some custom data',
        };
        await fs.writeFile(configPath, JSON.stringify(existingConfig));

        // WHEN - initialize with "newVault"
        await workspaceInitializer.initialize({
          startDirectory,
          vaultRelativePath: 'newVault',
        });

        // THEN - unknown fields should be preserved
        const content = await fs.readFile(configPath, 'utf-8');
        const config = JSON.parse(content);

        expect(config.vaults__thorg_doc_do_not_edit).toBe('Documentation for vaults field');
        expect(config._custom_field).toBe('some custom data');
      });
    });
  });
});

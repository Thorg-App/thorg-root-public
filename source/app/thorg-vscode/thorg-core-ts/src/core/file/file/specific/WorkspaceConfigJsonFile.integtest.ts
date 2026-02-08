import { describe, it, expect, beforeAll, afterAll, beforeEach, afterEach } from 'vitest';
import { WorkspaceConfigJsonFile } from './WorkspaceConfigJsonFile';
import { AbsoluteFilePath } from '../../path/AbsoluteFilePath';
import { FileError } from '../../exception/FileError';
import { createWorkspaceConfigSimplifiedDocless } from '@thorg/core-shared';
import * as fs from 'fs/promises';
import * as path from 'path';
import * as os from 'os';

describe('WorkspaceConfigJsonFile (Integration Tests)', () => {
  let baseTestTmpDir: string;
  let currentTestTmpDir: string;

  beforeAll(async () => {
    baseTestTmpDir = path.join(
      os.tmpdir(),
      `thorg-workspace-config-tests-${Date.now()}-${Math.random().toString(36).substring(2, 9)}`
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

  describe('GIVEN a valid workspace_config.json with full format (including doc fields)', () => {
    describe('WHEN reading simplified', () => {
      it('THEN should return only the data fields and ignore doc fields', async () => {
        // GIVEN
        const fullJson = {
          '_doc_format__thorg_doc_do_not_edit': 'Keys ending in __thorg_doc_do_not_edit describe their sibling key...',
          '_top_level__thorg_doc_do_not_edit': 'Configuration of Thorg Workspace...',
          'vaults': {
            'notes': {},
            'projects/work': {},
          },
          'vaults__thorg_doc_do_not_edit': 'Defines vaults used by thorg workspace...',
        };
        const filePath = path.join(currentTestTmpDir, 'workspace_config.json');
        await fs.writeFile(filePath, JSON.stringify(fullJson, null, 2));

        const configFile = new WorkspaceConfigJsonFile(new AbsoluteFilePath(filePath));

        // WHEN
        const result = await configFile.readSimplified();

        // THEN
        expect(Object.keys(result.vaults)).toHaveLength(2);
        expect(result.vaults['notes']).toBeDefined();
        expect(result.vaults['projects/work']).toBeDefined();
      });
    });
  });

  describe('GIVEN a simplified workspace_config.json (without doc fields)', () => {
    describe('WHEN reading simplified', () => {
      it('THEN should return the data fields correctly', async () => {
        // GIVEN
        const simplifiedJson = {
          'vaults': {
            'notes': {},
          },
        };
        const filePath = path.join(currentTestTmpDir, 'workspace_config.json');
        await fs.writeFile(filePath, JSON.stringify(simplifiedJson, null, 2));

        const configFile = new WorkspaceConfigJsonFile(new AbsoluteFilePath(filePath));

        // WHEN
        const result = await configFile.readSimplified();

        // THEN
        expect(Object.keys(result.vaults)).toHaveLength(1);
        expect(result.vaults['notes']).toBeDefined();
      });
    });
  });

  describe('GIVEN a workspace_config.json missing required field', () => {
    describe('WHEN reading with missing vaults field', () => {
      it('THEN should throw FileError', async () => {
        // GIVEN
        const invalidJson = {
          '_doc_format__thorg_doc_do_not_edit': 'Some doc...',
        };
        const filePath = path.join(currentTestTmpDir, 'workspace_config.json');
        await fs.writeFile(filePath, JSON.stringify(invalidJson, null, 2));

        const configFile = new WorkspaceConfigJsonFile(new AbsoluteFilePath(filePath));

        // WHEN & THEN
        await expect(configFile.readSimplified()).rejects.toThrow(FileError);
        await expect(configFile.readSimplified()).rejects.toThrow('Missing required field [vaults]');
      });
    });

    describe('WHEN vaults field is not an object', () => {
      it('THEN should throw FileError for array vaults', async () => {
        // GIVEN
        const invalidJson = {
          'vaults': ['notes', 'projects'],
        };
        const filePath = path.join(currentTestTmpDir, 'workspace_config.json');
        await fs.writeFile(filePath, JSON.stringify(invalidJson, null, 2));

        const configFile = new WorkspaceConfigJsonFile(new AbsoluteFilePath(filePath));

        // WHEN & THEN
        await expect(configFile.readSimplified()).rejects.toThrow(FileError);
        await expect(configFile.readSimplified()).rejects.toThrow('must be an object');
      });

      it('THEN should throw FileError for null vaults', async () => {
        // GIVEN
        const invalidJson = {
          'vaults': null,
        };
        const filePath = path.join(currentTestTmpDir, 'workspace_config.json');
        await fs.writeFile(filePath, JSON.stringify(invalidJson, null, 2));

        const configFile = new WorkspaceConfigJsonFile(new AbsoluteFilePath(filePath));

        // WHEN & THEN
        await expect(configFile.readSimplified()).rejects.toThrow(FileError);
        await expect(configFile.readSimplified()).rejects.toThrow('must be an object');
      });
    });
  });

  describe('GIVEN writing simplified config', () => {
    describe('WHEN writing to new file', () => {
      it('THEN should write only simplified fields', async () => {
        // GIVEN
        const filePath = path.join(currentTestTmpDir, 'workspace_config.json');
        const configFile = new WorkspaceConfigJsonFile(new AbsoluteFilePath(filePath));
        const config = createWorkspaceConfigSimplifiedDocless({
          'notes': {},
          'projects/work': {},
        });

        // WHEN
        await configFile.writeSimplified(config);

        // THEN
        const content = await fs.readFile(filePath, 'utf-8');
        const writtenJson = JSON.parse(content);
        expect(writtenJson).toEqual({
          'vaults': {
            'notes': {},
            'projects/work': {},
          },
        });
      });
    });

    describe('WHEN writing after reading (preserving unknown fields)', () => {
      it('THEN should preserve doc fields and other unknown fields', async () => {
        // GIVEN - file with doc fields and unknown fields
        const originalJson = {
          '_doc_format__thorg_doc_do_not_edit': 'Doc format description',
          '_top_level__thorg_doc_do_not_edit': 'Top level description',
          'vaults': {
            'notes': {},
          },
          'vaults__thorg_doc_do_not_edit': 'Vaults description',
          'someUnknownField': 'should be preserved',
        };
        const filePath = path.join(currentTestTmpDir, 'workspace_config.json');
        await fs.writeFile(filePath, JSON.stringify(originalJson, null, 2));

        const configFile = new WorkspaceConfigJsonFile(new AbsoluteFilePath(filePath));

        // WHEN - read then modify and write
        await configFile.readSimplified();
        const newConfig = createWorkspaceConfigSimplifiedDocless({
          'notes': {},
          'projects/work': {}, // Added new vault
        });
        await configFile.writeSimplified(newConfig);

        // THEN - doc fields and unknown fields should be preserved
        const content = await fs.readFile(filePath, 'utf-8');
        const writtenJson = JSON.parse(content);

        expect(writtenJson['_doc_format__thorg_doc_do_not_edit']).toBe('Doc format description');
        expect(writtenJson['_top_level__thorg_doc_do_not_edit']).toBe('Top level description');
        expect(writtenJson['vaults__thorg_doc_do_not_edit']).toBe('Vaults description');
        expect(writtenJson['someUnknownField']).toBe('should be preserved');
        expect(Object.keys(writtenJson['vaults'])).toHaveLength(2);
        expect(writtenJson['vaults']['projects/work']).toBeDefined();
      });
    });

    describe('WHEN writing without prior read', () => {
      it('THEN should write only simplified fields without unknown field preservation', async () => {
        // GIVEN
        const filePath = path.join(currentTestTmpDir, 'workspace_config.json');
        const configFile = new WorkspaceConfigJsonFile(new AbsoluteFilePath(filePath));
        const config = createWorkspaceConfigSimplifiedDocless({
          'notes': {},
        });

        // WHEN - write without reading first
        await configFile.writeSimplified(config);

        // THEN - only simplified fields written
        const content = await fs.readFile(filePath, 'utf-8');
        const writtenJson = JSON.parse(content);
        expect(Object.keys(writtenJson)).toEqual(['vaults']);
        expect(writtenJson['vaults']).toEqual({ 'notes': {} });
      });
    });
  });

  describe('GIVEN clearCache is called', () => {
    describe('WHEN writing after clearCache', () => {
      it('THEN should not preserve previously cached unknown fields', async () => {
        // GIVEN - file with doc fields
        const originalJson = {
          '_doc_format__thorg_doc_do_not_edit': 'Doc format description',
          'vaults': {
            'notes': {},
          },
        };
        const filePath = path.join(currentTestTmpDir, 'workspace_config.json');
        await fs.writeFile(filePath, JSON.stringify(originalJson, null, 2));

        const configFile = new WorkspaceConfigJsonFile(new AbsoluteFilePath(filePath));

        // Read to populate cache
        await configFile.readSimplified();

        // WHEN - clear cache and write
        configFile.clearCache();
        const newConfig = createWorkspaceConfigSimplifiedDocless({
          'projects': {},
        });
        await configFile.writeSimplified(newConfig);

        // THEN - unknown fields should NOT be preserved
        const content = await fs.readFile(filePath, 'utf-8');
        const writtenJson = JSON.parse(content);
        expect(writtenJson['_doc_format__thorg_doc_do_not_edit']).toBeUndefined();
        expect(Object.keys(writtenJson)).toEqual(['vaults']);
      });
    });
  });

  describe('GIVEN empty vaults', () => {
    describe('WHEN reading workspace_config.json with empty vaults', () => {
      it('THEN should return empty vaults object', async () => {
        // GIVEN
        const json = {
          'vaults': {},
        };
        const filePath = path.join(currentTestTmpDir, 'workspace_config.json');
        await fs.writeFile(filePath, JSON.stringify(json, null, 2));

        const configFile = new WorkspaceConfigJsonFile(new AbsoluteFilePath(filePath));

        // WHEN
        const result = await configFile.readSimplified();

        // THEN
        expect(result.vaults).toEqual({});
        expect(Object.keys(result.vaults)).toHaveLength(0);
      });
    });
  });

  describe('GIVEN vault paths with special characters', () => {
    describe('WHEN reading vaults with slashes and dots', () => {
      it('THEN should handle paths correctly', async () => {
        // GIVEN
        const json = {
          'vaults': {
            'path/with/slashes': {},
            'path.with.dots': {},
            'mixed/path.name': {},
          },
        };
        const filePath = path.join(currentTestTmpDir, 'workspace_config.json');
        await fs.writeFile(filePath, JSON.stringify(json, null, 2));

        const configFile = new WorkspaceConfigJsonFile(new AbsoluteFilePath(filePath));

        // WHEN
        const result = await configFile.readSimplified();

        // THEN
        expect(Object.keys(result.vaults)).toHaveLength(3);
        expect(result.vaults['path/with/slashes']).toBeDefined();
        expect(result.vaults['path.with.dots']).toBeDefined();
        expect(result.vaults['mixed/path.name']).toBeDefined();
      });
    });
  });
});

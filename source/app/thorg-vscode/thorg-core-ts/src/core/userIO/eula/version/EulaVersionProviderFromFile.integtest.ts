import { describe, it, expect, beforeEach, afterEach } from 'vitest';
import { EulaVersionProviderFromFile } from './EulaVersionProviderFromFile';
import { EulaVersion } from './EulaVersion';
import { PathFinder } from '../../../file/path/PathFinder';
import { AbsoluteFilePath } from '../../../file/path/AbsoluteFilePath';
import { NoOpOutFactory } from '@thorg/core-shared';
import * as fs from 'fs/promises';
import * as os from 'os';
import * as path from 'path';

describe('EulaVersionProviderFromFile', () => {
  let tempDir: string;
  let mockPathFinder: PathFinder;
  let provider: EulaVersionProviderFromFile;

  beforeEach(async () => {
    // Create temp directory for test files
    tempDir = await fs.mkdtemp(path.join(os.tmpdir(), 'eula-test-'));

    // Mock PathFinder
    mockPathFinder = {
      eulaVersionFilePath: () => new AbsoluteFilePath(path.join(tempDir, 'eula.version')),
      eulaMarkdownFilePath: () => new AbsoluteFilePath(path.join(tempDir, 'EULA.md')),
      thorgServerJarPath: () => new AbsoluteFilePath('/dummy/path'),
    } as PathFinder;

    provider = new EulaVersionProviderFromFile(mockPathFinder, NoOpOutFactory.INSTANCE);
  });

  afterEach(async () => {
    // Clean up temp directory
    await fs.rm(tempDir, { recursive: true, force: true });
  });

  it('should read version from valid file', async () => {
    // GIVEN - valid version file
    const versionFilePath = mockPathFinder.eulaVersionFilePath().path;
    await fs.writeFile(versionFilePath, '2025-09-01\n');

    // WHEN
    const version = await provider.getCurrentVersion();

    // THEN
    expect(EulaVersion.toString(version)).toBe('2025-09-01');
  });

  it('should trim whitespace from version file', async () => {
    // GIVEN - version with extra whitespace
    const versionFilePath = mockPathFinder.eulaVersionFilePath().path;
    await fs.writeFile(versionFilePath, '  2025-09-01  \n\n');

    // WHEN
    const version = await provider.getCurrentVersion();

    // THEN
    expect(EulaVersion.toString(version)).toBe('2025-09-01');
  });

  it('should throw error if file does not exist', async () => {
    // GIVEN - no file created

    // WHEN/THEN
    await expect(provider.getCurrentVersion()).rejects.toThrow(/Failed to read EULA version/);
  });

  it('should throw error if file contains invalid version format', async () => {
    // GIVEN - invalid version format
    const versionFilePath = mockPathFinder.eulaVersionFilePath().path;
    await fs.writeFile(versionFilePath, 'invalid-version');

    // WHEN/THEN
    await expect(provider.getCurrentVersion()).rejects.toThrow();
  });

  it('should throw error if file is empty', async () => {
    // GIVEN - empty file
    const versionFilePath = mockPathFinder.eulaVersionFilePath().path;
    await fs.writeFile(versionFilePath, '');

    // WHEN/THEN
    await expect(provider.getCurrentVersion()).rejects.toThrow();
  });
});

import { createVaultConfig, Vaults } from '@thorg/core-shared';
import { WorkspaceConfigJsonFile } from '../file/file/specific/WorkspaceConfigJsonFile';
import { AbsoluteFilePath } from '../file/path/AbsoluteFilePath';
import { AsgardFile } from '../file/file/AsgardFile';
import { Directory } from '../file/directory/Directory';
import { NoteIdGenerator } from '../util/noteId/NoteIdGenerator';
import { WorkspaceInitParams } from './data/WorkspaceInitParams';
import { WorkspaceInitResult, createWorkspaceInitResult } from './data/WorkspaceInitResult';
import { RootMdAlreadyExistsError } from './error/RootMdAlreadyExistsError';

/**
 * Orchestrates workspace initialization by creating necessary file system
 * structure including vault directory, root.md, and workspace_config.json.
 */
export class WorkspaceInitializer {
  constructor(private readonly noteIdGenerator: NoteIdGenerator) {}

  /**
   * Initializes a Thorg workspace.
   *
   * @param params - The initialization parameters
   * @returns The result of successful initialization
   * @throws RootMdAlreadyExistsError if root.md already exists at the vault path
   */
  async initialize(params: WorkspaceInitParams): Promise<WorkspaceInitResult> {
    const { startDirectory, vaultRelativePath } = params;
    const vaultDirectory = startDirectory.resolveDirectory(vaultRelativePath);
    const rootMdPath = vaultDirectory.resolve('root.md');

    // 1. Check root.md does not exist at vault path
    if (await rootMdPath.existsAsync()) {
      throw new RootMdAlreadyExistsError(vaultDirectory.path.path);
    }

    // 2. Create vault directory (if doesn't exist)
    await vaultDirectory.mkdirs();

    // 3. Create root.md with frontmatter
    await this.createRootMd(vaultDirectory);

    // 4. Create .thorg/data/ directory
    const thorgDataDirectory = startDirectory.resolveDirectory('.thorg/data');
    await thorgDataDirectory.mkdirs();

    // 5. Write workspace_config.json
    await this.writeWorkspaceConfig(startDirectory, vaultRelativePath);

    return createWorkspaceInitResult(vaultDirectory.path.path);
  }

  /**
   * Creates root.md with frontmatter containing id, title, created, and updated fields.
   */
  private async createRootMd(vaultDirectory: Directory): Promise<void> {
    const id = this.noteIdGenerator.generate();
    const now = Date.now();
    const content = `---
id: ${id}
title: Root
created: ${now}
updated: ${now}
---
`;
    const rootMdPath = vaultDirectory.resolve('root.md');
    const rootMdFile = new AsgardFile(rootMdPath);
    await rootMdFile.writeText(content);
  }

  /**
   * Writes workspace_config.json with the vault entry.
   * Preserves existing vaults if workspace_config.json already exists.
   */
  private async writeWorkspaceConfig(
    workspaceRoot: Directory,
    vaultRelativePath: string
  ): Promise<void> {
    const configPath = new AbsoluteFilePath(
      workspaceRoot.resolve('.thorg/data/workspace_config.json').path
    );
    const configFile = new WorkspaceConfigJsonFile(configPath);
    const configAsgardFile = new AsgardFile(configPath);

    // Read existing config to preserve existing vaults (if file exists)
    let existingVaults: Vaults = {};
    if (await configAsgardFile.existsAsync()) {
      const existing = await configFile.readSimplified();
      existingVaults = existing.vaults;
    }

    await configFile.writeSimplified({
      vaults: { ...existingVaults, [vaultRelativePath]: createVaultConfig() },
    });
  }
}

import { PredefinedTimeFilterStringUtil } from '@thorg/core-shared';
import { CommandIdFactory, SinceTimeFilterCommandData } from '../vscode';

/**
 * [CommandTitleGenerator](thorg://notes/2gc7hvzh7kqhkue4p8e018y)
 *
 * Centralized title generation for VSCode commands.
 * Converts command IDs to human-readable titles.
 *
 * @AnchorPoint("anchor_point.jZNBWbPArchQNI2xW5mvwwcn")
 */
export class CommandTitleGenerator {
  private readonly titleMappings: Map<string, (parts: string[]) => string>;

  constructor(
    private readonly predefinedTimeFilterStringUtil: PredefinedTimeFilterStringUtil,
    private readonly commandIdFactory: CommandIdFactory
  ) {
    this.titleMappings = new Map();
    this.initializeMappings();
  }

  /**
   * Generate a title for a command ID.
   * @throws {Error} if command ID doesn't match any known pattern
   */
  generateTitle(commandId: string): string {
    // Validate command ID format
    if (!commandId.startsWith('thorg.')) {
      throw new Error(`Invalid command ID '${commandId}': Must start with 'thorg.'`);
    }

    // Try exact match first
    const exactMapping = this.titleMappings.get(commandId);
    if (exactMapping) {
      const parts = commandId.split('.');
      return exactMapping(parts);
    }

    // Try pattern matching
    for (const [pattern, generator] of this.titleMappings) {
      if (commandId.startsWith(pattern)) {
        const parts = commandId.split('.');
        return generator(parts);
      }
    }

    throw new Error(
      `No title mapping found for command '${commandId}'. ` +
        `Please add a mapping in [CommandTitleGenerator](thorg://notes/2gc7hvzh7kqhkue4p8e018y)`
    );
  }

  private initializeMappings(): void {
    this.initializeDevMappings();
    this.initializeQuickSearchMappings();
    this.initializeNoteEditorMappings();
    this.initializeExternalFileMappings();
    this.initializeLogsMappings();
    this.initializeVaultMappings();
    this.initializeWorkspaceMappings();
    this.initializeWalkthroughMappings();
  }

  private initializeQuickSearchMappings() {
    // Quick search - all
    this.titleMappings.set(
      'thorg.search.quick.all',
      () => 'Thorg/Quick Search: For notes using lookup like interface.'
    );

    // [Quick Search In Subtree of Current Note](thorg://notes/204kbxavabzre3vkydtnapi)
    this.titleMappings.set(
      'thorg.search.quick.in-subtree.all',
      () => 'Thorg/Quick Search/In Subtree: All notes in subtree of current note.'
    );

    // Quick search - updated within specific hours
    //
    // TODO: Remove the hours updates.
    const hoursCommands = [1, 4, 12, 24, 48, 168, 720, 8760];
    hoursCommands.forEach((hours) => {
      this.titleMappings.set(`thorg.search.quick.updated-within.hours.${hours}`, () => {
        const hourText = this.pluralize(hours, 'hour');
        return `Thorg/Quick Search: For notes updated within ${hours} ${hourText}.`;
      });
    });

    this.commandIdFactory.quickSearchSinceFiltered().forEach((commandData) => {
      this.setTitleMappingForCommandData(commandData, `Thorg/Quick Search`);
    });

    this.commandIdFactory.quickSearchInSubtreeSinceFiltered().forEach((commandData) => {
      this.setTitleMappingForCommandData(commandData, 'Thorg/Quick Search/In Subtree');
    });
  }

  private setTitleMappingForCommandData(commandData: SinceTimeFilterCommandData, prefix: string) {
    const displaySuffix = `Notes ${commandData.displaySuffix}.`;

    this.titleMappings.set(commandData.commandId, () => `${prefix}: ${displaySuffix}`);
  }

  private initializeDevMappings() {
    const prefix = 'InternalDev/Thorg';

    // This command depend on
    // [Git Worktree Usage in thorg-vscode](thorg://notes/t77tyy6s3y74h90l2c4p55n)
    this.titleMappings.set(
      'thorg.dev.updatePackageCommands',
      () => prefix + ': Update Package.json (Dont run from "git worktree" branch)'
    );
    this.titleMappings.set('thorg.dev.runDevSubCommand', () => prefix + ': Run Development Subcommand');

    const sandboxPrefix = `${prefix}/Sandbox`;
    this.titleMappings.set('thorg.dev.sandbox.go', () => `${sandboxPrefix}: GO.`);
  }

  private pluralize(count: number, word: string): string {
    return count === 1 ? word : `${word}s`;
  }

  private initializeNoteEditorMappings() {
    this.initializeSingleNoteEditorMappings();
    this.initializeMultipleNoteEditorMappings();
  }

  private initializeSingleNoteEditorMappings() {
    // Single note commands
    this.titleMappings.set(
      'thorg.noteEditor.single.select.markdown.all',
      () => 'Thorg/Single Note Editor: Select Markdown Content All (Without Frontmatter).'
    );
  }

  private initializeMultipleNoteEditorMappings() {
    this.titleMappings.set(
      'thorg.noteEditor.multiple.git.closeAllUnmodifiedEditors',
      () => 'Thorg/Multiple Note Editors: Close All Unmodified Editors.'
    );
  }

  private initializeExternalFileMappings() {
    this.titleMappings.set(
      'thorg.externalFile.anchorPoint.findFirstAndOpenInIntellij',
      () => 'Thorg/External File/Anchor Point: Find First and Open in IntelliJ'
    );
  }

  private initializeLogsMappings() {
    this.titleMappings.set(
      'thorg.logs.capture.combined.recent',
      () => 'Thorg/Logs: Capture Combined Logs (Recent)'
    );
  }

  private initializeVaultMappings() {
    this.titleMappings.set(
      'thorg.workspace.vault.deregister',
      () => "Thorg/Vault: De-register Vault from Workspace (Remove vault from config only)"
    );
    this.titleMappings.set('thorg.workspace.vault.register', () => 'Thorg/Vault: Register Vault (Add Vault)');
  }

  private initializeWorkspaceMappings() {
    this.titleMappings.set(
      'thorg.workspace.initialize',
      () => 'Thorg/Workspace: Initialize Workspace'
    );
  }

  private initializeWalkthroughMappings() {
    this.titleMappings.set(
      'thorg.walkthrough.open',
      () => 'Thorg/Help: Open Getting Started Walkthrough'
    );
  }
}

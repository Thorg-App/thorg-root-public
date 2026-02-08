// Clear that this is the persisted/stored version of run info
import vscode from 'vscode';
import { ExtensionRunInfo, ExtensionRunManager } from '@thorg/core';

interface ExtensionRunInfoPersisted {
  hasRunBefore: boolean;
  firstRunVersion?: string;
  lastRunVersion?: string;
}

export class ExtensionRunManagerVSC implements ExtensionRunManager {
  private static readonly STATE_KEY = 'thorg.extensionRunInfo';

  constructor(private readonly context: vscode.ExtensionContext) {}

  async getInfo(): Promise<ExtensionRunInfo> {
    const currentVersion = this.context.extension.packageJSON.version;
    const persisted = this.context.globalState.get<ExtensionRunInfoPersisted>(ExtensionRunManagerVSC.STATE_KEY);

    if (!persisted?.hasRunBefore) {
      return {
        isFirstRun: true,
        isUpdated: false,
        firstRunVersion: undefined,
        previousVersion: undefined,
        currentVersion,
      };
    }

    return {
      isFirstRun: false,
      isUpdated: persisted.lastRunVersion !== currentVersion,
      firstRunVersion: persisted.firstRunVersion,
      previousVersion: persisted.lastRunVersion,
      currentVersion,
    };
  }

  async markAsRun(): Promise<void> {
    const currentVersion = this.context.extension.packageJSON.version;

    const persisted = this.context.globalState.get<ExtensionRunInfoPersisted>(ExtensionRunManagerVSC.STATE_KEY);

    if (!persisted?.hasRunBefore) {
      // First run ever
      const newPersisted: ExtensionRunInfoPersisted = {
        hasRunBefore: true,
        firstRunVersion: currentVersion,
        lastRunVersion: currentVersion,
      };
      await this.context.globalState.update(ExtensionRunManagerVSC.STATE_KEY, newPersisted);
    } else {
      // Update last run version
      persisted.lastRunVersion = currentVersion;
      await this.context.globalState.update(ExtensionRunManagerVSC.STATE_KEY, persisted);
    }
  }

  async reset(): Promise<void> {
    await this.context.globalState.update(ExtensionRunManagerVSC.STATE_KEY, undefined);
  }
}

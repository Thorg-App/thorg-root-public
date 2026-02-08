import { ProcessStarter, StartupSetupConfigNoDefaultsStore, WorkspaceFoundResult } from '@thorg/core';
import { JavaVersionCheckerL0 } from '@thorg/core';
import { StatusBar, ThorgClientProvider } from '@thorg/core-shared';

export class InternalObjects {
  constructor(
    public readonly workspaceFoundResult: WorkspaceFoundResult,
    public readonly javaVersionCheckerL0: JavaVersionCheckerL0,
    public readonly statusBar: StatusBar,
    public readonly processStarter: ProcessStarter,
    public readonly StartupSetupConfigNoDefaultsStore: StartupSetupConfigNoDefaultsStore,
    public readonly thorgClientProvider: ThorgClientProvider
  ) {}
}

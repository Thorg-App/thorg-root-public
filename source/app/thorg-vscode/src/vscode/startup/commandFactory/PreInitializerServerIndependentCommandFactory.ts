import { OutFactory } from '@thorg/core-shared';
import { NoteIdGenerator, WorkspaceInitializer } from '@thorg/core';
import { NamedCommand } from '../NamedCommand';
import { InitializeWorkspaceCommand, InitializeWorkspaceHandler } from '../../commands/workspace';
import { WorkspacePathProviderVSC } from '../../workspace';
import { AsgardQuickConfirmationFactoryVSC } from '../../userIO/inputFromUser/AsgardQuickConfirmationVSC';
import { AsgardQuickPickFactoryVSC } from '../../userIO/inputFromUser/AsgardQuickPickVSC';
import { VSCodeQuickInputExecutor } from '../../userIO/inputFromUser/QuickInput/VSCodeQuickInputExecutor';
import { PendingWalkthroughFlagManager } from '../walkthrough';

/**
 * Factory for commands that must be available BEFORE full initialization.
 *
 * These commands are registered early in the activation process (before the gate check),
 * so they remain available even when full extension initialization fails.
 *
 * Unlike ServerIndependentCommandFactory, this factory has minimal dependencies
 * (only OutFactory), making it suitable for early registration.
 *
 * @AnchorPoint("anchor_point.PreInitializerServerIndependentCommandFactory.main")
 */
export class PreInitializerServerIndependentCommandFactory {
  constructor(
    private readonly outFactory: OutFactory,
    private readonly pendingWalkthroughFlagManager: PendingWalkthroughFlagManager
  ) {}

  /**
   * Returns commands that should be registered before full initialization.
   */
  getPreInitializerCommands(): NamedCommand[] {
    return [this.createInitializeWorkspaceCommand()];
  }

  private createInitializeWorkspaceCommand(): InitializeWorkspaceCommand {
    const workspacePathProvider = new WorkspacePathProviderVSC();
    const quickPickFactory = new AsgardQuickPickFactoryVSC();
    const confirmationFactory = new AsgardQuickConfirmationFactoryVSC(quickPickFactory);
    const quickInputExecutor = new VSCodeQuickInputExecutor(this.outFactory);
    const noteIdGenerator = new NoteIdGenerator();
    const workspaceInitializer = new WorkspaceInitializer(noteIdGenerator);

    const handler = new InitializeWorkspaceHandler(
      workspacePathProvider,
      confirmationFactory,
      quickInputExecutor,
      workspaceInitializer,
      this.pendingWalkthroughFlagManager,
      this.outFactory
    );

    return new InitializeWorkspaceCommand(handler, this.outFactory);
  }
}

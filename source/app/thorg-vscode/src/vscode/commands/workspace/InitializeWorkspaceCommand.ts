import { NamedCommand } from '../../startup';
import { Out, OutFactory } from '@thorg/core-shared';
import { InitializeWorkspaceHandler } from './InitializeWorkspaceHandler';

/**
 * Command to initialize a Thorg workspace.
 *
 * Delegates to InitializeWorkspaceHandler for the full user interaction flow:
 * 1. Check workspace folder exists
 * 2. Check if already initialized
 * 3. Confirm with user
 * 4. Collect vault name
 * 5. Initialize workspace
 * 6. Show completion message with reload option
 *
 * This command is registered early in the activation process so it can be
 * triggered from the info message shown when the workspace gate check fails.
 *
 * @AnchorPoint("anchor_point.InitializeWorkspaceCommand.main")
 */
export class InitializeWorkspaceCommand implements NamedCommand {
  private readonly out: Out;

  constructor(
    private readonly handler: InitializeWorkspaceHandler,
    outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('InitializeWorkspaceCommand');
  }

  async func(): Promise<void> {
    this.out.infoNoWaiting('workspace_initialize_command_invoked');
    await this.handler.handleInitialize();
  }

  get id(): string {
    return 'thorg.workspace.initialize';
  }
}

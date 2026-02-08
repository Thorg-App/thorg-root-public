import { NamedCommand } from '../../../NamedCommand';
import { ThorgClientProvider } from '@thorg/core-shared';
import { UserNotifierL1 } from '@thorg/core';

/**
 * This meant to be used for commands that thorg server dependent.
 *
 * This wrapper will give info/warning message to the user if they try to
 * use the command prior to server being ready. When the server is ready
 * we will call the command.
 * */
export class ServerDependentCommandWrapper implements NamedCommand {
  id: string;
  isDevOnly: boolean | undefined;

  constructor(
    private readonly wrappedCmd: NamedCommand,
    private readonly thorgClientProvider: ThorgClientProvider,
    private readonly userNotifierL1: UserNotifierL1
  ) {
    this.id = wrappedCmd.id;
    this.isDevOnly = wrappedCmd.isDevOnly;
  }

  async func(): Promise<void> {
    if (!this.thorgClientProvider.isClientReady()) {
      this.userNotifierL1.serverDependentCommandCalledWhileServerIsNotReady({
        commandId: this.id,
      });

      return;
    }

    return this.wrappedCmd.func();
  }
}

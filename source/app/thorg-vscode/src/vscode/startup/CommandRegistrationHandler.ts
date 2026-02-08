import * as vscode from 'vscode';
import { ErrorProcessor } from '../errors';
import { NamedCommand } from '.';
import { ThorgBaseError, Val, ValType } from '@thorg/core-shared';

export class CommandRegistrationHandler {
  private readonly registeredCommandIds: Set<string> = new Set();

  constructor(
    private readonly context: vscode.ExtensionContext,
    private readonly errorProcessor: ErrorProcessor
  ) {}

  register(namedCommand: NamedCommand) {
    this.verifyCommandIsNotRegisteredAndRecord(namedCommand);

    this.context.subscriptions.push(
      vscode.commands.registerCommand(namedCommand.id, async () => {
        await this.errorProcessor.wrapWithErrorProcessing(namedCommand.func());
      })
    );
  }

  private verifyCommandIsNotRegisteredAndRecord(namedCommand: NamedCommand) {
    if (this.registeredCommandIds.has(namedCommand.id)) {
      throw ThorgBaseError.create(
        'Duplicate command registration detected',
        new Val(namedCommand.id, ValType.COMMAND_ID, 'Duplicate command ID')
      );
    }

    this.registeredCommandIds.add(namedCommand.id);
  }
}

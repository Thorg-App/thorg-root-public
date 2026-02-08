import * as vscode from 'vscode';
import { NamedCommand, NamedCommandImpl } from '../../NamedCommand';
import { OutFactory, UserNotifierL0 } from '@thorg/core-shared';
import { SandboxCommandGo } from '../../../sandbox/SandboxCommandGo';
import { UserNotifierL1 } from '@thorg/core';
import { InternalObjects } from '../../data/InternalObjects';

export class SandboxCommandFactory {
  constructor(
    private readonly context: vscode.ExtensionContext,
    private readonly internalObjects: InternalObjects,
    private readonly userNotifierL0: UserNotifierL0,
    private readonly userNotifierL1: UserNotifierL1,
    private readonly outFactory: OutFactory
  ) {
    // Constructor for sandbox command factory
  }

  getSandboxCommands(): NamedCommand[] {
    const sandboxCommand = new SandboxCommandGo(
      this.context,
      this.internalObjects,
      this.userNotifierL0,
      this.userNotifierL1,
      this.outFactory
    );

    return [
      new NamedCommandImpl(
        'thorg.dev.sandbox.go',
        async () => sandboxCommand.go(),
        true // isDevOnly
      ),
    ];
  }
}

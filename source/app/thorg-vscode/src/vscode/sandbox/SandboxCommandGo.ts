import { Out, OutFactory, UserNotifierL0, ValError } from '@thorg/core-shared';
import { UserNotifierL1 } from '@thorg/core';
import { InternalObjects } from '../startup/data/InternalObjects';
import vscode from 'vscode';
import { asgard, com } from '@thorg/kotlin-core-nodejs';
import PetInterfaceV2 = asgard.core.shared.sandbox.PetInterfaceV2;


class PetImpl implements PetInterfaceV2 {
  makeSound(): string {
    return 'making sound from TS';
  }
}

/**
 * Related:
 * - `Developer: Toggle Developer Tools` - is a useful command to see the console.
 * - ./doc/internal/hot_reload_watch_changes.md
 * */
export class SandboxCommandGo {
  private readonly out: Out;

  constructor(
    private readonly context: vscode.ExtensionContext,
    private readonly internalObjects: InternalObjects,
    private readonly userNotifierL0: UserNotifierL0,
    private readonly userNotifierL1: UserNotifierL1,
    private readonly outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('SandboxCommandGo');
  }

  async go() {
    this.userNotifierL1.thorgActivated(this.internalObjects.workspaceFoundResult)

  }
}

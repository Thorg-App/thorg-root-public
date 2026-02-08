import * as vscode from 'vscode';
import { NamedCommand } from '../../startup';
import { DevSubCommand } from './sub/DevSubCommand';
import { ExampleDevSubCommand } from './sub/commands/ExampleDevSubCommand';
import { AsgardQuickPickExampleDSC } from './sub/commands/AsgardQuickPickExampleDSC';
import { ShowReactViewAsTabDevSubCommand } from './sub/commands/ShowReactViewAsTabDevSubCommand';
import { ThorgServerTimingDevSubCommand } from './sub/commands/ThorgServerTimingDevSubCommand';
import { BenchmarkRoundtripDevSubCommand } from './sub/commands/BenchmarkRoundtripDevSubCommand';
import { UpdatePackageJsonCommand } from './sub/commands/packageJson/UpdatePackageJsonCommand';
import { UserNotifierL0, ThorgClientProvider } from '@thorg/core-shared';
import { ThorgTabViewProvider } from 'src/vscode/webview';
import { InfoMessageWithMarkdown } from "./sub/commands/InfoMessageWithMarkdown";
import { ThrowExceptionInCommandDSC } from "./sub/commands/ThrowExceptionInCommandDSC";
import { ClearExtensionRunStateDSC } from "./sub/commands/ClearExtensionRunStateDSC";
import { ClearAllSavedDataDSC } from "./sub/commands/ClearAllSavedDataDSC";

/**
 * [DevSubCommand](thorg://notes/ka9izjab2wfhhxfq4gxw015)
 *
 * Development command runner that provides a quick pick interface for executing
 * development subcommands without polluting package.json with individual command entries.
 *
 * @AnchorPoint("anchor_point.GxQkD82bwOpvqbOSHFyCF82k")
 */
export class RunDevSubCommand implements NamedCommand {
  private readonly devSubCommands: DevSubCommand[] = [];

  constructor(
    private readonly context: vscode.ExtensionContext,
    private readonly thorgTabViewProvider: ThorgTabViewProvider,
    private readonly userNotifierL0: UserNotifierL0,
    private readonly thorgClientProvider: ThorgClientProvider
  ) {
    this.registerDevSubCommands();
  }

  get id(): string {
    return 'thorg.dev.runDevSubCommand';
  }

  get isDevOnly(): boolean {
    return true;
  }

  async func(): Promise<void> {
    if (this.devSubCommands.length === 0) {
      vscode.window.showInformationMessage('No development subcommands are registered.');
      return;
    }

    const quickPickItems = this.devSubCommands.map((cmd) => ({
      label: cmd.uniqueName,
      description: cmd.description || 'Development command',
      command: cmd,
    }));

    const selectedItem = await vscode.window.showQuickPick(quickPickItems, {
      placeHolder: 'Select a development subcommand to execute',
    });

    if (selectedItem) {
      await selectedItem.command.func();
    }
  }

  /** @AnchorPoint("anchor_point.uGSN5BoplS3xuOBFjdhknh6J") */
  private registerDevSubCommands(): void {
    const commands: DevSubCommand[] = [
      new ExampleDevSubCommand(),
      new ThrowExceptionInCommandDSC(),
      new InfoMessageWithMarkdown(),
      new AsgardQuickPickExampleDSC(),
      // Comment this out as we arent showing panel right now
      // new ShowReactPanelDevSubCommand(this.context, this.userNotifierL0),
      // new NotifyOfThorgPanelStateDevSubCommand(this.userNotifierL0),
      new ShowReactViewAsTabDevSubCommand(this.thorgTabViewProvider, this.userNotifierL0),
      new ThorgServerTimingDevSubCommand(this.thorgClientProvider),
      new BenchmarkRoundtripDevSubCommand(this.thorgClientProvider),
      new UpdatePackageJsonCommand(),
      new ClearExtensionRunStateDSC(this.context),
      new ClearAllSavedDataDSC(this.context),
      // Future commands...
    ];
    this.devSubCommands.push(...commands);
  }
}

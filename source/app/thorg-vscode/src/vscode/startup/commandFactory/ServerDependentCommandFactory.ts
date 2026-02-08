import * as vscode from 'vscode';
import {
  AsgardQuickPickFactory,
  AsgardQuickConfirmationFactory,
  EditorActions,
  OutFactory,
  UserNotifierL0,
  EditorState,
  PredefinedTimeFilterStringUtil,
  ThorgClientProvider,
} from '@thorg/core-shared';
import { UserMessageBuilder, QuickPickLabelFormatter } from '@thorg/core';
import { VersionProvider } from '../../util';
import { ErrorProcessor } from '../../errors';
import { NamedCommand, NamedCommandImpl } from '../index';
import { ConfigManagerL1, UserMessageFactory, UserNotifierL1 } from '@thorg/core';
import { QuickSearchCommandFactory } from './serverDependent';
import { SandboxCommandFactory } from './serverDependent';
import { QuickSearchTabCompletionHandler } from '../../search';
import { RunDevSubCommand } from '../../commands/dev/RunDevSubCommand';
import { ThorgAwareEditorStateVSC } from '../../editor/EditorStateVSC';
import { CommandIdFactory } from './CommandIdFactory';
import { ThorgTabViewProvider } from '../../webview';
import {
  QuickPickFormatter,
  AsgardQuickPickFactoryVSC,
  AsgardQuickConfirmationFactoryVSC,
  VSCodeQuickInputExecutor,
} from '../../userIO';
import { InternalObjects } from '../data/InternalObjects';
import { DeregisterVaultHandler, RegisterVaultHandler } from '../../commands/vault';
import { FileOpenerVSC } from '../../editor';
import { WorkspacePathProviderVSC } from '../../workspace';
import { WaiterForKernelToSettleVSC } from '../../userIO/outputToUser/WaiterForKernelToSettleVSC';

/**
 * [ServerDependentCommandFactory](thorg://notes/xoupcu1pkmwnas740nc2l61)
 *
 * Factory for commands that require [thorgServer](thorg://notes/llcaatf4wkzm7c795znxis6)
 * to be running to be operational.
 *
 * @AnchorPoint("anchor_point.xwNunO99d7qGtQSXU9Uf5ktU")
 * */
export class ServerDependentCommandFactory {
  private readonly quickSearchCommandFactory: QuickSearchCommandFactory;
  private readonly sandboxCommandFactory: SandboxCommandFactory;
  private readonly deregisterVaultHandler: DeregisterVaultHandler;
  private readonly registerVaultHandler: RegisterVaultHandler;

  constructor(
    private readonly context: vscode.ExtensionContext,
    private readonly internalObjects: InternalObjects,
    private readonly outFactory: OutFactory,
    private readonly userNotifierL0: UserNotifierL0,
    private readonly userNotifierL1: UserNotifierL1,
    private readonly errorProcessor: ErrorProcessor,
    private readonly configurationManager: ConfigManagerL1,
    private readonly thorgClientProvider: ThorgClientProvider,
    private readonly versionProvider: VersionProvider,
    private readonly quickPickFormatter: QuickPickFormatter,
    private readonly editorActions: EditorActions,
    private readonly editorState: EditorState,
    private readonly userMessageFactory: UserMessageFactory,
    private readonly thorgAwareEditorState: ThorgAwareEditorStateVSC,
    private readonly userMessageBuilder: UserMessageBuilder,
    private readonly predefinedTimeFilterStringUtil: PredefinedTimeFilterStringUtil,
    private readonly commandIdFactory: CommandIdFactory,
    private readonly thorgTabViewProvider: ThorgTabViewProvider,
    private readonly quickSearchTabCompletionHandler: QuickSearchTabCompletionHandler
  ) {
    this.quickSearchCommandFactory = new QuickSearchCommandFactory(
      this.outFactory,
      this.errorProcessor,
      this.editorState,
      this.versionProvider,
      this.quickPickFormatter,
      this.editorActions,
      this.configurationManager,
      this.thorgClientProvider,
      this.userMessageFactory,
      this.predefinedTimeFilterStringUtil,
      this.commandIdFactory,
      this.quickSearchTabCompletionHandler,
      this.userNotifierL0
    );

    this.sandboxCommandFactory = new SandboxCommandFactory(
      this.context,
      this.internalObjects,
      this.userNotifierL0,
      this.userNotifierL1,
      this.outFactory
    );

    const asgardQuickPickFactory: AsgardQuickPickFactory = new AsgardQuickPickFactoryVSC();
    const asgardQuickConfirmationFactory: AsgardQuickConfirmationFactory =
      new AsgardQuickConfirmationFactoryVSC(asgardQuickPickFactory);

    const waiterForKernelToSettle = new WaiterForKernelToSettleVSC(
      this.thorgClientProvider,
      this.userNotifierL0,
      this.outFactory
    );

    this.deregisterVaultHandler = new DeregisterVaultHandler(
      this.thorgClientProvider,
      asgardQuickPickFactory,
      asgardQuickConfirmationFactory,
      this.userNotifierL0,
      waiterForKernelToSettle,
      this.outFactory
    );

    const quickInputExecutor = new VSCodeQuickInputExecutor(this.outFactory);
    const fileOpener = new FileOpenerVSC();
    const workspacePathProvider = new WorkspacePathProviderVSC();
    const labelFormatter = new QuickPickLabelFormatter(this.configurationManager);

    this.registerVaultHandler = new RegisterVaultHandler(
      this.thorgClientProvider,
      asgardQuickPickFactory,
      quickInputExecutor,
      this.userNotifierL0,
      fileOpener,
      workspacePathProvider,
      labelFormatter,
      waiterForKernelToSettle,
      this.outFactory
    );
  }

  getThorgServerDependentCommands(): NamedCommand[] {
    return [
      this.quickSearchCommandFactory.getQuickSearchCommands(),
      this.sandboxCommandFactory.getSandboxCommands(),
      this.getVaultCommands(),
      this.getExternalFileCommands(),
      this.getDeveloperCommands(),
    ].flat();
  }

  private getVaultCommands(): NamedCommand[] {
    return [
      new NamedCommandImpl('thorg.workspace.vault.deregister', async () =>
        this.deregisterVaultHandler.handleDeregisterVault()
      ),
      new NamedCommandImpl('thorg.workspace.vault.register', async () =>
        this.registerVaultHandler.handleRegisterVault()
      ),
    ];
  }

  private getDeveloperCommands(): NamedCommand[] {
    return [
      new RunDevSubCommand(this.context, this.thorgTabViewProvider, this.userNotifierL0, this.thorgClientProvider),
    ];
  }

  private getExternalFileCommands() {
    return [
      // Commands like find by anchor point will go here.
    ];
  }
}

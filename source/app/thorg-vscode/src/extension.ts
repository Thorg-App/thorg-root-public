// The module 'vscode' contains the VS Code extensibility API
// Import the module and reference it with the alias vscode in your code below
import * as vscode from 'vscode';
import {
  Initializer,
  OutputChannelLogSink,
  performWorkspaceGateCheck,
  showWorkspaceNotRecognizedMessage,
} from './vscode';
import { HomeDirectory, HomeDirectoryImpl, WorkspaceFoundResult, ExtensionRunManager } from '@thorg/core';
import { ExtensionRunManagerVSC } from './vscode/startup/ExtensionRunInfo';
import {
  ThorgActivationStartMillis,
  ClientLogOrigin,
  LogEntryFactory,
  Out,
  ValError,
  Val,
  ValType,
  OutGeneral,
  ConfigBasedLogLevelProvider,
  LogLevelProvider,
} from '@thorg/core-shared';
import { PreInitOutFactory } from './vscode/logging/factory/PreInitOutFactory/PreInitOutFactory';

import { AdvancedConfigDataReaderVSC } from './vscode/config/AdvancedConfigDataReaderVSC';
import { PreInitializerServerIndependentCommandFactory } from './vscode/startup/commandFactory';
import { PendingWalkthroughFlagManager } from './vscode/startup/walkthrough';

let initializer: Initializer | null = null;

const VSC_OUTPUT_CHANNEL_NAME = 'Thorg';
let outputChannelLogSinkInstance: OutputChannelLogSink | null = null;
let preInitOutFactory: PreInitOutFactory | null = null;
/**
 * Your extension is activated the very first time the command is executed,
 * or according to "activationEvents" in package.json.
 *
 * For example, "activationEvents": ["*"], will attempt to eagerly activate
 * the extension. (This is what Dendron does).
 * */
export async function activate(context: vscode.ExtensionContext) {
  const thorgActivationStartMillis = Date.now() as ThorgActivationStartMillis;

  const thorgOutputChannel = vscode.window.createOutputChannel(VSC_OUTPUT_CHANNEL_NAME);
  outputChannelLogSinkInstance = new OutputChannelLogSink(thorgOutputChannel);
  const logEntryFactory = new LogEntryFactory(ClientLogOrigin.MAIN_VSC);

  // Read advanced config to get log level early
  const advancedConfigReader = new AdvancedConfigDataReaderVSC();
  const advancedConfigData = await advancedConfigReader.readUnchecked();
  const logLevelProvider = new ConfigBasedLogLevelProvider(advancedConfigData.logLevel);

  /**
   *  [Logging with Output Channel](thorg://notes/bq68yycbjsaryfp4iaa3t45)
   *  */
  const outChannelOnly = new OutGeneral(
    'ThorgExtensionActivation',
    outputChannelLogSinkInstance,
    logLevelProvider,
    logEntryFactory
  );

  try {
    outChannelOnly.debugNoWaiting('activation_creating_pre_init_out_factory');
    const homeDirectory = HomeDirectoryImpl.realHomeDir();
    preInitOutFactory = await PreInitOutFactory.create(
      homeDirectory.thorgHomeDirectory.notUnderScmDirectory.logs,
      outputChannelLogSinkInstance,
      logLevelProvider,
      logEntryFactory
    );

    const out = preInitOutFactory.getOutForClass('ThorgExtensionActivation');

    out.infoNoWaiting('Starting thorg.');

    // Create pending walkthrough flag manager early (before gate check)
    // so it's available for pre-init commands and can persist state across reload
    const pendingWalkthroughFlagManager = new PendingWalkthroughFlagManager(context.workspaceState);

    // Register pre-initializer commands early so they are available
    // even when the gate check fails
    out.debugNoWaiting('activation_registering_pre_init_commands');
    const preInitFactory = new PreInitializerServerIndependentCommandFactory(
      preInitOutFactory,
      pendingWalkthroughFlagManager
    );
    preInitFactory.getPreInitializerCommands().forEach((namedCommand) => {
      out.debugNoWaiting('activation_registering_command', new Val(namedCommand.id, ValType.COMMAND_ID));
      context.subscriptions.push(
        vscode.commands.registerCommand(namedCommand.id, async () => {
          out.debugNoWaiting('pre_init_command_invoked', new Val(namedCommand.id, ValType.COMMAND_ID));
          try {
            await namedCommand.func();
          } catch (error) {
            const errorMessage = error instanceof Error ? error.message : String(error);
            out.errorNoWaiting(
              'pre_init_command_error',
              new Val(namedCommand.id, ValType.COMMAND_ID),
              new ValError(error instanceof Error ? error : new Error(errorMessage))
            );
            await vscode.window.showErrorMessage(
              `Command "${namedCommand.id}" failed: ${errorMessage}`
            );
          }
        })
      );
    });

    // Gate check: verify start directory is a recognized Thorg workspace
    // Only checks the first/top-level workspace folder (index 0), NOT walking up hierarchy
    out.debugNoWaiting('activation_performing_gate_check');
    const gateCheckResult = await performWorkspaceGateCheck(out, preInitOutFactory);
    if (!gateCheckResult.passed) {
      out.infoNoWaiting(
        'workspace_gate_check_failed',
        new Val(gateCheckResult.checkedDirectory ?? 'none', ValType.PATH_STR, 'checked_directory')
      );

      showWorkspaceNotRecognizedMessage();
      return false;
    }

    // Create WorkspaceFoundResult directly from gate check result
    const workspaceFoundResult: WorkspaceFoundResult = {
      isFound: true,
      workspaceDirectory: gateCheckResult.workspaceDirectory,
      blurb: `Workspace found at '${gateCheckResult.workspaceDirectory.path.path}'.`,
      startPath: gateCheckResult.startPath,
    };

    out.infoNoWaiting(
      'Found workspace.',
      new Val(workspaceFoundResult.workspaceDirectory.path, ValType.FILE_PATH, 'workspace_path')
    );

    const extensionRunManager = new ExtensionRunManagerVSC(context);

    await activateImpl(
      workspaceFoundResult,
      homeDirectory,
      outputChannelLogSinkInstance,
      out,
      context,
      thorgActivationStartMillis,
      logLevelProvider,
      logEntryFactory,
      extensionRunManager,
      pendingWalkthroughFlagManager
    );

    return true;
  } catch (err: any) {
    // Fallback error handling if Out is not available
    await outChannelOnly.error('Failed to activate thorg extension', new ValError(err));

    vscode.window.showErrorMessage(`Thorg extension activation failed. Error: ${err.message}`);

    return false;
  }
}

async function activateImpl(
  workspaceFoundResult: WorkspaceFoundResult,
  homeDirectory: HomeDirectory,
  outputChannelLogSink: OutputChannelLogSink,
  out: Out,
  context: vscode.ExtensionContext,
  thorgActivationStartMillis: ThorgActivationStartMillis,
  logLevelProvider: LogLevelProvider,
  logEntryFactory: LogEntryFactory,
  extensionRunManager: ExtensionRunManager,
  pendingWalkthroughFlagManager: PendingWalkthroughFlagManager
) {
  await initialize(
    context,
    workspaceFoundResult,
    homeDirectory,
    outputChannelLogSink,
    thorgActivationStartMillis,
    logLevelProvider,
    logEntryFactory,
    extensionRunManager,
    pendingWalkthroughFlagManager
  );
}

async function initialize(
  context: vscode.ExtensionContext,
  workspaceFoundResult: WorkspaceFoundResult,
  homeDirectory: HomeDirectory,
  outputChannelLogSink: OutputChannelLogSink,
  thorgActivationStartMillis: ThorgActivationStartMillis,
  logLevelProvider: LogLevelProvider,
  logEntryFactory: LogEntryFactory,
  extensionRunManager: ExtensionRunManager,
  pendingWalkthroughFlagManager: PendingWalkthroughFlagManager
): Promise<void> {
  initializer = await Initializer.create(
    context,
    workspaceFoundResult,
    outputChannelLogSink,
    homeDirectory.thorgHomeDirectory,
    thorgActivationStartMillis,
    logLevelProvider,
    logEntryFactory,
    extensionRunManager,
    pendingWalkthroughFlagManager
  );

  await initializer.initialize();
}

// This method is called when your extension is deactivated
export async function deactivate() {
  if (initializer) {
    await initializer.deactivate();
  }

  if (preInitOutFactory) {
    await preInitOutFactory.dispose();
  }

  if (outputChannelLogSinkInstance) {
    await outputChannelLogSinkInstance.dispose();
  }
}


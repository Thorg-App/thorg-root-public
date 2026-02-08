import * as vscode from 'vscode';
import {
  CombinedLogsCollector, CombinedLogsCollectorFactory,
  ConfigBasedServerRuntimeProvider,
  ConfigManagerL1,
  DefaultProcessStarter,
  EulaAcceptanceFlowRunner,
  EulaVersionProviderFromFile,
  ExtensionRunManager,

  HomeThorgDirectory,
  HomeThorgDirectoryImpl,
  InitialSetupFlowResult,
  InitialSetupFlowRunner,
  InitSetupDataQuickValidatedStoreImpl,
  JavaPathFromUserValidator,
  JavaSetupFlow,
  JavaSetupFlowGetFromUser,
  JavaSetupFlowInstallation,
  JavaVersionCheckerL0,
  NoteIdFinder,
  NoteIdFinderImpl,
  NotUnderSCMHomeDirectory,
  PathFinder,
  ProcessStarter,
  StartupSetupConfigNoDefaults,
  StartupSetupConfigNoDefaultsStore,
  ThorgConfigProviderImpl,
  ThorgServerLifecycleManager,
  ThorgServerLifecycleManagerImpl,
  ThorgServerStarter,
  UserMessageBuilder,
  UserMessageFactory,
  UserNotifierL1,
  VisualPreferencesConfigDataReader,
  WorkspaceFoundResult,
} from '@thorg/core';
import {
  ThorgActivationStartMillis,
  DirectoryMonitoringHealthResponse,
  EditorActions,
  EditorState,
  ensure,
  LogEntryFactory,
  LogLevelProvider,
  Out,
  OutFactory,
  PredefinedTimeFilterStringUtil,
  queueMacrotask,
  StatusBar,
  ThorgClientFactory,
  ThorgClientProvider,
  ThorgClientProviderImpl,
  UserNotifierL0,
  Val,
  ValError,
  ValType,
  verify,
} from '@thorg/core-shared';
import { ErrorProcessor } from '../errors';
import { AsgardEnvironment, VersionProvider, WindowUtil, WindowUtilImpl } from '../util';
import {
  CommandRegistrationHandler,
  ServerDependentCommandWrapper,
  ServerDependentCommandFactory,
  StartupSetupConfigNoDefaultsStoreVSC,
} from '.';
import { OutputChannelLogSink, MainOutFactory } from '../logging';
import { QuickSearchTabCompletionHandler, WikiLinkCompletionProvider } from '../search';
import { PathFinderVSC } from '../file/path/PathFinderVSC';
import { CommandIdFactory, ServerIndependentCommandFactory } from './commandFactory';
import { EditorActionsVSC } from '../editor';
import {
  ActiveEditorInteractionListener,
  ActiveMarkdownNativeEditorChangeListener,
  FocusNoteChangeHandlerSendToServer,
  FocusNoteChangeListener,
  FocusWindowChangeListener,
  SendToServerMarkdownNativeEditorChangeHandler,
} from '../listener';
import { EditorStateVSC, ThorgAwareEditorStateVSC } from '../editor/EditorStateVSC';
import { VSCodeGitUtil, VSCodeGitUtilImpl } from '../util/git';
import { ThorgTabViewProvider } from '../webview';
import {
  EulaAcceptanceManagerVSC,
  EulaPresenterVSC,
  EulaAcceptancePromptVSC,
  QuickPickFormatter,
  StatusBarVSC,
  UserNotifierVSC,
  VSProgressExecutorFactory,
} from '../userIO';
import { InternalObjects } from './data';
import { VSCodeQuickInputExecutor } from '../userIO/inputFromUser/QuickInput';
import { InitSetupDataFromUserCollectorImpl } from './initialSetupWizard/runner/InitSetupDataFromUserCollectorImpl';
import { VisitHistoryConfigDataReaderVSC } from '../visitHistory/VisitHistoryConfigDataReaderVSC';
import {
  NotifyServerFocusWindowChangeHandler
} from '../listener/FocusWindowChangeListener/FocusWindowChangeHandler/impl/NotifyServerFocusWindowChangeHandler/NotifyServerFocusWindowChangeHandler';
import {
  VisualPreferencesConfigDataReaderVSC
} from './configuration/VisualPreferencesConfigData/VisualPreferencesConfigDataReaderVSC';
import {
  StartupSetupConfigWithDefaultsReaderVSC
} from './impl/StartupSetupConfigWithDefaultsReaderVSC/StartupSetupConfigNoDefaultsStoreVSC';
import { AdvancedConfigDataReaderVSC } from '../config/AdvancedConfigDataReaderVSC';
import {
  ErrorLogsGetter,
  ErrorLogsGetterImpl
} from "@thorg/core";
import { ErrorReportPresenter, ErrorReportPresenterVSC } from "../userIO/outputToUser/errors/ErrorReportPresenter";
import { ErrorReportFormatterVSC } from "../userIO/outputToUser/errors/ErrorReportFormatter";
import { PendingWalkthroughFlagManager } from './walkthrough';

export class Initializer {
  private readonly context: vscode.ExtensionContext;
  private readonly asgardEnvironment: AsgardEnvironment;
  private readonly processStarter: ProcessStarter;
  private readonly errorProcessor: ErrorProcessor;
  private readonly userNotifierL0: UserNotifierL0;
  private readonly userNotifierL1: UserNotifierL1;
  private readonly vscodeGitUtil: VSCodeGitUtil;
  private readonly versionProvider: VersionProvider;

  private readonly quickPickFormatter: QuickPickFormatter;
  private readonly editorActions: EditorActions;
  private readonly editorState: EditorState;
  private readonly javaVersionCheckerL0: JavaVersionCheckerL0;
  private readonly userMessageBuilder: UserMessageBuilder;
  private readonly userMessageFactory: UserMessageFactory;
  private readonly configManagerL1: ConfigManagerL1;
  private readonly out: Out;
  private thorgServerLifecycleManager: ThorgServerLifecycleManager | null = null;
  private readonly pathFinder: PathFinder;
  private readonly statusBar: StatusBar;
  private readonly thorgClientProvider: ThorgClientProvider;
  private readonly commandRegistrationHandler: CommandRegistrationHandler;
  private readonly windowUtil: WindowUtil = new WindowUtilImpl();
  private focusNoteChangeListener: FocusNoteChangeListener | null = null;
  private focusWindowChangeListener: FocusWindowChangeListener | null = null;
  private activeEditorInteractionListener: ActiveEditorInteractionListener | null = null;
  private activeMarkdownNativeEditorChangeListener: ActiveMarkdownNativeEditorChangeListener | null = null;
  private quickSearchTabCompletionHandler: QuickSearchTabCompletionHandler | null = null;
  private readonly homeThorgDirectory: HomeThorgDirectory;
  private readonly notUnderSCMHomeDirectory: NotUnderSCMHomeDirectory;
  private readonly internalObjects: InternalObjects;

  private readonly visualPreferencesStore: VisualPreferencesConfigDataReader;
  private readonly StartupSetupConfigNoDefaultsStore: StartupSetupConfigNoDefaultsStore;
  private readonly initialSetupFlowRunner: InitialSetupFlowRunner;
  private readonly eulaAcceptanceFlowRunner: EulaAcceptanceFlowRunner;
  private readonly thorgActivationStartMillis: ThorgActivationStartMillis;
  private readonly combinedLogsCollector: CombinedLogsCollector;
  private readonly errorLogsGetter: ErrorLogsGetter;
  private readonly errorReportPresenter: ErrorReportPresenter;
  private readonly extensionRunManager: ExtensionRunManager;
  private readonly pendingWalkthroughFlagManager: PendingWalkthroughFlagManager;

  /** Session-level guard to prevent opening walkthrough twice in one session */
  private walkthroughOpenedThisSession = false;

  static async create(
    context: vscode.ExtensionContext,
    workspaceFoundResult: WorkspaceFoundResult,
    outputChannelLogSink: OutputChannelLogSink,
    homeThorgDirectory: HomeThorgDirectory,
    thorgActivationStartMillis: ThorgActivationStartMillis,
    logLevelProvider: LogLevelProvider,
    logEntryFactory: LogEntryFactory,
    extensionRunManager: ExtensionRunManager,
    pendingWalkthroughFlagManager: PendingWalkthroughFlagManager
  ) {
    const outFactory = await MainOutFactory.create(
      outputChannelLogSink,
      workspaceFoundResult.workspaceDirectory.thorgDir.tmpDir.logs,
      logLevelProvider,
      logEntryFactory
    );

    return new Initializer(
      context,
      workspaceFoundResult,
      outFactory,
      outputChannelLogSink,
      homeThorgDirectory,
      thorgActivationStartMillis,
      logLevelProvider,
      logEntryFactory,
      extensionRunManager,
      pendingWalkthroughFlagManager
    );
  }

  private constructor(
    context: vscode.ExtensionContext,
    private readonly workspaceFoundResult: WorkspaceFoundResult,
    private readonly outFactory: MainOutFactory,
    outputChannelLogSink: OutputChannelLogSink,
    homeThorgDirectory: HomeThorgDirectory,
    thorgActivationStartMillis: ThorgActivationStartMillis,
    logLevelProvider: LogLevelProvider,
    logEntryFactory: LogEntryFactory,
    extensionRunManager: ExtensionRunManager,
    pendingWalkthroughFlagManager: PendingWalkthroughFlagManager
  ) {
    this.extensionRunManager = extensionRunManager;
    this.pendingWalkthroughFlagManager = pendingWalkthroughFlagManager;
    // Initialize context early as it's needed by other initializations
    this.context = context;
    this.thorgActivationStartMillis = thorgActivationStartMillis;
    this.asgardEnvironment = new AsgardEnvironment(context);

    this.statusBar = new StatusBarVSC(this.outFactory);
    this.userNotifierL0 = new UserNotifierVSC(this.outFactory);
    this.processStarter = new DefaultProcessStarter(this.outFactory);

    this.userMessageBuilder = new UserMessageBuilder();
    this.userMessageFactory = new UserMessageFactory(this.userMessageBuilder);
    this.userNotifierL1 = new UserNotifierL1(
      this.userMessageFactory,
      this.userNotifierL0,
      this.statusBar,
      this.outFactory
    );

    this.thorgClientProvider = new ThorgClientProviderImpl();

    this.errorProcessor = new ErrorProcessor(this.userNotifierL0, this.outFactory);

    this.javaVersionCheckerL0 = new JavaVersionCheckerL0(this.processStarter);

    this.homeThorgDirectory = homeThorgDirectory;
    this.StartupSetupConfigNoDefaultsStore = new StartupSetupConfigNoDefaultsStoreVSC();
    this.visualPreferencesStore = new VisualPreferencesConfigDataReaderVSC();

    this.combinedLogsCollector = CombinedLogsCollectorFactory.create(
      this.homeThorgDirectory.notUnderScmDirectory.logs,
      this.workspaceFoundResult.workspaceDirectory.thorgDir.tmpDir.logs,
      this.outFactory
    )
    this.errorLogsGetter = new ErrorLogsGetterImpl(this.combinedLogsCollector)
    // Note: versionProvider is initialized later in constructor, but ErrorReportPresenterVSC
    // only uses it when generating reports, not during construction
    this.versionProvider = new VersionProvider(this.context);
    this.errorReportPresenter = new ErrorReportPresenterVSC(
      this.errorLogsGetter,
      this.thorgActivationStartMillis,
      homeThorgDirectory.notUnderScmDirectory.generatedReports.errorReports,
      this.versionProvider,
      new ErrorReportFormatterVSC(outFactory)
    )

    this.initialSetupFlowRunner = new InitialSetupFlowRunner(
      this.StartupSetupConfigNoDefaultsStore,
      new InitSetupDataQuickValidatedStoreImpl(this.StartupSetupConfigNoDefaultsStore, this.userNotifierL1),
      new JavaSetupFlow(
        new JavaSetupFlowInstallation(
          new VSProgressExecutorFactory(this.outFactory).createNotification(),
          this.homeThorgDirectory,
          this.outFactory
        ),
        new JavaSetupFlowGetFromUser(
          this.statusBar,
          new JavaPathFromUserValidator(this.javaVersionCheckerL0),
          new VSCodeQuickInputExecutor(this.outFactory)
        ),
        this.userNotifierL1
      ),
      new InitSetupDataFromUserCollectorImpl(this.outFactory),
      this.userNotifierL0,
      this.userNotifierL1,
      this.outFactory
    );

    this.notUnderSCMHomeDirectory = homeThorgDirectory.notUnderScmDirectory;

    // Initialize PathFinder early as it's needed by EULA flow
    this.pathFinder = new PathFinderVSC(context);

    // Initialize EULA acceptance flow runner
    this.eulaAcceptanceFlowRunner = new EulaAcceptanceFlowRunner(
      new EulaAcceptanceManagerVSC(context),
      new EulaVersionProviderFromFile(this.pathFinder, this.outFactory),
      new EulaPresenterVSC(this.pathFinder, this.outFactory),
      new EulaAcceptancePromptVSC(this.outFactory),
      this.userNotifierL0,
      this.outFactory
    );

    this.vscodeGitUtil = new VSCodeGitUtilImpl();

    this.configManagerL1 = new ConfigManagerL1(this.visualPreferencesStore);

    this.commandRegistrationHandler = new CommandRegistrationHandler(this.context, this.errorProcessor);
    this.out = this.outFactory.getOutForClass('Initializer');
    this.editorActions = new EditorActionsVSC(this.outFactory);
    this.quickPickFormatter = new QuickPickFormatter(this.outFactory);
    this.editorState = new EditorStateVSC();

    this.internalObjects = new InternalObjects(
      this.workspaceFoundResult,
      this.javaVersionCheckerL0,
      this.statusBar,
      this.processStarter,
      this.StartupSetupConfigNoDefaultsStore,
      this.thorgClientProvider
    );
  }

  public async initialize(): Promise<boolean> {
    this.statusBar.showStatusBarMessage('Starting Thorg...');

    // Step 1: EULA Acceptance Flow
    // We want the user to accept the EULA before we start potentially
    // downloading a JVM as part of our initial setup flow
    const eulaFlowResult = await this.eulaAcceptanceFlowRunner.performEulaAcceptanceIfNeeded();
    if (!eulaFlowResult.isAccepted) {
      this.out.infoNoWaiting('EULA was not accepted, stopping initialization.');
      this.userNotifierL1.eulaRejected();
      return false;
    }

    // Step 2: Initial Setup Flow
    const initialSetupFlowResult = await this.initialSetupFlowRunner.performInitialSetupIfNeeded();
    if (!initialSetupFlowResult.isReadyForStartup) {
      this.out.infoNoWaiting('Initial setup flow did not complete, stopping initialization.');
      return false;
    }

    // Step 3: Register Commands and Continue
    this.registerCommands();

    // Step 3.5: Open walkthrough if pending from workspace init
    // This must be called BEFORE the first-run check to prevent double-opening
    await this.openWalkthroughIfPendingFromInit();

    // Step 4: Open walkthrough on first run (non-blocking)
    await this.openWalkthroughOnFirstRunIfNeeded();

    this.scheduleLongPollServerActivation(initialSetupFlowResult);

    return true;
  }

  /**
   * Opens the Getting Started walkthrough if a pending flag was set during
   * workspace initialization (before the reload).
   *
   * This is called AFTER commands are registered so the walkthrough command
   * is available. The flag is consumed atomically to prevent repeated openings.
   *
   * @AnchorPoint("anchor_point.walkthrough.openIfPendingFromInit")
   */
  private async openWalkthroughIfPendingFromInit(): Promise<void> {
    try {
      if (await this.pendingWalkthroughFlagManager.consumeFlag()) {
        this.out.infoNoWaiting('pending_walkthrough_from_init_detected_opening');
        await vscode.commands.executeCommand('thorg.walkthrough.open');
        this.walkthroughOpenedThisSession = true;
      }
    } catch (err: unknown) {
      // Non-critical - log and continue
      this.out.warnNoWaiting('pending_walkthrough_check_failed', new ValError(err));
    }
  }

  /**
   * Opens the Getting Started walkthrough on first run of the extension.
   *
   * This is called AFTER commands are registered so the walkthrough command
   * is available, but BEFORE server initialization. The walkthrough is
   * educational and doesn't require the server.
   *
   * Skips if walkthrough was already opened this session (e.g., from init pending flag).
   *
   * @AnchorPoint("anchor_point.walkthrough.openOnFirstRun")
   */
  private async openWalkthroughOnFirstRunIfNeeded(): Promise<void> {
    // Skip if walkthrough was already opened this session
    if (this.walkthroughOpenedThisSession) {
      return;
    }

    try {
      const runInfo = await this.extensionRunManager.getInfo();
      if (runInfo.isFirstRun) {
        this.out.infoNoWaiting('first_run_detected_opening_walkthrough');
        await vscode.commands.executeCommand('thorg.walkthrough.open');
        this.walkthroughOpenedThisSession = true;
        await this.extensionRunManager.markAsRun();
      }
    } catch (err: unknown) {
      // Log error but don't block activation - walkthrough is non-critical
      this.out.warnNoWaiting('walkthrough_open_on_first_run_failed', new ValError(err));
    }
  }

  /**
   * This command will perform the activation of the server WITHOUT blocking the caller.
   * Errors during activation are logged but do not propagate to the caller.
   * */
  private scheduleLongPollServerActivation(initialSetupFlowResult: InitialSetupFlowResult) {
    queueMacrotask(async () => {
      try {
        await vscode.window.withProgress(
          {
            location: vscode.ProgressLocation.Notification,
            title: 'Initializing Thorg Extension...',
            cancellable: false,
          },
          async (progress) => {
            progress.report({message: ''});
            return await this.setupClient(ensure(initialSetupFlowResult.initialSetupData));
          }
        );
      } catch (err: unknown) {
        this.out.errorNoWaiting('activation-failed', new ValError(err));

        await this.errorReportPresenter.displayErrorsInPreviewSinceStart()
      }
    });
  }

  private registerCommands() {
    // Register Independent commands first.
    this.registerServerIndependentCommands();

    // Now let's try to connect to the Thorg server, and register
    // commands that depend on it.
    this.registerServerDependentCommands();
  }

  private async setupClient(startupSetupConfigNoDefaults: StartupSetupConfigNoDefaults) {
    if (!(await this.ensureServerIsReadyOrNotify(startupSetupConfigNoDefaults, this.workspaceFoundResult))) {
      return false;
    }

    const client = this.getClientOrThrow();
    this.thorgClientProvider.setServerClient(client);

    this.onServerActivated();

    return true;
  }

  private onServerActivated() {
    this.notifyUserOfActivation(this.workspaceFoundResult);

    // Schedule directory monitoring health check to run AFTER activation.
    // We run this after activation (not before) because:
    // 1. Don't slow down initialization - health check is non-critical
    // 2. Server must start monitoring BEFORE we can verify it works
    // 3. Better UX - user sees "Thorg is ready" quickly, then gets warning if needed
    this.scheduleDirectoryMonitoringHealthCheck();
  }

  /**
   * Schedules directory monitoring health check to run asynchronously.
   *
   * This method queues the health check as a macrotask to avoid blocking
   * the server activation flow. The health check verifies that file system
   * watching is functioning correctly.
   *
   * Errors during health check are logged but do not propagate to caller.
   */
  private scheduleDirectoryMonitoringHealthCheck(): void {
    queueMacrotask(async () => {
      try {
        await this.performDirectoryMonitoringHealthCheck();
      } catch (err: unknown) {
        // Network errors or unexpected failures - log but don't alarm user
        // The health check will run again on next activation
        this.out.warnNoWaiting(
          'directory-monitoring-health-check-failed-unexpectedly',
          new ValError(err)
        );
      }
    });
  }

  /**
   * Performs the directory monitoring health check.
   *
   * Calls the server health check endpoint and processes the result.
   * If the health check fails (passed=false), shows a warning to the user
   * with the server-provided message.
   */
  private async performDirectoryMonitoringHealthCheck(): Promise<void> {
    const client = this.getClientOrThrow();
    const response = await client.checkDirectoryMonitoring();

    this.out.infoNoWaiting(
      'directory-monitoring-health-check-completed',
      new Val('directory-monitoring', ValType.DIR_MONITORING_HEALTH_TYPE, 'check_type'),
      new Val(response.passed, ValType.DIR_MONITORING_HEALTH_PASSED, 'passed')
    );

    this.handleDirectoryMonitoringHealthCheckResult(response);
  }

  /**
   * Handles the result of the directory monitoring health check.
   *
   * If the check failed (passed=false), logs a warning and shows the
   * server-provided message to the user. The message is already formatted
   * in markdown and includes OS-specific guidance.
   *
   * If the check passed, no action is taken - monitoring is healthy.
   *
   * @param response The health check response from the server
   */
  private handleDirectoryMonitoringHealthCheckResult(
    response: DirectoryMonitoringHealthResponse
  ): void {
    if (!response.passed) {
      // Health check detected an issue - notify user
      this.out.warnNoWaiting(
        'directory-monitoring-health-check-failed',
        new Val(response.message, ValType.DIR_MONITORING_HEALTH_MESSAGE, 'message')
      );

      this.userNotifierL0.showWarningMessageRaw(response.message);
    }
    // If passed, no action needed - monitoring is healthy
  }

  private registerServerDependentCommands() {
    const noteIdFinder: NoteIdFinder = new NoteIdFinderImpl(this.thorgClientProvider);

    const thorgAwareEditorState = new ThorgAwareEditorStateVSC(
      this.editorState,
      this.thorgClientProvider,
      this.userMessageBuilder,
      noteIdFinder
    );

    const predefinedTimeFilterStringUtil = new PredefinedTimeFilterStringUtil();
    const commandIdFactory: CommandIdFactory = new CommandIdFactory(predefinedTimeFilterStringUtil);

    // Initialize focus note change listener
    this.focusNoteChangeListener = new FocusNoteChangeListener(this.editorState, this.outFactory);

    this.focusNoteChangeListener.registerHandler(
      new FocusNoteChangeHandlerSendToServer(this.thorgClientProvider, this.outFactory)
    );

    // Initialize focus window change listener
    this.focusWindowChangeListener = new FocusWindowChangeListener(
      this.editorState,
      new NotifyServerFocusWindowChangeHandler(this.thorgClientProvider, this.outFactory),
      this.outFactory
    );

    const thorgTabViewProvider = new ThorgTabViewProvider(
      this.context.extensionUri,
      this.outFactory,
      this.outFactory.getLogSink(),
      this.thorgClientProvider,
      this.windowUtil,
    );

    // Initialize tab completion handler
    this.quickSearchTabCompletionHandler = new QuickSearchTabCompletionHandler(
      this.context,
      this.outFactory
    );

    const commandFactory = new ServerDependentCommandFactory(
      this.context,
      this.internalObjects,
      this.outFactory,
      this.userNotifierL0,
      this.userNotifierL1,
      this.errorProcessor,
      this.configManagerL1,
      this.thorgClientProvider,
      this.versionProvider,
      this.quickPickFormatter,
      this.editorActions,
      this.editorState,
      this.userMessageFactory,
      thorgAwareEditorState,
      this.userMessageBuilder,
      predefinedTimeFilterStringUtil,
      commandIdFactory,
      thorgTabViewProvider,
      this.quickSearchTabCompletionHandler
    );

    commandFactory
      .getThorgServerDependentCommands()
      .map((cmd) => {
        return new ServerDependentCommandWrapper(cmd, this.thorgClientProvider, this.userNotifierL1);
      })
      .forEach((cmd) => this.commandRegistrationHandler.register(cmd));

    // Initialize note interaction listener
    this.activeEditorInteractionListener = new ActiveEditorInteractionListener(this.thorgClientProvider, this.outFactory);

    // Initialize native markdown editor change listener
    this.activeMarkdownNativeEditorChangeListener = new ActiveMarkdownNativeEditorChangeListener(
      new SendToServerMarkdownNativeEditorChangeHandler(this.thorgClientProvider, this.outFactory),
      this.outFactory
    );

    // Register wiki-link completion provider for markdown files
    this.registerWikiLinkCompletionProvider();
  }

  /**
   * Registers the wiki-link auto-completion provider for markdown files.
   *
   * Trigger character is `[` to enable auto-popup after typing `[[`.
   * CTRL+space always works regardless of trigger character.
   */
  private registerWikiLinkCompletionProvider(): void {
    const wikiLinkProvider = new WikiLinkCompletionProvider(
      this.thorgClientProvider,
      this.outFactory
    );

    this.context.subscriptions.push(
      vscode.languages.registerCompletionItemProvider(
        { language: 'markdown', scheme: 'file' },
        wikiLinkProvider,
        '[' // Trigger character
      )
    );

    this.out.debugNoWaiting('wiki_link_completion_provider_registered');
  }

  /** THis method can be called only after we made sure that server is ready. */
  private getClientOrThrow() {
    if (!this.thorgServerLifecycleManager) {
      throw new Error('ThorgServerLifecycleManager not initialized. Call initialize() first.');
    }

    return this.thorgServerLifecycleManager.getClientOrThrow();
  }

  public getOutFactory(): OutFactory {
    return this.outFactory;
  }

  private notifyUserOfActivation(workspaceFoundResult: WorkspaceFoundResult) {
    this.userNotifierL1.thorgActivated(workspaceFoundResult);
  }

  private async ensureServerIsReadyOrNotify(
    startupSetupConfigNoDefaults: StartupSetupConfigNoDefaults,
    workspaceFoundResult: WorkspaceFoundResult
  ): Promise<boolean> {
    try {
      const [visitHistoryConfigData, startupSetupConfigWithDefaults, advancedConfigData] = await Promise.all([
        new VisitHistoryConfigDataReaderVSC().readUnchecked(),
        new StartupSetupConfigWithDefaultsReaderVSC().readUnchecked(),
        new AdvancedConfigDataReaderVSC().readUnchecked(),
      ]);

      const serverRuntimeProvider = new ConfigBasedServerRuntimeProvider(
        startupSetupConfigNoDefaults,
        startupSetupConfigWithDefaults
      );

      const thorgConfigProvider = new ThorgConfigProviderImpl(
        workspaceFoundResult.workspaceDirectory.path.path,
        startupSetupConfigNoDefaults,
        visitHistoryConfigData,
        advancedConfigData
      );

      this.thorgServerLifecycleManager = await ThorgServerLifecycleManagerImpl.create(
        new ThorgServerStarter(this.outFactory, this.userNotifierL0, this.processStarter),
        new ThorgClientFactory(this.outFactory),
        serverRuntimeProvider,
        thorgConfigProvider,
        workspaceFoundResult.workspaceDirectory,
        this.pathFinder,
        this.userNotifierL0,
        this.statusBar,
        this.outFactory
      );
      this.statusBar.showStatusBarMessage('Making sure Thorg server is ready...');
      const stampBeforeServerActivation = Date.now();

      await this.thorgServerLifecycleManager.ensureServerReady();

      const end = Date.now();

      this.statusBar.showStatusBarMessage(
        `Thorg is ready took ${this.formatDurationAsSeconds(stampBeforeServerActivation, end)} for server, ${this.formatDurationAsSeconds(this.thorgActivationStartMillis, end)} total.`
      );

      return true;
    } catch (e) {
      this.out.errorNoWaiting('Failed to ensure Thorg server is ready.', new ValError(e));

      this.statusBar.showStatusBarMessage('Failed to connect to Thorg Server.');
      this.userNotifierL1.failedToConnectToServer(e);

      await this.errorReportPresenter.displayErrorsInPreviewSinceStart()

      return false;
    }
  }

  formatDurationAsSeconds(start: number, end: number) {
    verify(end >= start);

    return `${((end - start) / 1000).toFixed(1)} seconds`;
  }

  async deactivate(): Promise<void> {
    this.out.infoNoWaiting("initializer.deactivate-started");

    if (this.focusNoteChangeListener) {
      this.focusNoteChangeListener.dispose();
      this.focusNoteChangeListener = null;
    }

    if (this.focusWindowChangeListener) {
      this.focusWindowChangeListener.dispose();
      this.focusWindowChangeListener = null;
    }

    if (this.activeEditorInteractionListener) {
      this.activeEditorInteractionListener.dispose();
      this.activeEditorInteractionListener = null;
    }

    if (this.activeMarkdownNativeEditorChangeListener) {
      this.activeMarkdownNativeEditorChangeListener.dispose();
      this.activeMarkdownNativeEditorChangeListener = null;
    }

    if (this.quickSearchTabCompletionHandler) {
      this.quickSearchTabCompletionHandler = null;
    }

    if (this.thorgServerLifecycleManager) {
      await this.thorgServerLifecycleManager.shutdownServer();
    }

    this.out.infoNoWaiting("initializer.deactivate-completed");
  }

  private registerServerIndependentCommands() {
    new ServerIndependentCommandFactory(
      this.context,
      this.outFactory,
      this.statusBar,
      this.userNotifierL1,
      this.vscodeGitUtil,
      this.combinedLogsCollector,
      this.notUnderSCMHomeDirectory,
      this.versionProvider,
      this.thorgActivationStartMillis
    )
      .getThorgServerIndependentCommands()
      .forEach((namedCommand) => this.commandRegistrationHandler.register(namedCommand));

    this.statusBar.showStatusBarMessage('Server independent commands are ready.');
  }
}

import {
  delay,
  Out,
  OutFactory,
  PingResponse,
  StatusBar,
  ThorgBaseError,
  ThorgClientFactory,
  ThorgErrorOptions,
  ThorgServerClient,
  UserNotifierL0,
  Val,
  ValError,
  ValType,
  value,
} from '@thorg/core-shared';
import { DirectoryWorkspace, PathFinder } from '../../../file';
import { ThorgServerProcess, ThorgServerStarter, ThorgServerStarterOptions } from '../../ThorgServerStarter';
import { ServerRuntimeProvider } from '../../ServerRuntimeProvider';
import { ThorgServerLifecycleManager } from '../ThorgServerLifecycleManager';
import { ThorgConfigProvider } from '../../../config/ThorgConfigProvider/ThorgConfigProvider';
import { NetworkUtil } from '../../../../asgard/network/NetworkUtil';
import { EnvUtil } from '../../../util/env/EnvUtil';
import { ThorgShutdownManager } from '../ThorgShutdownManager';
import { ThorgServerDetector } from '../ThorgServerDetector';
import { ReaderWaiter } from '../ReaderWaiter';

export type ServerStatus = 'idle' | 'connecting' | 'starting' | 'ready' | 'stopped' | 'error';

export const LifecycleManagerConstants = {
  PING_RETRY_INTERVAL_MS: 50,
  PING_TIMEOUT_MS: 120000, // 2 minutes
  PORT_FILE_WAIT_TIMEOUT_MS: 10000, // 10 seconds
  PORT_FILE_WAIT_INTERVAL_MS: 50,
} as const;

export class ThorgServerLifecycleManagerError extends ThorgBaseError {
  constructor(opts: ThorgErrorOptions) {
    super(opts);
    this.name = ThorgServerLifecycleManagerError.name;
    Object.setPrototypeOf(this, ThorgServerLifecycleManagerError.prototype);
  }
}

/**
 * Note: Responsibility of cleaning up server.pid/server.port files lies with the thorg-server JVM.
 * TypeScript should not delete these files - they will be managed by the server process itself. */
export class ThorgServerLifecycleManagerImpl implements ThorgServerLifecycleManager {
  public readonly out: Out;

  private _serverClient: ThorgServerClient | null = null;
  private _managedProcess: ThorgServerProcess | null = null;
  private _currentPort: number | null = null;
  private _status: ServerStatus = 'idle';

  /**
   * Tracks whether shutdown was intentionally requested for the current server instance.
   * Set to true when shutdown methods are called.
   * MUST be reset to false when starting a new server to avoid masking unexpected exits.
   */
  private _shutdownRequested: boolean = false;

  private readonly readyWaiter: ReaderWaiter;

  private constructor(
    public readonly thorgServerStarter: ThorgServerStarter,
    public readonly thorgClientFactory: ThorgClientFactory,
    public readonly serverRuntimeProvider: ServerRuntimeProvider,
    public readonly thorgConfigProvider: ThorgConfigProvider,
    public readonly workspace: DirectoryWorkspace,
    public readonly pathFinder: PathFinder,
    public readonly userNotifier: UserNotifierL0,
    public readonly statusBar: StatusBar,
    public readonly thorgServerDetector: ThorgServerDetector,
    public readonly thorgShutdownManager: ThorgShutdownManager,
    outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass("ThorgServerLifecycleManagerImpl");
    this.readyWaiter = new ReaderWaiter(outFactory);
  }

  /**
   * Creates and initializes a new ThorgServerLifecycleManagerImpl instance.
   */
  public static async create(
    thorgServerStarter: ThorgServerStarter,
    thorgClientFactory: ThorgClientFactory,
    serverRuntimeProvider: ServerRuntimeProvider,
    thorgConfigProvider: ThorgConfigProvider,
    workspace: DirectoryWorkspace,
    pathFinder: PathFinder,
    userNotifier: UserNotifierL0,
    statusBar: StatusBar,
    outFactory: OutFactory
  ): Promise<ThorgServerLifecycleManagerImpl> {
    // Create ThorgServerDetector and ThorgShutdownManager
    const thorgServerDetectorOut = outFactory.getOutForClass("ThorgServerDetector");
    const thorgServerDetector = new ThorgServerDetector(thorgServerDetectorOut, thorgClientFactory);

    const thorgShutdownManagerOut = outFactory.getOutForClass("ThorgShutdownManager");
    const thorgShutdownManager = new ThorgShutdownManager(
      thorgShutdownManagerOut,
      thorgServerDetector,
      thorgClientFactory
    );

    return new ThorgServerLifecycleManagerImpl(
      thorgServerStarter,
      thorgClientFactory,
      serverRuntimeProvider,
      thorgConfigProvider,
      workspace,
      pathFinder,
      userNotifier,
      statusBar,
      thorgServerDetector,
      thorgShutdownManager,
      outFactory
    );
  }

  public async ensureServerReady(): Promise<ThorgServerClient> {
    this.out.infoNoWaiting('ensureServerReady called', new Val(this._status, ValType.NOTE, 'currentStatus'));

    // If already ready, return existing client
    if (this._status === 'ready' && this._serverClient) {
      return this._serverClient;
    }

    // Clear error state if necessary
    if (this._status === 'error') {
      this.setStatusClearingKeyFields('idle');
    }

    try {
      this._status = 'connecting';

      const client = await this.handleExistingServerIfPresent();
      if (client) {
        // We got a client if we are in dev mode running
        // a server with [THORG_DEV_DONT_STOP_SERVER_ON_STARTUP](thorg://notes/j3bt8e3ugj579zhhvvq5c8h)
        this._serverClient = client;
        this._status = 'ready';
        return client;
      }

      // At this time there is no pre-existing thorg server running.
      this._status = 'starting';
      const newClient = await this.startNewServer();
      this._serverClient = newClient;
      this._status = 'ready';
      return newClient;
    } catch (error) {
      this.setStatusClearingKeyFields('error');

      throw error;
    }
  }

  private setStatusClearingKeyFields(newStatus: ServerStatus) {
    this._status = newStatus;
    this._serverClient = null;
    this._managedProcess = null;
    this._currentPort = null;
  }

  public getClient(): ThorgServerClient | null {
    return this._status === 'ready' ? this._serverClient : null;
  }

  public getClientOrThrow(): ThorgServerClient {
    const client = this.getClient();

    if (!client) {
      throw new ThorgServerLifecycleManagerError({
        message: 'no_client_available',
        values: [value(this._status, ValType.NOTE, 'currentStatus')],
      });
    }

    return client;
  }

  public isServerReady(): boolean {
    return this._status === 'ready';
  }

  public getServerStatus(): ServerStatus {
    return this._status;
  }

  /**
   * Checks if the currently active server instance was started by this lifecycle manager.
   * @returns True if the server was started by this manager, false otherwise (e.g., connected to an existing server).
   */
  public wasServerStartedByUs(): boolean {
    return this._managedProcess !== null;
  }

  private async startNewServer(): Promise<ThorgServerClient> {
    // Reset shutdown tracking for new server lifecycle
    this._shutdownRequested = false;

    this.out.infoNoWaiting('starting_new_thorg_server_instance');

    const runtimeInfo = await this.serverRuntimeProvider.getRuntimeInfo();

    const thorgBackendConfig = this.thorgConfigProvider.getThorgBackendConfigNow();

    const starterOptions: ThorgServerStarterOptions = {
      jarPath: this.pathFinder.thorgServerJarPath(),
      thorgBackendConfig: thorgBackendConfig,
      javaExecutablePath: runtimeInfo.javaExecutablePath,
      maxHeapMemoryMB: runtimeInfo.maxHeapMemoryMB,
      // Port is now hardcoded to -1 in ThorgServerStarter (Micronaut requests OS-assigned port)
      onServerExit: (code: number | null, signal: NodeJS.Signals | null) => {
        this.handleManagedProcessExitEvent(code, signal);
      },
    };

    this._managedProcess = await this.thorgServerStarter.start(starterOptions);
    this.out.infoNoWaiting(
      'thorg_server_process_started_successfully',
      new Val(this._managedProcess.pid, ValType.PROCESS_ID)
    );

    let port: number;

    const portFile = this.workspace.thorgDir.tmpDir.tmpDir.instance.portFile;
    const portFileStartTime = Date.now();
    while (true) {
      if (await portFile.existsAsync()) {
        try {
          port = await portFile.getValue();
          this.out.infoNoWaiting('port_file_appeared_and_port_read', new Val(port, ValType.PORT, 'port'));
          break;
        } catch (e) {
          this.out.infoNoWaiting('port_file_exists_but_read_failed_retrying', new ValError(e));
        }
      }
      if (Date.now() - portFileStartTime > LifecycleManagerConstants.PORT_FILE_WAIT_TIMEOUT_MS) {
        await this.shutdownServer();

        throw new ThorgServerLifecycleManagerError({
          message: 'lifecycle_manager_port_file_timeout',
          values: [
            new Val(
              LifecycleManagerConstants.PORT_FILE_WAIT_TIMEOUT_MS,
              ValType.TIMEOUT_MS,
              'portFileWaitTimeout'
            ),
            portFile.toVal(),
          ],
        });
      }
      if (!this._managedProcess?.isProcessRunning()) {
        throw new ThorgServerLifecycleManagerError({
          message: 'lifecycle_manager_process_died_before_port_file',
          values: [new Val(this._managedProcess?.pid || 'unknown', ValType.PROCESS_ID, 'processId')],
        });
      }
      await delay(LifecycleManagerConstants.PORT_FILE_WAIT_INTERVAL_MS);
    }

    const client = this.thorgClientFactory.createClientForLocal(port);
    await this.readyWaiter.waitForServerReady(this._managedProcess, client, 'start_new_instance');
    this._currentPort = port;
    this.out.infoNoWaiting('newly_started_server_is_ready_for_vsc', new Val(port, ValType.PORT, 'port'));
    return client;
  }

  public async shutdownServer(): Promise<void> {
    this.out.infoNoWaiting('shutdownServer: Initiating shutdown');

    if (this._status === 'idle' || this._status === 'stopped') {
      this.out.infoNoWaiting('Server already idle/stopped, no action needed');
      return;
    }

    this._shutdownRequested = true; // Mark that shutdown is intentional

    // Step 1: Attempt HTTP shutdown if a server client exists
    if (this._serverClient) {
      await this.thorgShutdownManager.shutdownGivenThorgServerAtPort(this._serverClient.port);

      // Micro delay prior to moving to managed server shutdown, to allow OS to release
      // PID after we have performed shutdown and released the port.
      await delay(10);
    } else {
      this.out.infoNoWaiting('shutdownServer: No server client available, skipping HTTP shutdown');
    }

    // Step 2: Handle managed process (if applicable)
    if (this._managedProcess) {
      await this.shutdownManagedServerProcess();
    } else {
      this.out.infoNoWaiting('shutdownServer: Server not managed by us. Process signal step skipped.');
    }

    // Clean up
    this.setStatusClearingKeyFields('stopped');
  }

  private async shutdownManagedServerProcess() {
    if (!this._managedProcess) {
      throw new Error('This method should only be called when [_managedProcess] field defined.');
    }

    const pidInfo = new Val(this._managedProcess.pid, ValType.PROCESS_ID);
    this.out.infoNoWaiting('shutdownServer: Server was started by us. Checking managed process state.', pidInfo);

    if (this._managedProcess.isProcessRunning()) {
      try {
        await this._managedProcess.requestToStop();
        this.out.infoNoWaiting('shutdownServer: Signal request sent to managed process.', pidInfo);

        if (this._managedProcess?.process?.completion) {
          this.out.infoNoWaiting('shutdownServer: Waiting for managed process completion.', pidInfo);
          await this._managedProcess.process.completion;
          this.out.infoNoWaiting('shutdownServer: Managed process completion resolved.', pidInfo);
        }
      } catch (e) {
        // Check if error is due to process already being stopped
        if (!this._managedProcess?.isProcessRunning()) {
          this.out.infoNoWaiting('shutdownServer: Process already stopped when attempting signal.', pidInfo);
        } else {
          this.out.errorNoWaiting(
            'shutdownServer: Error requesting signal stop for managed process.',
            pidInfo,
            new ValError(e)
          );
        }
      }
    } else {
      this.out.infoNoWaiting(
        `shutdownServer: Managed process (PID: ${this._managedProcess.pid}) already stopped.`
      );
    }
  }

  private async handleManagedProcessExitEvent(code: number | null, signal: NodeJS.Signals | null): Promise<void> {
    const exitedPid = this._managedProcess?.pid;
    const wasShutdownRequested = this._shutdownRequested;

    // Log at appropriate level based on context
    if (wasShutdownRequested) {
      this.out.infoNoWaiting(
        'Managed Thorg server process exited (shutdown was requested).',
        new Val(code, ValType.EXIT_CODE),
        new Val(signal, ValType.PROCESS_SIGNAL),
        new Val(exitedPid, ValType.PROCESS_ID),
        new Val(this._status, ValType.NOTE, 'currentStatus')
      );
    } else {
      this.out.warnNoWaiting(
        'Managed Thorg server process exited event received.',
        new Val(code, ValType.EXIT_CODE),
        new Val(signal, ValType.PROCESS_SIGNAL),
        new Val(exitedPid, ValType.PROCESS_ID),
        new Val(this._status, ValType.NOTE, 'currentStatus')
      );
    }

    if (this._managedProcess && this._managedProcess.pid === exitedPid) {
      this.out.infoNoWaiting(
        'Managed process exited. Clearing _managedProcess reference.',
        new Val(exitedPid, ValType.PROCESS_ID)
      );
      this._managedProcess = null;

      // Only treat as unexpected if shutdown was NOT requested
      let shutdownWasNotRequested = !wasShutdownRequested;
      if (
        shutdownWasNotRequested &&
        (this._status === 'ready' || this._status === 'starting' || this._status === 'connecting')
      ) {
        this.out.warnNoWaiting('Unexpected process exit.');
        this.setStatusClearingKeyFields('error');

        // TODO: we can modify this and in general showErrorMessageRaw to also have
        // an action to grab logs. In this case we might want to grab logs that
        // arent only errors though such as interrupt of process could be the case.
        this.userNotifier.showErrorMessageRaw('Thorg server process stopped unexpectedly.');
      } else if (wasShutdownRequested) {
        // Expected shutdown, clean up gracefully
        this.setStatusClearingKeyFields('stopped');
      } else {
        // Claude explanation of this else:
        //
        // Process exited while already in terminal/idle state (stopped/error/idle)
        // This can happen with late/duplicate exit events - log at INFO level and clean up resources
        // but preserve existing status (don't override error/stopped/idle state)
        this.out.infoNoWaiting(
          'Process exit event received while already in terminal/idle state. Cleaning up resources.',
          new Val(this._status, ValType.NOTE, 'currentStatus')
        );
        this._serverClient = null;
        this._currentPort = null;
      }
    }
  }

  private async handleExistingServerIfPresent(): Promise<ThorgServerClient | null> {
    this.out.infoNoWaiting('handle_existing_server_if_present');
    const portFile = this.workspace.thorgDir.tmpDir.tmpDir.instance.portFile;

    // Step 1: Check if port file exists
    if (!(await portFile.existsAsync())) {
      this.out.infoNoWaiting('port_file_does_not_exist_no_existing_server_assumed');
      return null;
    }

    // Step 2: Read port from file
    let port: number;
    try {
      port = await portFile.getValue();
      this.out.infoNoWaiting('port_file_exists_read_port', new Val(port, ValType.PORT, 'port'));
    } catch (error) {
      this.out.warnNoWaiting(
        'failed_to_read_port_from_existing_port_file_will_skip_existing_server_attempt',
        new Val(portFile.path, ValType.FILE_PATH),
        new ValError(error)
      );
      return null;
    }

    // At this point the port value is deemed as valid numeric value,
    // but we don't know whether anyone is listening on the port.
    // Step 3: Check if port is reachable
    const isLocalhostPortReachable = await NetworkUtil.isLocalhostPortReachable(port);
    if (!isLocalhostPortReachable) {
      this.out.infoNoWaiting(
        'port_not_reachable_assuming_stale_port_file_will_start_new_server',
        new Val(port, ValType.PORT),
        portFile.toVal()
      );
      await portFile.delete();

      return null;
    }

    // We have determined that port is reachable at OS level.
    this.out.infoNoWaiting('port_is_reachable_attempting_to_ping', new Val(port, ValType.PORT));

    // Step 4: Ping to verify it's a Thorg server
    const isThorgServer = await this.thorgServerDetector.isThorgServer(port);
    if (!isThorgServer) {
      this.out.infoNoWaiting(
        'not_thorg_server_at_port_removing_server_port_file',
        new Val(port, ValType.PORT),
        portFile.toVal()
      );
      await portFile.delete();

      return null;
    }

    // At this point we have determined that this is a Thorg server that is running
    // on the port as we have gotten a successful ping response.
    //
    // Step 5: Check dev mode
    // With dynamic port assignment, we don't need to verify workspace match.
    // The chance of another server running on the same port is negligible.
    const shouldSkipShutdown = EnvUtil.shouldSkipServerShutdownOnStartup();
    if (shouldSkipShutdown) {
      return await this.devConnectToExistingServer(port);
    }

    // Not in dev mode - shutdown existing server and start fresh
    this.out.infoNoWaiting(
      'existing_server_found_shutting_down_to_start_fresh',
      new Val(port, ValType.PORT, 'port')
    );

    await this.thorgShutdownManager.shutdownGivenThorgServerAtPort(port);

    return null;
  }

  /**
   * This happens in development mode when
   * [THORG_DEV_DONT_STOP_SERVER_ON_STARTUP](thorg://notes/j3bt8e3ugj579zhhvvq5c8h)
   * is set. This is so that we can debug the server.
   * */
  private async devConnectToExistingServer(port: number) {
    const client = this.thorgClientFactory.createClientForLocal(port);

    this.out.infoNoWaiting(
      'dev_mode_enabled_connecting_to_existing_server_without_shutdown',
      new Val(port, ValType.PORT, 'port')
    );
    try {
      await this.readyWaiter.waitForServerReady(this._managedProcess, client, 'connect_to_existing');
      this._currentPort = port;
      this._managedProcess = null; // External server
      this.out.infoNoWaiting(
        'successfully_connected_to_existing_server_dev_mode',
        new Val(port, ValType.PORT, 'port')
      );
      return client;
    } catch (error) {
      // Rethrow ThorgServerLifecycleManagerError to fail-fast on initialization errors
      if (error instanceof ThorgServerLifecycleManagerError) {
        throw error;
      }

      this.out.warnNoWaiting(
        'failed_to_verify_readiness_of_existing_server_will_start_new_server',
        new Val(port, ValType.PORT, 'port'),
        new ValError(error)
      );
      return null;
    }
  }
}

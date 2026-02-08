import {
  NoOpStatusBar,
  NoOpUserNotifier,
  OutFactory,
  StatusBar,
  UserNotifierL0,
  ValType,
  value,
} from '@thorg/core-shared';
import { IntegThorgServerProvider } from './IntegThorgServerProvider';
import { ThorgServerLifecycleManager } from '../../../core';
import { ThorgServerLifecycleManagerImpl } from '../../../core';
import { ThorgTestWorkspaceFactory } from '../ThorgTestWorkspaceFactory';
import { ThorgClientFactory, ThorgServerClient } from '@thorg/core-shared';
import { DirectoryWorkspace } from '../../../core';
import { PathFinder } from '../../../core';
import { ThorgServerStarter } from '../../../core';
import { ConfigBasedServerRuntimeProvider } from '../../../core';
import { IntegFactory } from '../IntegFactory';

/**
 * Provides a shared Thorg server instance for integration tests.
 *
 * This implementation uses lazy initialization to start the server only when first needed,
 * and keeps it running throughout the test execution for performance.
 * The server is automatically cleaned up when the parent process terminates.
 */
export class IntegServerProvider implements IntegThorgServerProvider {
  private static readonly DEFAULT_NOTES_COUNT = 10;

  private serverClient: ThorgServerClient | null = null;
  private lifecycleManager: ThorgServerLifecycleManager | null = null;
  private isInitializing = false;
  private initializationPromise: Promise<ThorgServerClient> | null = null;

  constructor(
    private readonly thorgTestWorkspaceFactory: ThorgTestWorkspaceFactory,
    private readonly thorgClientFactory: ThorgClientFactory,
    private readonly pathFinder: PathFinder,
    private readonly serverStarter: ThorgServerStarter,
    private readonly outFactory: OutFactory,
    private readonly userNotifier: UserNotifierL0 = new NoOpUserNotifier(),
    private readonly statusBar: StatusBar = new NoOpStatusBar()
  ) {}

  async getServerClient(): Promise<ThorgServerClient> {
    // If already initialized, return cached client
    if (this.serverClient) {
      return this.serverClient;
    }

    // If initialization is in progress, wait for it
    if (this.isInitializing && this.initializationPromise) {
      return this.initializationPromise;
    }

    // Start initialization
    this.isInitializing = true;
    this.initializationPromise = this.initializeServer();

    try {
      this.serverClient = await this.initializationPromise;
      return this.serverClient;
    } finally {
      this.isInitializing = false;
    }
  }

  private async initializeServer(): Promise<ThorgServerClient> {
    const out = this.outFactory.getOutForClass("IntegServerProvider");

    out.infoNoWaiting('Starting integration server initialization...');

    // Create test workspace
    const testWorkspace = await this.thorgTestWorkspaceFactory.getWorkspaceWithHowManyNotes(
      IntegServerProvider.DEFAULT_NOTES_COUNT
    );

    out.infoNoWaiting('Created test workspace:', value(testWorkspace.path, ValType.FILE_PATH));

    // Create workspace directory
    const workspace = new DirectoryWorkspace(testWorkspace.path);

    // Create lifecycle manager
    const serverRuntimeProvider = new ConfigBasedServerRuntimeProvider(
      await IntegFactory.getStartupSetupConfigNoDefaults(),
      await IntegFactory.getStartupSetupConfigWithDefaults()
    );

    this.lifecycleManager = await ThorgServerLifecycleManagerImpl.create(
      this.serverStarter,
      this.thorgClientFactory,
      serverRuntimeProvider,
      await IntegFactory.thorgConfigProvider(testWorkspace.pathString),
      workspace,
      this.pathFinder,
      this.userNotifier,
      this.statusBar,
      this.outFactory
    );

    // Start server and get client
    const client = await this.lifecycleManager.ensureServerReady();

    // Verify the server is using the correct workspace
    const pingResponse = await client.ping();

    if (pingResponse.workspacePath !== testWorkspace.pathString) {
      throw new Error(
        `Server workspace mismatch! Expected: ${testWorkspace.pathString}, Actual: ${pingResponse.workspacePath}`
      );
    }

    return client;
  }
}

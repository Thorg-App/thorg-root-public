import * as path from 'path';
import {
  ClientLogOrigin,
  ConfigBasedLogLevelProvider,
  ConsoleOutFactory,
  LogEntryFactory,
  LogLevel,
  MachineNameSimple,
  MinVisitationThresholdMillis,
  NoOpStatusBar,
  NoOpUserNotifier,
  OutFactory,
  ThorgClientFactory,
  ThorgUsernameSimple,
} from '@thorg/core-shared';
import {
  AbsoluteFilePath,
  AdvancedConfigData,
  DefaultProcessStarter,
  JavaVersionCheckerL0,
  ProcessStarter,
  StartupSetupConfigNoDefaults,
  StartupSetupConfigWithDefaults,
  ThorgConfigProvider,
  ThorgConfigProviderImpl,
  ThorgCoreConstants,
  ThorgServerStarter,
  UserMessageBuilder,
  UserMessageFactory,
  UserNotifierL1,
  VisitHistoryConfigData,
} from '../../core';
import { TestPathFinder } from '../path/TestPathFinder';
import { JavaDiagnostics, ThorgDevCliRunner } from '../thorgDevCli';
import { Asserter, ProcessAsserter } from './asserter';
import { ThorgTestWorkspaceFactory } from './ThorgTestWorkspaceFactory';
import { DevCliCacher } from '../thorgDevCli/DevCliCacher';
import { IntegThorgServerProvider } from './integServerProvider/IntegThorgServerProvider';
import { IntegServerProvider } from './integServerProvider/IntegServerProvider';
import { TmpPathProvider } from './tmpFile/TmpPathProvider';
import { TmpTestDirectory } from '../../core/file/directory/testUtil/TmpTestDirectory';
import { JavaForTestProviderImpl } from './JavaForTestProvider/impl/JavaForTestProviderImpl';

/** Here as navigation aid, look at {@link IntegFactory} */
class TestFactory {}

/** Here as navigation aid, look at {@link IntegFactory} */
class TF {}

/**
 * Static factory for integration testing that provides a pre-configured
 * {@link ThorgTestWorkspaceFactory} with all required dependencies.
 *
 * This factory uses:
 * - {@link ConsoleOutFactory} for logging (suitable for tests)
 * - {@link DefaultProcessStarter} for process management
 * - {@link TestPathFinder} for locating test resources
 * - {@link ThorgDevCliRunner} for running dev CLI commands
 *
 * Example usage:
 *  ```
 *  const testWorkspace = await IntegFactory.thorgTestWorkspaceFactory.getWorkspaceWithHowManyNotes(10);
 *
 *  console.log(testWorkspace.pathString);
 *  ```
 */
export class IntegFactory {
  private static readonly _logEntryFactory: LogEntryFactory = new LogEntryFactory(ClientLogOrigin.MAIN_VSC);
  private static readonly _logLevelProvider = new ConfigBasedLogLevelProvider(LogLevel.INFO);
  private static readonly _outFactory: OutFactory = new ConsoleOutFactory(
    IntegFactory._logLevelProvider,
    IntegFactory._logEntryFactory
  );
  private static readonly _processStarter: ProcessStarter = new DefaultProcessStarter(IntegFactory._outFactory);
  private static readonly _pathFinder: TestPathFinder = new TestPathFinder();
  private static readonly _devCliCacher: DevCliCacher = new DevCliCacher(IntegFactory._pathFinder);
  private static readonly _javaDiagnostics: JavaDiagnostics = new JavaDiagnostics(
    IntegFactory._processStarter,
    IntegFactory._outFactory
  );
  private static readonly _devCliRunner: ThorgDevCliRunner = new ThorgDevCliRunner(
    IntegFactory._processStarter,
    IntegFactory._devCliCacher,
    IntegFactory._outFactory,
    IntegFactory._pathFinder,
    IntegFactory._javaDiagnostics
  );
  private static readonly _userNotifier = new NoOpUserNotifier();
  public static readonly statusBar = new NoOpStatusBar();
  private static readonly _userMessageFactory = new UserMessageFactory(new UserMessageBuilder());
  private static readonly _userNotifierL1 = new UserNotifierL1(
    IntegFactory._userMessageFactory,
    IntegFactory._userNotifier,
    IntegFactory.statusBar,
    IntegFactory._outFactory
  );
  private static readonly _serverStarter: ThorgServerStarter = new ThorgServerStarter(
    IntegFactory._outFactory,
    IntegFactory._userNotifier,
    IntegFactory._processStarter
  );

  /**
   * Second ThorgServerStarter instance for testing scenarios with multiple concurrent servers.
   * Used to start "pre-existing" servers that the lifecycle manager should detect and handle.
   */
  private static readonly _serverStarter2: ThorgServerStarter = new ThorgServerStarter(
    IntegFactory._outFactory,
    IntegFactory._userNotifier,
    IntegFactory._processStarter
  );

  public static readonly javaForTestProvider = new JavaForTestProviderImpl(IntegFactory._outFactory);

  private static readonly _thorgTestWorkspaceFactory: ThorgTestWorkspaceFactory = new ThorgTestWorkspaceFactory(
    IntegFactory._outFactory,
    IntegFactory._devCliRunner,
    IntegFactory.javaForTestProvider
  );

  private static readonly _javaVersionCheckerL0 = new JavaVersionCheckerL0(IntegFactory._processStarter);

  private static readonly _asserter = new Asserter(new ProcessAsserter());

  public static readonly visitHistoryConfigData: VisitHistoryConfigData = {
    minVisitationFocusTimeMillis: 3000 as MinVisitationThresholdMillis,
    autoUnfocusTtlSeconds: 180,
  };

  public static readonly advancedConfigData: AdvancedConfigData = {
    logLevel: LogLevel.INFO,
  };

  public static async thorgConfigProvider(workspacePath: string): Promise<ThorgConfigProvider> {
    return new ThorgConfigProviderImpl(
      workspacePath,
      await this.getStartupSetupConfigNoDefaults(),
      this.visitHistoryConfigData,
      this.advancedConfigData
    );
  }

  public static get javaVersionCheckerL0(): JavaVersionCheckerL0 {
    return IntegFactory._javaVersionCheckerL0;
  }

  public static get tmpTestDirectory(): TmpTestDirectory {
    // Uses project-relative .tmp/ directory instead of os.tmpdir() because:
    // 1. os.tmpdir() may return directories mounted with 'noexec' (e.g., /dev/shm in containers)
    //    which prevents running downloaded executables (like Java)
    // 2. Project convention prefers .tmp/ for temp files
    // Note: Gets cleaned up on jenkins after the cycle completes.
    return new TmpTestDirectory(new AbsoluteFilePath(path.join(process.cwd(), '.tmp', 'asgard_test')));
  }

  public static get tmpPathProvider(): TmpPathProvider {
    return new TmpPathProvider(IntegFactory.tmpTestDirectory);
  }

  /**
   * Gets the pre-configured {@link ThorgTestWorkspaceFactory} instance.
   *
   * @returns A ready-to-use ThorgTestWorkspaceFactory with all dependencies wired up.
   */
  public static get thorgTestWorkspaceFactory(): ThorgTestWorkspaceFactory {
    return IntegFactory._thorgTestWorkspaceFactory;
  }

  public static get thorgClientFactory(): ThorgClientFactory {
    return new ThorgClientFactory(IntegFactory._outFactory);
  }

  /**
   * Gets the {@link OutFactory} used by this integration factory.
   * Useful for creating additional loggers in tests.
   *
   * @returns The ConsoleOutFactory instance used by all components.
   */
  public static get outFactory(): OutFactory {
    return IntegFactory._outFactory;
  }

  /**
   * Gets the {@link ProcessStarter} used by this integration factory.
   * Useful for running additional processes in tests.
   *
   * @returns The DefaultProcessStarter instance.
   */
  public static get processStarter(): ProcessStarter {
    return IntegFactory._processStarter;
  }

  /**
   * Gets the {@link TestPathFinder} used by this integration factory.
   * Useful for locating additional test resources.
   *
   * @returns The PathFinder instance.
   */
  public static get pathFinder(): TestPathFinder {
    return IntegFactory._pathFinder;
  }

  /**
   * Gets the {@link ThorgDevCliRunner} used by this integration factory.
   * Useful for running additional dev CLI commands in tests.
   *
   * @returns The ThorgDevCliRunner instance.
   */
  public static get devCliRunner(): ThorgDevCliRunner {
    return IntegFactory._devCliRunner;
  }

  /**
   * Gets the {@link Asserter} used for test assertions.
   * Provides access to various assertion utilities including port assertions.
   *
   * @returns The Asserter instance with all assertion utilities wired up.
   */
  public static get asserter(): Asserter {
    return IntegFactory._asserter;
  }

  public static get serverStarter(): ThorgServerStarter {
    return IntegFactory._serverStarter;
  }

  /**
   * Second server starter for testing scenarios with multiple concurrent servers.
   * Use this to start "pre-existing" servers that the lifecycle manager should handle.
   */
  public static get serverStarter2(): ThorgServerStarter {
    return IntegFactory._serverStarter2;
  }

  public static async getStartupSetupConfigNoDefaults(): Promise<StartupSetupConfigNoDefaults> {
    return {
      thorgUsername: 'test-username-1' as ThorgUsernameSimple,
      machineName: 'test-machine-name-1' as MachineNameSimple,
      javaExecutablePath: (await IntegFactory.javaForTestProvider.getJavaExecutable()).toSimple(),
    };
  }

  public static async getStartupSetupConfigWithDefaults(): Promise<StartupSetupConfigWithDefaults> {
    return {
      maxHeapMemoryInMB:
        ThorgCoreConstants.VSCode.ConfigV2.Sections.StartupSetup.PreProperties.ServerMaxHeapSpaceMB.Config.minimum,
    };
  }

  /**
   * Creates a new {@link IntegThorgServerProvider} for integration testing.
   * Each call returns a fresh instance with its own server, enabling parallel test execution.
   *
   * @returns A new IntegServerProvider instance with all dependencies wired up.
   */
  public static get integServerProvider(): IntegThorgServerProvider {
    return new IntegServerProvider(
      IntegFactory._thorgTestWorkspaceFactory,
      IntegFactory.thorgClientFactory,
      IntegFactory._pathFinder,
      IntegFactory._serverStarter,
      IntegFactory._outFactory
    );
  }
}

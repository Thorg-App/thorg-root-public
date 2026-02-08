import { DirectoryWorkspace, AbsoluteFilePath } from '../../../../file';
import { ThorgServerLifecycleManagerImpl, LifecycleManagerConstants } from '../ThorgServerLifecycleManagerImpl';
import { IntegFactory } from '../../../../../testUtil';
import { delay, LogLevel, NoOpStatusBar, NoOpUserNotifier } from '@thorg/core-shared';
import { ConfigBasedServerRuntimeProvider } from '../../../ServerRuntimeProvider';
import { ThorgServerProcess } from '../../../ThorgServerStarter/ThorgServerProcess';
import { MaxHeapMemoryInMB } from '../../../../configuration';
import { ThorgUsername } from '../../../../data';
import { MachineName } from '../../../../data/MachineName';
import { AsgardFile } from '../../../../file/file/AsgardFile';
import { ThorgServerDetector } from '../../ThorgServerDetector';
import { ThorgShutdownManager } from '../../ThorgShutdownManager';
import { Out } from '@thorg/core-shared';

/**
 * Factory for creating ThorgServerLifecycleManager instances configured for testing.
 *
 * Single Responsibility: Create configured lifecycle managers with test dependencies.
 */
export class LifecycleManagerFactory {
  static async create(workspace: DirectoryWorkspace): Promise<ThorgServerLifecycleManagerImpl> {
    const serverRuntimeProvider = new ConfigBasedServerRuntimeProvider(
      await IntegFactory.getStartupSetupConfigNoDefaults(),
      await IntegFactory.getStartupSetupConfigWithDefaults()
    );

    return ThorgServerLifecycleManagerImpl.create(
      IntegFactory.serverStarter,
      IntegFactory.thorgClientFactory,
      serverRuntimeProvider,
      await IntegFactory.thorgConfigProvider(workspace.path.path),
      workspace,
      IntegFactory.pathFinder,
      new NoOpUserNotifier(),
      new NoOpStatusBar(),
      IntegFactory.outFactory
    );
  }
}

/**
 * Manager for test server instances.
 *
 * Single Responsibility: Start and manage pre-existing servers for testing scenarios
 * where a server is already running before the lifecycle manager is created.
 */
export class TestServerManager {
  /**
   * Starts a pre-existing server for testing scenarios where a server is already running.
   * The server will use a dynamic (OS-assigned) port, which will be written to the port file.
   */
  static async startPreExistingServer(
    workspace: DirectoryWorkspace
  ): Promise<{ process: ThorgServerProcess; port: number }> {
    const process = await IntegFactory.serverStarter2.start({
      thorgBackendConfig: {
        startup: {
          workspacePath: workspace.path.path,
          thorgUsername: new ThorgUsername('pre-existing-username').value,
          machineName: new MachineName('pre-existing-machine').value,
        },
        visit: {
          minVisitationTimeMillis: 3000,
          autoUnfocusTtlMillis: 180000,
        },
        advancedConfig: {
          logLevel: LogLevel.INFO,
        },
      },
      jarPath: IntegFactory.pathFinder.thorgServerJarPath(),
      maxHeapMemoryMB: 512 as MaxHeapMemoryInMB,
      // Port is now dynamic (OS-assigned) - server writes actual port to port file
    });

    // Wait for server to write the port file and read the actual port
    const portFile = workspace.thorgDir.tmpDir.tmpDir.instance.portFile;
    let port: number;

    const startTime = Date.now();
    while (true) {
      if (await portFile.existsAsync()) {
        try {
          port = await portFile.getValue();
          break;
        } catch (e) {
          // Port file exists but couldn't be read yet, retry
        }
      }

      if (Date.now() - startTime > LifecycleManagerConstants.PORT_FILE_WAIT_TIMEOUT_MS) {
        throw new Error(
          `Timeout waiting for port file to be written by pre-existing server (waited ${LifecycleManagerConstants.PORT_FILE_WAIT_TIMEOUT_MS}ms)`
        );
      }

      await delay(LifecycleManagerConstants.PORT_FILE_WAIT_INTERVAL_MS);
    }

    return { process, port };
  }
}

/**
 * Manager for port file operations.
 *
 * Single Responsibility: Handle port file I/O operations (read, write, delete).
 */
export class PortFileManager {
  /**
   * Writes a port number to the specified port file.
   */
  static async writePortFile(portFilePath: AbsoluteFilePath, port: number): Promise<void> {
    const file = new AsgardFile(portFilePath);
    const parentDir = file.parent;
    if (parentDir !== null) {
      const { mkdir } = await import('fs/promises');
      await mkdir(parentDir.path.path, { recursive: true });
    }
    await file.writeText(port.toString());
  }

  /**
   * Deletes the port file if it exists.
   */
  static async deletePortFileIfExists(portFilePath: AbsoluteFilePath): Promise<void> {
    const file = new AsgardFile(portFilePath);
    if (await file.existsAsync()) {
      const { unlink } = await import('fs/promises');
      await unlink(portFilePath.path);
    }
  }
}

/**
 * Coordinator for test cleanup operations.
 *
 * Single Responsibility: Orchestrate cleanup across multiple resources (server shutdown + port file deletion)
 * to ensure a clean test state.
 */
export class TestCleanupCoordinator {
  /**
   * Ensures a clean state by shutting down any running server and deleting the port file.
   */
  static async ensureCleanState(
    workspace: DirectoryWorkspace,
    out: Out
  ): Promise<void> {
    const portFile = workspace.thorgDir.tmpDir.tmpDir.instance.portFile;

    const portFileObj = new AsgardFile(portFile.path);
    if (await portFileObj.existsAsync()) {
      try {
        const portText = await portFileObj.readText();
        const port = parseInt(portText.trim(), 10);
        if (!isNaN(port)) {
          const detector = new ThorgServerDetector(out, IntegFactory.thorgClientFactory);
          const shutdownManager = new ThorgShutdownManager(
            out,
            detector,
            IntegFactory.thorgClientFactory
          );
          try {
            await shutdownManager.ifThorgServerShutdownServerOnPort(port);
          } catch {
            // Ignore - server might not be running
          }
        }
      } catch {
        // Ignore errors reading port file
      }
    }
    await PortFileManager.deletePortFileIfExists(portFile.path);
  }
}

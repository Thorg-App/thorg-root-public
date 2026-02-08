import { ThorgServerLifecycleManagerImpl } from '../ThorgServerLifecycleManagerImpl';
import { ThorgServerProcess } from '../../../ThorgServerStarter/ThorgServerProcess';
import { delay } from '@thorg/core-shared';

/**
 * Manages cleanup state for lifecycle manager integration tests.
 * Holds references to test resources and provides cleanup methods.
 */
export class TestCleanupState {
  private lifecycleManager: ThorgServerLifecycleManagerImpl | null = null;
  private preExistingServerProcess: ThorgServerProcess | null = null;

  setLifecycleManager(manager: ThorgServerLifecycleManagerImpl): void {
    this.lifecycleManager = manager;
  }

  setPreExistingServerProcess(process: ThorgServerProcess): void {
    this.preExistingServerProcess = process;
  }

  clearPreExistingServerProcess(): void {
    this.preExistingServerProcess = null;
  }

  /**
   * Cleans up all resources held by this state object.
   * Safe to call multiple times.
   */
  async cleanup(): Promise<void> {
    if (this.lifecycleManager !== null) {
      try {
        await this.lifecycleManager.shutdownServer();
      } catch {
        // Ignore
      }
      this.lifecycleManager = null;
    }

    if (this.preExistingServerProcess !== null) {
      try {
        if (this.preExistingServerProcess.isProcessRunning()) {
          await this.preExistingServerProcess.requestToStop();
        }
      } catch {
        // Ignore
      }
      this.preExistingServerProcess = null;
    }

    await delay(1000);
  }
}

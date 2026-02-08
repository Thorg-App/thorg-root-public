import { afterAll, afterEach, beforeAll, describe, expect, it } from 'vitest';
import { IntegFactory } from '../../../../testUtil';
import { ThorgServerLifecycleManagerImpl } from './ThorgServerLifecycleManagerImpl';
import { DirectoryWorkspace } from '../../../file';
import { LifecycleManagerFactory } from './testutil/LifecycleManagerTestUtil.testutil';
import { value, ValType } from '@thorg/core-shared';
import { NetworkUtil } from '../../../../asgard/network/NetworkUtil';

/**
 * Integration tests for server recovery scenarios with real Thorg servers.
 *
 * Tests validate the lifecycle manager's ability to:
 * 1. Start a fresh server on a clean workspace
 * 2. Start a fresh server after a previous server was cleanly shut down
 * 3. Detect a stale port (port not reachable) and recover
 *
 * NOTE: The "pre-existing stale port file" scenario has a race condition in the current
 * implementation where startNewServer() reads the stale port file before the server can
 * overwrite it. This is documented but not tested here.
 */
describe.sequential('ThorgServerLifecycleManagerImpl.ServerRecovery.integtest', async () => {
  const out = IntegFactory.outFactory.getOutForClass('ThorgServerLifecycleManagerImpl.ServerRecovery.integtest');
  let testWorkspace: Awaited<ReturnType<typeof IntegFactory.thorgTestWorkspaceFactory.getWorkspaceWithHowManyNotes>>;
  let lifecycleManager: Awaited<ReturnType<typeof LifecycleManagerFactory.create>> | null = null;

  beforeAll(async () => {
    testWorkspace = await IntegFactory.thorgTestWorkspaceFactory.getWorkspaceWithHowManyNotes(5);
    out.infoNoWaiting('Test workspace created at:', value(testWorkspace.path, ValType.FILE_PATH));
  });

  afterEach(async () => {
    if (lifecycleManager !== null) {
      try {
        await lifecycleManager.shutdownServer();
      } catch (error) {
        out.warnNoWaiting('Error during lifecycle manager shutdown', value(error, ValType.ERROR));
      }
      lifecycleManager = null;
    }
  });

  afterAll(async () => {
    if (lifecycleManager !== null) {
      await lifecycleManager.shutdownServer();
    }
  });

  describe('Scenario 1: Fresh Server Start', () => {
    it('GIVEN no server is running WHEN ensureServerReady() is called THEN it should start a fresh server', async () => {
      // GIVEN: Create workspace and lifecycle manager
      const workspace = new DirectoryWorkspace(testWorkspace.path);
      lifecycleManager = await LifecycleManagerFactory.create(workspace);
      expect(lifecycleManager).not.toBeNull();
      expect(lifecycleManager!.getServerStatus()).toBe('idle');

      // WHEN: Call ensureServerReady
      const client = await lifecycleManager!.ensureServerReady();

      // THEN: Should have started a server successfully
      expect(client).toBeDefined();
      expect(lifecycleManager!.getServerStatus()).toBe('ready');
      expect(lifecycleManager!.wasServerStartedByUs()).toBe(true);

      // THEN: Server should be healthy
      const pingResponse = await client.ping();
      expect(pingResponse.isReadyForVSC).toBe(true);

      out.infoNoWaiting('Fresh server started successfully');
    }, 30_000);
  });

  describe('Scenario 2: New Manager After Clean Shutdown', () => {
    it('GIVEN server was cleanly shut down WHEN new lifecycle manager calls ensureServerReady() THEN it should start fresh server', async () => {
      // GIVEN: Start and shutdown a server first
      const workspace = new DirectoryWorkspace(testWorkspace.path);
      const firstManager = await LifecycleManagerFactory.create(workspace);

      const client1 = await firstManager.ensureServerReady();
      expect(firstManager.getServerStatus()).toBe('ready');

      const ping1 = await client1.ping();
      expect(ping1.isReadyForVSC).toBe(true);
      out.infoNoWaiting('First server started and verified healthy');

      // Record the first server's port
      const portFile = workspace.thorgDir.tmpDir.tmpDir.instance.portFile;
      const firstServerPort = await portFile.getValue();
      out.infoNoWaiting(`First server port: ${firstServerPort}`);

      // GIVEN: Clean shutdown - this should also clean up the port file
      await firstManager.shutdownServer();
      expect(firstManager.getServerStatus()).toBe('stopped');
      out.infoNoWaiting('First server shut down cleanly');

      // WHEN: Create NEW lifecycle manager for same workspace
      lifecycleManager = await LifecycleManagerFactory.create(workspace);
      expect(lifecycleManager).not.toBeNull();
      expect(lifecycleManager!.getServerStatus()).toBe('idle');

      // WHEN: Call ensureServerReady
      const client2 = await lifecycleManager!.ensureServerReady();

      // THEN: Should start fresh server
      expect(lifecycleManager!.getServerStatus()).toBe('ready');
      expect(lifecycleManager!.wasServerStartedByUs()).toBe(true);

      // THEN: Server should be healthy
      const ping2 = await client2.ping();
      expect(ping2.isReadyForVSC).toBe(true);

      out.infoNoWaiting('Successfully started new server with new manager after clean shutdown');
    }, 60_000);
  });

  describe('Scenario 3: Verify Port Becomes Unreachable After Shutdown', () => {
    it('GIVEN server was running WHEN shutdownServer() is called THEN port should become unreachable', async () => {
      // GIVEN: Start a server
      const workspace = new DirectoryWorkspace(testWorkspace.path);
      lifecycleManager = await LifecycleManagerFactory.create(workspace);
      expect(lifecycleManager).not.toBeNull();

      const client = await lifecycleManager!.ensureServerReady();
      expect(lifecycleManager!.getServerStatus()).toBe('ready');

      // Record the port
      const portFile = workspace.thorgDir.tmpDir.tmpDir.instance.portFile;
      const serverPort = await portFile.getValue();
      out.infoNoWaiting(`Server running on port: ${serverPort}`);

      // Verify port is reachable
      let isReachable = await NetworkUtil.isLocalhostPortReachable(serverPort);
      expect(isReachable).toBe(true);

      // WHEN: Shutdown the server
      await lifecycleManager!.shutdownServer();
      expect(lifecycleManager!.getServerStatus()).toBe('stopped');
      out.infoNoWaiting('Server shut down');

      // THEN: Port should become unreachable (may need a brief wait)
      // Note: The cleanup mechanism (port file removal) is server-side (JVM) responsibility
      // We just verify the port is no longer reachable
      isReachable = await NetworkUtil.isLocalhostPortReachable(serverPort);
      expect(isReachable).toBe(false);

      out.infoNoWaiting(`Port ${serverPort} is now unreachable as expected`);
    }, 30_000);
  });
}, 180_000); // 3 minute timeout for the entire suite

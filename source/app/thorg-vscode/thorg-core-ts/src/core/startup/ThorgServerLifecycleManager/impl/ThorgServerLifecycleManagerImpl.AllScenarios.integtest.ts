import { afterAll, beforeAll, describe, expect, it } from 'vitest';
import pWaitFor from 'p-wait-for';
import { IntegFactory, ProcessUtil } from '../../../../testUtil';
import { DirectoryWorkspace } from '../../../file';
import {
  LifecycleManagerFactory,
  TestServerManager,
  PortFileManager,
  TestCleanupCoordinator,
} from './testutil/LifecycleManagerTestUtil.testutil';
import { TestCleanupState } from './testutil/TestCleanupState.testutil';
import { ThorgServerClient, value, ValType, NoOpStatusBar, NoOpUserNotifier } from '@thorg/core-shared';
import { NetworkUtil } from '../../../../asgard/network/NetworkUtil';
import { ThorgSystemSingleNumberFile } from '../../../file/file/ThorgSystemSingleNumberFile';
import { AsgardFile } from '../../../file/file/AsgardFile';
import { ThorgServerLifecycleManagerImpl } from './ThorgServerLifecycleManagerImpl';
import { ServerShutdownVerifier } from './testutil/ServerShutdownVerifier.testutil';

/**
 * Comprehensive integration tests for ThorgServerLifecycleManager.
 */
describe.sequential(
  'ThorgServerLifecycleManagerImpl.AllScenarios.integtest',
  () => {
    const out = IntegFactory.outFactory.getOutForClass(
      'ThorgServerLifecycleManagerImpl.AllScenarios.integtest'
    );

    // Shared test state
    let testWorkspace: Awaited<
      ReturnType<typeof IntegFactory.thorgTestWorkspaceFactory.getWorkspaceWithHowManyNotes>
    >;
    const cleanupState = new TestCleanupState();

    // ============================================================================
    // SETUP & TEARDOWN
    // ============================================================================

    beforeAll(async () => {
      testWorkspace = await IntegFactory.thorgTestWorkspaceFactory.getWorkspaceWithHowManyNotes(5);
      out.infoNoWaiting('Test workspace created at:', value(testWorkspace.path, ValType.FILE_PATH));
    });

    // ============================================================================
    // SCENARIO 1: No port file + No server on configured port
    // ============================================================================

    describe('GIVEN server.port file does NOT exist', () => {
      let workspace: DirectoryWorkspace;
      let portFile: ThorgSystemSingleNumberFile;

      beforeAll(async () => {
        await TestCleanupCoordinator.ensureCleanState(
          new DirectoryWorkspace(testWorkspace.path),
          out
        );
        workspace = new DirectoryWorkspace(testWorkspace.path);
        portFile = workspace.thorgDir.tmpDir.tmpDir.instance.portFile;
      });

      describe('WHEN ensureServerReady() is called', () => {
        let lifecycleManager: Awaited<ReturnType<typeof LifecycleManagerFactory.create>>;
        let client: ThorgServerClient;

        beforeAll(async () => {
          lifecycleManager = await LifecycleManagerFactory.create(workspace);
          cleanupState.setLifecycleManager(lifecycleManager);
          client = await lifecycleManager.ensureServerReady();
        });

        afterAll(async () => {
          await cleanupState.cleanup();
        });

        it('THEN should start a new server', () => {
          expect(lifecycleManager.getServerStatus()).toBe('ready');
          expect(lifecycleManager.wasServerStartedByUs()).toBe(true);
        });

        it('THEN server should be healthy', async () => {
          const pingResponse = await client.ping();
          expect(pingResponse.isReadyForVSC).toBe(true);
        });

        it('THEN port file should now exist', async () => {
          expect(await portFile.existsAsync()).toBe(true);
        });
      });
    });

    // ============================================================================
    // SCENARIO 2-5: Port file exists with various states
    // ============================================================================

    describe('GIVEN server.port file exists', () => {
      describe('WHEN ensureServerReady() is called', () => {

        describe('AND port is being listened on', () => {
          describe('AND running Thorg server on that port', () => {
            let workspace: DirectoryWorkspace;
            let portFile: ThorgSystemSingleNumberFile;
            let preExistingPort: number;
            let preExistingPid: number;
            let lifecycleManager: Awaited<ReturnType<typeof LifecycleManagerFactory.create>>;
            let client: ThorgServerClient;

            beforeAll(async () => {
              await TestCleanupCoordinator.ensureCleanState(
                new DirectoryWorkspace(testWorkspace.path),
                out
              );
              workspace = new DirectoryWorkspace(testWorkspace.path);
              portFile = workspace.thorgDir.tmpDir.tmpDir.instance.portFile;

              // Start pre-existing server (port is dynamically assigned and written to port file)
              const result = await TestServerManager.startPreExistingServer(workspace);
              cleanupState.setPreExistingServerProcess(result.process);
              preExistingPort = result.port;

              // Capture the PID from the process object (more reliable than using lsof)
              const pid = result.process.pid;
              if (pid === undefined) {
                throw new Error(`Pre-existing server process has no PID`);
              }
              preExistingPid = pid;
              out.infoNoWaiting('Pre-existing server PID captured:', value(preExistingPid, ValType.PROCESS_ID));

              // Wait for server to be ready and write port file
              const preExistingClient = IntegFactory.thorgClientFactory.createClientForLocal(preExistingPort);
              await IntegFactory.asserter.retryAssert(
                async () => {
                  const pingResponse = await preExistingClient.ping();
                  expect(pingResponse.isReadyForVSC).toBe(true);
                  expect(await portFile.existsAsync()).toBe(true);
                  expect(await portFile.getValue()).toBe(preExistingPort);
                },
                [Error],
                15_000,
                500,
                'Pre-existing server should be healthy and have written port file'
              );

              lifecycleManager = await LifecycleManagerFactory.create(workspace);
              cleanupState.setLifecycleManager(lifecycleManager);
              client = await lifecycleManager.ensureServerReady();
              // Clear reference immediately since lifecycle manager shutdown the server
              // This prevents cleanup from trying to stop an already-stopped process
              cleanupState.clearPreExistingServerProcess();
            });

            afterAll(async () => {
              await cleanupState.cleanup();
            });

            it('THEN should shutdown existing server and start new one', () => {
              expect(lifecycleManager.getServerStatus()).toBe('ready');
              expect(lifecycleManager.wasServerStartedByUs()).toBe(true);
            });

            it('THEN new server should be healthy', async () => {
              const pingResponse = await client.ping();
              expect(pingResponse.isReadyForVSC).toBe(true);
            });

            it('THEN pre-existing server should be stopped', async () => {
              // Always verify we started a new server (meaning old one was stopped)
              expect(lifecycleManager.wasServerStartedByUs()).toBe(true);

              // Verify the pre-existing server (by port and PID) is fully stopped
              const verifier = new ServerShutdownVerifier(preExistingPort, preExistingPid);
              await verifier.assertServerShutdown();
            });
          });

          describe('AND contains port number of running non-thorg server process', () => {
            let workspace: DirectoryWorkspace;
            let portFile: ThorgSystemSingleNumberFile;
            let nonThorgServerPort: number;
            let nonThorgServer: import('http').Server;
            let lifecycleManager: Awaited<ReturnType<typeof LifecycleManagerFactory.create>>;
            let client: ThorgServerClient;

            beforeAll(async () => {
              await TestCleanupCoordinator.ensureCleanState(
                new DirectoryWorkspace(testWorkspace.path),
                out
              );
              workspace = new DirectoryWorkspace(testWorkspace.path);
              portFile = workspace.thorgDir.tmpDir.tmpDir.instance.portFile;

              // Start a simple non-Thorg HTTP server that responds but not as a Thorg server
              const http = await import('http');
              nonThorgServer = http.createServer((req, res) => {
                // Respond with a simple non-Thorg response
                // This ensures the port is reachable but won't respond to Thorg ping correctly
                res.writeHead(200, { 'Content-Type': 'text/plain' });
                res.end('Not a Thorg server');
              });

              // Listen on port 0 to get OS-assigned port
              // Use 127.0.0.1 explicitly to avoid IPv4/IPv6 conflicts
              // Wait for 'listening' event which fires when server is actually ready
              await new Promise<void>((resolve, reject) => {
                nonThorgServer.once('listening', () => {
                  resolve();
                });
                nonThorgServer.once('error', reject);
                nonThorgServer.listen(0, '127.0.0.1');
              });

              const address = nonThorgServer.address();
              if (!address || typeof address === 'string') {
                throw new Error('Failed to get non-Thorg server port');
              }
              nonThorgServerPort = address.port;
              out.infoNoWaiting('Non-Thorg HTTP server started on port:', value(nonThorgServerPort, ValType.PORT));

              // Verify server is actually reachable before proceeding
              await IntegFactory.asserter.retryAssert(
                async () => {
                  const isReachable = await NetworkUtil.isLocalhostPortReachable(nonThorgServerPort);
                  expect(isReachable).toBe(true);
                },
                [Error],
                5000,
                100,
                'Non-Thorg server should be reachable'
              );

              // Write the non-Thorg server port to the port file
              // This mimics the real scenario where the port file exists with a non-Thorg server
              await PortFileManager.writePortFile(portFile.path, nonThorgServerPort);

              lifecycleManager = await LifecycleManagerFactory.create(workspace);
              cleanupState.setLifecycleManager(lifecycleManager);
              client = await lifecycleManager.ensureServerReady();
            }, 30000); // Increase timeout to 30s for this setup

            afterAll(async () => {
              await cleanupState.cleanup();

              // Clean up non-Thorg server
              if (nonThorgServer) {
                await new Promise<void>((resolve, reject) => {
                  nonThorgServer.close((err) => {
                    if (err) reject(err);
                    else resolve();
                  });
                });
              }
            });

            it('THEN should start a new Thorg server on different port', async () => {
              expect(lifecycleManager.getServerStatus()).toBe('ready');
              expect(lifecycleManager.wasServerStartedByUs()).toBe(true);

              const newPort = await portFile.getValue();
              expect(newPort).not.toBe(nonThorgServerPort);
            });

            it('THEN new Thorg server should be healthy', async () => {
              const pingResponse = await client.ping();
              expect(pingResponse.isReadyForVSC).toBe(true);
            });

            it('THEN non-Thorg server should still be running', async () => {
              const isNonThorgServerReachable = await NetworkUtil.isLocalhostPortReachable(nonThorgServerPort);
              expect(isNonThorgServerReachable).toBe(true);
            });

            it('THEN port file should contain new Thorg server port', async () => {
              const newPort = await portFile.getValue();
              expect(await NetworkUtil.isLocalhostPortReachable(newPort)).toBe(true);
              expect(newPort).not.toBe(nonThorgServerPort);
            });
          });
        });

        // ------------------------------------------------------------------------
        // AND branch: Stale port (no server running)
        // ------------------------------------------------------------------------
        describe('AND stale port (no process listening on port)', () => {
          const STALE_PORT = 12345;
          let workspace: DirectoryWorkspace;
          let portFile: ThorgSystemSingleNumberFile;
          let lifecycleManager: Awaited<ReturnType<typeof LifecycleManagerFactory.create>>;
          let client: ThorgServerClient;

          beforeAll(async () => {
            await TestCleanupCoordinator.ensureCleanState(
              new DirectoryWorkspace(testWorkspace.path),
              out
            );
            workspace = new DirectoryWorkspace(testWorkspace.path);
            portFile = workspace.thorgDir.tmpDir.tmpDir.instance.portFile;
            await PortFileManager.writePortFile(portFile.path, STALE_PORT);

            lifecycleManager = await LifecycleManagerFactory.create(workspace);
            cleanupState.setLifecycleManager(lifecycleManager);
            client = await lifecycleManager.ensureServerReady();
          });

          afterAll(async () => {
            await cleanupState.cleanup();
          });

          it('THEN should delete stale file and start new server', () => {
            expect(lifecycleManager.getServerStatus()).toBe('ready');
            expect(lifecycleManager.wasServerStartedByUs()).toBe(true);
          });

          it('THEN new server should be healthy', async () => {
            const pingResponse = await client.ping();
            expect(pingResponse.isReadyForVSC).toBe(true);
          });

          it('THEN port file should contain new server port (not stale)', async () => {
            const newPort = await portFile.getValue();
            expect(newPort).not.toBe(STALE_PORT);
            expect(await NetworkUtil.isLocalhostPortReachable(newPort)).toBe(true);
          });
        });

        // ------------------------------------------------------------------------
        // AND branch: Contains invalid data (non-numeric)
        // ------------------------------------------------------------------------
        describe('AND contains invalid data (non-numeric)', () => {
          let workspace: DirectoryWorkspace;
          let portFile: ThorgSystemSingleNumberFile;
          let lifecycleManager: Awaited<ReturnType<typeof LifecycleManagerFactory.create>>;
          let client: ThorgServerClient;

          beforeAll(async () => {
            await TestCleanupCoordinator.ensureCleanState(
              new DirectoryWorkspace(testWorkspace.path),
              out
            );
            workspace = new DirectoryWorkspace(testWorkspace.path);
            portFile = workspace.thorgDir.tmpDir.tmpDir.instance.portFile;

            const file = new AsgardFile(portFile.path);
            const { mkdir } = await import('fs/promises');
            const parentDir = file.parent;
            if (parentDir !== null) {
              await mkdir(parentDir.path.path, { recursive: true });
            }
            await file.writeText('not-a-number');

            lifecycleManager = await LifecycleManagerFactory.create(workspace);
            cleanupState.setLifecycleManager(lifecycleManager);
            client = await lifecycleManager.ensureServerReady();
          });

          afterAll(async () => {
            await cleanupState.cleanup();
          });

          it('THEN should ignore invalid file and start new server', () => {
            expect(lifecycleManager.getServerStatus()).toBe('ready');
            expect(lifecycleManager.wasServerStartedByUs()).toBe(true);
          });

          it('THEN server should be healthy', async () => {
            const pingResponse = await client.ping();
            expect(pingResponse.isReadyForVSC).toBe(true);
          });
        });

        // ------------------------------------------------------------------------
        // AND branch: Contains empty content
        // ------------------------------------------------------------------------
        describe('AND contains empty content', () => {
          let workspace: DirectoryWorkspace;
          let portFile: ThorgSystemSingleNumberFile;
          let lifecycleManager: Awaited<ReturnType<typeof LifecycleManagerFactory.create>>;
          let client: ThorgServerClient;

          beforeAll(async () => {
            await TestCleanupCoordinator.ensureCleanState(
              new DirectoryWorkspace(testWorkspace.path),
              out
            );
            workspace = new DirectoryWorkspace(testWorkspace.path);
            portFile = workspace.thorgDir.tmpDir.tmpDir.instance.portFile;

            const file = new AsgardFile(portFile.path);
            const { mkdir } = await import('fs/promises');
            const parentDir = file.parent;
            if (parentDir !== null) {
              await mkdir(parentDir.path.path, { recursive: true });
            }
            await file.writeText('');

            lifecycleManager = await LifecycleManagerFactory.create(workspace);
            cleanupState.setLifecycleManager(lifecycleManager);
            client = await lifecycleManager.ensureServerReady();
          });

          afterAll(async () => {
            await cleanupState.cleanup();
          });

          it('THEN should ignore empty file and start new server', () => {
            expect(lifecycleManager.getServerStatus()).toBe('ready');
            expect(lifecycleManager.wasServerStartedByUs()).toBe(true);
          });

          it('THEN server should be healthy', async () => {
            const pingResponse = await client.ping();
            expect(pingResponse.isReadyForVSC).toBe(true);
          });
        });
      });
    });

    // ============================================================================
    // EDGE CASE: Multiple ensureServerReady() calls
    // ============================================================================

    describe('GIVEN server is already running', () => {
      describe('AND ensureServerReady() was already called', () => {
        let workspace: DirectoryWorkspace;
        let lifecycleManager: Awaited<ReturnType<typeof LifecycleManagerFactory.create>>;
        let firstClient: ThorgServerClient;

        beforeAll(async () => {
          await TestCleanupCoordinator.ensureCleanState(
            new DirectoryWorkspace(testWorkspace.path),
            out
          );
          workspace = new DirectoryWorkspace(testWorkspace.path);
          lifecycleManager = await LifecycleManagerFactory.create(workspace);
          cleanupState.setLifecycleManager(lifecycleManager);
          firstClient = await lifecycleManager.ensureServerReady();
        });

        describe('WHEN ensureServerReady() is called again', () => {
          let secondClient: ThorgServerClient;

          beforeAll(async () => {
            secondClient = await lifecycleManager.ensureServerReady();
          });

          afterAll(async () => {
            await cleanupState.cleanup();
          });

          it('THEN should return same client without restarting', () => {
            expect(secondClient).toBe(firstClient);
            expect(lifecycleManager.getServerStatus()).toBe('ready');
          });
        });
      });
    });

    // ============================================================================
    // EDGE CASE: Restart after clean shutdown
    // ============================================================================

    describe('GIVEN server was started', () => {
      describe('AND then cleanly shut down', () => {
        let workspace: DirectoryWorkspace;
        let lifecycleManager: Awaited<ReturnType<typeof LifecycleManagerFactory.create>>;
        let portFile: ThorgSystemSingleNumberFile;
        let firstServerPort: number;
        let firstServerPid: number | null = null;

        beforeAll(async () => {
          await TestCleanupCoordinator.ensureCleanState(
            new DirectoryWorkspace(testWorkspace.path),
            out
          );
          workspace = new DirectoryWorkspace(testWorkspace.path);
          portFile = workspace.thorgDir.tmpDir.tmpDir.instance.portFile;

          lifecycleManager = await LifecycleManagerFactory.create(workspace);
          cleanupState.setLifecycleManager(lifecycleManager);
          const client = await lifecycleManager.ensureServerReady();

          // Get port and PID from server
          firstServerPort = await portFile.getValue();
          const pingResponse = await client.ping();
          firstServerPid = pingResponse.pid;

          // Ensure we got a valid PID
          if (typeof firstServerPid !== 'number' || isNaN(firstServerPid)) {
            throw new Error(`Invalid PID from ping response: ${firstServerPid} (type: ${typeof firstServerPid})`);
          }

          await lifecycleManager.shutdownServer();
        });

        describe('THEN after shutdown completes', () => {
          it('THEN server is shutdown', async () => {
            // Wait for server to fully shutdown - verify both port and PID
            const verifier = new ServerShutdownVerifier(firstServerPort!, firstServerPid!);
            await verifier.assertServerShutdown();
          });

          describe('WHEN ensureServerReady() is called again', () => {
            let client: ThorgServerClient;

            beforeAll(async () => {
              client = await lifecycleManager.ensureServerReady();
            });

            afterAll(async () => {
              await cleanupState.cleanup();
            });

            it('THEN should start a fresh server', () => {
              expect(lifecycleManager.getServerStatus()).toBe('ready');
              expect(lifecycleManager.wasServerStartedByUs()).toBe(true);
            });

            it('THEN server should be healthy', async () => {
              const pingResponse = await client.ping();
              expect(pingResponse.isReadyForVSC).toBe(true);
            });
          });
        });
      });
    });

    // ============================================================================
    // EDGE CASE: shutdownServer() makes port unreachable
    // ============================================================================

    describe('GIVEN server is running', () => {
      describe('AND server is healthy', () => {
        let workspace: DirectoryWorkspace;
        let lifecycleManager: Awaited<ReturnType<typeof LifecycleManagerFactory.create>>;
        let portFile: ThorgSystemSingleNumberFile;
        let serverPort: number;

        beforeAll(async () => {
          await TestCleanupCoordinator.ensureCleanState(
            new DirectoryWorkspace(testWorkspace.path),
            out
          );
          workspace = new DirectoryWorkspace(testWorkspace.path);
          portFile = workspace.thorgDir.tmpDir.tmpDir.instance.portFile;

          lifecycleManager = await LifecycleManagerFactory.create(workspace);
          cleanupState.setLifecycleManager(lifecycleManager);
          await lifecycleManager.ensureServerReady();
          serverPort = await portFile.getValue();
        });

        describe('WHEN shutdownServer() is called', () => {
          beforeAll(async () => {
            await lifecycleManager.shutdownServer();
          });

          afterAll(async () => {
            await cleanupState.cleanup();
          });

          it('THEN status should be stopped', () => {
            expect(lifecycleManager.getServerStatus()).toBe('stopped');
          });

          it('THEN port should become unreachable', async () => {
            const isReachable = await NetworkUtil.isLocalhostPortReachable(serverPort);
            expect(isReachable).toBe(false);
          });
        });
      });
    });
  },
  180_000
);

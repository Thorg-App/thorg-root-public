import { afterAll, describe, expect, it } from 'vitest';
import { IntegFactory, ProcessUtil } from '../../../../testUtil';
import { ValType, value } from '@thorg/core-shared';
import { ThorgServerLifecycleManagerImpl } from './ThorgServerLifecycleManagerImpl';
import { DirectoryWorkspace } from '../../../file';
import { LifecycleManagerFactory } from './testutil/LifecycleManagerTestUtil.testutil';
import { ServerShutdownVerifier } from './testutil/ServerShutdownVerifier.testutil';
import { PlatformDetector } from "../../../util";

let lifecycleManager: Awaited<ReturnType<typeof LifecycleManagerFactory.create>> | null = null;
let client: Awaited<ReturnType<ThorgServerLifecycleManagerImpl['ensureServerReady']>> | null = null;
let serverPort: number | null = null;
let serverPid: number | null = null;

const howManyTimesToRepeat = 10;
const timeoutPerSingleRepeat = 20_000;

// Making this load test much more lax on Windows as CI box is
// severely underpowered.
// With the processor at 4,000 multithreaded ranking
// https://www.cpubenchmark.net/cpu.php?cpu=Intel+Celeron+N5095+%40+2.00GHz&id=4472
//
// While the even M1 scores 14,000
// https://www.cpubenchmark.net/cpu.php?cpu=Apple+M1+8+Core+3200+MHz&id=4104
const p90ThresholdForServerStart = PlatformDetector.isUnixy() ? 5_000 : 10_000;
const howManyNotes = PlatformDetector.isUnixy() ? 3000 : 500;

describe.sequential(
  `ThorgServerLifecycleManagerImpl.loadtest.ts with [${howManyTimesToRepeat}] repeats`,
  async () => {
    const out = IntegFactory.outFactory.getOutForClass('ThorgServerLifecycleManagerImpl.loadtest');

    const testWorkspace = await IntegFactory.thorgTestWorkspaceFactory.getWorkspaceWithHowManyNotes(howManyNotes);
    // Create DirectoryWorkspace from TestWorkspace
    const workspaceDir = new DirectoryWorkspace(testWorkspace.path);

    const millisTakenToStart: number[] = [];

    for (let runId = 1; runId <= howManyTimesToRepeat; runId++) {
      describe(
        `GIVEN a brand new workspace at [${testWorkspace.pathString}] run #${runId}`,
        {
          timeout: howManyTimesToRepeat * timeoutPerSingleRepeat,
        },
        () => {
          it('Print workspace path', () => {
            out.infoNoWaiting('Workspace:', value(testWorkspace.path, ValType.FILE_PATH));
          });

          describe('WHEN we create lifecycle manager', () => {
            it('WHEN lifecycle manager is created', async () => {
              lifecycleManager = await LifecycleManagerFactory.create(workspaceDir);

              expect(lifecycleManager).toBeDefined();
              expect(lifecycleManager).not.toBeNull();
              expect(lifecycleManager!.getServerStatus()).toBe('idle');
              expect(lifecycleManager!.isServerReady()).toBe(false);
              expect(lifecycleManager!.getClient()).toBeNull();
            });

            describe('WHEN we start the server using lifecycle manager', async () => {
              it('AFTER ensureServerReady is called', async () => {
                const startTime = Date.now();

                client = await lifecycleManager!.ensureServerReady();

                const endTime = Date.now();

                millisTakenToStart.push(endTime - startTime);
              });

              it('THEN server should respond to ping as healthy', async () => {
                const pingResponse = await client!.ping();
                expect(pingResponse.isReadyForVSC).toBe(true);

                // Capture server port and PID from ping response for shutdown verification
                const portFile = workspaceDir.thorgDir.tmpDir.tmpDir.instance.portFile;
                serverPort = await portFile.getValue();
                serverPid = pingResponse.pid;
              });

              describe('WHEN we shutdown the server', () => {
                it('Make the shutdownServer call', async () => {
                  await lifecycleManager!.shutdownServer();
                });

                it('THEN is server ready is false', () => {
                  expect(lifecycleManager!.isServerReady()).toBe(false);
                });

                it('THEN lifecycle properties adjust', async () => {
                  expect(lifecycleManager!.getServerStatus()).toBe('stopped');
                  expect(lifecycleManager!.getClient()).toBeNull();
                });

                it('THEN server should no longer be reachable via ping', async () => {
                  await IntegFactory.asserter.retryAssert(
                    async () => {
                      const pingResponse = await client!.ping();
                      expect(pingResponse.isReachable).toBe(false);
                    },
                    [Error],
                    5000,
                    500,
                    'Server should not be reachable after shutdown'
                  );
                });

                it('THEN port and PID should be fully shut down', async () => {
                  const verifier = new ServerShutdownVerifier(serverPort!, serverPid!);
                  await verifier.assertServerShutdown();
                });
              });
            });
          });

          afterAll(async () => {
            if (lifecycleManager !== null) {
              try {
                await lifecycleManager.shutdownServer();
              } catch (error) {
                out.warnNoWaiting(
                  'Error during lifecycle manager shutdown in afterAll',
                  value(error, ValType.ERROR)
                );
              }
            }
          });
        }
      );
    }

    describe(`VERIFY millis taken to start for howManyNotes=[${howManyNotes}]`, () => {
      it('VERIFY expected number of timings', () => {
        expect(millisTakenToStart.length).toBe(howManyTimesToRepeat);
      });

      it(`VERIFY P90 millis taken to start is within threshold of [${p90ThresholdForServerStart}ms] for howManyNotes=[${howManyNotes}]`, () => {
        // Sort the array in ascending order
        const sorted = [...millisTakenToStart].sort((a, b) => a - b);

        // Calculate P90 index
        const p90Index = Math.ceil(sorted.length * 0.9) - 1;
        const p90Millis = sorted[p90Index];

        out.infoNoWaiting(`Millis taken to start: ${sorted}`);
        out.infoNoWaiting(`P90 millis taken to start out of ${howManyTimesToRepeat} runs: ${p90Millis} ms`);

        expect(p90Millis).toBeLessThan(p90ThresholdForServerStart);
      });
    });
  }
);

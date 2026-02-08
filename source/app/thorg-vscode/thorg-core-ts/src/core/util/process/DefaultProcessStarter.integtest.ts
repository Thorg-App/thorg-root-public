import { describe, expect, it, vi, type Mock } from 'vitest';
import { DefaultProcessStarter } from './DefaultProcessStarter';
import { Out, OutFactory } from '@thorg/core-shared';
import { NO_TIMEOUT, ProcessCallbacks } from './ProcessStarterOptions';
import { readFileSync } from 'fs';
import path from 'node:path';
import { PlatformDetector } from '../platform';

describe('DefaultProcessStarter Integ test', () => {
  describe('WHEN Running console out in subprocess', async () => {
    const testData = new TestData();
    const starter = testData.processor;

    const { callbackCollector, collectingCallbacks } = getCollectingCallbacks();

    const proc = await starter.start({
      /**
       * The process.execPath property returns the absolute pathname of
       * the executable that started the Node.js process. */
      executable: process.execPath,
      args: ['-e', `console.log('hello-from-node')`],
      callbacks: collectingCallbacks,
      processTimeout: NO_TIMEOUT,
    });
    await proc.completion;

    describe('Assert callbacks were called appropriately:', () => {
      it('stdOut', () => {
        expect(callbackCollector.stdOut.length).toBe(1);
        expect(callbackCollector.stdOut[0]).toBe('hello-from-node\n');
      });

      it('stdErr', () => {
        expect(callbackCollector.stdErr.length).toBe(0);
      });

      it('exit', () => {
        expect(callbackCollector.exit.length).toBe(1);
        expect(callbackCollector.exit[0].code).toBe(0);
        expect(callbackCollector.exit[0].signal).toBe(null);
      });
    });

    describe('When stopping already completed process', () => {
      it('THEN we should NOT call SIGTERM', () => {
        proc.requestToStop();

        let infoMock = testData.mockOut.infoNoWaiting as Mock;

        expect(infoMock.mock.calls[infoMock.mock.calls.length - 1][0]).toBe(
          'process_not_running_or_no_pid_to_request_stop'
        );
      });
    });
  });

  it('GIVEN a child that heartbeats WHEN requestToStop() THEN we saw a heartbeat & process terminated', async () => {
    const testData = new TestData();
    const starter = testData.processor;

    const scriptToExecute = readScriptAsSingleLine();

    const { callbackCollector, collectingCallbacks } = getCollectingCallbacks();

    // 3) Start the process
    const proc = await starter.start({
      executable: process.execPath,
      args: ['-e', scriptToExecute], // Pass the single-line wrapper script
      callbacks: collectingCallbacks,
      processTimeout: NO_TIMEOUT,
    });

    // 4) Wait for at least one heartbeat (polling instead of fixed delay for cross-platform reliability)
    // Windows has slower process startup, so fixed delays are unreliable.
    await waitForCondition(
      () => callbackCollector.stdOut.some((s) => s.startsWith('heartbeat#')),
      { timeoutMs: 5000, pollIntervalMs: 50 }
    );

    // 5) Request stop (sends SIGTERM)
    await proc.requestToStop();

    await delay(50);

    // 6) Confirm we saw a heartbeat (guaranteed by waitForCondition above)
    expect(callbackCollector.stdOut.some((s) => s.startsWith('heartbeat#'))).toBe(true);

    // On Unix-like systems, the process receives SIGTERM and can handle it gracefully.
    // On Windows, SIGTERM is not supported - the process is terminated immediately
    // without invoking signal handlers.
    if (PlatformDetector.isUnixy()) {
      expect(callbackCollector.stdOut.some((s) => s.startsWith('got-sigterm'))).toBe(true);
    }

    // Confirm process completion (works on all platforms)
    await proc.completion;
  });
});

class TestData {
  public readonly mockOut: Out;
  public readonly mockOutFactory: OutFactory;
  public readonly processor: DefaultProcessStarter;

  constructor() {
    // Mock the Out class
    this.mockOut = {
      infoNoWaiting: vi.fn(),
      debugNoWaiting: vi.fn(),
      warnNoWaiting: vi.fn(),
      errorNoWaiting: vi.fn(),
    } as unknown as Out;

    this.mockOutFactory = {
      getOutForClass: vi.fn(() => this.mockOut),
    } as unknown as OutFactory;

    this.processor = new DefaultProcessStarter(this.mockOutFactory);
  }
}

async function delay(millis: number) {
  await new Promise((res) => setTimeout(res, millis));
}

/**
 * Polls until the condition returns true or timeout is reached.
 * Throws if condition is not met within the timeout.
 */
async function waitForCondition(
  condition: () => boolean,
  options: { timeoutMs: number; pollIntervalMs: number }
): Promise<void> {
  const startTime = Date.now();
  while (Date.now() - startTime < options.timeoutMs) {
    if (condition()) {
      return;
    }
    await delay(options.pollIntervalMs);
  }
  throw new Error(`Condition not met within ${options.timeoutMs}ms`);
}

function readScriptAsSingleLine(testFixtureName: string = 'heartbeat.js') {
  // load our external JS “heartbeat” helper
  const fixturePath = path.resolve(__dirname, '__fixtures__', testFixtureName);
  const heartbeatScriptContent = readFileSync(fixturePath, 'utf8');

  // Encode the script to Base64 and create a wrapper to execute it.
  // This avoids issues with multi-line scripts passed via `node -e` on Windows.
  const base64EncodedScript = Buffer.from(heartbeatScriptContent).toString('base64');

  return `eval(Buffer.from('${base64EncodedScript}', 'base64').toString())`;
}

function getCollectingCallbacks() {
  const callbackCollector = {
    stdOut: [] as string[],
    stdErr: [] as string[],
    exit: [] as { code: number; signal: NodeJS.Signals | null }[],
  };

  const collectingCallbacks: ProcessCallbacks = {
    onStdOut: (data: string) => {
      callbackCollector.stdOut.push(data);
    },
    onStdErr: (data: string) => {
      callbackCollector.stdErr.push(data);
    },
    onExit: (code: number | null, signal: NodeJS.Signals | null) => {
      callbackCollector.exit.push({ code: code as number, signal: signal });
    },
  };
  return { callbackCollector, collectingCallbacks };
}

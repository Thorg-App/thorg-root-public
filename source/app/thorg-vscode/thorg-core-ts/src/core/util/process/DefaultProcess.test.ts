import { describe, it, expect, vi, beforeEach } from 'vitest';
import { type ResultPromise } from 'execa';
import { DefaultProcess } from './DefaultProcess';
import { ProcessErrorMessages } from './ProcessErrorMessages';
import { ProcessError } from './ProcessError';
import { Out, OutFactory } from '@thorg/core-shared';

// Mock the Out class
const mockOut = {
  infoNoWaiting: vi.fn(),
  debugNoWaiting: vi.fn(),
  warnNoWaiting: vi.fn(),
  errorNoWaiting: vi.fn(),
} as unknown as Out;

const mockOutFactory = {
  getOutForClass: vi.fn(() => mockOut),
} as unknown as OutFactory;

describe('DefaultProcess', () => {
  let mockExecaProcess: any;
  let defaultProcess: DefaultProcess;

  beforeEach(() => {
    vi.clearAllMocks();

    // Create a mock that acts like a Promise (ResultPromise extends Promise<Result>)
    // The .catch() is needed because DefaultProcess wraps it in createCompletionPromise()
    const neverResolvingPromise = new Promise(() => {});

    mockExecaProcess = {
      pid: 12345,
      exitCode: null,
      killed: false,
      stdout: null,
      stderr: null,
      kill: vi.fn(),
      on: vi.fn(),
      removeListener: vi.fn(),
      // Promise methods - ResultPromise extends Promise<Result>
      then: neverResolvingPromise.then.bind(neverResolvingPromise),
      catch: neverResolvingPromise.catch.bind(neverResolvingPromise),
      finally: neverResolvingPromise.finally.bind(neverResolvingPromise),
    };

    defaultProcess = new DefaultProcess(mockExecaProcess as ResultPromise, mockOutFactory);
  });

  describe('requestToStop()', () => {
    it('should return early if process already exited (exitCode is not null)', async () => {
      mockExecaProcess.exitCode = 0;

      await defaultProcess.requestToStop();

      expect(mockExecaProcess.kill).not.toHaveBeenCalled();
      expect(mockOut.infoNoWaiting).toHaveBeenCalledWith(
        'process_not_running_or_no_pid_to_request_stop',
        expect.objectContaining({ value: 12345, valType: expect.objectContaining({ name: 'PROCESS_ID' }) }),
        expect.objectContaining({ value: 0, valType: expect.objectContaining({ name: 'EXIT_CODE' }) }),
        expect.objectContaining({ value: false, valType: expect.objectContaining({ name: 'BOOLEAN' }) })
      );
    });

    it('should return early if process already killed (killed is true)', async () => {
      mockExecaProcess.killed = true;

      await defaultProcess.requestToStop();

      expect(mockExecaProcess.kill).not.toHaveBeenCalled();
      expect(mockOut.infoNoWaiting).toHaveBeenCalledWith(
        'process_not_running_or_no_pid_to_request_stop',
        expect.objectContaining({ value: 12345, valType: expect.objectContaining({ name: 'PROCESS_ID' }) }),
        expect.objectContaining({ value: null, valType: expect.objectContaining({ name: 'EXIT_CODE' }) }),
        expect.objectContaining({ value: true, valType: expect.objectContaining({ name: 'BOOLEAN' }) })
      );
    });

    it('should return early if no PID', async () => {
      mockExecaProcess.pid = undefined;

      await defaultProcess.requestToStop();

      expect(mockExecaProcess.kill).not.toHaveBeenCalled();
      // It should also log in this case
      expect(mockOut.infoNoWaiting).toHaveBeenCalledWith(
        'process_not_running_or_no_pid_to_request_stop',
        expect.objectContaining({ value: undefined, valType: expect.objectContaining({ name: 'PROCESS_ID' }) }),
        expect.objectContaining({ value: null, valType: expect.objectContaining({ name: 'EXIT_CODE' }) }),
        expect.objectContaining({ value: false, valType: expect.objectContaining({ name: 'BOOLEAN' }) })
      );
    });

    it('should send SIGTERM if process is running', async () => {
      mockExecaProcess.kill.mockReturnValue(true); // Simulate signal sent successfully

      await defaultProcess.requestToStop();

      expect(mockExecaProcess.kill).toHaveBeenCalledWith('SIGTERM');
      expect(mockOut.infoNoWaiting).toHaveBeenCalledWith(
        'attempting_to_request_process_stop_with_sigterm',
        expect.objectContaining({ value: 12345, valType: expect.objectContaining({ name: 'PROCESS_ID' }) })
      );
      expect(mockOut.debugNoWaiting).toHaveBeenCalledWith(
        'sigterm_sent_to_process',
        expect.objectContaining({ value: 12345, valType: expect.objectContaining({ name: 'PROCESS_ID' }) })
      );
    });

    it('should log info if SIGTERM kill() returns false (process already exited)', async () => {
      mockExecaProcess.kill.mockReturnValue(false); // kill returns false if process already exited

      await defaultProcess.requestToStop();

      expect(mockOut.infoNoWaiting).toHaveBeenCalledWith(
        'sigterm_not_sent_process_may_have_already_exited',
        expect.objectContaining({ value: 12345, valType: expect.objectContaining({ name: 'PROCESS_ID' }) }),
        expect.objectContaining({ value: null, valType: expect.objectContaining({ name: 'EXIT_CODE' }) }),
        expect.objectContaining({ value: false, valType: expect.objectContaining({ name: 'BOOLEAN' }) })
      );
    });

    it('should handle requestToStop in progress correctly', async () => {
      mockExecaProcess.kill.mockReturnValue(true);

      // Since requestToStop is mostly synchronous (except for being an async function),
      // both calls will likely complete and call kill(). But we can test that if
      // a call is made while one is in the try block, it would detect the in-progress state.

      // Start both calls immediately
      const request1 = defaultProcess.requestToStop();
      const request2 = defaultProcess.requestToStop();

      await Promise.all([request1, request2]);

      // Both calls will complete since kill() is synchronous, so expect 2 calls
      expect(mockExecaProcess.kill).toHaveBeenCalledTimes(2);
      expect(mockExecaProcess.kill).toHaveBeenCalledWith('SIGTERM');
    });

    it('should throw ProcessError if execaProcess.kill() throws an error', async () => {
      const killError = new Error('Failed to send signal');
      mockExecaProcess.kill.mockImplementation(() => {
        throw killError;
      });

      await expect(defaultProcess.requestToStop()).rejects.toThrow(ProcessError);
      await expect(defaultProcess.requestToStop()).rejects.toThrow(
        ProcessErrorMessages.PROCESS_STOP_REQUEST_FAILED
      );

      // The method was called twice above, so error logging should happen twice
      expect(mockOut.errorNoWaiting).toHaveBeenCalledTimes(2);
      expect(mockOut.errorNoWaiting).toHaveBeenCalledWith(
        ProcessErrorMessages.PROCESS_STOP_REQUEST_FAILED,
        expect.objectContaining({ value: 12345, valType: expect.objectContaining({ name: 'PROCESS_ID' }) }),
        expect.objectContaining({ error: killError, valType: expect.objectContaining({ name: 'ERROR_TS' }) })
      );
    });
  });

  describe('pid', () => {
    it('should return the process PID', () => {
      expect(defaultProcess.pid).toBe(12345);
    });
  });

  describe('exitCode', () => {
    it('should return the process exitCode', () => {
      mockExecaProcess.exitCode = 0;
      expect(defaultProcess.exitCode).toBe(0);
    });

    it('should return null if process has not exited', () => {
      mockExecaProcess.exitCode = null;
      expect(defaultProcess.exitCode).toBe(null);
    });
  });

  describe('killed', () => {
    it('should return the process killed status', () => {
      mockExecaProcess.killed = true;
      expect(defaultProcess.killed).toBe(true);
    });

    it('should return false if process has not been killed', () => {
      mockExecaProcess.killed = false;
      expect(defaultProcess.killed).toBe(false);
    });
  });
});

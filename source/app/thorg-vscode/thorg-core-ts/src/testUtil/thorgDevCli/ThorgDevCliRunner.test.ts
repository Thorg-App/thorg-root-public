/// <reference types="vitest/globals" />
import { describe, it, expect, beforeEach } from 'vitest';
import { vi } from 'vitest';
import { ThorgDevCliRunner } from './ThorgDevCliRunner';
import { ThorgDevCliRunOptions } from './ThorgDevCliRunOptions';
import { ProcessStarter, Process } from '../../core/util/process';
import { TestPathFinder } from '../path/TestPathFinder';
import { AbsoluteFilePath } from '../../core/file/path/AbsoluteFilePath';
import { FileError } from '../../core/file/exception/FileError';
import { ThorgDevCliError } from './exception';
import { Out, OutFactory } from '@thorg/core-shared';
import { DevCliCacher } from './DevCliCacher';
import { JavaDiagnostics } from './JavaDiagnostics';
import { TestPaths } from '../path/TestPaths';

// Mock dependencies
vi.mock('../path/PathFinder');

describe('ThorgDevCliRunner', () => {
  const testJavaPath = TestPaths.javaExecutable();
  const testJarPath = TestPaths.jarPath('thorgDevCli-1.0.0-uberJar.jar');

  let runner: ThorgDevCliRunner;
  // @ts-ignore - vi namespace issue with vitest globals
  let mockProcessStarter: vi.Mocked<ProcessStarter>;
  // @ts-ignore - vi namespace issue with vitest globals
  let mockDevCliCacher: vi.Mocked<DevCliCacher>;
  // @ts-ignore - vi namespace issue with vitest globals
  let mockPathFinder: vi.Mocked<TestPathFinder>;
  // @ts-ignore - vi namespace issue with vitest globals
  let mockOutFactory: vi.Mocked<OutFactory>;
  // @ts-ignore - vi namespace issue with vitest globals
  let mockOut: vi.Mocked<Out>;
  // @ts-ignore - vi namespace issue with vitest globals
  let mockProcess: vi.Mocked<Process>;
  // @ts-ignore - vi namespace issue with vitest globals
  let mockFilePath: vi.Mocked<AbsoluteFilePath>;
  // @ts-ignore - vi namespace issue with vitest globals
  let mockJavaDiagnostics: vi.Mocked<JavaDiagnostics>;

  beforeEach(() => {
    vi.clearAllMocks();

    // Mock Out
    mockOut = {
      infoNoWaiting: vi.fn(),
      errorNoWaiting: vi.fn(),
      warnNoWaiting: vi.fn(),
      debugNoWaiting: vi.fn(),
      trace: vi.fn(),
      log: vi.fn(),
    };

    // Mock OutFactory
    mockOutFactory = {
      getOutForClass: vi.fn().mockReturnValue(mockOut),
    } as any;

    // Mock Process
    mockProcess = {
      pid: 12345,
      completion: Promise.resolve({
        stdout: 'CLI output',
        stderr: '',
        exitCode: 0,
        signal: null,
        command: 'java -jar test.jar',
        failed: false,
      } as any),
      requestToStop: vi.fn(),
      stdout: null,
      stderr: null,
      exitCode: null,
      killed: false,
    };

    // Mock ProcessStarter
    mockProcessStarter = {
      start: vi.fn().mockResolvedValue(mockProcess),
    };

    // Mock FilePath with both sync and async methods
    mockFilePath = {
      path: testJarPath,
      verifyIsFile: vi.fn(), // Legacy sync method
      verifyIsFileAsync: vi.fn(), // New async method
      existsAsync: vi.fn(), // New async method
      verifyExistsAsync: vi.fn(), // New async method
      verifyDoesNotExistAsync: vi.fn(), // New async method
      verifyIsDirectoryAsync: vi.fn(), // New async method
      deleteIfExists: vi.fn(), // New async method
      resolve: vi.fn(),
      parent: vi.fn(),
      exists: vi.fn(),
      verifyExists: vi.fn(),
      toFile: vi.fn(),
      toDirectory: vi.fn(),
      toVal: vi.fn(),
    } as any;

    // Mock PathFinder
    mockPathFinder = {
      thorgDevCliJarPath: vi.fn().mockReturnValue(mockFilePath),
      thorgServerJarPath: vi.fn(),
      thorgRoot: vi.fn(),
    } as any;

    mockDevCliCacher = {
      thorgDevCliJarPathCached: vi.fn().mockResolvedValue(mockFilePath),
    } as any;

    // Mock JavaDiagnostics - validates successfully by default
    mockJavaDiagnostics = {
      validateJavaExecutableAsync: vi.fn().mockResolvedValue({ isValid: true }),
      captureJavaVersionAsync: vi.fn().mockResolvedValue({ success: true, version: 'openjdk 21.0.1' }),
      gatherDiagnosticsAsync: vi.fn().mockResolvedValue(`=== Java Diagnostics ===\nJava path: [${testJavaPath}]\nExecutable valid: [true]`),
    } as any;

    runner = new ThorgDevCliRunner(mockProcessStarter, mockDevCliCacher, mockOutFactory, mockPathFinder, mockJavaDiagnostics);
  });

  describe('constructor', () => {
    it('should initialize correctly', () => {
      expect(mockOutFactory.getOutForClass).toHaveBeenCalledWith('ThorgDevCliRunner');
      expect(mockOut.infoNoWaiting).toHaveBeenCalledWith('ThorgDevCliRunner_initialized');
    });
  });

  describe('run', () => {
    beforeEach(() => {
      // Mock both sync and async verification methods to succeed by default
      mockFilePath.verifyIsFile.mockImplementation(() => {
        // Do nothing - successful verification
      });

      mockFilePath.verifyIsFileAsync.mockResolvedValue(undefined);
      mockFilePath.existsAsync.mockResolvedValue(true);
      mockFilePath.verifyExistsAsync.mockResolvedValue(undefined);
      mockFilePath.verifyDoesNotExistAsync.mockResolvedValue(undefined);
      mockFilePath.verifyIsDirectoryAsync.mockResolvedValue(undefined);
      mockFilePath.deleteIfExists.mockResolvedValue(undefined);

      mockFilePath.exists.mockImplementation(() => {
        return true; // Simulate that the file exists
      });
    });

    it('should run CLI successfully with required options', async () => {
      const options: ThorgDevCliRunOptions = {
        mainClassNameFullyResolved: 'com.example.TestMain',
        cliArgs: ['test-command', '--flag'],
        javaExecutablePath: new AbsoluteFilePath(testJavaPath),
      };

      const result = await runner.run(options);

      expect(mockFilePath.verifyIsFileAsync).toHaveBeenCalled();
      expect(result.isSuccess).toBe(true);
      expect(result.stdout).toBe('CLI output');
      expect(result.stderr).toBe('');
      expect(result.exitCode).toBe(0);
      expect(result.signal).toBe(null);
      expect(result.command).toBe('java -jar test.jar');
      expect(result.commandArgs).toEqual([
        '-cp',
        testJarPath,
        'com.example.TestMain',
        'test-command',
        '--flag',
      ]);

      expect(mockProcessStarter.start).toHaveBeenCalledWith(
        expect.objectContaining({
          executable: testJavaPath,
          args: [
            '-cp',
            testJarPath,
            'com.example.TestMain',
            'test-command',
            '--flag',
          ],
          shell: false,
        })
      );
    });

    it('should run CLI with custom options', async () => {
      const testCustomCwd = TestPaths.custom('custom', 'cwd');
      const testCustomJava = TestPaths.custom('custom', 'java');

      const options: ThorgDevCliRunOptions = {
        mainClassNameFullyResolved: 'com.example.CustomMain',
        cliArgs: ['test-command'],
        cwd: new AbsoluteFilePath(testCustomCwd),
        env: { CUSTOM_VAR: 'value' },
        timeoutMs: 5000,
        javaExecutablePath: new AbsoluteFilePath(testCustomJava),
        onStdOut: vi.fn(),
        onStdErr: vi.fn(),
      };

      await runner.run(options);

      expect(mockFilePath.verifyIsFileAsync).toHaveBeenCalled();
      expect(mockProcessStarter.start).toHaveBeenCalledWith(
        expect.objectContaining({
          executable: testCustomJava,
          args: ['-cp', testJarPath, 'com.example.CustomMain', 'test-command'],
          cwd: options.cwd,
          env: expect.objectContaining({ CUSTOM_VAR: 'value' }),
          processTimeout: 5000,
        })
      );
    });

    it('should throw error if javaExecutablePath is not provided', async () => {
      const options: ThorgDevCliRunOptions = {
        mainClassNameFullyResolved: 'com.example.TestMain',
        cliArgs: ['test-command'],
      } as any; // Type cast to bypass TypeScript check

      await expect(runner.run(options)).rejects.toThrow('javaExecutablePath is required');
    });

    it('should handle JAR file verification failure with clear error message', async () => {
      const fileError = new FileError({
        message: 'File not found',
        filePath: mockFilePath,
      });
      mockFilePath.verifyIsFileAsync.mockRejectedValue(fileError);

      const options: ThorgDevCliRunOptions = {
        mainClassNameFullyResolved: 'com.example.TestMain',
        cliArgs: ['test-command'],
        javaExecutablePath: new AbsoluteFilePath(testJavaPath),
      };

      try {
        await runner.run(options);
        expect.fail('Expected ThorgDevCliError to be thrown');
      } catch (e: unknown) {
        expect(e).toBeInstanceOf(ThorgDevCliError);
        const error = e as ThorgDevCliError;
        expect(error.message).toContain('JAR file not found');
        expect(error.message).toContain(mockFilePath.path);
        expect(error.cause).toBe(fileError);
      }

      expect(mockFilePath.verifyIsFileAsync).toHaveBeenCalled();
      expect(mockProcessStarter.start).not.toHaveBeenCalled();
    });

    it('should throw ThorgDevCliError on process execution failure (promise reject)', async () => {
      // Create a proper Error object that mimics ExecaError
      const execaError = Object.assign(new Error('Command failed with exit code 1'), {
        shortMessage: 'Command failed',
        stdout: 'partial output',
        stderr: 'error output',
        exitCode: 1,
        signal: null,
        command: 'java -jar test.jar',
        args: ['-jar', 'test.jar'],
      });

      mockProcess.completion = Promise.reject(execaError);

      const options: ThorgDevCliRunOptions = {
        mainClassNameFullyResolved: 'com.example.TestMain',
        cliArgs: ['test-command'],
        javaExecutablePath: new AbsoluteFilePath(testJavaPath),
      };

      try {
        await runner.run(options);
        expect.fail('Expected ThorgDevCliError to be thrown');
      } catch (e: any) {
        expect(e).toBeInstanceOf(ThorgDevCliError);
        expect(e.message).toContain('Command failed');
        expect(e.stdout).toBe('partial output');
        expect(e.stderr).toBe('error output');
        expect(e.exitCode).toBe(1);
        expect(e.signal).toBeNull();
        expect(e.command).toBe('java -jar test.jar');
        expect(e.commandArgs).toEqual(['-jar', 'test.jar']);
        expect(e.cause).toBe(execaError);
        expect(e.values.some((v: any) => v.name === 'exitCode' && v.value === 1)).toBe(true);
      }
    });

    it('should throw ThorgDevCliError if process resolves but indicates failure (e.g. non-zero exit code)', async () => {
      const testMockCwd = TestPaths.custom('mock', 'cwd');

      const mockExecaResult = {
        stdout: 'output with error',
        stderr: 'some error detail',
        exitCode: 2, // Non-zero exit code
        signal: null,
        command: 'java -jar test.jar',
        failed: true, // Key indicator from execa
        timedOut: false,
        isCanceled: false,
        // other ExecaReturnValue fields if necessary for compilation
        cwd: testMockCwd,
        duration: 100,
        originalMessage: '',
        escapedCommand: 'java -jar test.jar',
      };
      mockProcess.completion = Promise.resolve(mockExecaResult as any); // Cast as any for simplicity

      const options: ThorgDevCliRunOptions = {
        mainClassNameFullyResolved: 'com.example.TestMain',
        cliArgs: ['test-command'],
        javaExecutablePath: new AbsoluteFilePath(testJavaPath),
      };

      try {
        await runner.run(options);
        expect.fail('Expected ThorgDevCliError to be thrown');
      } catch (e: any) {
        expect(e).toBeInstanceOf(ThorgDevCliError);
        expect(e.message).toContain('ThorgDevCli command failed with exit code: 2');
        expect(e.stdout).toBe('output with error');
        expect(e.stderr).toBe('some error detail');
        expect(e.exitCode).toBe(2);
        expect(e.signal).toBeNull();
        expect(e.command).toBe('java -jar test.jar');
        // commandArgs in this path will be the ones constructed by ThorgDevCliRunner
        const expectedArgs = [
          '-cp',
          testJarPath,
          'com.example.TestMain',
          'test-command',
        ];
        expect(e.commandArgs).toEqual(expectedArgs);
        // Note: cause property should not exist when no underlying error caused this failure
        expect(e.values.some((v: any) => v.name === 'exitCode' && v.value === 2)).toBe(true);
      }
    });

    it('should call stdout and stderr callbacks', async () => {
      const onStdOut = vi.fn();
      const onStdErr = vi.fn();
      const options: ThorgDevCliRunOptions = {
        mainClassNameFullyResolved: 'com.example.TestMain',
        cliArgs: ['test-command'],
        javaExecutablePath: new AbsoluteFilePath(testJavaPath),
        onStdOut,
        onStdErr,
      };

      await runner.run(options);

      // Get the callbacks that were passed to ProcessStarter
      const processStarterCall = mockProcessStarter.start.mock.calls[0][0];
      const callbacks = processStarterCall.callbacks;

      // Simulate callback invocations
      callbacks.onStdOut?.('stdout data');
      callbacks.onStdErr?.('stderr data');

      expect(onStdOut).toHaveBeenCalledWith('stdout data');
      expect(onStdErr).toHaveBeenCalledWith('stderr data');
    });

    it('should handle process exit callback', async () => {
      const options: ThorgDevCliRunOptions = {
        mainClassNameFullyResolved: 'com.example.TestMain',
        cliArgs: ['test-command'],
        javaExecutablePath: new AbsoluteFilePath(testJavaPath),
      };

      await runner.run(options);

      // Get the callbacks that were passed to ProcessStarter
      const processStarterCall = mockProcessStarter.start.mock.calls[0][0];
      const callbacks = processStarterCall.callbacks;

      // Simulate exit callback
      callbacks.onExit?.(0, null);

      expect(mockOut.infoNoWaiting).toHaveBeenCalledWith(
        'thorg_dev_cli_process_exited_event',
        expect.anything(),
        expect.anything()
      );
    });

    it('should handle spawn error callback', async () => {
      const options: ThorgDevCliRunOptions = {
        mainClassNameFullyResolved: 'com.example.TestMain',
        cliArgs: ['test-command'],
        javaExecutablePath: new AbsoluteFilePath(testJavaPath),
      };

      await runner.run(options);

      // Get the callbacks that were passed to ProcessStarter
      const processStarterCall = mockProcessStarter.start.mock.calls[0][0];
      const callbacks = processStarterCall.callbacks;

      // Simulate spawn error callback
      const spawnError = new Error('Spawn failed');
      callbacks.onSpawnError?.(spawnError);

      expect(mockOut.errorNoWaiting).toHaveBeenCalledWith('thorg_dev_cli_process_emitted_spawn_error', expect.anything());
    });

    it('should throw ThorgDevCliError when Java executable validation fails', async () => {
      const testInvalidJava = TestPaths.custom('invalid', 'java');

      mockJavaDiagnostics.validateJavaExecutableAsync = vi.fn().mockResolvedValue({
        isValid: false,
        errorMessage: `Java executable does not exist at path=[${testInvalidJava}]`,
      });

      const options: ThorgDevCliRunOptions = {
        mainClassNameFullyResolved: 'com.example.TestMain',
        cliArgs: ['test-command'],
        javaExecutablePath: new AbsoluteFilePath(testInvalidJava),
      };

      try {
        await runner.run(options);
        expect.fail('Expected ThorgDevCliError to be thrown');
      } catch (e: unknown) {
        expect(e).toBeInstanceOf(ThorgDevCliError);
        const error = e as ThorgDevCliError;
        expect(error.message).toContain('Java executable validation failed');
        expect(error.message).toContain('does not exist');
      }

      expect(mockJavaDiagnostics.validateJavaExecutableAsync).toHaveBeenCalled();
      expect(mockProcessStarter.start).not.toHaveBeenCalled();
    });

    it('should capture diagnostics on command failure', async () => {
      const mockExecaResult = {
        stdout: '',
        stderr: 'Error: Could not find or load main class',
        exitCode: 1,
        signal: null,
        command: 'java -cp test.jar com.example.TestMain',
        failed: true,
        timedOut: false,
        isCanceled: false,
      };
      mockProcess.completion = Promise.resolve(mockExecaResult as any);

      const options: ThorgDevCliRunOptions = {
        mainClassNameFullyResolved: 'com.example.TestMain',
        cliArgs: ['test-command'],
        javaExecutablePath: new AbsoluteFilePath(testJavaPath),
      };

      try {
        await runner.run(options);
        expect.fail('Expected ThorgDevCliError to be thrown');
      } catch (e: unknown) {
        expect(e).toBeInstanceOf(ThorgDevCliError);
      }

      // Should have called gatherDiagnosticsAsync to capture diagnostics
      expect(mockJavaDiagnostics.gatherDiagnosticsAsync).toHaveBeenCalled();
      // Should have logged diagnostics
      expect(mockOut.warnNoWaiting).toHaveBeenCalledWith(
        'thorg_dev_cli_failure_diagnostics',
        expect.anything()
      );
    });

    it('should not fail if diagnostics capture throws an error', async () => {
      mockJavaDiagnostics.gatherDiagnosticsAsync = vi.fn().mockRejectedValue(new Error('Diagnostics failed'));

      const mockExecaResult = {
        stdout: '',
        stderr: 'Some error',
        exitCode: 1,
        signal: null,
        command: 'java -cp test.jar com.example.TestMain',
        failed: true,
        timedOut: false,
        isCanceled: false,
      };
      mockProcess.completion = Promise.resolve(mockExecaResult as any);

      const options: ThorgDevCliRunOptions = {
        mainClassNameFullyResolved: 'com.example.TestMain',
        cliArgs: ['test-command'],
        javaExecutablePath: new AbsoluteFilePath(testJavaPath),
      };

      try {
        await runner.run(options);
        expect.fail('Expected ThorgDevCliError to be thrown');
      } catch (e: unknown) {
        // Should still throw the original error, not the diagnostics error
        expect(e).toBeInstanceOf(ThorgDevCliError);
        const error = e as ThorgDevCliError;
        expect(error.message).not.toContain('Diagnostics failed');
      }

      // Should have logged the diagnostics capture failure
      expect(mockOut.warnNoWaiting).toHaveBeenCalledWith(
        'thorg_dev_cli_diagnostics_capture_failed',
        expect.anything()
      );
    });
  });
});

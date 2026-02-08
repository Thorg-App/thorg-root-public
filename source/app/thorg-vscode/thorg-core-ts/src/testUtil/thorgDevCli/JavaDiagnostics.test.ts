/// <reference types="vitest/globals" />
import { describe, it, expect, beforeEach, vi } from 'vitest';
import { JavaDiagnostics, JavaValidationResult, JavaVersionResult } from './JavaDiagnostics';
import { ProcessStarter, Process } from '../../core/util/process';
import { AbsoluteFilePath } from '../../core/file/path/AbsoluteFilePath';
import { Out, OutFactory } from '@thorg/core-shared';
import { TestPaths } from '../path/TestPaths';

// Mock fs/promises
vi.mock('fs', () => ({
  promises: {
    access: vi.fn(),
    constants: {
      X_OK: 1,
    },
  },
}));

import { promises as fsAsync } from 'fs';

describe('JavaDiagnostics', () => {
  const testJavaPath = TestPaths.javaExecutable();

  let javaDiagnostics: JavaDiagnostics;
  let mockProcessStarter: ReturnType<typeof vi.mocked<ProcessStarter>>;
  let mockOutFactory: ReturnType<typeof vi.mocked<OutFactory>>;
  let mockOut: ReturnType<typeof vi.mocked<Out>>;
  let mockProcess: ReturnType<typeof vi.mocked<Process>>;
  let mockJavaPath: ReturnType<typeof vi.mocked<AbsoluteFilePath>>;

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
    } as unknown as ReturnType<typeof vi.mocked<Out>>;

    // Mock OutFactory
    mockOutFactory = {
      getOutForClass: vi.fn().mockReturnValue(mockOut),
    } as unknown as ReturnType<typeof vi.mocked<OutFactory>>;

    // Mock Process
    mockProcess = {
      pid: 12345,
      completion: Promise.resolve({
        stdout: 'openjdk 21.0.1 2023-10-17',
        stderr: '',
        exitCode: 0,
        signal: null,
        command: 'java --version',
        failed: false,
      }),
      requestToStop: vi.fn(),
      stdout: null,
      stderr: null,
      exitCode: null,
      killed: false,
    } as unknown as ReturnType<typeof vi.mocked<Process>>;

    // Mock ProcessStarter
    mockProcessStarter = {
      start: vi.fn().mockResolvedValue(mockProcess),
    } as unknown as ReturnType<typeof vi.mocked<ProcessStarter>>;

    // Mock Java path
    mockJavaPath = {
      path: testJavaPath,
      existsAsync: vi.fn().mockResolvedValue(true),
      isFile: vi.fn().mockResolvedValue(true),
    } as unknown as ReturnType<typeof vi.mocked<AbsoluteFilePath>>;

    // Mock fs access to succeed by default
    vi.mocked(fsAsync.access).mockResolvedValue(undefined);

    javaDiagnostics = new JavaDiagnostics(mockProcessStarter, mockOutFactory);
  });

  describe('constructor', () => {
    it('should initialize correctly', () => {
      expect(mockOutFactory.getOutForClass).toHaveBeenCalledWith('JavaDiagnostics');
    });
  });

  describe('validateJavaExecutableAsync', () => {
    describe('GIVEN Java executable exists and is accessible', () => {
      it('THEN should return valid result', async () => {
        const result: JavaValidationResult = await javaDiagnostics.validateJavaExecutableAsync(mockJavaPath);

        expect(result.isValid).toBe(true);
        expect(result.errorMessage).toBeUndefined();
      });
    });

    describe('GIVEN Java executable does not exist', () => {
      it('THEN should return invalid result with error message', async () => {
        mockJavaPath.existsAsync = vi.fn().mockResolvedValue(false);

        const result: JavaValidationResult = await javaDiagnostics.validateJavaExecutableAsync(mockJavaPath);

        expect(result.isValid).toBe(false);
        expect(result.errorMessage).toContain('does not exist');
        expect(result.errorMessage).toContain(testJavaPath);
      });
    });

    describe('GIVEN Java path is a directory, not a file', () => {
      it('THEN should return invalid result with error message', async () => {
        mockJavaPath.isFile = vi.fn().mockResolvedValue(false);

        const result: JavaValidationResult = await javaDiagnostics.validateJavaExecutableAsync(mockJavaPath);

        expect(result.isValid).toBe(false);
        expect(result.errorMessage).toContain('not a file');
      });
    });

    describe('GIVEN Java file is not executable', () => {
      it('THEN should return invalid result with error message', async () => {
        vi.mocked(fsAsync.access).mockRejectedValue(new Error('EACCES'));

        const result: JavaValidationResult = await javaDiagnostics.validateJavaExecutableAsync(mockJavaPath);

        expect(result.isValid).toBe(false);
        expect(result.errorMessage).toContain('not executable');
      });
    });
  });

  describe('captureJavaVersionAsync', () => {
    describe('GIVEN Java --version succeeds', () => {
      it('THEN should return success with version string', async () => {
        const result: JavaVersionResult = await javaDiagnostics.captureJavaVersionAsync(mockJavaPath);

        expect(result.success).toBe(true);
        expect(result.version).toBe('openjdk 21.0.1 2023-10-17');
        expect(result.errorMessage).toBeUndefined();
      });
    });

    describe('GIVEN Java --version fails with non-zero exit code', () => {
      it('THEN should return failure with error message', async () => {
        const failedProcess = {
          pid: 12345,
          completion: Promise.resolve({
            stdout: '',
            stderr: 'Error: Invalid option',
            exitCode: 1,
            signal: null,
            command: 'java --version',
            failed: true,
          }),
          requestToStop: vi.fn(),
          stdout: null,
          stderr: null,
          exitCode: null,
          killed: false,
        };
        mockProcessStarter.start = vi.fn().mockResolvedValue(failedProcess);

        const result: JavaVersionResult = await javaDiagnostics.captureJavaVersionAsync(mockJavaPath);

        expect(result.success).toBe(false);
        expect(result.errorMessage).toContain('exit code 1');
        expect(result.errorMessage).toContain('Invalid option');
      });
    });

    describe('GIVEN process start throws an error', () => {
      it('THEN should return failure with error message', async () => {
        mockProcessStarter.start = vi.fn().mockRejectedValue(new Error('Spawn failed'));

        const result: JavaVersionResult = await javaDiagnostics.captureJavaVersionAsync(mockJavaPath);

        expect(result.success).toBe(false);
        expect(result.errorMessage).toContain('Failed to execute java --version');
        expect(result.errorMessage).toContain('Spawn failed');
      });
    });
  });

  describe('gatherDiagnosticsAsync', () => {
    describe('GIVEN Java is valid and version check succeeds', () => {
      it('THEN should return complete diagnostic summary', async () => {
        const diagnostics: string = await javaDiagnostics.gatherDiagnosticsAsync(mockJavaPath);

        expect(diagnostics).toContain('=== Java Diagnostics ===');
        expect(diagnostics).toContain(testJavaPath);
        expect(diagnostics).toContain('Executable valid: [true]');
        expect(diagnostics).toContain('Version check success: [true]');
        expect(diagnostics).toContain('openjdk 21.0.1 2023-10-17');
      });
    });

    describe('GIVEN Java validation fails', () => {
      it('THEN should return diagnostic summary with validation error', async () => {
        mockJavaPath.existsAsync = vi.fn().mockResolvedValue(false);

        const diagnostics: string = await javaDiagnostics.gatherDiagnosticsAsync(mockJavaPath);

        expect(diagnostics).toContain('Executable valid: [false]');
        expect(diagnostics).toContain('Validation error:');
        expect(diagnostics).not.toContain('Version check success:');
      });
    });

    describe('GIVEN Java validation passes but version check fails', () => {
      it('THEN should return diagnostic summary with version error', async () => {
        mockProcessStarter.start = vi.fn().mockRejectedValue(new Error('Spawn failed'));

        const diagnostics: string = await javaDiagnostics.gatherDiagnosticsAsync(mockJavaPath);

        expect(diagnostics).toContain('Executable valid: [true]');
        expect(diagnostics).toContain('Version check success: [false]');
        expect(diagnostics).toContain('Version error:');
      });
    });
  });
});

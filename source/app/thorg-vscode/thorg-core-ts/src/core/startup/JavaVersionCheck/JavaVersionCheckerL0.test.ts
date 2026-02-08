import { JavaVersionCheckerL0 } from './JavaVersionCheckerL0';
import { vi, beforeEach, describe, it, expect, Mocked } from 'vitest';
import { JavaVersionCheckSource } from './JavaVersionCheckResult';
import type { ProcessStarter, Process } from '../../util/process';
import type { Result, ExecaError } from 'execa';

describe('JavaVersionCheckerL0', () => {
  let checker: JavaVersionCheckerL0;
  let mockProcessStarter: Mocked<ProcessStarter>;
  let mockProcess: Mocked<Process>;

  beforeEach(() => {
    // Mock Process object that ProcessStarter.start() will resolve to
    mockProcess = {
      pid: 12345,
      stdout: null,
      stderr: null,
      exitCode: null,
      killed: false,
      requestToStop: vi.fn().mockResolvedValue(undefined),
      isProcessRunning: vi.fn().mockReturnValue(false),
      completion: Promise.resolve({} as Result), // Default, override in tests
    };

    mockProcessStarter = {
      start: vi.fn().mockResolvedValue(mockProcess),
    };

    checker = new JavaVersionCheckerL0(mockProcessStarter);
    vi.clearAllMocks();
  });

  describe('Primary Strategy (java -XshowSettings:properties -version)', () => {
    it('should successfully parse Java version from properties output', async () => {
      mockProcessStarter.start.mockImplementation(async (options) => {
        if (options.args?.join(' ') === '-XshowSettings:properties -version') {
          const specificMockProcess = { ...mockProcess };
          specificMockProcess.completion = Promise.resolve({
            stdout: '',
            stderr: `
Property settings:
    java.version = 17.0.1
    java.vendor = Oracle Corporation
`,
            exitCode: 0,
            command: 'java -XshowSettings:properties -version',
            failed: false,
            timedOut: false,
            isCanceled: false,
            isTerminated: false,
          } as Result);
          return specificMockProcess;
        }
        // Fallback for other commands
        const defaultMockProcess = { ...mockProcess };
        defaultMockProcess.completion = Promise.reject(
          new Error(`Unexpected command: ${options.args?.join(' ')}`)
        );
        return defaultMockProcess;
      });

      const result = await checker.check();
      expect(result).toEqual({
        detectedVersion: '17.0.1',
        majorVersion: 17,
        isSupported: 17 >= checker.requiredMajorVersion,
        requiredMajorVersion: checker.requiredMajorVersion,
        errorMessage: undefined,
        versionCheckSource: JavaVersionCheckSource.WithPropertiesCommand,
      });
      expect(mockProcessStarter.start).toHaveBeenCalledTimes(1);
      expect(mockProcessStarter.start).toHaveBeenCalledWith(
        expect.objectContaining({
          executable: 'java',
          args: ['-XshowSettings:properties', '-version'],
          env: { LANG: 'C', LC_ALL: 'C' },
          processTimeout: 5000,
        })
      );
    });

    it('should successfully parse Java 8 version from properties output', async () => {
      mockProcessStarter.start.mockImplementation(async (options) => {
        if (options.args?.join(' ') === '-XshowSettings:properties -version') {
          const specificMockProcess = { ...mockProcess };
          specificMockProcess.completion = Promise.resolve({
            stdout: '',
            stderr: 'java.version = 1.8.0_292',
            exitCode: 0,
            command: 'java -XshowSettings:properties -version',
            failed: false,
          } as Result);
          return specificMockProcess;
        }
        return mockProcess;
      });

      const result = await checker.check();
      expect(result).toEqual({
        detectedVersion: '1.8.0_292',
        majorVersion: 8,
        isSupported: 8 >= checker.requiredMajorVersion,
        requiredMajorVersion: checker.requiredMajorVersion,
        errorMessage: undefined,
        versionCheckSource: JavaVersionCheckSource.WithPropertiesCommand,
      });
      expect(mockProcessStarter.start).toHaveBeenCalledTimes(1);
    });
  });

  describe('Fallback Strategy (java -version)', () => {
    it('should fall back to java -version when properties command fails', async () => {
      const propsError = {
        message: 'Command failed',
        shortMessage: 'PropsFail',
        stdout: '',
        stderr: 'Error output from props',
        exitCode: 1,
        failed: true,
        command: 'java -XshowSettings:properties -version',
      } as ExecaError;

      mockProcessStarter.start
        .mockImplementationOnce(async () => {
          // For properties command - failure
          const specificMockProcess = { ...mockProcess };
          specificMockProcess.completion = Promise.reject(propsError);
          return specificMockProcess;
        })
        .mockImplementationOnce(async () => {
          // For version command - success
          const specificMockProcess = { ...mockProcess };
          specificMockProcess.completion = Promise.resolve({
            stdout: '',
            stderr: 'openjdk version "21.0.1" 2023-10-17 LTS',
            exitCode: 0,
            command: 'java -version',
            failed: false,
          } as Result);
          return specificMockProcess;
        });

      const result = await checker.check();
      expect(result).toEqual({
        detectedVersion: '21.0.1',
        majorVersion: 21,
        isSupported: true,
        requiredMajorVersion: checker.requiredMajorVersion,
        errorMessage: undefined,
        versionCheckSource: JavaVersionCheckSource.PlainVersionCommand,
      });
      expect(mockProcessStarter.start).toHaveBeenCalledTimes(2);
    });

    it('should fall back when java.version property is missing', async () => {
      mockProcessStarter.start
        .mockImplementationOnce(async () => {
          // For properties command - no java.version property
          const specificMockProcess = { ...mockProcess };
          specificMockProcess.completion = Promise.resolve({
            stdout: '',
            stderr: 'Property settings:\n    java.home = /usr/lib/jvm/java-17',
            exitCode: 0,
            command: 'java -XshowSettings:properties -version',
            failed: false,
          } as Result);
          return specificMockProcess;
        })
        .mockImplementationOnce(async () => {
          // For version command - success
          const specificMockProcess = { ...mockProcess };
          specificMockProcess.completion = Promise.resolve({
            stdout: '',
            stderr: 'java version "11.0.12" 2021-07-20',
            exitCode: 0,
            command: 'java -version',
            failed: false,
          } as Result);
          return specificMockProcess;
        });

      const result = await checker.check();
      expect(result).toEqual({
        detectedVersion: '11.0.12',
        majorVersion: 11,
        isSupported: 11 >= checker.requiredMajorVersion,
        requiredMajorVersion: checker.requiredMajorVersion,
        errorMessage: undefined,
        versionCheckSource: JavaVersionCheckSource.PlainVersionCommand,
      });
      expect(mockProcessStarter.start).toHaveBeenCalledTimes(2);
    });

    it('should fall back when java.version property is unparsable for major version', async () => {
      mockProcessStarter.start
        .mockImplementationOnce(async () => {
          // For properties command - unparsable version
          const specificMockProcess = { ...mockProcess };
          specificMockProcess.completion = Promise.resolve({
            stdout: '',
            stderr: 'java.version = invalid-version',
            exitCode: 0,
            command: 'java -XshowSettings:properties -version',
            failed: false,
          } as Result);
          return specificMockProcess;
        })
        .mockImplementationOnce(async () => {
          // For version command - success
          const specificMockProcess = { ...mockProcess };
          specificMockProcess.completion = Promise.resolve({
            stdout: '',
            stderr: 'java version "11.0.12" 2021-07-20',
            exitCode: 0,
            command: 'java -version',
            failed: false,
          } as Result);
          return specificMockProcess;
        });

      const result = await checker.check();
      expect(result).toEqual({
        detectedVersion: '11.0.12',
        majorVersion: 11,
        isSupported: 11 >= checker.requiredMajorVersion,
        requiredMajorVersion: checker.requiredMajorVersion,
        errorMessage: undefined,
        versionCheckSource: JavaVersionCheckSource.PlainVersionCommand,
      });
      expect(mockProcessStarter.start).toHaveBeenCalledTimes(2);
    });
  });

  describe('Error Handling', () => {
    it('should handle both commands failing', async () => {
      const propsError = { message: 'Props error' } as ExecaError;
      const versionError = { message: 'Version command error' } as ExecaError;

      mockProcessStarter.start
        .mockImplementationOnce(async () => ({ ...mockProcess, completion: Promise.reject(propsError) }))
        .mockImplementationOnce(async () => ({ ...mockProcess, completion: Promise.reject(versionError) }));

      const result = await checker.check();
      expect(result).toEqual({
        detectedVersion: null,
        majorVersion: null,
        isSupported: false,
        errorMessage: `Java command 'java -version' failed or not found. Error: ${versionError.message}`,
        requiredMajorVersion: checker.requiredMajorVersion,
        versionCheckSource: JavaVersionCheckSource.PlainVersionCommand,
      });
      expect(mockProcessStarter.start).toHaveBeenCalledTimes(2);
    });

    it('should handle unparsable output from both commands', async () => {
      mockProcessStarter.start
        .mockImplementationOnce(async () => {
          // For properties command - unparsable
          const specificMockProcess = { ...mockProcess };
          specificMockProcess.completion = Promise.resolve({
            stdout: '',
            stderr: 'java.version = invalid',
            exitCode: 0,
            command: 'java -XshowSettings:properties -version',
            failed: false,
          } as Result);
          return specificMockProcess;
        })
        .mockImplementationOnce(async () => {
          // For version command - also unparsable
          const specificMockProcess = { ...mockProcess };
          specificMockProcess.completion = Promise.resolve({
            stdout: '',
            stderr: 'invalid output',
            exitCode: 0,
            command: 'java -version',
            failed: false,
          } as Result);
          return specificMockProcess;
        });

      const result = await checker.check();
      expect(result).toEqual({
        detectedVersion: null,
        majorVersion: null,
        isSupported: false,
        errorMessage: `Could not parse Java version from 'java -version' output: invalid output`,
        requiredMajorVersion: checker.requiredMajorVersion,
        versionCheckSource: JavaVersionCheckSource.PlainVersionCommand,
      });
      expect(mockProcessStarter.start).toHaveBeenCalledTimes(2);
    });

    it('should handle Windows line endings (CRLF) in error output preview', async () => {
      mockProcessStarter.start
        .mockImplementationOnce(async () => {
          // For properties command - unparsable
          const specificMockProcess = { ...mockProcess };
          specificMockProcess.completion = Promise.resolve({
            stdout: '',
            stderr: 'java.version = invalid',
            exitCode: 0,
            command: 'java -XshowSettings:properties -version',
            failed: false,
          } as Result);
          return specificMockProcess;
        })
        .mockImplementationOnce(async () => {
          // For version command - unparsable with Windows line endings
          const specificMockProcess = { ...mockProcess };
          specificMockProcess.completion = Promise.resolve({
            stdout: '',
            stderr: 'first line with invalid output\r\nsecond line\r\nthird line',
            exitCode: 0,
            command: 'java -version',
            failed: false,
          } as Result);
          return specificMockProcess;
        });

      const result = await checker.check();
      // Should extract only the first line without \r
      expect(result.errorMessage).toEqual(
        `Could not parse Java version from 'java -version' output: first line with invalid output`
      );
      expect(result.errorMessage).not.toContain('\r');
      expect(result.errorMessage).not.toContain('\n');
    });

    it('should use correct environment variables and timeout for both commands', async () => {
      // First call (properties) - failure to trigger fallback
      mockProcessStarter.start.mockImplementationOnce(async () => {
        const specificMockProcess = { ...mockProcess };
        specificMockProcess.completion = Promise.reject(new Error('fail properties to trigger fallback'));
        return specificMockProcess;
      });
      // Second call (version) - success
      mockProcessStarter.start.mockImplementationOnce(async () => {
        const specificMockProcess = { ...mockProcess };
        specificMockProcess.completion = Promise.resolve({
          stdout: '',
          stderr: 'openjdk version "17.0.1"',
          exitCode: 0,
          command: 'java -version',
          failed: false,
        } as Result);
        return specificMockProcess;
      });

      await checker.check();

      const expectedCommonOptions = {
        executable: 'java',
        env: { LANG: 'C', LC_ALL: 'C' },
        processTimeout: 5000,
      };

      expect(mockProcessStarter.start).toHaveBeenNthCalledWith(
        1,
        expect.objectContaining({
          ...expectedCommonOptions,
          args: ['-XshowSettings:properties', '-version'],
        })
      );
      expect(mockProcessStarter.start).toHaveBeenNthCalledWith(
        2,
        expect.objectContaining({
          ...expectedCommonOptions,
          args: ['-version'],
        })
      );
    });
  });
});

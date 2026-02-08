import { describe, expect, it } from 'vitest';
import { IntegFactory } from '../../../testUtil';
import { PlatformDetector } from '../../../core/util/platform/PlatformDetector';
import { ShellRunnerFactory } from './ShellRunnerFactory';

describe('ShellRunner Integration Test', () => {
  const shellRunnerFactory = new ShellRunnerFactory(IntegFactory.processStarter, IntegFactory.outFactory);
  const shellRunner = shellRunnerFactory.create();

  it('GIVEN echo command WHEN runSimple THEN should return correct stdout and exit code 0', async () => {
    const testMessage = 'hello-world-test';
    const result = await shellRunner.runSimple('echo', [testMessage]);

    expect(result.returnCode).toBe(0);
    // Windows echo preserves quotes around arguments, Unix does not
    if (PlatformDetector.isWindows()) {
      expect(result.stdout.trim()).toBe(`"${testMessage}"`);
    } else {
      expect(result.stdout.trim()).toBe(testMessage);
    }
    expect(result.stderr).toBe('');
  });

  it('GIVEN non-existent command WHEN runSimple THEN should return non-zero exit code', async () => {
    const result = await shellRunner.runSimple('non-existent-command-xyz123', []);

    expect(result.returnCode).not.toBe(0);
  });

  it('GIVEN command that writes to stderr WHEN runSimple THEN should capture stderr', async () => {
    const testMessage = 'error-message-test';
    const result = await shellRunner.runSimple('node', ['-e', `console.error('${testMessage}')`]);

    expect(result.returnCode).toBe(0);
    expect(result.stderr.trim()).toBe(testMessage);
    expect(result.stdout).toBe('');
  });

  it('GIVEN command with both stdout and stderr WHEN runSimple THEN should capture both', async () => {
    const stdoutMessage = 'stdout-test';
    const stderrMessage = 'stderr-test';
    const script = `console.log('${stdoutMessage}'); console.error('${stderrMessage}');`;

    const result = await shellRunner.runSimple('node', ['-e', script]);

    expect(result.returnCode).toBe(0);
    expect(result.stdout.trim()).toBe(stdoutMessage);
    expect(result.stderr.trim()).toBe(stderrMessage);
  });
});

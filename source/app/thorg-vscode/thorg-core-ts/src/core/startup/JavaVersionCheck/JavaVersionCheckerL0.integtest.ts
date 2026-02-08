import { describe, it, expect, beforeAll } from 'vitest';
import { JavaVersionCheckerL0 } from './JavaVersionCheckerL0';
import { JavaVersionCheckSource } from './JavaVersionCheckResult';
import { IntegFactory } from '../../../testUtil';
import { Val, ValType } from '@thorg/core-shared';
import * as path from 'path';
import { JavaExecutableName } from '../../util/platform';

describe('JavaVersionCheckerL0 Integration Tests', () => {
  let javaVersionChecker: JavaVersionCheckerL0;

  beforeAll(() => {
    javaVersionChecker = new JavaVersionCheckerL0(IntegFactory.processStarter);
  });

  describe('GIVEN system Java executable', () => {
    describe('WHEN checking default java executable', () => {
      it('THEN should successfully detect Java version', async () => {
        // WHEN
        const result = await javaVersionChecker.check('java');

        // THEN
        expect(result.detectedVersion).not.toBeNull();
        expect(result.majorVersion).not.toBeNull();
        expect(result.majorVersion).toBeGreaterThan(0);
        expect(result.requiredMajorVersion).toBe(21);
        expect(result.errorMessage).toBeUndefined();
        expect([
          JavaVersionCheckSource.WithPropertiesCommand,
          JavaVersionCheckSource.PlainVersionCommand,
        ]).toContain(result.versionCheckSource);

        // Log the result for debugging
        const out = IntegFactory.outFactory.getOutForClass('JavaVersionCheckerL0.integtest');
        out.infoNoWaiting(
          'java_version_check_completed',
          new Val(result.detectedVersion, ValType.JAVA_VERSION),
          new Val(result.majorVersion, ValType.COUNT),
          new Val(result.isSupported, ValType.BOOLEAN),
          new Val(result.versionCheckSource, ValType.JAVA_FIND_TYPE)
        );
      });
    });
  });

  describe('GIVEN JAVA_HOME environment variable', () => {
    describe('WHEN JAVA_HOME is set', () => {
      it('THEN should successfully check Java version from JAVA_HOME path', async () => {
        // GIVEN
        const javaHome = process.env.JAVA_HOME;

        if (!javaHome || javaHome.trim() === '') {
          // Skip test if JAVA_HOME is not set
          console.log('Skipping JAVA_HOME test: JAVA_HOME environment variable is not set');
          return;
        }

        const javaExecutablePath = path.join(javaHome, 'bin', JavaExecutableName.get());

        // WHEN
        const result = await javaVersionChecker.check(javaExecutablePath);

        // THEN
        expect(result.detectedVersion).not.toBeNull();
        expect(result.majorVersion).not.toBeNull();
        expect(result.majorVersion).toBeGreaterThan(0);
        expect(result.requiredMajorVersion).toBe(21);
        expect(result.errorMessage).toBeUndefined();
        expect([
          JavaVersionCheckSource.WithPropertiesCommand,
          JavaVersionCheckSource.PlainVersionCommand,
        ]).toContain(result.versionCheckSource);

        // Log the result for debugging
        const out = IntegFactory.outFactory.getOutForClass('JavaVersionCheckerL0.integtest');
        out.infoNoWaiting(
          'java_home_version_check_completed',
          new Val(javaExecutablePath, ValType.FILE_PATH),
          new Val(result.detectedVersion, ValType.JAVA_VERSION),
          new Val(result.majorVersion, ValType.COUNT),
          new Val(result.isSupported, ValType.BOOLEAN),
          new Val(result.versionCheckSource, ValType.JAVA_FIND_TYPE)
        );
      });
    });

    describe('WHEN checking specific Homebrew OpenJDK path', () => {
      it('THEN should successfully check Java version from Homebrew OpenJDK 21 path', async () => {
        // GIVEN
        const homebrewJavaPath = '/opt/homebrew/opt/openjdk@21/bin/java';

        // Check if the Homebrew Java path exists before running the test
        const processStarter = IntegFactory.processStarter;

        let pathExists = false;
        try {
          const proc = await processStarter.start({
            executable: 'test',
            args: ['-f', homebrewJavaPath],
            processTimeout: 2000,
            callbacks: {},
          });
          const result = await proc.completion;
          pathExists = result.exitCode === 0;
        } catch (error: any) {
          // Path doesn't exist or test command failed
          pathExists = false;
        }

        if (!pathExists) {
          console.log(`Skipping Homebrew Java test: ${homebrewJavaPath} does not exist`);
          return;
        }

        // WHEN
        const result = await javaVersionChecker.check(homebrewJavaPath);

        // THEN
        expect(result.detectedVersion).not.toBeNull();
        expect(result.majorVersion).not.toBeNull();
        expect(result.majorVersion).toBeGreaterThanOrEqual(21);
        expect(result.requiredMajorVersion).toBe(21);
        expect(result.isSupported).toBe(true);
        expect(result.errorMessage).toBeUndefined();
        expect([
          JavaVersionCheckSource.WithPropertiesCommand,
          JavaVersionCheckSource.PlainVersionCommand,
        ]).toContain(result.versionCheckSource);

        // Log the result for debugging
        const out = IntegFactory.outFactory.getOutForClass('JavaVersionCheckerL0.integtest');
        out.infoNoWaiting(
          'homebrew_java_version_check_completed',
          new Val(homebrewJavaPath, ValType.FILE_PATH),
          new Val(result.detectedVersion, ValType.JAVA_VERSION),
          new Val(result.majorVersion, ValType.COUNT),
          new Val(result.isSupported, ValType.BOOLEAN),
          new Val(result.versionCheckSource, ValType.JAVA_FIND_TYPE)
        );
      });
    });
  });

  describe('GIVEN invalid Java executable path', () => {
    describe('WHEN checking non-existent executable', () => {
      it('THEN should return error result', async () => {
        // GIVEN
        const invalidPath = '/non/existent/java/path';

        // WHEN
        const result = await javaVersionChecker.check(invalidPath);

        // THEN
        expect(result.detectedVersion).toBeNull();
        expect(result.majorVersion).toBeNull();
        expect(result.isSupported).toBe(false);
        expect(result.errorMessage).toBeDefined();
        expect(result.errorMessage).toContain('failed or not found');
        expect(result.requiredMajorVersion).toBe(21);
        expect(result.versionCheckSource).toBe(JavaVersionCheckSource.PlainVersionCommand);
      });
    });
  });
});

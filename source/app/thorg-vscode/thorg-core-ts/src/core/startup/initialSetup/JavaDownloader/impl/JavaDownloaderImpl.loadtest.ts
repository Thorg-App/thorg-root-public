import { describe, it, expect, beforeAll } from 'vitest';

import { JavaDownloaderFactory } from '../JavaDownloaderFactory';
import { JavaDownloadResult } from '../data/JavaDownloadResult';
import { JavaVersion } from '../data/JavaDownloadOptions';
import { IntegFactory } from '../../../../../testUtil';
import { NoOpAsgardProgressReporter } from '@thorg/core-shared';
import { Directory } from '../../../../file';
import { JavaPathFromUserValidator } from '../../InitialSetupFlowRunner';

/**
 * It's not really a load test, but it takes a while to download
 * (dependent on internet speed). Hence, signififying this as load test. */
describe(
  'JavaDownloaderImpl.loadtest',
  {
    /**
     * Increase the timeout in case internet speed is slow
     *
     * The JRE is about 50MB */
    timeout: 240_000,
  },
  () => {
    const brandNewTmpDir = new Directory(IntegFactory.tmpPathProvider.getBrandNewTmpDirPath());

    beforeAll(async () => {
      await brandNewTmpDir.verifyDoesNotExistAsync();
    });

    let javaDownloadResult: JavaDownloadResult | null = null;

    it('Able to download JRE without throwing exceptions', async () => {
      // Simple usage for current platform
      let version = '21' as JavaVersion;

      const { downloader, options } = JavaDownloaderFactory.createForCurrentPlatform({
        version,
        downloadDirectory: brandNewTmpDir,
        outFactory: IntegFactory.outFactory,
      });

      javaDownloadResult = await downloader.downloadJre(options, new NoOpAsgardProgressReporter());
    });

    describe('AFTER download', () => {
      it('The downloaded executable should have expected java version', async () => {
        expect(javaDownloadResult).not.toBeNull();

        let javaVersionCheckResult = await IntegFactory.javaVersionCheckerL0.check(
          javaDownloadResult!.javaExecutablePath.path
        );

        expect(javaVersionCheckResult.majorVersion).toBe(21);
      });

      it('The downloaded executable should pass the java validator that we use on human entered path', async () => {
        const validator = new JavaPathFromUserValidator(IntegFactory.javaVersionCheckerL0);

        await validator.validate(javaDownloadResult!.javaExecutablePath.path);
      });

      it('The archive should be cleaned up', async () => {
        expect(javaDownloadResult).not.toBeNull();

        await javaDownloadResult!.downloadedArchivePath.verifyDoesNotExistAsync(
          'We expect the archived file to be cleaned up after extraction'
        );
      });
    });
  }
);

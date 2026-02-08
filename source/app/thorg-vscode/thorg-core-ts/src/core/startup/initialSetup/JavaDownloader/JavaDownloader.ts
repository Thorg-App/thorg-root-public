import { JavaDownloadOptions } from './data/JavaDownloadOptions';
import { JavaDownloadResult } from './data/JavaDownloadResult';
import { AsgardProgressReporter } from '@thorg/core-shared';

/**
 * Responsibility: Download and unpack JRE for the current platform.
 *
 * Refer to {@link JavaDownloaderFactory} to get an instance of downloader. */
export interface JavaDownloader {
  /**
   * Downloads and unpacks JRE for the current platform, into the desired directory.
   */
  downloadJre(options: JavaDownloadOptions, progressReporter: AsgardProgressReporter): Promise<JavaDownloadResult>;
}

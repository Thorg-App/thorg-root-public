import { JavaDownloaderImpl } from './impl/JavaDownloaderImpl';
import { JavaDownloadOptions, JavaVersion } from './data/JavaDownloadOptions';
import { OutFactory } from '@thorg/core-shared';
import { IDirectory } from '../../../file';

/**
 * Factory for creating configured JavaDownloader instances.
 */
export class JavaDownloaderFactory {
  /**
   * Creates a JavaDownloader configured for the current platform.
   */
  public static createForCurrentPlatform(input: {
    version: JavaVersion;
    downloadDirectory: IDirectory;
    outFactory: OutFactory;
  }): { downloader: JavaDownloaderImpl; options: JavaDownloadOptions } {
    const options = new JavaDownloadOptions(input.version, input.downloadDirectory);
    const downloader = new JavaDownloaderImpl(input.outFactory);

    return { downloader, options };
  }
}

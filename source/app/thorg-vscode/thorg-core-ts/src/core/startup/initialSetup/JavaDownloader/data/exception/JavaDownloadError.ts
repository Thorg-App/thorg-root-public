import { ThorgBaseError, ThorgErrorOptions, Val, ValType } from '@thorg/core-shared';

/**
 * Error that occurs during JRE download operations.
 */
export class JavaDownloadError extends ThorgBaseError {
  constructor(opts: ThorgErrorOptions) {
    super(opts);
  }

  /**
   * Creates a JavaDownloadError for network-related failures.
   */
  public static networkError(cause: Error, url: string): JavaDownloadError {
    return new JavaDownloadError({
      message: 'Failed to download JRE due to network error',
      cause,
      values: [new Val(url, ValType.JRE_DOWNLOAD_URL, 'download_url')],
    });
  }

  /**
   * Creates a JavaDownloadError for file system operations.
   */
  public static fileSystemError(cause: Error, path: string): JavaDownloadError {
    return new JavaDownloadError({
      message: 'Failed to write or extract JRE files',
      cause,
      values: [new Val(path, ValType.FILE_PATH, 'affected_path')],
    });
  }

  /**
   * Creates a JavaDownloadError for unsupported platform/architecture.
   */
  public static unsupportedPlatform(platform: string, arch: string): JavaDownloadError {
    return new JavaDownloadError({
      message: 'Unsupported platform or architecture for JRE download',
      values: [new Val(platform, ValType.PLATFORM_OS, 'platform'), new Val(arch, ValType.PLATFORM_ARCH, 'arch')],
    });
  }
}

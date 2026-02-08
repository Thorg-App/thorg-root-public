import axios, { AxiosInstance } from 'axios';
import { createWriteStream } from 'fs';
import { unlink } from 'fs/promises';
import { TemurinPlatformInfo } from '../TemurinPlatformDetector';
import { JavaDownloadError } from '../../../data/exception/JavaDownloadError';
import { Out, OutFactory, Val, ValType, RetryExecutor, RetryConfig } from '@thorg/core-shared';
import { JavaArchivePath } from '../../../data/JavaArchivePath';

/**
 * Metadata about a Java binary from Temurin API.
 */
export interface TemurinBinaryInfo {
  readonly downloadUrl: string;
  readonly filename: string;
  readonly size: number;
  readonly checksum: string;
}

/**
 * Client for interacting with Temurin API to download Java binaries.
 */
export class TemurinApiClient {
  private readonly client: AxiosInstance;
  private readonly out: Out;
  private readonly retryExecutor: RetryExecutor;

  /**
   * 10 minutes for large files.
   *
   * Our main use case is JRE download which is about 50MB.
   *
   * 600 seconds would allow us to download the 50MB JRE at 0.08MB/s or 0.7Mbps.
   * */
  readonly TIMEOUT_JRE_DOWNLOAD_MILLIS = 600000;

  /**
   * Default timeout for all axios requests made through this client instance,
   * unless explicitly overridden.
   *
   * Increased to 60 seconds for redirect chains #claude*/
  readonly DEFAULT_AXIOS_TIMEOUT_MILLIS: number = 60000;

  /** Retry config for HEAD requests (getBinaryInfo). 3 attempts, 2s initial delay. */
  private readonly RETRY_CONFIG_HEAD_REQUEST: RetryConfig = {
    maxAttempts: 3,
    initialDelayMs: 2000,
    operationName: 'TemurinApiClient_getBinaryInfo',
  };

  /** Retry config for binary downloads. 2 attempts (lighter since download is heavy). */
  private readonly RETRY_CONFIG_DOWNLOAD: RetryConfig = {
    maxAttempts: 2,
    initialDelayMs: 2000,
    operationName: 'TemurinApiClient_downloadJREBinary',
  };

  constructor(outFactory: OutFactory) {
    this.out = outFactory.getOutForClass('TemurinApiClient');
    this.retryExecutor = new RetryExecutor(outFactory);

    this.client = axios.create({
      baseURL: 'https://api.adoptium.net/v3',
      timeout: this.DEFAULT_AXIOS_TIMEOUT_MILLIS,
      headers: {
        'User-Agent': 'Thorg-VSCode/1.0',
      },
    });
  }

  /**
   * Gets download URL for the latest Java binary.
   * Uses retry logic to handle transient network failures.
   */
  async getBinaryInfo(version: string, platformInfo: TemurinPlatformInfo): Promise<TemurinBinaryInfo> {
    const url = `/binary/latest/${version}/ga/${platformInfo.os}/${platformInfo.arch}/jre/hotspot/normal/eclipse`;

    this.out.infoNoWaiting(
      'TemurinApiClient_getBinaryInfo_started',
      new Val(url, ValType.JRE_DOWNLOAD_URL, 'api_endpoint'),
      new Val(version, ValType.JRE_VERSION_REQUESTED, 'version'),
      new Val(platformInfo.os, ValType.PLATFORM_OS, 'os'),
      new Val(platformInfo.arch, ValType.PLATFORM_ARCH, 'arch')
    );

    try {
      return await this.retryExecutor.execute(
        () => this.getBinaryInfoInternal(url, platformInfo, version),
        this.RETRY_CONFIG_HEAD_REQUEST
      );
    } catch (error) {
      this.out.errorNoWaiting('TemurinApiClient_getBinaryInfo_failed', new Val(error, ValType.ERROR, 'error'));

      if (error instanceof JavaDownloadError) {
        throw error;
      }

      throw JavaDownloadError.networkError(error as Error, url);
    }
  }

  /**
   * Internal implementation of getBinaryInfo that performs a single attempt.
   * Used by retry logic.
   */
  private async getBinaryInfoInternal(
    url: string,
    platformInfo: TemurinPlatformInfo,
    version: string
  ): Promise<TemurinBinaryInfo> {
    // First make a HEAD request to get metadata without downloading
    const headResponse = await this.client.head(url);

    if (headResponse.status !== 200) {
      throw JavaDownloadError.networkError(new Error(`HTTP ${headResponse.status}`), url);
    }

    const downloadUrl =
      headResponse.request?.res?.responseUrl ||
      `${headResponse.config.baseURL || ''}${headResponse.config.url || ''}`;
    const contentLength = parseInt(headResponse.headers['content-length'] || '0');
    const filename = this.extractFilenameFromHeaders(
      headResponse.headers,
      downloadUrl,
      platformInfo,
      'jre',
      version
    );

    const binaryInfo: TemurinBinaryInfo = {
      downloadUrl,
      filename,
      size: contentLength,
      checksum: '', // Temurin doesn't provide checksum in headers, would need separate call
    };

    this.out.infoNoWaiting(
      'TemurinApiClient_getBinaryInfo_success',
      new Val(downloadUrl, ValType.JRE_DOWNLOAD_URL, 'download_url'),
      new Val(filename, ValType.FILE_PATH, 'filename'),
      new Val(contentLength, ValType.DOWNLOAD_SIZE_BYTES, 'size_bytes')
    );

    return binaryInfo;
  }

  /**
   * Downloads a Java binary to the specified file path.
   * Uses retry logic to handle transient network failures.
   */
  async downloadJREBinary(
    binaryInfo: TemurinBinaryInfo,
    destinationPath: JavaArchivePath,
    onProgress?: (downloadedBytes: number, totalBytes: number) => void
  ): Promise<void> {
    this.out.infoNoWaiting(
      'TemurinApiClient_downloadBinary_started',
      new Val(binaryInfo.downloadUrl, ValType.JRE_DOWNLOAD_URL, 'url'),
      new Val(destinationPath, ValType.FILE_PATH, 'destination'),
      new Val(binaryInfo.size, ValType.DOWNLOAD_SIZE_BYTES, 'expected_size')
    );

    try {
      await this.retryExecutor.execute(
        () => this.downloadJREBinaryInternal(binaryInfo, destinationPath, onProgress),
        this.RETRY_CONFIG_DOWNLOAD
      );
    } catch (error) {
      this.out.errorNoWaiting('TemurinApiClient_downloadBinary_failed', new Val(error, ValType.ERROR, 'error'));

      throw JavaDownloadError.networkError(error as Error, binaryInfo.downloadUrl);
    }
  }

  /**
   * Internal implementation of downloadJREBinary that performs a single attempt.
   * Used by retry logic. Cleans up partial file on failure to allow clean retry.
   */
  private async downloadJREBinaryInternal(
    binaryInfo: TemurinBinaryInfo,
    destinationPath: JavaArchivePath,
    onProgress?: (downloadedBytes: number, totalBytes: number) => void
  ): Promise<void> {
    const response = await this.client.get(binaryInfo.downloadUrl, {
      responseType: 'stream',
      timeout: this.TIMEOUT_JRE_DOWNLOAD_MILLIS,
    });

    const writer = createWriteStream(destinationPath.path);
    let downloadedBytes = 0;

    response.data.on('data', (chunk: Buffer) => {
      downloadedBytes += chunk.length;
      if (onProgress) {
        onProgress(downloadedBytes, binaryInfo.size);
      }
    });

    response.data.pipe(writer);

    try {
      await new Promise<void>((resolve, reject) => {
        writer.on('finish', () => {
          this.out.infoNoWaiting(
            'TemurinApiClient_downloadBinary_success',
            new Val(destinationPath, ValType.FILE_PATH, 'downloaded_file'),
            new Val(downloadedBytes, ValType.DOWNLOAD_SIZE_BYTES, 'actual_size')
          );
          resolve();
        });

        writer.on('error', (error) => {
          this.out.errorNoWaiting(
            'TemurinApiClient_downloadBinary_write_error',
            new Val(error, ValType.ERROR, 'write_error')
          );
          response.data.destroy();
          writer.destroy();
          reject(error);
        });

        response.data.on('error', (error: Error) => {
          this.out.errorNoWaiting(
            'TemurinApiClient_downloadBinary_stream_error',
            new Val(error, ValType.ERROR, 'stream_error')
          );
          response.data.destroy();
          writer.destroy();
          reject(error);
        });
      });
    } catch (error) {
      // Clean up partial file to allow clean retry
      await this.cleanupPartialFile(destinationPath);
      throw error;
    }
  }

  /**
   * Removes partial download file if it exists.
   * Silently ignores errors (file may not exist or may already be deleted).
   */
  private async cleanupPartialFile(destinationPath: JavaArchivePath): Promise<void> {
    try {
      await unlink(destinationPath.path);
      this.out.debugNoWaiting(
        'TemurinApiClient_cleanup_partial_file',
        new Val(destinationPath, ValType.FILE_PATH, 'cleaned_up_file')
      );
    } catch {
      // Ignore - file may not exist or may have already been deleted
    }
  }

  private extractFilenameFromHeaders(
    headers: any,
    downloadUrl: string,
    platformInfo: TemurinPlatformInfo,
    imageType: string,
    version: string
  ): string {
    // First, try to extract from Content-Disposition header
    const contentDisposition = headers['content-disposition'];
    if (contentDisposition) {
      const filenameMatch = contentDisposition.match(/filename[^;=\n]*=((['"]).*?\2|[^;\n]*)/);
      if (filenameMatch && filenameMatch[1]) {
        let filename = filenameMatch[1].replace(/['"]/g, '');
        if (filename && filename !== 'undefined') {
          return filename;
        }
      }
    }

    // Second, try to extract from URL parameters (GitHub URLs often have filename in query params)
    try {
      const urlObj = new URL(downloadUrl);
      const filenameParam = urlObj.searchParams.get('filename');
      if (filenameParam) {
        return filenameParam;
      }

      // Check rscd parameter (GitHub response-content-disposition)
      const rscdParam = urlObj.searchParams.get('rscd');
      if (rscdParam) {
        const decodedRscd = decodeURIComponent(rscdParam);
        const match = decodedRscd.match(/filename[=:]([^&;]+)/);
        if (match && match[1]) {
          return match[1].trim();
        }
      }
    } catch (e) {
      // URL parsing failed, continue to fallback
    }

    // Fallback: Generate filename based on platform and version info
    const osName = platformInfo.os === 'mac' ? 'mac' : platformInfo.os;
    const archName = platformInfo.arch;
    const extension = platformInfo.os === 'windows' ? 'zip' : 'tar.gz';

    return `OpenJDK${version}U-${imageType}_${archName}_${osName}_hotspot_${version}.0.16_8.${extension}`;
  }
}

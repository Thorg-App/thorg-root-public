import { constants, promises as fs } from 'fs';
import * as path from 'path';
import throttle from 'just-throttle';

import { TemurinPlatformDetector, TemurinPlatformInfo } from './temurin/TemurinPlatformDetector';
import { JavaDownloadOptions } from '../data/JavaDownloadOptions';
import { JavaDownloadResult } from '../data/JavaDownloadResult';
import { JavaDownloadError } from '../data/exception/JavaDownloadError';
import { TemurinApiClient, TemurinBinaryInfo } from './temurin/TemurinClient/TemurinApiClient';
import { AsgardProgressReporter, Bytes, Out, OutFactory, SizeUtil, Val, ValType } from '@thorg/core-shared';
import { JavaDownloader } from '../JavaDownloader';
import { JavaArchivePath } from '../data/JavaArchivePath';
import { Directory } from '../../../../file';
import { ArchiveExtractionError, ArchiveExtractor } from '../../ArchiveExtractor';
import { JavaExecutablePath } from '../../../data/JavaExecutablePath';

/**
 *  JavaDestDirectory/bin/java
 *  */
class JavaDestDirectory extends Directory {
  constructor(directory: Directory) {
    super(directory.path);
  }

  static getDirectoryPath(options: JavaDownloadOptions, platformInfo: TemurinPlatformInfo): JavaDestDirectory {
    // platformInfo.toString() returns "os/arch" (e.g., "linux/x64", "windows/aarch64").
    // The "/" is consistent across all platforms (not a path separator).
    // We replace "/" with "-" to create a valid directory name (e.g., "jre-21-linux-x64"),
    // since "/" would be interpreted as a path separator and create nested directories.
    const platformSuffix = platformInfo.toString().replace('/', '-');
    
    return new JavaDestDirectory(
      options.downloadDirectory.resolveDirectory(`jre-${options.version}-${platformSuffix}`)
    );
  }
}

/**
 * Downloads and extracts JRE from Temurin API.
 */
export class JavaDownloaderImpl implements JavaDownloader {
  private readonly out: Out;
  private readonly temurinClient: TemurinApiClient;
  private readonly archiveExtractor: ArchiveExtractor;

  constructor(outFactory: OutFactory) {
    this.out = outFactory.getOutForClass("JavaDownloaderImpl");
    this.temurinClient = new TemurinApiClient(outFactory);
    this.archiveExtractor = new ArchiveExtractor(outFactory);
  }

  /**
   * @inheritDoc
   */
  async downloadJre(
    options: JavaDownloadOptions,
    progressReporter: AsgardProgressReporter
  ): Promise<JavaDownloadResult> {
    const startTime = Date.now();

    // Get info about current platform and JRE binary that we are going to download from Temurin.
    const platformInfo = TemurinPlatformDetector.getPlatformInfo();
    const binaryInfo: TemurinBinaryInfo = await this.getBinaryInfo(options, platformInfo);

    // Determine paths for download and extraction.
    const archivePath = this.getArchivePath(options, binaryInfo);
    const jreDirectory = JavaDestDirectory.getDirectoryPath(options, platformInfo);

    if (options.shouldCleanoutDestinationFilesIfExist) {
      await this.deleteDestinationFilesIfTheyExist(options, archivePath, jreDirectory);
    }

    // Perform validation of how paths are looking like prior to heavy-weight operations.
    await archivePath.verifyDoesNotExistAsync("We don't want to overwrite existing archive");
    await jreDirectory.verifyDoesNotExistAsync("We don't want to overwrite existing JRE directory");

    // This is the heavy-weight operation
    await this.downloadArchive(binaryInfo, archivePath, progressReporter);

    const extractionDir = await this.extractArchive(archivePath, jreDirectory);
    const javaExecutablePath = await this.setupJavaExecutable(extractionDir);

    // Clean up the downloaded archive after successful extraction
    await this.cleanupArchive(archivePath);

    return this.createResult(javaExecutablePath, archivePath, extractionDir, options, binaryInfo, startTime);
  }

  private async deleteDestinationFilesIfTheyExist(
    options: JavaDownloadOptions,
    archivePath: JavaArchivePath,
    jreDirectory: JavaDestDirectory
  ) {
    if (!options.downloadDirectory.path.contains('jre')) {
      throw new JavaDownloadError({
        message: 'Refusing to clean out destination that does not contain "jre" in its path',
        values: [options.downloadDirectory.toVal('download_dir')],
      });
    }

    await archivePath.deleteIfExists();
    await jreDirectory.deleteIfExists();
  }

  /**
   * Gets binary information from Temurin API.
   */
  private async getBinaryInfo(options: JavaDownloadOptions, platformInfo: TemurinPlatformInfo) {
    this.out.infoNoWaiting(
      'JavaDownloader_downloadJre_started',
      new Val(options.version, ValType.JRE_VERSION_REQUESTED, 'version'),
      new Val(platformInfo.toString(), ValType.PLATFORM_OS, 'platform'),
      options.downloadDirectory.toVal('download_dir')
    );

    try {
      // Ensure download directory exists
      await options.downloadDirectory.mkdirs();

      // Get binary information
      return await this.temurinClient.getBinaryInfo(options.version, platformInfo);
    } catch (error) {
      throw new JavaDownloadError({
        message: 'Failed to get binary information',
        cause: error as Error,
        values: [new Val(options.version, ValType.JRE_VERSION_REQUESTED, 'requested_version')],
      });
    }
  }

  /**
   * Downloads the JRE archive.
   */
  private async downloadArchive(
    binaryInfo: TemurinBinaryInfo,
    archivePath: JavaArchivePath,
    progressReporter: AsgardProgressReporter
  ): Promise<JavaArchivePath> {
    // Create a throttled version of your progress update function
    const throttledProgressUpdate = throttle((downloaded: number, total: number, progressReporter: any) => {
      const totalMB = Bytes.toMB(total);
      const downloadedMB = Bytes.toMB(downloaded);
      progressReporter.report({
        progressOutOf100: SizeUtil.estimatePercentageWholeNumberResult(downloaded, total),
        message: `Downloading Java Runtime... (${downloadedMB}/${totalMB} MB)`,
      });
    }, 1000); // Update at most every 1,000ms

    const throttledLogUpdate = throttle((downloaded: number, total: number) => {
      this.out.infoNoWaiting(
        'JavaDownloader_download_progress',
        new Val(downloaded, ValType.JRE_DOWNLOAD_PROGRESS_BYTES, 'downloaded'),
        new Val(total, ValType.DOWNLOAD_SIZE_BYTES, 'total')
      );
    }, 10000); // Update at most every 10,000ms

    try {
      await this.temurinClient.downloadJREBinary(binaryInfo, archivePath, (downloaded, total) => {
        throttledProgressUpdate(downloaded, total, progressReporter);
        throttledLogUpdate(downloaded, total);
      });

      return archivePath;
    } catch (error) {
      throw new JavaDownloadError({
        message: 'Failed to download JRE archive',
        cause: error as Error,
        values: [new Val(binaryInfo.filename, ValType.FILE_PATH, 'filename')],
      });
    }
  }

  private getArchivePath(options: JavaDownloadOptions, binaryInfo: TemurinBinaryInfo): JavaArchivePath {
    return new JavaArchivePath(options.downloadDirectory.resolve(binaryInfo.filename).path);
  }

  /**
   * Extracts the JRE archive to the target directory.
   */
  private async extractArchive(archivePath: JavaArchivePath, jreDirectory: JavaDestDirectory): Promise<Directory> {
    try {
      await this.archiveExtractor.extractArchive(archivePath, jreDirectory.path.path);
      return jreDirectory;
    } catch (error) {
      if (error instanceof ArchiveExtractionError) {
        throw JavaDownloadError.fileSystemError(error, jreDirectory.path.path);
      }
      throw new JavaDownloadError({
        message: 'Failed to extract JRE archive',
        cause: error as Error,
        values: [new Val(archivePath, ValType.FILE_PATH, 'archive_path'), jreDirectory.toVal('extraction_dir')],
      });
    }
  }

  /**
   * Sets up the Java executable by finding it and setting permissions.
   */
  private async setupJavaExecutable(extractionDir: Directory): Promise<string> {
    try {
      // Find the Java executable
      const javaExecutablePath = await this.findJavaExecutable(extractionDir.path.path);

      // Make executable on Unix-like systems
      if (!TemurinPlatformDetector.isWindows()) {
        // EXECUTABLE: 0o755:
        //
        // Owner: read, write, execute (7)
        // Group: read, execute (5)
        // Others: read, execute (5)
        const unixyJavaMode = 0o755;

        await fs.chmod(javaExecutablePath, unixyJavaMode);
      }

      return javaExecutablePath;
    } catch (error) {
      if (error instanceof JavaDownloadError) {
        throw error;
      }
      throw new JavaDownloadError({
        message: 'Failed to setup Java executable',
        cause: error as Error,
        values: [extractionDir.toVal('extraction_dir')],
      });
    }
  }

  /**
   * Cleans up the downloaded archive file.
   */
  private async cleanupArchive(archivePath: JavaArchivePath): Promise<void> {
    try {
      await fs.unlink(archivePath.path);

      this.out.infoNoWaiting(
        'JavaDownloader_cleanup_archive_success',
        new Val(archivePath, ValType.FILE_PATH, 'cleaned_archive_path')
      );
    } catch (error) {
      // Log the error but don't fail the entire download operation
      this.out.warnNoWaiting(
        'JavaDownloader_cleanup_archive_failed',
        new Val(archivePath, ValType.FILE_PATH, 'archive_path'),
        new Val((error as Error).message, ValType.ERROR, 'error_message')
      );
    }
  }

  /**
   * Creates the final result object.
   */
  private createResult(
    javaExecutablePath: string,
    archivePath: JavaArchivePath,
    extractionDir: Directory,
    options: JavaDownloadOptions,
    binaryInfo: any,
    startTime: number
  ): JavaDownloadResult {
    const endTime = Date.now();
    const result = new JavaDownloadResult(
      new JavaExecutablePath(javaExecutablePath),
      archivePath,
      extractionDir.path,
      options.version,
      binaryInfo.size,
      endTime - startTime
    );

    this.out.infoNoWaiting(
      'JavaDownloader_downloadJre_success',
      new Val(result.getSummary(), ValType.USER_INFO_MESSAGE, 'summary')
    );

    return result;
  }

  /**
   * Finds the Java executable in the extracted JRE directory.
   */
  private async findJavaExecutable(jreDir: string): Promise<string> {
    const possiblePaths = [
      path.join(jreDir, 'bin', 'java'),
      path.join(jreDir, 'bin', 'java.exe'),
      path.join(jreDir, 'Contents', 'Home', 'bin', 'java'), // macOS
      path.join(jreDir, 'Contents', 'Home', 'bin', 'java.exe'),
    ];

    for (const javaPath of possiblePaths) {
      try {
        await fs.access(javaPath, constants.F_OK);

        this.out.infoNoWaiting(
          'JavaDownloader_findJavaExecutable_found',
          new Val(javaPath, ValType.JAVA_COMMAND, 'java_executable_path')
        );

        return javaPath;
      } catch {
        // Continue searching
      }
    }

    throw JavaDownloadError.fileSystemError(new Error('Could not find java executable in extracted JRE'), jreDir);
  }
}

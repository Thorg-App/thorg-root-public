import { JavaVersion } from './JavaDownloadOptions';
import { AbsoluteFilePath } from '../../../../file';
import { JavaExecutablePath } from '../../../data/JavaExecutablePath';
import { Bytes } from '@thorg/core-shared';

/**
 * Result of a JRE download operation.
 */
export class JavaDownloadResult {
  constructor(
    public readonly javaExecutablePath: JavaExecutablePath,
    public readonly downloadedArchivePath: AbsoluteFilePath,
    public readonly extractedDirectoryPath: AbsoluteFilePath,
    public readonly version: JavaVersion,
    public readonly downloadSizeBytes: number,
    public readonly downloadTimeMs: number
  ) {}

  /**
   * Returns a summary string for logging purposes.
   */
  public getSummary(): string {
    return `JRE ${this.version} downloaded to ${this.extractedDirectoryPath.path} (${Bytes.toMB(this.downloadSizeBytes)}MB in ${this.downloadTimeMs}ms)`;
  }
}

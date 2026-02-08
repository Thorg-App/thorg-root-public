import { EulaVersionProvider } from './EulaVersionProvider';
import { EulaVersion } from './EulaVersion';
import { AbsoluteFilePath } from '../../../file/path/AbsoluteFilePath';
import { PathFinder } from '../../../file/path/PathFinder';
import { Out, OutFactory, Val, ValType, ValError } from '@thorg/core-shared';
import * as fs from 'fs/promises';

/**
 * Provides EULA version by reading from a file.
 *
 * This implementation reads the EULA version from the data/eula/eula.version
 * file bundled with the extension.
 */
export class EulaVersionProviderFromFile implements EulaVersionProvider {
  private readonly out: Out;

  constructor(
    private readonly pathFinder: PathFinder,
    private readonly outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('EulaVersionProviderFromFile');
  }

  async getCurrentVersion(): Promise<EulaVersion> {
    const versionFilePath = this.pathFinder.eulaVersionFilePath();

    try {
      this.out.debugNoWaiting('Reading EULA version file', new Val(versionFilePath.path, ValType.FILE_PATH));

      const content = await fs.readFile(versionFilePath.path, 'utf-8');
      const versionString = content.trim();

      const version = EulaVersion.fromString(versionString);

      this.out.infoNoWaiting('EULA version loaded', new Val(version, ValType.EULA_VERSION));

      return version;
    } catch (error) {
      this.out.errorNoWaiting(
        'Failed to read EULA version file. This indicates a bundling issue - please report to developers.',
        new Val(versionFilePath.path, ValType.FILE_PATH),
        new ValError(error)
      );
      throw new Error(
        `Failed to read EULA version from ${versionFilePath.path}. ` +
          `This is a bundling issue - please report to developers.`,
        { cause: error }
      );
    }
  }
}

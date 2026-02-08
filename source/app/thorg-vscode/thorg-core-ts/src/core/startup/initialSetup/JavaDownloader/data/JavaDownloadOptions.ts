import { IDirectory } from '../../../../file';

export type JavaVersion = '17' | '21';

/**
 * Configuration options for downloading JRE.
 */
export class JavaDownloadOptions {
  constructor(
    public readonly version: JavaVersion,
    /** This will be the parent directory of where the JRE is going to laced in,
     *  it is recommended to have no files in this directory prior to starting. */
    public readonly downloadDirectory: IDirectory,
    /**
     * When this is set to true the destination archive and destination java
     * containing directory will get deleted if they already exist.
     *
     * To add a layer of safety against accidental deletions happening if
     * this is specified then the path MUST contain 'jre' in it.*/
    public readonly shouldCleanoutDestinationFilesIfExist: boolean = false
  ) {}
}
